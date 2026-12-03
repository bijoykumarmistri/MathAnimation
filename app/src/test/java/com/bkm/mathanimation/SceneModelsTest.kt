package com.bkm.mathanimation

import android.content.SharedPreferences
import com.bkm.mathanimation.data.AppSettings
import com.bkm.mathanimation.data.AppSettingsRepository
import com.bkm.mathanimation.data.AppUpdateChecker
import com.bkm.mathanimation.data.ProjectBackupManager
import com.bkm.mathanimation.data.SceneTemplates
import com.bkm.mathanimation.engine.CalculusMath
import com.bkm.mathanimation.engine.CameraState
import com.bkm.mathanimation.engine.CanvasHitTester
import com.bkm.mathanimation.engine.ExpressionCache
import com.bkm.mathanimation.engine.KeyframeEvaluator
import com.bkm.mathanimation.engine.LatexTokenizer
import com.bkm.mathanimation.engine.ParameterEngine
import com.bkm.mathanimation.engine.Projection3D
import com.bkm.mathanimation.engine.ShapeGeometry
import com.bkm.mathanimation.engine.WorldCoordinateMapper
import com.bkm.mathanimation.model.AudioClip
import com.bkm.mathanimation.model.CameraKeyframe
import com.bkm.mathanimation.model.EasingType
import com.bkm.mathanimation.model.IntegralStyle
import com.bkm.mathanimation.model.MathClip
import com.bkm.mathanimation.model.MathObject
import com.bkm.mathanimation.model.MathParameter
import com.bkm.mathanimation.model.MathProject
import com.bkm.mathanimation.model.SampleProjects
import com.bkm.mathanimation.model.ScalarKeyframe
import com.bkm.mathanimation.model.ShapeCutMode
import com.bkm.mathanimation.model.ShapeMorphStage
import com.bkm.mathanimation.model.ShapeType
import com.bkm.mathanimation.model.TextFontStyle
import com.bkm.mathanimation.model.TextMorphStage
import com.bkm.mathanimation.model.TextMorphStyle
import com.bkm.mathanimation.model.TransformKeyframe
import com.bkm.mathanimation.model.applyEasing
import com.bkm.mathanimation.viewmodel.EditorViewModel
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import net.objecthunter.exp4j.ExpressionBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class SceneModelsTest {

    @Test
    fun easingFunctionsRespectEndpoints() {
        EasingType.entries.forEach { type ->
            assertEquals("Start for $type", 0f, applyEasing(0f, type), 1e-4f)
            assertEquals("End for $type", 1f, applyEasing(1f, type), 1e-4f)
        }
        assertEquals(0.5f, applyEasing(0.5f, EasingType.SMOOTH), 1e-4f)
        assertTrue(applyEasing(0.7f, EasingType.EASE_OUT_BACK) > 1f)
    }

    @Test
    fun sampleProjectSerializationRoundTrip() {
        val json = Json { prettyPrint = false }
        val original = SampleProjects.eulerAndSineWave.copy(
            cameraCenterX = 1.5f,
            cameraCenterY = -0.75f,
            cameraZoom = 1.8f
        )
        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<MathProject>(encoded)
        assertEquals(original, decoded)
        assertEquals(4, decoded.clips.size)
        assertEquals(1.5f, decoded.cameraCenterX, 1e-4f)
        assertEquals(-0.75f, decoded.cameraCenterY, 1e-4f)
        assertEquals(1.8f, decoded.cameraZoom, 1e-4f)
    }

    @Test
    fun surface3DAndCamera3DSerializationRoundTrip() {
        val json = Json { prettyPrint = false }
        val surfaceClip = MathClip(
            id = "surf1",
            name = "Ripple",
            startTimeSec = 0f,
            durationSec = 5f,
            z = 0.5f,
            mathObject = MathObject.Surface3D(
                expression = "sin(x) * cos(y)",
                xMin = -3f,
                xMax = 3f,
                yMin = -3f,
                yMax = 3f,
                gridResolution = 20,
                showWireframe = true
            )
        )
        val project = MathProject(
            id = "p3d",
            title = "3D Test",
            is3DMode = true,
            cameraPitchDeg = 60f,
            cameraYawDeg = -35f,
            cameraPerspectiveStrength = 16f,
            clips = listOf(surfaceClip),
            cameraKeyframes = listOf(
                CameraKeyframe(0f, pitchDeg = 45f, yawDeg = -20f, perspectiveStrength = 12f),
                CameraKeyframe(3f, pitchDeg = 70f, yawDeg = 40f, perspectiveStrength = 18f)
            )
        )
        val encoded = json.encodeToString(project)
        val decoded = json.decodeFromString<MathProject>(encoded)
        assertEquals(project, decoded)
        assertTrue(decoded.is3DMode)
        assertEquals(60f, decoded.cameraPitchDeg, 1e-4f)
        assertEquals(-35f, decoded.cameraYawDeg, 1e-4f)
        assertEquals(16f, decoded.cameraPerspectiveStrength, 1e-4f)
    }

    @Test
    fun exp4jEvaluatesSineExpression() {
        val expr = ExpressionBuilder("sin(x)")
            .variables("x", "t")
            .build()
            .setVariable("x", 1.2)
            .setVariable("t", 0.0)
        assertEquals(sin(1.2), expr.evaluate(), 1e-6)
    }

    @Test
    fun expressionCacheEvaluates3DSurfaceVariables() {
        val cache = ExpressionCache()
        val valAt = cache.evaluate("x^2 - y^2 + t", x = 3.0, y = 2.0, t = 1.5, params = emptyMap())!!
        assertEquals(6.5, valAt, 1e-6)
    }

    @Test
    fun cameraAndParameterKeyframesInterpolate() {
        val base = CameraState(centerX = 2.5f, centerY = -1.2f, zoom = 1.6f)
        val fallbackCam = KeyframeEvaluator.evaluateCamera(emptyList(), 3f, base)
        assertEquals(2.5f, fallbackCam.centerX, 1e-4f)
        assertEquals(-1.2f, fallbackCam.centerY, 1e-4f)
        assertEquals(1.6f, fallbackCam.zoom, 1e-4f)

        val camKfs = listOf(
            CameraKeyframe(
                0f,
                centerX = 0f,
                centerY = 0f,
                zoom = 1f,
                pitchDeg = 40f,
                yawDeg = -60f,
                perspectiveStrength = 10f,
                easingToNext = EasingType.LINEAR
            ),
            CameraKeyframe(
                2f,
                centerX = 4f,
                centerY = -2f,
                zoom = 4f,
                pitchDeg = 80f,
                yawDeg = 20f,
                perspectiveStrength = 18f,
                easingToNext = EasingType.LINEAR
            )
        )
        val midCam = KeyframeEvaluator.evaluateCamera(camKfs, 1f, base)
        assertEquals(2f, midCam.centerX, 1e-4f)
        assertEquals(-1f, midCam.centerY, 1e-4f)
        assertEquals(2f, midCam.zoom, 1e-4f) // Exponential zoom midpoint of 1..4 is 2
        assertEquals(60f, midCam.pitchDeg, 1e-4f)
        assertEquals(-20f, midCam.yawDeg, 1e-4f)
        assertEquals(14f, midCam.perspectiveStrength, 1e-4f)

        val param = MathParameter(
            id = "p1",
            name = "a",
            defaultValue = 1f,
            keyframes = listOf(
                ScalarKeyframe(0f, 0f, EasingType.LINEAR),
                ScalarKeyframe(4f, 8f, EasingType.LINEAR)
            )
        )
        assertEquals(4.0, ParameterEngine.evaluateParameter(param, 2f), 1e-4)
        assertEquals("a = 4.0", ParameterEngine.substituteLatexParameters("a = {{a:1}}", mapOf("a" to 4.0)))
    }

    @Test
    fun projection3DPreserves2DAndRoundTripsXYPlane() {
        val cam = CameraState(centerX = 0.5f, centerY = -0.25f, zoom = 1.25f, pitchDeg = 55f, yawDeg = -45f, perspectiveStrength = 14f)
        val mapper2D = WorldCoordinateMapper(1920, 1080, cam, is3DMode = false)
        val pt2D = mapper2D.project3D(2.0f, 1.0f, 5.0f)
        assertTrue(pt2D.isVisible)
        assertEquals(mapper2D.worldToScreenX(2.0f), pt2D.screenX, 1e-3f)
        assertEquals(mapper2D.worldToScreenY(1.0f), pt2D.screenY, 1e-3f)

        val proj3D = Projection3D(1920, 1080, cam, is3DMode = true)
        val projected = proj3D.project3D(1.8f, -1.3f, 0f)
        assertTrue(projected.isVisible)
        val (unprojX, unprojY) = proj3D.screenToWorldOnXYPlane(projected.screenX, projected.screenY)
        assertEquals(1.8f, unprojX, 1e-3f)
        assertEquals(-1.3f, unprojY, 1e-3f)
    }

    @Test
    fun latexTokenizerSplitsTopLevelOperators() {
        val tokens = LatexTokenizer.tokenize("a^2 + b^2 = c^2")
        assertEquals(listOf("a^2", "+", "b^2", "=", "c^2"), tokens)
    }

    @Test
    fun calculusMathComputesDerivativeAndIntegral() {
        val cache = ExpressionCache()
        val calc = CalculusMath(cache)
        val deriv = calc.numericalDerivative("sin(x)", 0.0, 0.0, emptyMap())!!
        assertEquals(1.0, deriv, 1e-4)

        val (_, area) = calc.computeSmoothArea("sin(x)", 0.0, PI, 200, 0.0, emptyMap())
        assertEquals(2.0, area, 1e-3)

        val riemann = calc.computeRiemannRectangles("x", 0.0, 2.0, 4, IntegralStyle.RIEMANN_MIDPOINT, 0.0, emptyMap())
        assertEquals(2.0, riemann.area, 1e-4)
    }

    @Test
    fun canvasHitTesterWorldCenterRoundTripPreservesVisualCenter() {
        val localCx = 0.8f
        val localCy = 2.5f
        val (worldCx, worldCy) = CanvasHitTester.worldCenterForTransform(
            tx = 1.2f,
            ty = -0.4f,
            scale = 1.5f,
            rotationDeg = 35f,
            localCenterX = localCx,
            localCenterY = localCy
        )
        val (newTx, newTy) = CanvasHitTester.transformPositionForWorldCenter(
            worldCenterX = worldCx,
            worldCenterY = worldCy,
            newScale = 2.2f,
            newRotationDeg = -60f,
            localCenterX = localCx,
            localCenterY = localCy
        )
        val (recomputedCx, recomputedCy) = CanvasHitTester.worldCenterForTransform(
            tx = newTx,
            ty = newTy,
            scale = 2.2f,
            rotationDeg = -60f,
            localCenterX = localCx,
            localCenterY = localCy
        )
        assertEquals(worldCx, recomputedCx, 1e-4f)
        assertEquals(worldCy, recomputedCy, 1e-4f)
    }

    @Test
    fun canvasHitTesterRotatesScreenPointAroundPivot() {
        val rotated = CanvasHitTester.rotateScreenPoint(
            x = 200f,
            y = 100f,
            pivotX = 100f,
            pivotY = 100f,
            rotationDeg = 90f
        )
        assertEquals(100f, rotated.x, 1e-3f)
        assertEquals(200f, rotated.y, 1e-3f)
    }

    @Test
    fun expressionCacheEvaluatesCalculusAndDelOperators() {
        val cache = ExpressionCache()
        assertFalse(cache.isValid("∫()"))
        assertFalse(cache.isValid("∇("))
        assertTrue(cache.isValid("∇(x^2 + y^2)"))
        assertTrue(cache.isValid("∑(sin(k*x)/k, k, 1, 5)"))

        assertEquals(1.0, cache.evaluate("∫(cos(x))", x = PI * 0.5, y = 0.0, t = 0.0)!!, 1e-4)
        assertEquals(9.0, cache.evaluate("∫(x^2, 0, 3)", x = 0.0, y = 0.0, t = 0.0)!!, 1e-4)
        assertEquals(cos(0.7), cache.evaluate("d/dx(sin(x))", x = 0.7, y = 0.0, t = 0.0)!!, 1e-4)
        assertEquals(12.0, cache.evaluate("∂/∂y(x * y^2)", x = 2.0, y = 3.0, t = 0.0)!!, 1e-4)
        assertEquals(5.0, cache.evaluate("∇(3*x + 4*y)", x = 1.0, y = 2.0, t = 0.0)!!, 1e-4)
        assertEquals(4.0, cache.evaluate("∇²(x^2 + y^2)", x = 1.0, y = -2.0, t = 0.0)!!, 1e-3)
        assertEquals(15.0, cache.evaluate("∑(k, k, 1, 5)", x = 0.0, y = 0.0, t = 0.0)!!, 1e-6)
        assertEquals(24.0, cache.evaluate("∏(k, k, 1, 4)", x = 0.0, y = 0.0, t = 0.0)!!, 1e-6)
        assertEquals(1.0, cache.evaluate("lim(sin(x)/x, 0)", x = 0.0, y = 0.0, t = 0.0)!!, 1e-4)

        val expectedCombined = 2.0 * cos(0.5) + sin(0.5)
        assertEquals(
            expectedCombined,
            cache.evaluate("2 * d/dx(sin(x)) + ∫(cos(x))", x = 0.5, y = 0.0, t = 0.0)!!,
            1e-4
        )
    }

    @Test
    fun shapeGeometrySamplesCanonicallyAndInterpolatesFractionalSides() {
        val circle = ShapeGeometry.sampleClosedShapePoints(
            shapeType = ShapeType.CIRCLE,
            paramA = 2.0f,
            paramB = 2.0f,
            sides = 6f,
            sampleCount = 96
        )
        assertEquals(96, circle.size)
        // Canonical start at angle 0 (rightmost point) and CCW at index 24 (top)
        assertEquals(2.0f, circle[0].first, 1e-4f)
        assertEquals(0.0f, circle[0].second, 1e-4f)
        assertEquals(0.0f, circle[24].first, 1e-4f)
        assertEquals(2.0f, circle[24].second, 1e-4f)
        assertTrue(circle.all { (x, y) -> kotlin.math.abs(hypot(x, y) - 2.0f) < 1e-3f })

        val rect = ShapeGeometry.sampleClosedShapePoints(
            shapeType = ShapeType.RECTANGLE,
            paramA = 3.0f,
            paramB = 1.5f,
            sides = 4f,
            sampleCount = 48
        )
        assertEquals(48, rect.size)
        assertEquals(3.0f, rect[0].first, 1e-4f)
        assertEquals(0.0f, rect[0].second, 1e-4f)
        assertTrue(rect.all { (x, y) -> x in -3.001f..3.001f && y in -1.501f..1.501f })

        // Fractional polygon sides 3.5 should sit halfway between triangle (3) and square (4)
        val tri = ShapeGeometry.sampleClosedShapePoints(ShapeType.POLYGON, 1.5f, 1.5f, 3f, 96)
        val quad = ShapeGeometry.sampleClosedShapePoints(ShapeType.POLYGON, 1.5f, 1.5f, 4f, 96)
        val mid = ShapeGeometry.sampleClosedShapePoints(ShapeType.POLYGON, 1.5f, 1.5f, 3.5f, 96)
        val expectedLerp = ShapeGeometry.lerpPoints(tri, quad, 0.5f)
        for (i in mid.indices) {
            assertEquals(expectedLerp[i].first, mid[i].first, 1e-4f)
            assertEquals(expectedLerp[i].second, mid[i].second, 1e-4f)
        }

        val star = ShapeGeometry.sampleClosedShapePoints(ShapeType.STAR, 2.0f, 2.0f, 5f, 60)
        assertEquals(60, star.size)
        assertEquals(2.0f, star[0].first, 1e-4f)
        assertEquals(0.0f, star[0].second, 1e-4f)
    }

    @Test
    fun shapeMorphCutAndPlainTextRoundTripAndLegacyJsonBackwardCompatibility() {
        val json = Json { ignoreUnknownKeys = true }

        // Legacy GeometricShape JSON without any new morph/cut fields must decode cleanly
        val legacyJson = """
            {
              "id": "legacy-shape",
              "name": "Old Circle",
              "mathObject": {
                "type": "geometric_shape",
                "shapeType": "CIRCLE",
                "radius": 2.0
              }
            }
        """.trimIndent()
        val legacyClip = json.decodeFromString<MathClip>(legacyJson)
        val legacyShape = legacyClip.mathObject as MathObject.GeometricShape
        assertEquals(ShapeType.CIRCLE, legacyShape.shapeType)
        assertEquals(2.0f, legacyShape.radius, 1e-4f)
        assertEquals(ShapeCutMode.NONE, legacyShape.cutMode)
        assertEquals(2, legacyShape.cutCount)
        assertEquals("", legacyShape.sidesExpr)
        assertTrue(legacyShape.morphStages.isEmpty())
        assertTrue(legacyShape.sliceColors.isEmpty())

        val morphAndCutClip = MathClip(
            id = "shape-morph-cut",
            name = "Morph & Slice",
            mathObject = MathObject.GeometricShape(
                shapeType = ShapeType.POLYGON,
                radius = 1.8f,
                sides = 3,
                sidesExpr = "n",
                cutMode = ShapeCutMode.RADIAL_SLICES,
                cutCount = 4,
                cutAngleDeg = 15f,
                sliceGap = 0.25f,
                sliceColors = listOf(0xFF58C4DD, 0xFFFC6255, 0xFF83C167, 0xFFFFD166),
                morphStages = listOf(
                    ShapeMorphStage(0f, ShapeType.POLYGON, paramA = 1.8f, sides = 3, colorHex = 0xFF58C4DD),
                    ShapeMorphStage(1.5f, ShapeType.RECTANGLE, paramA = 2.0f, paramB = 1.2f, colorHex = 0xFF83C167),
                    ShapeMorphStage(3.0f, ShapeType.CIRCLE, paramA = 1.6f, colorHex = 0xFFFFD166)
                )
            )
        )
        val textClip = MathClip(
            id = "plain-text-1",
            name = "Title",
            mathObject = MathObject.PlainText(
                text = "Area of a Circle",
                fontSizeSp = 56f,
                isBold = true,
                isItalic = false,
                fontStyle = TextFontStyle.SERIF,
                morphStyle = TextMorphStyle.WORD_GLIDE,
                billboardIn3D = true,
                morphStages = listOf(
                    TextMorphStage(0f, "Area of a Circle"),
                    TextMorphStage(2f, "Area of a Rectangle", morphDurationSec = 0.9f, easing = EasingType.SMOOTH)
                )
            )
        )

        val project = MathProject(
            id = "new-features",
            title = "Morph Slice Text",
            clips = listOf(morphAndCutClip, textClip)
        )
        val encoded = json.encodeToString(project)
        val decoded = json.decodeFromString<MathProject>(encoded)
        assertEquals(project, decoded)
    }

    @Test
    fun splitClipPreservesKeyframeContinuityAndMorphStages() {
        val clip = MathClip(
            id = "clip-1",
            name = "Moving Text",
            trackIndex = 2,
            startTimeSec = 1.0f,
            durationSec = 4.0f,
            entryDurationSec = 0.5f,
            keyframes = listOf(
                TransformKeyframe(0f, x = 0f, y = 0f, scale = 1f, rotationDeg = 0f, easingToNext = EasingType.LINEAR),
                TransformKeyframe(4f, x = 8f, y = 4f, scale = 3f, rotationDeg = 180f, easingToNext = EasingType.LINEAR)
            ),
            mathObject = MathObject.PlainText(
                text = "Start",
                morphStages = listOf(
                    TextMorphStage(0f, "Start"),
                    TextMorphStage(1.5f, "Middle"),
                    TextMorphStage(3.2f, "End")
                )
            )
        )

        // Too close to edge (< 0.2s) returns null
        assertNull(EditorViewModel.splitClipAtTime(clip, 1.1f))
        assertNull(EditorViewModel.splitClipAtTime(clip, 4.9f))

        // Split at 3.0s (splitOffset = 2.0s)
        val splitResult = EditorViewModel.splitClipAtTime(clip, 3.0f, newRightId = "clip-2")
        assertNotNull(splitResult)
        val (left, right) = splitResult!!

        assertEquals("clip-1", left.id)
        assertEquals(1.0f, left.startTimeSec, 1e-4f)
        assertEquals(2.0f, left.durationSec, 1e-4f)
        assertEquals(2, left.trackIndex)

        assertEquals("clip-2", right.id)
        assertEquals(3.0f, right.startTimeSec, 1e-4f)
        assertEquals(2.0f, right.durationSec, 1e-4f)
        assertEquals(2, right.trackIndex)

        // Zero visual jump at exact split boundary (left@2.0s == right@0.0s == original@2.0s)
        val origAtSplit = KeyframeEvaluator.evaluateClipTransform(clip, 2.0f)
        val leftAtEnd = KeyframeEvaluator.evaluateClipTransform(left, 2.0f)
        val rightAtStart = KeyframeEvaluator.evaluateClipTransform(right, 0.0f)
        assertEquals(origAtSplit.x, leftAtEnd.x, 1e-4f)
        assertEquals(origAtSplit.y, leftAtEnd.y, 1e-4f)
        assertEquals(origAtSplit.scale, leftAtEnd.scale, 1e-4f)
        assertEquals(origAtSplit.rotationDeg, leftAtEnd.rotationDeg, 1e-4f)
        assertEquals(origAtSplit.x, rightAtStart.x, 1e-4f)
        assertEquals(origAtSplit.y, rightAtStart.y, 1e-4f)
        assertEquals(origAtSplit.scale, rightAtStart.scale, 1e-4f)
        assertEquals(origAtSplit.rotationDeg, rightAtStart.rotationDeg, 1e-4f)

        // Right half continues linearly to original end at localTime = 2.0f
        val rightAtEnd = KeyframeEvaluator.evaluateClipTransform(right, 2.0f)
        assertEquals(8f, rightAtEnd.x, 1e-4f)
        assertEquals(4f, rightAtEnd.y, 1e-4f)
        assertEquals(3f, rightAtEnd.scale, 1e-4f)
        assertEquals(180f, rightAtEnd.rotationDeg, 1e-4f)

        // Morph stages cleanly partitioned & shifted
        val leftText = left.mathObject as MathObject.PlainText
        val rightText = right.mathObject as MathObject.PlainText
        assertEquals(listOf(0f, 1.5f), leftText.morphStages.map { it.timeOffsetSec })
        assertEquals("Middle", rightText.text)
        assertEquals(listOf(0f, 1.2f), rightText.morphStages.map { it.timeOffsetSec })
        assertEquals(listOf("Middle", "End"), rightText.morphStages.map { it.text })
    }

    @Test
    fun trimClipLeftAndRightRespectsDurationAndShiftsKeyframes() {
        val clip = MathClip(
            id = "trim-1",
            name = "Trim Shape",
            startTimeSec = 2.0f,
            durationSec = 4.0f,
            keyframes = listOf(
                TransformKeyframe(0f, x = 0f, y = 0f, scale = 1f, easingToNext = EasingType.LINEAR),
                TransformKeyframe(4f, x = 4f, y = 0f, scale = 2f, easingToNext = EasingType.LINEAR)
            ),
            mathObject = MathObject.GeometricShape(
                shapeType = ShapeType.POLYGON,
                sides = 3,
                morphStages = listOf(
                    ShapeMorphStage(0f, ShapeType.POLYGON, sides = 3),
                    ShapeMorphStage(1.0f, ShapeType.RECTANGLE),
                    ShapeMorphStage(3.0f, ShapeType.CIRCLE)
                )
            )
        )

        // Cut Left at 3.5s (trimDelta = 1.5s) -> start=3.5, duration=2.5
        assertNull(EditorViewModel.trimClipLeftAtTime(clip, 5.9f))
        val trimmedLeft = EditorViewModel.trimClipLeftAtTime(clip, 3.5f)!!
        assertEquals(3.5f, trimmedLeft.startTimeSec, 1e-4f)
        assertEquals(2.5f, trimmedLeft.durationSec, 1e-4f)
        val leftStartTf = KeyframeEvaluator.evaluateClipTransform(trimmedLeft, 0f)
        assertEquals(1.5f, leftStartTf.x, 1e-4f)
        assertEquals(1.375f, leftStartTf.scale, 1e-4f)
        val trimmedLeftShape = trimmedLeft.mathObject as MathObject.GeometricShape
        assertEquals(ShapeType.RECTANGLE, trimmedLeftShape.shapeType)
        assertEquals(listOf(0f, 1.5f), trimmedLeftShape.morphStages.map { it.timeOffsetSec })

        // Cut Right at 4.0s (newDuration = 2.0s) -> start=2.0, duration=2.0
        assertNull(EditorViewModel.trimClipRightAtTime(clip, 2.1f))
        val trimmedRight = EditorViewModel.trimClipRightAtTime(clip, 4.0f)!!
        assertEquals(2.0f, trimmedRight.startTimeSec, 1e-4f)
        assertEquals(2.0f, trimmedRight.durationSec, 1e-4f)
        assertTrue(trimmedRight.keyframes.all { it.timeOffsetSec <= 2.0001f })
        val rightEndTf = KeyframeEvaluator.evaluateClipTransform(trimmedRight, 2.0f)
        assertEquals(2.0f, rightEndTf.x, 1e-4f)
        assertEquals(1.5f, rightEndTf.scale, 1e-4f)
        val trimmedRightShape = trimmedRight.mathObject as MathObject.GeometricShape
        assertTrue(trimmedRightShape.morphStages.all { it.timeOffsetSec < 2.0f })
    }

    @Test
    fun audioClipSerializationBackwardCompatibilityAndSplitTrim() {
        val json = Json { ignoreUnknownKeys = true }

        // Legacy MathProject JSON without audioClips field must decode cleanly
        val legacyProjectJson = """
            {
              "id": "legacy-proj",
              "title": "Legacy Without Audio",
              "durationSec": 8.0
            }
        """.trimIndent()
        val decodedLegacy = json.decodeFromString<MathProject>(legacyProjectJson)
        assertTrue(decodedLegacy.audioClips.isEmpty())

        // AudioClip round-trip
        val audio = AudioClip(
            id = "aud-1",
            name = "Voiceover 1",
            localFilePath = "/data/user/0/com.bkm.mathanimation/files/audio/vo_1.m4a",
            startTimeSec = 1.0f,
            trimStartSec = 0.5f,
            durationSec = 4.0f,
            sourceDurationSec = 6.0f,
            volume = 1.25f,
            isMuted = false,
            waveformPeaks = listOf(0.2f, 0.8f, 0.4f)
        )
        val projectWithAudio = MathProject(
            id = "with-audio",
            title = "Audio Test",
            audioClips = listOf(audio)
        )
        val decodedAudioProj = json.decodeFromString<MathProject>(json.encodeToString(projectWithAudio))
        assertEquals(projectWithAudio, decodedAudioProj)

        // Split at 2.5s (splitOffset = 1.5s)
        assertNull(EditorViewModel.splitAudioClipAtTime(audio, 1.1f))
        assertNull(EditorViewModel.splitAudioClipAtTime(audio, 4.9f))
        val splitPair = EditorViewModel.splitAudioClipAtTime(audio, 2.5f, newRightId = "aud-2")
        assertNotNull(splitPair)
        val (leftAudio, rightAudio) = splitPair!!
        assertEquals(1.0f, leftAudio.startTimeSec, 1e-4f)
        assertEquals(0.5f, leftAudio.trimStartSec, 1e-4f)
        assertEquals(1.5f, leftAudio.durationSec, 1e-4f)

        assertEquals("aud-2", rightAudio.id)
        assertEquals(2.5f, rightAudio.startTimeSec, 1e-4f)
        assertEquals(2.0f, rightAudio.trimStartSec, 1e-4f)
        assertEquals(2.5f, rightAudio.durationSec, 1e-4f)

        // Trim Left to 2.2s (delta = 1.2s)
        val trimmedLeft = EditorViewModel.trimAudioClipLeftAtTime(audio, 2.2f)!!
        assertEquals(2.2f, trimmedLeft.startTimeSec, 1e-4f)
        assertEquals(1.7f, trimmedLeft.trimStartSec, 1e-4f)
        assertEquals(2.8f, trimmedLeft.durationSec, 1e-4f)

        // Trim Right to 3.5s (newDuration = 2.5s)
        val trimmedRight = EditorViewModel.trimAudioClipRightAtTime(audio, 3.5f)!!
        assertEquals(1.0f, trimmedRight.startTimeSec, 1e-4f)
        assertEquals(0.5f, trimmedRight.trimStartSec, 1e-4f)
        assertEquals(2.5f, trimmedRight.durationSec, 1e-4f)
    }

    @Test
    fun sceneTemplatesBuildValidUniqueProjectsAndRoundTripJson() {
        val templates = SceneTemplates.all
        assertEquals(6, templates.size)

        val json = Json { prettyPrint = false }

        templates.forEach { template ->
            val first = template.buildProject()
            val second = template.buildProject()

            assertTrue("Template ${template.title} has clips", first.clips.isNotEmpty())
            assertTrue("Template ${template.title} duration > 0", first.durationSec > 0f)
            assertEquals(template.is3D, first.is3DMode)
            assertTrue("Fresh project ID per call", first.id != second.id)
            assertTrue(
                "Fresh clip IDs per call",
                first.clips.map { it.id }.toSet().intersect(second.clips.map { it.id }.toSet()).isEmpty()
            )

            // Round-trip serialization
            val roundTrip = json.decodeFromString<MathProject>(json.encodeToString(first))
            assertEquals(first, roundTrip)
        }

        // Verify key template invariants
        val polygonTemplate = templates.first { it.id == "tpl_polygon_to_circle" }.buildProject()
        assertTrue(polygonTemplate.parameters.any { it.name == "n" })
        val polyShape = polygonTemplate.clips.mapNotNull { it.mathObject as? MathObject.GeometricShape }.first()
        assertEquals("n", polyShape.sidesExpr)

        val pieTemplate = templates.first { it.id == "tpl_pie_slice_area" }.buildProject()
        val pieShape = pieTemplate.clips.mapNotNull { it.mathObject as? MathObject.GeometricShape }.first()
        assertEquals(ShapeCutMode.RADIAL_SLICES, pieShape.cutMode)
        assertEquals(8, pieShape.cutCount)
        assertTrue(pieShape.sliceGap > 0f)

        val warpTemplate = templates.first { it.id == "tpl_linear_space_warp" }.buildProject()
        val warpGrid = warpTemplate.clips.mapNotNull { it.mathObject as? MathObject.CoordinateGrid }.first()
        assertTrue(warpGrid.animateTransform)
        val warpVectors = warpTemplate.clips.mapNotNull { it.mathObject as? MathObject.MathVector }
        assertEquals(2, warpVectors.size)
        assertTrue(warpVectors.all { it.endXExpr.isNotBlank() && it.endYExpr.isNotBlank() })

        val riemannTemplate = templates.first { it.id == "tpl_riemann_to_integral" }.buildProject()
        val graphIds = riemannTemplate.clips.filter { it.mathObject is MathObject.FunctionGraph }.map { it.id }.toSet()
        val integral = riemannTemplate.clips.mapNotNull { it.mathObject as? MathObject.RiemannIntegral }.first()
        assertTrue(integral.targetGraphClipId in graphIds)

        val waveTemplate = templates.first { it.id == "tpl_wave_superposition" }.buildProject()
        val latexEq = waveTemplate.clips.mapNotNull { it.mathObject as? MathObject.LatexEquation }.first()
        assertTrue(latexEq.stages.size >= 2)

        val surfaceTemplate = templates.first { it.id == "tpl_3d_ripple_orbit" }.buildProject()
        assertTrue(surfaceTemplate.is3DMode)
        assertTrue(surfaceTemplate.clips.any { it.mathObject is MathObject.Surface3D })
        assertTrue(surfaceTemplate.cameraKeyframes.size >= 2)
    }

    @Test
    fun projectBackupManagerSanitizesAndValidatesJson() {
        val original = MathProject(
            id = "orig-id-123",
            title = "   ",
            durationSec = 6f,
            clips = listOf(
                MathClip(
                    id = "c1",
                    name = "Circle",
                    mathObject = MathObject.GeometricShape(ShapeType.CIRCLE, radius = 1.5f)
                )
            ),
            audioClips = listOf(
                AudioClip(
                    id = "a-missing",
                    name = "Missing Voiceover",
                    localFilePath = "/missing/path/vo.m4a",
                    durationSec = 2f,
                    sourceDurationSec = 2f
                ),
                AudioClip(
                    id = "a-present",
                    name = "Present Audio",
                    localFilePath = "/present/path/bg.m4a",
                    durationSec = 3f,
                    sourceDurationSec = 3f
                )
            )
        )

        val encoded = ProjectBackupManager.encodeProjectToJson(original)
        val importedResult = ProjectBackupManager.parseAndSanitizeProjectJson(
            rawJson = encoded,
            fileExists = { path -> path == "/present/path/bg.m4a" }
        )
        assertTrue(importedResult.isSuccess)
        val imported = importedResult.getOrThrow()

        assertTrue("Assigns fresh UUID on import", imported.id != original.id && imported.id.isNotBlank())
        assertEquals("Imported Math Scene", imported.title)
        assertEquals(1, imported.clips.size)
        assertEquals(1, imported.audioClips.size)
        assertEquals("a-present", imported.audioClips.first().id)

        // Invalid / empty JSON fails gracefully with friendly message
        val badResult = ProjectBackupManager.parseAndSanitizeProjectJson("{not valid json")
        assertTrue(badResult.isFailure)
        assertEquals(
            "This file is not a valid MathMotion project",
            badResult.exceptionOrNull()?.message
        )

        val blankResult = ProjectBackupManager.parseAndSanitizeProjectJson("   ")
        assertTrue(blankResult.isFailure)
        assertEquals(
            "This file is not a valid MathMotion project",
            blankResult.exceptionOrNull()?.message
        )
    }

    @Test
    fun appSettingsRepositoryPersistsAndResetsSettings() {
        val backing = mutableMapOf<String, Any?>()
        val fakePrefs = object : SharedPreferences {
            override fun getAll(): MutableMap<String, *> = backing
            override fun getString(key: String?, defValue: String?): String? =
                (backing[key] as? String) ?: defValue
            @Suppress("UNCHECKED_CAST")
            override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
                (backing[key] as? MutableSet<String>) ?: defValues
            override fun getInt(key: String?, defValue: Int): Int =
                (backing[key] as? Int) ?: defValue
            override fun getLong(key: String?, defValue: Long): Long =
                (backing[key] as? Long) ?: defValue
            override fun getFloat(key: String?, defValue: Float): Float =
                (backing[key] as? Float) ?: defValue
            override fun getBoolean(key: String?, defValue: Boolean): Boolean =
                (backing[key] as? Boolean) ?: defValue
            override fun contains(key: String?): Boolean = backing.containsKey(key)
            override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
                private val pending = mutableMapOf<String, Any?>()
                private var clearFirst = false
                override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
                override fun putStringSet(key: String?, values: MutableSet<String>?) = apply { if (key != null) pending[key] = values }
                override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
                override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
                override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
                override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
                override fun remove(key: String?) = apply { if (key != null) pending[key] = null }
                override fun clear() = apply { clearFirst = true }
                override fun commit(): Boolean { apply(); return true }
                override fun apply() {
                    if (clearFirst) backing.clear()
                    pending.forEach { (k, v) -> if (v == null) backing.remove(k) else backing[k] = v }
                }
            }
            override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
            override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        }

        val repo1 = AppSettingsRepository(fakePrefs)
        assertEquals(AppSettings(), repo1.settings.value)

        repo1.setDefaultSnapEnabled(false)
        repo1.setHapticFeedbackEnabled(false)
        repo1.setAutoSaveOnExit(false)
        repo1.setCanvasBackgroundHex(AppSettings.CANVAS_BG_CHALKBOARD)
        repo1.setDefaultExportResolution("720p")
        repo1.setDefaultExportFps(60)
        repo1.setPreview3DDetailCap(32)

        val expectedUpdated = AppSettings(
            defaultSnapEnabled = false,
            hapticFeedbackEnabled = false,
            autoSaveOnExit = false,
            canvasBackgroundHex = AppSettings.CANVAS_BG_CHALKBOARD,
            defaultExportResolution = "720p",
            defaultExportFps = 60,
            preview3DDetailCap = 32
        )
        assertEquals(expectedUpdated, repo1.settings.value)

        // New instance backed by same SharedPreferences restores persisted values
        val repo2 = AppSettingsRepository(fakePrefs)
        assertEquals(expectedUpdated, repo2.settings.value)

        // Resetting restores defaults and persists them
        repo2.resetToDefaults()
        assertEquals(AppSettings(), repo2.settings.value)
        assertEquals(AppSettings(), AppSettingsRepository(fakePrefs).settings.value)
    }

    @Test
    fun appUpdateCheckerComparesSemanticVersionsCorrectly() {
        assertEquals("1.2.0", AppUpdateChecker.normalizeVersionTag("v1.2.0"))
        assertEquals("2.0", AppUpdateChecker.normalizeVersionTag("V2.0"))

        assertTrue(AppUpdateChecker.isRemoteVersionNewer("v1.0.1", "1.0"))
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.1", "1.0"))
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("v2.0.0", "1.9.9"))

        assertTrue(!AppUpdateChecker.isRemoteVersionNewer("v1.0", "1.0"))
        assertTrue(!AppUpdateChecker.isRemoteVersionNewer("v1.0.0", "1.0"))
        assertTrue(!AppUpdateChecker.isRemoteVersionNewer("0.9.9", "1.0"))
        assertTrue(!AppUpdateChecker.isRemoteVersionNewer("", "1.0"))

        assertEquals("4.0 MB", AppUpdateChecker.formatCompactSize(4L * 1024L * 1024L))
        assertEquals("512 KB", AppUpdateChecker.formatCompactSize(512L * 1024L))
    }
}


