package com.bkm.mathanimation.data

import com.bkm.mathanimation.engine.HierarchyResolver
import com.bkm.mathanimation.engine.MatrixMath
import com.bkm.mathanimation.model.AnimationType
import com.bkm.mathanimation.model.AxisRange
import com.bkm.mathanimation.model.CameraKeyframe
import com.bkm.mathanimation.model.ConnectorStyle
import com.bkm.mathanimation.model.DerivativeMode
import com.bkm.mathanimation.model.EasingType
import com.bkm.mathanimation.model.EquationStage
import com.bkm.mathanimation.model.IntegralStyle
import com.bkm.mathanimation.model.MathClip
import com.bkm.mathanimation.model.MathObject
import com.bkm.mathanimation.model.MathParameter
import com.bkm.mathanimation.model.MathProject
import com.bkm.mathanimation.model.MatrixBracketStyle
import com.bkm.mathanimation.model.MatrixRevealMode
import com.bkm.mathanimation.model.NumberLineInterval
import com.bkm.mathanimation.model.NumberLinePointer
import com.bkm.mathanimation.model.NumberLineUnitFormat
import com.bkm.mathanimation.model.ScalarKeyframe
import com.bkm.mathanimation.model.ShapeCutMode
import com.bkm.mathanimation.model.ShapeMorphStage
import com.bkm.mathanimation.model.ShapeType
import com.bkm.mathanimation.model.Solid3DType
import com.bkm.mathanimation.model.TextMorphStage
import com.bkm.mathanimation.model.TransformKeyframe
import com.bkm.mathanimation.ui.theme.MathPalette
import com.bkm.mathanimation.viewmodel.EditorViewModel
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import java.util.UUID

sealed class AiParseResult {
    data class Success(
        val project: MathProject,
        val clipCount: Int,
        val sliderCount: Int,
        val cameraKeyCount: Int,
        val warnings: List<String>
    ) : AiParseResult()

    data class Error(val friendlyMessage: String) : AiParseResult()
}

object AiSceneScriptParser {

    private val lenientJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun parse(rawInput: String): AiParseResult {
        val extracted = extractJsonObject(rawInput)
            ?: return AiParseResult.Error("Could not find a JSON { ... } block in the pasted text.")
        val cleaned = repairJsonSyntax(extracted)

        val root = try {
            lenientJson.parseToJsonElement(cleaned).jsonObject
        } catch (e: Exception) {
            val detail = (e.message ?: "check brackets and quotes")
                .substringBefore(" JSON input:")
                .trim()
                .take(120)
            return AiParseResult.Error("Invalid JSON syntax: $detail")
        }

        val warnings = mutableListOf<String>()
        val title = root.strOr("title", "AI Scene").ifBlank { "AI Scene" }
        val is3D = root.boolOr("is3D", root.boolOr("is3d", false))

        // 1. Parse Sliders (MathParameters)
        val sliders = root["sliders"]?.jsonArrayOrNull()?.mapNotNullIndexed { idx, el ->
            val obj = el as? JsonObject ?: return@mapNotNullIndexed null
            val name = obj.strOr("name", "p${idx + 1}").trim()
            if (name.isEmpty()) return@mapNotNullIndexed null
            val defVal = obj.floatOr("default", 1f)
            val minV = obj.floatOr("min", -10f)
            val maxV = obj.floatOr("max", 10f).coerceAtLeast(minV + 0.1f)
            val keys = obj["keys"]?.jsonArrayOrNull()?.mapNotNull { kEl ->
                val k = kEl as? JsonObject ?: return@mapNotNull null
                ScalarKeyframe(
                    timeSec = k.floatOr("time", 0f).coerceAtLeast(0f),
                    value = k.floatOr("value", defVal),
                    easingToNext = parseEasing(k.strOr("easing", "smooth"))
                )
            }?.sortedBy { it.timeSec }.orEmpty()

            MathParameter(
                id = UUID.randomUUID().toString(),
                name = name,
                defaultValue = defVal,
                minValue = minV,
                maxValue = maxV,
                keyframes = keys
            )
        }.orEmpty()

        // 2. Parse Camera Keyframes
        val cameraKeys = root["camera"]?.jsonArrayOrNull()?.mapNotNull { el ->
            val c = el as? JsonObject ?: return@mapNotNull null
            CameraKeyframe(
                timeSec = c.floatOr("time", 0f).coerceAtLeast(0f),
                centerX = c.floatOr("x", c.floatOr("centerX", 0f)),
                centerY = c.floatOr("y", c.floatOr("centerY", 0f)),
                zoom = c.floatOr("zoom", 1f).coerceIn(0.15f, 10f),
                pitchDeg = c.floatOr("pitch", if (is3D) 45f else 55f),
                yawDeg = c.floatOr("yaw", if (is3D) -35f else -45f),
                perspectiveStrength = c.floatOr("perspective", 14f).coerceIn(4f, 40f),
                easingToNext = parseEasing(c.strOr("easing", "smooth"))
            )
        }?.sortedBy { it.timeSec }.orEmpty()

        // 3. Pass 1: Parse Clips & record short alias -> fresh UUID
        val clipsArray = root["clips"]?.jsonArrayOrNull()
            ?: return AiParseResult.Error("JSON is missing a 'clips' array.")
        if (clipsArray.isEmpty()) {
            return AiParseResult.Error("The 'clips' array is empty — nothing to import.")
        }

        val aliasToUuid = HashMap<String, String>()
        val rawParsed = ArrayList<ParsedClipDraft>(clipsArray.size)

        clipsArray.forEachIndexed { index, el ->
            val obj = el as? JsonObject
            if (obj == null) {
                warnings += "Skipped clip #${index + 1} (not a JSON object)."
                return@forEachIndexed
            }
            val typeStr = obj.strOr("type", "").trim().lowercase()
            if (typeStr.isEmpty()) {
                return AiParseResult.Error("Clip #${index + 1} is missing a valid 'type'.")
            }

            val uuid = UUID.randomUUID().toString()
            val alias = obj.strOr("id", "").trim()
            if (alias.isNotEmpty()) aliasToUuid[alias] = uuid

            val mathObj = parseMathObject(typeStr, obj, warnings)
            if (mathObj == null) {
                warnings += "Skipped clip #${index + 1} (unsupported type '$typeStr')."
                return@forEachIndexed
            }

            val start = obj.floatOr("start", 0f).coerceAtLeast(0f)
            val duration = obj.floatOr("duration", 4f).coerceAtLeast(0.25f)
            val explicitTrack = obj["track"]?.jsonPrimitiveOrNull()?.intOrNull

            val clipX = obj.floatOr("x", 0f)
            val clipY = obj.floatOr("y", 0f)
            val clipScale = obj.floatOr("scale", 1f).coerceIn(0.05f, 20f)
            val clipRot = obj.floatOr("rotation", 0f)

            val keys = obj["keys"]?.jsonArrayOrNull()?.mapNotNull { kEl ->
                val k = kEl as? JsonObject ?: return@mapNotNull null
                TransformKeyframe(
                    timeOffsetSec = k.floatOr("timeOffset", k.floatOr("time", 0f)).coerceAtLeast(0f),
                    x = k.floatOr("x", clipX),
                    y = k.floatOr("y", clipY),
                    scale = k.floatOr("scale", clipScale).coerceIn(0.05f, 20f),
                    rotationDeg = k.floatOr("rotation", clipRot),
                    easingToNext = parseEasing(k.strOr("easing", "smooth"))
                )
            }?.sortedBy { it.timeOffsetSec }.orEmpty()

            val clip = MathClip(
                id = uuid,
                name = obj.strOr("name", defaultNameFor(mathObj)).ifBlank { defaultNameFor(mathObj) },
                trackIndex = explicitTrack?.coerceIn(0, EditorViewModel.MAX_TRACKS - 1) ?: -1,
                startTimeSec = start,
                durationSec = duration,
                entryAnim = parseAnimStyle(obj.strOr("entry", "draw")),
                entryDurationSec = obj.floatOr("entryDuration", 0.9f).coerceIn(0f, duration),
                exitAnim = parseAnimStyle(obj.strOr("exit", "none")),
                exitDurationSec = obj.floatOr("exitDuration", 0.5f).coerceIn(0f, duration),
                easing = parseEasing(obj.strOr("easing", "smooth")),
                x = clipX,
                y = clipY,
                z = obj.floatOr("z", 0f),
                scale = clipScale,
                rotationDeg = clipRot,
                color = parseColor(obj["color"], defaultColorFor(mathObj)).toInt(),
                strokeWidthPx = obj.floatOr("strokeWidth", 4f).coerceIn(1f, 20f),
                keyframes = keys,
                mathObject = mathObj,
                parentClipId = obj.strOr("parentId", obj.strOr("parentClipId", "")),
                followPathClipId = obj.strOr("followPathId", obj.strOr("followPathClipId", "")),
                pathProgressExpr = obj.strOr("pathProgressExpr", ""),
                pathEasing = parseEasing(obj.strOr("pathEasing", "smooth")),
                alignToPathTangent = obj.boolOr("alignToPath", obj.boolOr("alignToPathTangent", false))
            )
            rawParsed.add(ParsedClipDraft(clip, explicitTrack != null))
        }

        if (rawParsed.isEmpty()) {
            return AiParseResult.Error("No valid clips could be parsed from the 'clips' array.")
        }

        // 4. Pass 2: Remap all relational IDs using aliasToUuid
        fun resolveRef(rawRef: String): String =
            if (rawRef.isBlank()) "" else aliasToUuid[rawRef] ?: rawRef

        var remappedClips = rawParsed.map { draft ->
            val c = draft.clip
            val remappedObj = when (val o = c.mathObject) {
                is MathObject.TangentSecantLine -> o.copy(targetGraphClipId = resolveRef(o.targetGraphClipId))
                is MathObject.RiemannIntegral -> o.copy(targetGraphClipId = resolveRef(o.targetGraphClipId))
                is MathObject.SmartConnector -> o.copy(
                    fromClipId = resolveRef(o.fromClipId),
                    toClipId = resolveRef(o.toClipId)
                )
                is MathObject.AngleArc -> o.copy(
                    vectorAClipId = resolveRef(o.vectorAClipId),
                    vectorBClipId = resolveRef(o.vectorBClipId)
                )
                else -> o
            }
            draft.copy(
                clip = c.copy(
                    parentClipId = resolveRef(c.parentClipId),
                    followPathClipId = resolveRef(c.followPathClipId),
                    mathObject = remappedObj
                )
            )
        }

        // Guard against parent/path cycles
        val snapshotClips = remappedClips.map { it.clip }
        remappedClips = remappedClips.map { draft ->
            var c = draft.clip
            if (c.parentClipId.isNotBlank() &&
                HierarchyResolver.wouldCreateCycle(c.id, c.parentClipId, snapshotClips)
            ) {
                warnings += "Cleared cyclic parent link on '${c.name}'."
                c = c.copy(parentClipId = "")
            }
            if (c.followPathClipId.isNotBlank() &&
                HierarchyResolver.wouldCreateCycle(c.id, c.followPathClipId, snapshotClips)
            ) {
                warnings += "Cleared cyclic path link on '${c.name}'."
                c = c.copy(followPathClipId = "")
            }
            draft.copy(clip = c)
        }

        // 5. Smart Track Auto-Layout for clips without explicit trackIndex
        val laidOutClips = autoLayoutTracks(remappedClips)

        val computedDuration = maxOf(
            root.floatOr("durationSec", 8f),
            laidOutClips.maxOfOrNull { it.startTimeSec + it.durationSec } ?: 8f
        ).coerceAtLeast(2f)

        val autoIs3D = is3D || laidOutClips.any {
            it.mathObject is MathObject.Surface3D ||
                it.mathObject is MathObject.Solid3D ||
                it.z != 0f ||
                (it.mathObject is MathObject.MathVector && it.mathObject.endZ != 0f)
        }

        val firstCam = cameraKeys.firstOrNull()
        val project = MathProject(
            id = UUID.randomUUID().toString(),
            title = title,
            durationSec = computedDuration,
            clips = laidOutClips,
            cameraKeyframes = cameraKeys,
            parameters = sliders,
            cameraCenterX = firstCam?.centerX ?: 0f,
            cameraCenterY = firstCam?.centerY ?: 0f,
            cameraZoom = firstCam?.zoom ?: 1f,
            is3DMode = autoIs3D,
            cameraPitchDeg = firstCam?.pitchDeg ?: 55f,
            cameraYawDeg = firstCam?.yawDeg ?: -45f,
            cameraPerspectiveStrength = firstCam?.perspectiveStrength ?: 14f
        )

        return AiParseResult.Success(
            project = project,
            clipCount = laidOutClips.size,
            sliderCount = sliders.size,
            cameraKeyCount = cameraKeys.size,
            warnings = warnings
        )
    }

    private data class ParsedClipDraft(val clip: MathClip, val hasExplicitTrack: Boolean)

    private fun autoLayoutTracks(drafts: List<ParsedClipDraft>): List<MathClip> {
        val maxTracks = EditorViewModel.MAX_TRACKS
        val occupied = HashMap<Int, MutableList<Pair<Float, Float>>>()

        fun overlaps(track: Int, start: Float, end: Float): Boolean =
            occupied[track].orEmpty().any { (s, e) -> start < e - 0.02f && end > s + 0.02f }

        fun occupy(track: Int, start: Float, end: Float) {
            occupied.getOrPut(track) { mutableListOf() }.add(start to end)
        }

        val result = drafts.map { it.clip }.toMutableList()
        drafts.forEachIndexed { idx, d ->
            if (d.hasExplicitTrack && d.clip.trackIndex in 0 until maxTracks) {
                occupy(d.clip.trackIndex, d.clip.startTimeSec, d.clip.startTimeSec + d.clip.durationSec)
                result[idx] = d.clip.copy(zOrder = idx)
            }
        }

        // Order unplaced clips: CoordinateGrid -> RiemannIntegral -> FunctionGraph -> rest
        val unplacedIndices = drafts.indices
            .filter { !drafts[it].hasExplicitTrack || drafts[it].clip.trackIndex !in 0 until maxTracks }
            .sortedBy { idx ->
                when (drafts[idx].clip.mathObject) {
                    is MathObject.CoordinateGrid -> 0
                    is MathObject.RiemannIntegral -> 1
                    is MathObject.FunctionGraph -> 2
                    else -> 3
                }
            }

        for (idx in unplacedIndices) {
            val c = result[idx]
            val start = c.startTimeSec
            val end = c.startTimeSec + c.durationSec
            val minTrack = when (c.mathObject) {
                is MathObject.CoordinateGrid -> 0
                is MathObject.RiemannIntegral -> 1
                else -> 1
            }
            var chosenTrack: Int? = null
            for (t in minTrack until maxTracks) {
                if (!overlaps(t, start, end)) {
                    chosenTrack = t
                    break
                }
            }
            if (chosenTrack == null) {
                for (t in 0 until minTrack) {
                    if (!overlaps(t, start, end)) {
                        chosenTrack = t
                        break
                    }
                }
            }
            val finalTrack = chosenTrack ?: ((minTrack + idx) % maxTracks)
            occupy(finalTrack, start, end)
            result[idx] = c.copy(trackIndex = finalTrack, zOrder = idx)
        }
        return result
    }

    private fun parseMathObject(
        type: String,
        obj: JsonObject,
        warnings: MutableList<String>
    ): MathObject? = when (type) {
        "grid", "coordinategrid", "coordinate_grid" -> {
            val iHatX = obj.floatOr("iHatX", obj.floatOr("matrixA", 1f))
            val iHatY = obj.floatOr("iHatY", obj.floatOr("matrixC", 0f))
            val jHatX = obj.floatOr("jHatX", obj.floatOr("matrixB", 0f))
            val jHatY = obj.floatOr("jHatY", obj.floatOr("matrixD", 1f))
            val matAExpr = obj.strOr("matrixAExpr", "")
            val matBExpr = obj.strOr("matrixBExpr", "")
            val matCExpr = obj.strOr("matrixCExpr", "")
            val matDExpr = obj.strOr("matrixDExpr", "")
            val hasCustomMatrix = iHatX != 1f || iHatY != 0f || jHatX != 0f || jHatY != 1f ||
                matAExpr.isNotBlank() || matBExpr.isNotBlank() || matCExpr.isNotBlank() || matDExpr.isNotBlank()
            MathObject.CoordinateGrid(
                xRange = AxisRange(obj.floatOr("xMin", -7f), obj.floatOr("xMax", 7f)),
                yRange = AxisRange(obj.floatOr("yMin", -4f), obj.floatOr("yMax", 4f)),
                showAxes = obj.boolOr("showAxes", obj.boolOr("showLabels", true)),
                showSubGrid = obj.boolOr("showSubGrid", true),
                iHatX = iHatX,
                iHatY = iHatY,
                jHatX = jHatX,
                jHatY = jHatY,
                animateTransform = obj.boolOr("animateTransform", hasCustomMatrix),
                matrixAExpr = normalizeMathExpr(matAExpr),
                matrixBExpr = normalizeMathExpr(matBExpr),
                matrixCExpr = normalizeMathExpr(matCExpr),
                matrixDExpr = normalizeMathExpr(matDExpr)
            )
        }

        "graph", "function", "functiongraph", "function_graph" -> MathObject.FunctionGraph(
            expression = normalizeMathExpr(obj.strOr("expression", obj.strOr("expr", "sin(x)"))),
            xMin = obj.floatOr("xMin", -6f),
            xMax = obj.floatOr("xMax", 6f),
            samples = obj.intOr("samples", 240).coerceIn(24, 600),
            strokeWidthPx = obj.floatOr("strokeWidth", 5f).coerceIn(1f, 20f)
        )

        "latex", "equation", "latexequation", "latex_equation" -> {
            val stages = obj["stages"]?.jsonArrayOrNull()?.mapNotNull { s ->
                val so = s as? JsonObject ?: return@mapNotNull null
                EquationStage(
                    timeOffsetSec = so.floatOr("timeOffset", so.floatOr("time", 0f)).coerceAtLeast(0f),
                    latex = so.strOr("latex", ""),
                    morphDurationSec = so.floatOr("morphDuration", 0.8f).coerceAtLeast(0.05f),
                    easing = parseEasing(so.strOr("easing", "smooth"))
                )
            }?.filter { it.latex.isNotBlank() }?.sortedBy { it.timeOffsetSec }.orEmpty()
            val rawLatex = obj.strOr("latex", "").ifBlank {
                stages.firstOrNull()?.latex ?: "y = x^2"
            }
            MathObject.LatexEquation(
                latex = rawLatex,
                x = 0f,
                y = 0f,
                fontSizePx = obj.floatOr("fontSizePx", obj.floatOr("fontSize", 64f)).coerceIn(16f, 160f),
                billboardIn3D = obj.boolOr("billboardIn3D", true),
                stages = stages
            )
        }

        "text", "plaintext", "plain_text", "label" -> {
            val morphStages = obj["morphStages"]?.jsonArrayOrNull()?.mapNotNull { s ->
                val so = s as? JsonObject ?: return@mapNotNull null
                TextMorphStage(
                    timeOffsetSec = so.floatOr("timeOffset", so.floatOr("time", 0f)).coerceAtLeast(0f),
                    text = so.strOr("text", ""),
                    morphDurationSec = so.floatOr("morphDuration", 0.8f).coerceAtLeast(0.05f),
                    easing = parseEasing(so.strOr("easing", "smooth"))
                )
            }?.filter { it.text.isNotBlank() }?.sortedBy { it.timeOffsetSec }.orEmpty()
            val rawText = obj.strOr("text", "").ifBlank {
                morphStages.firstOrNull()?.text ?: "Label"
            }
            MathObject.PlainText(
                text = rawText,
                x = 0f,
                y = 0f,
                fontSizeSp = obj.floatOr("fontSizeSp", obj.floatOr("fontSize", 52f)).coerceIn(14f, 140f),
                isBold = obj.boolOr("isBold", true),
                isItalic = obj.boolOr("isItalic", false),
                billboardIn3D = obj.boolOr("billboardIn3D", true),
                morphStages = morphStages
            )
        }

        "vector", "mathvector", "math_vector" -> MathObject.MathVector(
            startX = obj.floatOr("startX", 0f),
            startY = obj.floatOr("startY", 0f),
            startZ = obj.floatOr("startZ", 0f),
            endX = obj.floatOr("endX", 2f),
            endY = obj.floatOr("endY", 1f),
            endZ = obj.floatOr("endZ", 0f),
            showLabel = obj.boolOr("showLabel", obj.strOr("label", "").isNotBlank()),
            label = obj.strOr("label", "v"),
            strokeWidthPx = obj.floatOr("strokeWidth", 6f).coerceIn(1f, 20f),
            startXExpr = normalizeMathExpr(obj.strOr("startXExpr", "")),
            startYExpr = normalizeMathExpr(obj.strOr("startYExpr", "")),
            startZExpr = normalizeMathExpr(obj.strOr("startZExpr", "")),
            endXExpr = normalizeMathExpr(obj.strOr("endXExpr", "")),
            endYExpr = normalizeMathExpr(obj.strOr("endYExpr", "")),
            endZExpr = normalizeMathExpr(obj.strOr("endZExpr", ""))
        )

        "shape", "geometricshape", "geometric_shape" -> {
            val rawShapeType = obj.strOr("shapeType", "CIRCLE")
            val isDotAlias = rawShapeType.trim().equals("DOT", ignoreCase = true)
            MathObject.GeometricShape(
                shapeType = parseShapeType(rawShapeType),
                x = 0f,
                y = 0f,
                radius = obj.floatOr("radius", if (isDotAlias) 0.2f else 1.5f),
                width = obj.floatOr("width", 2.4f),
                height = obj.floatOr("height", 1.6f),
                sides = obj.intOr("sides", 6).coerceIn(3, 64),
                sidesExpr = obj.strOr("sidesExpr", ""),
                strokeWidthPx = obj.floatOr("strokeWidth", 5f).coerceIn(1f, 20f),
                fillAlpha = obj.floatOr("fillAlpha", if (isDotAlias) 0.9f else 0.35f).coerceIn(0f, 1f),
                morphStages = obj["morphStages"]?.jsonArrayOrNull()?.mapNotNull { s ->
                    val so = s as? JsonObject ?: return@mapNotNull null
                    ShapeMorphStage(
                        timeOffsetSec = so.floatOr("timeOffset", so.floatOr("time", 0f)).coerceAtLeast(0f),
                        shapeType = parseShapeType(so.strOr("shapeType", "CIRCLE")),
                        paramA = so.floatOr("paramA", so.floatOr("radius", so.floatOr("width", 1.5f))),
                        paramB = so.floatOr("paramB", so.floatOr("height", 1.5f)),
                        sides = so.intOr("sides", 6).coerceIn(3, 64),
                        colorHex = parseColor(so["color"], 0xFF58C4DDL),
                        morphDurationSec = so.floatOr("morphDuration", 1.0f).coerceAtLeast(0.05f),
                        easing = parseEasing(so.strOr("easing", "smooth"))
                    )
                }?.sortedBy { it.timeOffsetSec }.orEmpty(),
                cutMode = parseCutMode(obj.strOr("cutMode", "NONE")),
                cutCount = obj.intOr("cutCount", 4).coerceIn(2, 24),
                cutAngleDeg = obj.floatOr("cutAngleDeg", 0f),
                sliceGap = obj.floatOr("sliceGap", 0f).coerceIn(0f, 0.5f),
                sliceColors = obj["sliceColors"]?.jsonArrayOrNull()
                    ?.map { parseColor(it, 0xFF58C4DDL) }
                    .orEmpty()
            )
        }

        "tangent", "tangentline", "tangentsecantline", "tangent_secant_line" -> {
            val showSecant = obj.boolOr("showSecant", false) ||
                obj.strOr("mode", "").equals("secant", ignoreCase = true)
            MathObject.TangentSecantLine(
                targetGraphClipId = obj.strOr("targetGraphClipId", obj.strOr("graphId", "")),
                fallbackExpression = normalizeMathExpr(obj.strOr("fallbackExpression", obj.strOr("expression", "sin(x)"))),
                mode = if (showSecant) DerivativeMode.SECANT else DerivativeMode.TANGENT,
                xExpr = normalizeMathExpr(obj.strOr("xExpr", "0")),
                dxExpr = normalizeMathExpr(obj.strOr("dxExpr", "1.5")),
                lineLength = obj.floatOr("lineLength", 4.5f).coerceIn(0.5f, 20f),
                showPoints = obj.boolOr("showPoints", true),
                showSlopeTriangle = obj.boolOr("showSlopeTriangle", true),
                showSlopeLabel = obj.boolOr("showSlopeLabel", true)
            )
        }

        "integral", "riemann", "riemannintegral", "riemann_integral" -> {
            val subExpr = obj.strOr("subdivisionsExpr", "").ifBlank {
                obj["numRectangles"]?.jsonPrimitiveOrNull()?.intOrNull?.coerceIn(2, 120)?.toString()
                    ?: "12"
            }
            MathObject.RiemannIntegral(
                targetGraphClipId = obj.strOr("targetGraphClipId", obj.strOr("graphId", "")),
                fallbackExpression = normalizeMathExpr(obj.strOr("fallbackExpression", obj.strOr("expression", "sin(x)"))),
                style = parseIntegralStyle(obj.strOr("style", obj.strOr("method", "LEFT"))),
                xStartExpr = normalizeMathExpr(obj.strOr("xStartExpr", "-2")),
                xEndExpr = normalizeMathExpr(obj.strOr("xEndExpr", "2")),
                subdivisionsExpr = normalizeMathExpr(subExpr),
                fillAlpha = obj.floatOr("fillAlpha", 0.45f).coerceIn(0f, 1f),
                endColorHex = parseColor(obj["endColor"], MathPalette.GREEN_HEX),
                showOutline = obj.boolOr("showOutline", true),
                showAreaLabel = obj.boolOr("showAreaLabel", true)
            )
        }

        "surface3d", "surface", "surface_3d" -> MathObject.Surface3D(
            expression = normalizeMathExpr(obj.strOr("expression", "sin(x)*cos(y)")),
            xMin = obj.floatOr("xMin", -3f),
            xMax = obj.floatOr("xMax", 3f),
            yMin = obj.floatOr("yMin", -3f),
            yMax = obj.floatOr("yMax", 3f),
            gridResolution = obj.intOr("gridResolution", obj.intOr("resolution", 24)).coerceIn(8, 36),
            endColorHex = parseColor(obj["endColor"], MathPalette.RED_HEX),
            fillAlpha = obj.floatOr("fillAlpha", 0.78f).coerceIn(0f, 1f),
            showWireframe = obj.boolOr("showWireframe", true)
        )

        "solid3d", "solid", "solid_3d" -> MathObject.Solid3D(
            solidType = parseSolid3DType(obj.strOr("solidType", "CUBE")),
            radius = obj.floatOr("radius", 1.35f).coerceIn(0.2f, 6f),
            height = obj.floatOr("height", 2.0f).coerceIn(0.2f, 8f),
            secondaryParam = obj.floatOr("secondaryParam", 0.45f).coerceIn(0.1f, 2f),
            segments = obj.intOr("segments", 16).coerceIn(3, 32),
            rotXDeg = obj.floatOr("rotXDeg", 0f),
            rotYDeg = obj.floatOr("rotYDeg", 0f),
            rotZDeg = obj.floatOr("rotZDeg", 0f),
            autoSpinSpeedDeg = obj.floatOr("autoSpinSpeedDeg", 25f),
            fillAlpha = obj.floatOr("fillAlpha", 0.85f).coerceIn(0f, 1f),
            showWireframe = obj.boolOr("showWireframe", true),
            wireframeColorHex = parseColor(obj["wireframeColor"], MathPalette.WHITE_HEX),
            enableLighting = obj.boolOr("enableLighting", true)
        )

        "parametric", "parametriccurve", "parametric_curve" -> MathObject.ParametricCurve(
            xExpr = normalizeMathExpr(obj.strOr("xExpr", "2*cos(u)")),
            yExpr = normalizeMathExpr(obj.strOr("yExpr", "2*sin(u)")),
            zExpr = normalizeMathExpr(obj.strOr("zExpr", "0")),
            uMinExpr = normalizeMathExpr(obj.strOr("uMinExpr", obj.strOr("tMin", "0"))),
            uMaxExpr = normalizeMathExpr(obj.strOr("uMaxExpr", obj.strOr("tMax", "6.2832"))),
            samples = obj.intOr("samples", 200).coerceIn(24, 600),
            endColorHex = parseColor(obj["endColor"], MathPalette.GREEN_HEX),
            showTracingDot = obj.boolOr("showTracingDot", false),
            strokeWidthPx = obj.floatOr("strokeWidth", 5f).coerceIn(1f, 20f)
        )

        "numberline", "number_line" -> MathObject.NumberLine(
            minVal = obj.floatOr("minVal", -5f),
            maxVal = obj.floatOr("maxVal", 5f),
            tickStep = obj.floatOr("tickStep", 1f).coerceAtLeast(0.1f),
            minorSubdivisions = obj.intOr("minorSubdivisions", 2).coerceIn(1, 10),
            visualLength = obj.floatOr("visualLength", 9.0f).coerceIn(2f, 20f),
            showArrows = obj.boolOr("showArrows", true),
            showLabels = obj.boolOr("showLabels", true),
            unitFormat = parseUnitFormat(obj.strOr("unitFormat", "INTEGER")),
            pointers = obj["pointers"]?.jsonArrayOrNull()?.mapNotNull { p ->
                val po = p as? JsonObject ?: return@mapNotNull null
                NumberLinePointer(
                    valueExpr = po.strOr("valueExpr", "0"),
                    label = po.strOr("label", ""),
                    colorHex = parseColor(po["color"], MathPalette.YELLOW_HEX),
                    showValueBadge = po.boolOr("showValueBadge", true),
                    showAbove = po.boolOr("showAbove", true)
                )
            }.orEmpty(),
            intervals = obj["intervals"]?.jsonArrayOrNull()?.mapNotNull { iv ->
                val io = iv as? JsonObject ?: return@mapNotNull null
                NumberLineInterval(
                    startExpr = io.strOr("startExpr", "-2"),
                    endExpr = io.strOr("endExpr", "2"),
                    includeStart = io.boolOr("includeStart", true),
                    includeEnd = io.boolOr("includeEnd", false),
                    colorHex = parseColor(io["color"], MathPalette.GREEN_HEX),
                    label = io.strOr("label", "")
                )
            }.orEmpty()
        )

        "matrix", "table", "mathmatrixtable", "math_matrix_table" -> {
            val r = obj.intOr("rows", 2).coerceIn(1, 6)
            val c = obj.intOr("cols", 2).coerceIn(1, 6)
            val rawCells = obj["cells"]?.jsonArrayOrNull()
                ?.map { (it as? JsonPrimitive)?.contentOrNull.orEmpty() }
                .orEmpty()
            MathObject.MathMatrixTable(
                rows = r,
                cols = c,
                cells = MatrixMath.resizeCells(rawCells, r, c, r, c),
                bracketStyle = parseMatrixBracket(obj.strOr("bracketStyle", "SQUARE")),
                revealMode = parseMatrixReveal(obj.strOr("revealMode", "ROW_BY_ROW")),
                highlightedRows = obj["highlightedRows"]?.jsonArrayOrNull()
                    ?.mapNotNull { (it as? JsonPrimitive)?.intOrNull }
                    .orEmpty(),
                highlightedCols = obj["highlightedCols"]?.jsonArrayOrNull()
                    ?.mapNotNull { (it as? JsonPrimitive)?.intOrNull }
                    .orEmpty(),
                showHeaderRow = obj.boolOr("showHeaderRow", false),
                colorBasisColumns = obj.boolOr("colorBasisColumns", false)
            )
        }

        "connector", "smartconnector", "smart_connector" -> MathObject.SmartConnector(
            fromClipId = obj.strOr("fromClipId", ""),
            toClipId = obj.strOr("toClipId", ""),
            startX = obj.floatOr("startX", -2f),
            startY = obj.floatOr("startY", 0f),
            endX = obj.floatOr("endX", 2f),
            endY = obj.floatOr("endY", 0f),
            style = parseConnectorStyle(obj.strOr("style", "ARROW")),
            labelText = obj.strOr("labelText", ""),
            showLiveDistance = obj.boolOr("showLiveDistance", false),
            strokeWidthPx = obj.floatOr("strokeWidth", 4f).coerceIn(1f, 20f)
        )

        "anglearc", "angle", "angle_arc" -> MathObject.AngleArc(
            vectorAClipId = obj.strOr("vectorAClipId", ""),
            vectorBClipId = obj.strOr("vectorBClipId", ""),
            angleADeg = obj.floatOr("angleADeg", 0f),
            angleBDeg = obj.floatOr("angleBDeg", 45f),
            arcRadius = obj.floatOr("arcRadius", 0.75f).coerceIn(0.15f, 4f),
            useReflexAngle = obj.boolOr("useReflexAngle", false),
            showRightAngleBox = obj.boolOr("showRightAngleBox", true),
            showLabel = obj.boolOr("showLabel", true),
            useRadians = obj.boolOr("useRadians", false),
            customLabel = obj.strOr("customLabel", "")
        )

        "ode", "odesolver", "dynamicalsystem", "dynamical_system" -> MathObject.DynamicalSystem(
            dxDtExpr = normalizeMathExpr(obj.strOr("dxDtExpr", obj.strOr("dxExpr", "y"))),
            dyDtExpr = normalizeMathExpr(obj.strOr("dyDtExpr", obj.strOr("dyExpr", "-sin(x)"))),
            dzDtExpr = normalizeMathExpr(obj.strOr("dzDtExpr", obj.strOr("dzExpr", "0"))),
            x0 = obj.floatOr("x0", obj.floatOr("startX", 1f)),
            y0 = obj.floatOr("y0", obj.floatOr("startY", 0f)),
            z0 = obj.floatOr("z0", obj.floatOr("startZ", 0f)),
            scaleFactor = obj.floatOr("scaleFactor", 1f).coerceIn(0.02f, 5f),
            timeScale = obj.floatOr("timeScale", 1.5f).coerceIn(0.1f, 5f),
            showParticle = obj.boolOr("showParticle", true),
            showVelocityVector = obj.boolOr("showVelocityVector", obj.boolOr("showSlopeField", false))
        )

        "vectorfield", "vector_field" -> {
            val density = obj.intOr("density", 10).coerceIn(4, 20)
            val derivedSpacing = (10f / density).coerceIn(0.45f, 2.5f)
            MathObject.VectorField(
                fxExpr = normalizeMathExpr(obj.strOr("fxExpr", obj.strOr("vxExpr", "-y"))),
                fyExpr = normalizeMathExpr(obj.strOr("fyExpr", obj.strOr("vyExpr", "x"))),
                xMin = obj.floatOr("xMin", -5f),
                xMax = obj.floatOr("xMax", 5f),
                yMin = obj.floatOr("yMin", -3.5f),
                yMax = obj.floatOr("yMax", 3.5f),
                gridSpacing = obj.floatOr("gridSpacing", derivedSpacing).coerceIn(0.35f, 3f),
                showArrows = obj.boolOr("showArrows", true),
                showStreamlines = obj.boolOr("showStreamlines", true),
                colorByMagnitude = obj.boolOr("colorByMagnitude", true)
            )
        }

        "doubleslit", "waveinterference", "wave_interference_field" -> MathObject.WaveInterferenceField(
            slitCount = obj.intOr("slitCount", 2).coerceIn(1, 5),
            slitSeparationExpr = normalizeMathExpr(obj.strOr("slitSeparationExpr", obj.strOr("slitSeparation", "1.8"))),
            wavelengthExpr = normalizeMathExpr(obj.strOr("wavelengthExpr", obj.strOr("wavelength", "0.75"))),
            waveSpeed = obj.floatOr("waveSpeed", 2.5f).coerceIn(0.2f, 10f),
            barrierX = obj.floatOr("barrierX", -3.2f).coerceIn(-6f, 2f),
            screenX = obj.floatOr("screenX", 3.8f).coerceIn(0f, 6.5f),
            showBarrier = obj.boolOr("showBarrier", true),
            showDetectorScreen = obj.boolOr("showDetectorScreen", obj.boolOr("showIntensityGraph", true)),
            positiveColorHex = parseColor(obj["positiveColor"], 0xFF58C4DD),
            negativeColorHex = parseColor(obj["negativeColor"], 0xFF1A2A4A)
        )

        else -> {
            warnings += "Unknown clip type '$type'."
            null
        }
    }

    // --- Pre-cleaning & Forgiving Helpers ---

    private val FENCE_REGEX = Regex("```(?:json)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
    private val LATEX_KEY_SET = setOf("latex", "customlabel", "cells")

    private fun extractJsonObject(raw: String): String? {
        // 1. Prefer content inside ```json ... ``` or ``` ... ``` fences so surrounding prose braces don't interfere
        val fencedBlocks = FENCE_REGEX.findAll(raw).mapNotNull { m ->
            val inner = m.groupValues[1]
            sliceBalancedObject(inner)
        }.toList()
        if (fencedBlocks.isNotEmpty()) {
            return fencedBlocks.firstOrNull { it.contains("\"clips\"") } ?: fencedBlocks.first()
        }

        // 2. Fallback: strip stray backtick fences and slice balanced { ... }
        val stripped = raw
            .replace(Regex("```json", RegexOption.IGNORE_CASE), "")
            .replace("```", "")
            .trim()
        return sliceBalancedObject(stripped)
    }

    private fun sliceBalancedObject(text: String): String? {
        val start = text.indexOf('{')
        if (start == -1) return null

        var depth = 0
        var inString = false
        var escaped = false
        for (i in start until text.length) {
            val c = text[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (c == '\\') {
                    escaped = true
                } else if (c == '"') {
                    inString = false
                }
            } else {
                when (c) {
                    '"' -> inString = true
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) return text.substring(start, i + 1)
                    }
                }
            }
        }
        val lastEnd = text.lastIndexOf('}')
        return if (lastEnd > start) text.substring(start, lastEnd + 1) else null
    }

    /**
     * Repairs common LLM JSON issues while preserving valid JSON:
     * - Unescaped LaTeX backslashes (\theta, \Delta, \frac, \right, \nabla, \!, \;)
     * - Literal newlines/tabs inside string literals
     * - JS-style line and block comments and trailing commas outside strings
     */
    internal fun repairJsonSyntax(input: String): String {
        val out = StringBuilder(input.length + 64)
        val n = input.length
        var i = 0
        var inString = false
        val currentStringContent = StringBuilder()
        val keyStack = ArrayDeque<String>()
        var currentKey = ""

        while (i < n) {
            val c = input[i]
            if (inString) {
                when (c) {
                    '"' -> {
                        inString = false
                        out.append('"')
                        // Peek past whitespace to see if this string is an object property key
                        var j = i + 1
                        while (j < n && input[j].isWhitespace()) j++
                        if (j < n && input[j] == ':') {
                            currentKey = currentStringContent.toString().lowercase()
                        }
                        currentStringContent.setLength(0)
                        i++
                    }

                    '\r' -> {
                        out.append("\\n")
                        if (i + 1 < n && input[i + 1] == '\n') i += 2 else i++
                    }

                    '\n' -> {
                        out.append("\\n")
                        i++
                    }

                    '\t' -> {
                        out.append("\\t")
                        i++
                    }

                    '\\' -> {
                        if (i + 1 >= n) {
                            out.append("\\\\")
                            i++
                        } else {
                            val next = input[i + 1]
                            val after = input.getOrNull(i + 2)
                            when {
                                next == '\\' -> {
                                    out.append("\\\\")
                                    currentStringContent.append('\\')
                                    i += 2
                                }

                                next == '"' || next == '/' -> {
                                    out.append('\\').append(next)
                                    currentStringContent.append(next)
                                    i += 2
                                }

                                next == 'u' -> {
                                    val isHex4 = i + 5 < n && (2..5).all { offset ->
                                        val h = input[i + offset]
                                        h in '0'..'9' || h in 'a'..'f' || h in 'A'..'F'
                                    }
                                    if (isHex4) {
                                        out.append(input, i, i + 6)
                                        i += 6
                                    } else {
                                        out.append("\\\\u")
                                        currentStringContent.append("\\u")
                                        i += 2
                                    }
                                }

                                next == 'b' || next == 'f' || next == 'r' || next == 't' -> {
                                    val isLatexField = currentKey in LATEX_KEY_SET
                                    val looksLikeLatexCmd = after != null && after.isLetter()
                                    if (isLatexField || looksLikeLatexCmd) {
                                        out.append("\\\\").append(next)
                                        currentStringContent.append('\\').append(next)
                                    } else {
                                        out.append('\\').append(next)
                                        currentStringContent.append(next)
                                    }
                                    i += 2
                                }

                                next == 'n' -> {
                                    val isLatexField = currentKey in LATEX_KEY_SET
                                    val looksLikeLatexCmd = after != null && after.isLetter()
                                    if (isLatexField && looksLikeLatexCmd) {
                                        out.append("\\\\n")
                                        currentStringContent.append("\\n")
                                    } else {
                                        out.append("\\n")
                                        currentStringContent.append('\n')
                                    }
                                    i += 2
                                }

                                else -> {
                                    // Invalid JSON escape such as \Delta, \cos, \lambda, \pi, \!, \;
                                    out.append("\\\\").append(next)
                                    currentStringContent.append('\\').append(next)
                                    i += 2
                                }
                            }
                        }
                    }

                    else -> {
                        out.append(c)
                        currentStringContent.append(c)
                        i++
                    }
                }
            } else {
                // Outside strings
                if (c == '/' && i + 1 < n && input[i + 1] == '/') {
                    i += 2
                    while (i < n && input[i] != '\n') i++
                } else if (c == '/' && i + 1 < n && input[i + 1] == '*') {
                    i += 2
                    while (i + 1 < n && !(input[i] == '*' && input[i + 1] == '/')) i++
                    i = (i + 2).coerceAtMost(n)
                } else if (c == ',') {
                    // Drop trailing comma before '}' or ']'
                    var j = i + 1
                    while (j < n) {
                        val cj = input[j]
                        if (cj.isWhitespace()) {
                            j++
                        } else if (cj == '/' && j + 1 < n && input[j + 1] == '/') {
                            j += 2
                            while (j < n && input[j] != '\n') j++
                        } else if (cj == '/' && j + 1 < n && input[j + 1] == '*') {
                            j += 2
                            while (j + 1 < n && !(input[j] == '*' && input[j + 1] == '/')) j++
                            j = (j + 2).coerceAtMost(n)
                        } else {
                            break
                        }
                    }
                    if (j < n && (input[j] == '}' || input[j] == ']')) {
                        i++
                    } else {
                        out.append(c)
                        i++
                    }
                } else {
                    when (c) {
                        '"' -> {
                            inString = true
                            currentStringContent.setLength(0)
                        }
                        '{' -> {
                            keyStack.addLast(currentKey)
                            currentKey = ""
                        }
                        '}' -> {
                            currentKey = if (keyStack.isNotEmpty()) keyStack.removeLast() else ""
                        }
                    }
                    out.append(c)
                    i++
                }
            }
        }
        return out.toString()
    }

    private fun normalizeMathExpr(raw: String): String {
        if (raw.isBlank()) return raw
        return raw
            .replace("**", "^")
            .replace(Regex("\\b(?:Math|math|np)\\.([a-zA-Z_][a-zA-Z0-9_]*)"), "$1")
            .replace("Math.PI", "pi")
            .replace("math.pi", "pi")
            .replace("np.pi", "pi")
            .trim()
    }

    private fun parseColor(el: JsonElement?, fallback: Long): Long {
        val prim = el as? JsonPrimitive ?: return fallback
        prim.longOrNull?.let { return if (it <= 0xFFFFFFL) (0xFF000000L or it) else it }
        val s = prim.contentOrNull?.trim()?.lowercase() ?: return fallback
        return when (s) {
            "blue" -> MathPalette.BLUE_HEX
            "yellow" -> MathPalette.YELLOW_HEX
            "green" -> MathPalette.GREEN_HEX
            "red" -> MathPalette.RED_HEX
            "purple" -> MathPalette.PURPLE_HEX
            "teal" -> MathPalette.TEAL_HEX
            "orange" -> 0xFFFF862FL
            "white" -> MathPalette.WHITE_HEX
            else -> {
                val hex = s.removePrefix("#").removePrefix("0x")
                val parsed = hex.toLongOrNull(16) ?: return fallback
                if (hex.length <= 6) (0xFF000000L or parsed) else parsed
            }
        }
    }

    private fun parseAnimStyle(raw: String): AnimationType = when (raw.trim().lowercase()) {
        "draw", "draw_on", "hand_draw", "write" -> AnimationType.DRAW_ON
        "fade", "fade_in", "fade_out" -> AnimationType.FADE_IN
        "pop", "pop_in", "scale", "scale_pop" -> AnimationType.SCALE_POP
        else -> AnimationType.NONE
    }

    private fun parseEasing(raw: String): EasingType = when (raw.trim().lowercase()) {
        "linear" -> EasingType.LINEAR
        "ease_in_out", "ease_in_out_cubic", "cubic" -> EasingType.EASE_IN_OUT_CUBIC
        "ease_out", "ease_out_cubic" -> EasingType.EASE_OUT_CUBIC
        "elastic", "elastic_out" -> EasingType.ELASTIC_OUT
        "overshoot", "bounce", "ease_out_back" -> EasingType.EASE_OUT_BACK
        "spring", "spring_soft" -> EasingType.SPRING_SOFT
        else -> EasingType.SMOOTH
    }

    private fun parseCutMode(raw: String): ShapeCutMode = when (raw.trim().lowercase()) {
        "pie", "radial", "radial_slices" -> ShapeCutMode.RADIAL_SLICES
        "bars", "strips", "parallel", "parallel_strips", "vertical", "vertical_strips" -> ShapeCutMode.VERTICAL_STRIPS
        "horizontal", "horizontal_strips" -> ShapeCutMode.HORIZONTAL_STRIPS
        "angle", "angle_split" -> ShapeCutMode.ANGLE_SPLIT
        else -> ShapeCutMode.NONE
    }

    private fun parseIntegralStyle(raw: String): IntegralStyle = when (raw.trim().lowercase()) {
        "right", "riemann_right" -> IntegralStyle.RIEMANN_RIGHT
        "midpoint", "mid", "riemann_midpoint" -> IntegralStyle.RIEMANN_MIDPOINT
        "exact", "smooth", "smooth_area" -> IntegralStyle.SMOOTH_AREA
        else -> IntegralStyle.RIEMANN_LEFT
    }

    private fun parseShapeType(raw: String): ShapeType = when (raw.trim().uppercase()) {
        "DOT" -> ShapeType.CIRCLE
        else -> ShapeType.entries.find { it.name.equals(raw.trim(), ignoreCase = true) } ?: ShapeType.CIRCLE
    }

    private fun parseSolid3DType(raw: String): Solid3DType =
        Solid3DType.entries.find { it.name.equals(raw.trim(), ignoreCase = true) } ?: Solid3DType.CUBE

    private fun parseUnitFormat(raw: String): NumberLineUnitFormat = when (raw.trim().lowercase()) {
        "pi", "pi_multiples" -> NumberLineUnitFormat.PI_MULTIPLES
        "decimal", "float" -> NumberLineUnitFormat.DECIMAL
        else -> NumberLineUnitFormat.INTEGER
    }

    private fun parseMatrixBracket(raw: String): MatrixBracketStyle = when (raw.trim().lowercase()) {
        "round", "()" -> MatrixBracketStyle.ROUND
        "det", "determinant", "||" -> MatrixBracketStyle.DETERMINANT
        "table" -> MatrixBracketStyle.TABLE
        else -> MatrixBracketStyle.SQUARE
    }

    private fun parseMatrixReveal(raw: String): MatrixRevealMode =
        MatrixRevealMode.entries.find { it.name.equals(raw.trim(), ignoreCase = true) } ?: MatrixRevealMode.ROW_BY_ROW

    private fun parseConnectorStyle(raw: String): ConnectorStyle =
        ConnectorStyle.entries.find { it.name.equals(raw.trim(), ignoreCase = true) } ?: ConnectorStyle.ARROW

    private fun defaultNameFor(obj: MathObject): String = when (obj) {
        is MathObject.CoordinateGrid -> "Coordinate Grid"
        is MathObject.FunctionGraph -> obj.expression.ifBlank { "Graph" }
        is MathObject.LatexEquation -> "Equation"
        is MathObject.PlainText -> obj.text.take(18).ifBlank { "Text" }
        is MathObject.MathVector -> obj.label.ifBlank { "Vector" }
        is MathObject.GeometricShape -> obj.shapeType.name.lowercase().replaceFirstChar { it.uppercase() }
        is MathObject.TangentSecantLine -> "Tangent Line"
        is MathObject.RiemannIntegral -> "Integral"
        is MathObject.Surface3D -> "3D Surface"
        is MathObject.Solid3D -> obj.solidType.label
        is MathObject.ParametricCurve -> "Parametric Curve"
        is MathObject.NumberLine -> "Number Line"
        is MathObject.MathMatrixTable -> "Matrix"
        is MathObject.SmartConnector -> "Connector"
        is MathObject.AngleArc -> "Angle Arc"
        is MathObject.DynamicalSystem -> "ODE Trajectory"
        is MathObject.VectorField -> "Vector Field"
        is MathObject.WaveInterferenceField -> "Double-Slit"
        is MathObject.FreehandDrawing -> "Sketch"
    }

    private fun defaultColorFor(obj: MathObject): Long = when (obj) {
        is MathObject.CoordinateGrid -> MathPalette.BLUE_HEX
        is MathObject.FunctionGraph -> MathPalette.YELLOW_HEX
        is MathObject.RiemannIntegral -> MathPalette.GREEN_HEX
        is MathObject.TangentSecantLine -> MathPalette.RED_HEX
        else -> MathPalette.WHITE_HEX
    }

    private fun JsonElement.jsonPrimitiveOrNull(): JsonPrimitive? = this as? JsonPrimitive

    private fun JsonObject.strOr(key: String, def: String): String =
        (this[key] as? JsonPrimitive)?.contentOrNull ?: def

    private fun JsonObject.floatOr(key: String, def: Float): Float =
        (this[key] as? JsonPrimitive)?.contentOrNull?.toFloatOrNull()?.takeIf { it.isFinite() } ?: def

    private fun JsonObject.intOr(key: String, def: Int): Int =
        (this[key] as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: def

    private fun JsonObject.boolOr(key: String, def: Boolean): Boolean =
        (this[key] as? JsonPrimitive)?.booleanOrNull ?: def

    private fun JsonElement.jsonArrayOrNull(): JsonArray? = this as? JsonArray

    private inline fun <T, R> List<T>.mapNotNullIndexed(transform: (Int, T) -> R?): List<R> {
        val out = ArrayList<R>()
        forEachIndexed { i, item -> transform(i, item)?.let(out::add) }
        return out
    }
}
