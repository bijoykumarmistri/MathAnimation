package com.bkm.mathanimation

import com.bkm.mathanimation.engine.CameraState
import com.bkm.mathanimation.engine.CanvasHitTester
import com.bkm.mathanimation.engine.ExpressionCache
import com.bkm.mathanimation.engine.HierarchyResolver
import com.bkm.mathanimation.engine.LatexBitmapCache
import com.bkm.mathanimation.engine.MathInputValidator
import com.bkm.mathanimation.engine.PathEvaluator
import com.bkm.mathanimation.engine.WorldCoordinateMapper
import com.bkm.mathanimation.model.EasingType
import com.bkm.mathanimation.model.MathClip
import com.bkm.mathanimation.model.MathObject
import com.bkm.mathanimation.model.MathProject
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs

class ParametricPathAngleTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `ParametricCurve AngleArc and followPath fields round-trip cleanly and stay backward compatible`() {
        val project = MathProject(
            id = "param-path-angle",
            title = "Parametric & Angle Test",
            clips = listOf(
                MathClip(
                    id = "curve1",
                    name = "Circle",
                    mathObject = MathObject.ParametricCurve(
                        xExpr = "2.2 * cos(u)",
                        yExpr = "2.2 * sin(u)",
                        zExpr = "0.5 * sin(u)",
                        uMinExpr = "0",
                        uMaxExpr = "6.2832",
                        samples = 240,
                        endColorHex = 0xFFFC6255,
                        showTracingDot = true,
                        strokeWidthPx = 6f
                    )
                ),
                MathClip(
                    id = "follower",
                    name = "Glider",
                    followPathClipId = "curve1",
                    pathProgressExpr = "0.5",
                    pathEasing = EasingType.LINEAR,
                    alignToPathTangent = true,
                    mathObject = MathObject.MathVector(startX = 0f, startY = 0f, endX = 1f, endY = 0f)
                ),
                MathClip(
                    id = "arc1",
                    name = "Angle Arc",
                    mathObject = MathObject.AngleArc(
                        vectorAClipId = "vA",
                        vectorBClipId = "vB",
                        angleADeg = 10f,
                        angleBDeg = 100f,
                        arcRadius = 1.1f,
                        useReflexAngle = true,
                        showRightAngleBox = false,
                        showLabel = true,
                        useRadians = true,
                        customLabel = "θ = {{angle:2}}",
                        fillAlpha = 0.35f,
                        strokeWidthPx = 5f
                    )
                )
            )
        )

        val encoded = json.encodeToString(project)
        val decoded = json.decodeFromString<MathProject>(encoded)
        assertEquals(3, decoded.clips.size)

        val curve = decoded.clips[0].mathObject as MathObject.ParametricCurve
        assertEquals("2.2 * cos(u)", curve.xExpr)
        assertEquals("0.5 * sin(u)", curve.zExpr)
        assertEquals(240, curve.samples)
        assertTrue(curve.showTracingDot)

        val follower = decoded.clips[1]
        assertEquals("curve1", follower.followPathClipId)
        assertEquals("0.5", follower.pathProgressExpr)
        assertEquals(EasingType.LINEAR, follower.pathEasing)
        assertTrue(follower.alignToPathTangent)

        val arc = decoded.clips[2].mathObject as MathObject.AngleArc
        assertEquals("vA", arc.vectorAClipId)
        assertEquals("vB", arc.vectorBClipId)
        assertTrue(arc.useReflexAngle)
        assertFalse(arc.showRightAngleBox)
        assertTrue(arc.useRadians)
        assertEquals("θ = {{angle:2}}", arc.customLabel)

        // Backward compatibility: legacy JSON missing followPathClipId / pathEasing / alignToPathTangent
        val legacyClipJson = """{"id":"old","name":"Old","mathObject":{"type":"function_graph","expression":"x^2"}}"""
        val legacyClip = json.decodeFromString<MathClip>(legacyClipJson)
        assertEquals("", legacyClip.followPathClipId)
        assertEquals("", legacyClip.pathProgressExpr)
        assertEquals(EasingType.SMOOTH, legacyClip.pathEasing)
        assertFalse(legacyClip.alignToPathTangent)
    }

    @Test
    fun `ExpressionCache evaluateParametric and MathInputValidator support variable u`() {
        val cache = ExpressionCache()
        val params = mapOf("k" to 2.0)

        assertTrue(MathInputValidator.validateFormula("k * cos(u) + sin(t)", setOf("k")).isValid)
        assertFalse(MathInputValidator.validateFormula("k * cos(unknownVar)", setOf("k")).isValid)

        val val0 = cache.evaluateParametric("k * cos(u) + t", u = 0.0, t = 1.5, params = params)
        assertNotNull(val0)
        assertEquals(3.5, val0!!, 1e-6)

        val valPiHalf = cache.evaluateParametric("k * sin(u)", u = PI / 2.0, t = 0.0, params = params)
        assertNotNull(valPiHalf)
        assertEquals(2.0, valPiHalf!!, 1e-6)
    }

    @Test
    fun `PathEvaluator samples ParametricCurve and FunctionGraph with tangent angle and world transform`() {
        val cache = ExpressionCache()
        val circleClip = MathClip(
            id = "circle",
            name = "Circle",
            x = 1f,
            y = -1f,
            mathObject = MathObject.ParametricCurve(
                xExpr = "2 * cos(u)",
                yExpr = "2 * sin(u)",
                zExpr = "0",
                uMinExpr = "0",
                uMaxExpr = "${2.0 * PI}"
            )
        )
        val clipMap = mapOf(circleClip.id to circleClip)

        // At progress = 0.0 -> u = 0 -> local (2, 0) -> world (3, -1), tangent points +Y (0, +1) -> screen rot = -90 deg
        val s0 = PathEvaluator.samplePathClip(
            pathClip = circleClip,
            progress = 0f,
            clipMap = clipMap,
            timeSec = 0f,
            t = 0.0,
            params = emptyMap(),
            expressionCache = cache
        )
        assertNotNull(s0)
        assertEquals(3f, s0!!.x, 1e-3f)
        assertEquals(-1f, s0.y, 1e-3f)
        assertEquals(-90f, s0.tangentAngleDeg, 2f)

        // At progress = 0.25 -> u = PI/2 -> local (0, 2) -> world (1, 1), tangent points -X (-1, 0) -> rot = +-180 deg
        val sQuarter = PathEvaluator.samplePathClip(
            pathClip = circleClip,
            progress = 0.25f,
            clipMap = clipMap,
            timeSec = 0f,
            t = 0.0,
            params = emptyMap(),
            expressionCache = cache
        )
        assertNotNull(sQuarter)
        assertEquals(1f, sQuarter!!.x, 1e-2f)
        assertEquals(1f, sQuarter.y, 1e-2f)
        assertEquals(180f, abs(sQuarter.tangentAngleDeg), 2f)

        // FunctionGraph y = x from xMin=-2 to xMax=2 -> 45 deg up-right in world -> screen rot = -45 deg
        val lineClip = MathClip(
            id = "line",
            name = "Line",
            mathObject = MathObject.FunctionGraph(expression = "x", xMin = -2f, xMax = 2f)
        )
        val sLine = PathEvaluator.samplePathClip(
            pathClip = lineClip,
            progress = 0.5f,
            clipMap = mapOf(lineClip.id to lineClip),
            timeSec = 0f,
            t = 0.0,
            params = emptyMap(),
            expressionCache = cache
        )
        assertNotNull(sLine)
        assertEquals(0f, sLine!!.x, 1e-3f)
        assertEquals(0f, sLine.y, 1e-3f)
        assertEquals(-45f, sLine.tangentAngleDeg, 1f)
    }

    @Test
    fun `HierarchyResolver composes followPathClipId with tangent rotation, inverts to local, and guards cross-cycles`() {
        val cache = ExpressionCache()
        val lineClip = MathClip(
            id = "path",
            name = "Path",
            startTimeSec = 0f,
            durationSec = 4f,
            mathObject = MathObject.FunctionGraph(expression = "x", xMin = -2f, xMax = 2f)
        )
        val follower = MathClip(
            id = "follower",
            name = "Follower",
            startTimeSec = 0f,
            durationSec = 4f,
            x = 0.5f,
            y = 0f,
            rotationDeg = 10f,
            followPathClipId = "path",
            pathEasing = EasingType.LINEAR,
            alignToPathTangent = true,
            mathObject = MathObject.MathVector(startX = 0f, startY = 0f, endX = 1f, endY = 0f)
        )
        val clipMap = mapOf(lineClip.id to lineClip, follower.id to follower)

        // At t = 2s, linear progress = 0.5 -> path point = (0, 0), tangentAngle = -45 deg
        val world = HierarchyResolver.resolveWorldTransform(
            clip = follower,
            clipMap = clipMap,
            timeSec = 2f,
            t = 2.0,
            params = emptyMap(),
            expressionCache = cache
        )
        assertEquals(-35f, world.rotationDeg, 1f)

        val local = HierarchyResolver.worldToLocalTransform(
            worldX = world.x,
            worldY = world.y,
            worldScale = world.scale,
            worldRotationDeg = world.rotationDeg,
            clip = follower,
            clipMap = clipMap,
            timeSec = 2f,
            t = 2.0,
            params = emptyMap(),
            expressionCache = cache
        )
        assertEquals(0.5f, local.x, 1e-2f)
        assertEquals(0f, local.y, 1e-2f)
        assertEquals(10f, local.rotationDeg, 1e-2f)

        // Cross-cycle check: follower follows path, so path cannot parent or follow follower
        val clips = listOf(lineClip, follower)
        assertTrue(HierarchyResolver.wouldCreateCycle("path", "follower", clips))
        assertTrue(HierarchyResolver.wouldCreateCycle("follower", "follower", clips))
        assertFalse(HierarchyResolver.wouldCreateCycle("follower", "path", clips))
    }

    @Test
    fun `CanvasHitTester hits ParametricCurve AngleArc and path-following clip`() {
        val mapper = WorldCoordinateMapper(1920, 1080, CameraState(), is3DMode = false)
        val cache = LatexBitmapCache()
        val expCache = ExpressionCache()

        val curve = MathClip(
            id = "pcurve",
            name = "Circle",
            mathObject = MathObject.ParametricCurve(
                xExpr = "2 * cos(u)",
                yExpr = "2 * sin(u)",
                uMinExpr = "0",
                uMaxExpr = "${2.0 * PI}"
            )
        )
        val follower = MathClip(
            id = "glider",
            name = "Glider",
            followPathClipId = "pcurve",
            pathProgressExpr = "0",
            zOrder = 2,
            mathObject = MathObject.MathVector(startX = -0.5f, startY = 0f, endX = 0.5f, endY = 0f)
        )
        val vecA = MathClip(
            id = "vA",
            name = "A",
            x = -4f,
            y = 0f,
            mathObject = MathObject.MathVector(startX = 0f, startY = 0f, endX = 2f, endY = 0f)
        )
        val vecB = MathClip(
            id = "vB",
            name = "B",
            x = -4f,
            y = 0f,
            mathObject = MathObject.MathVector(startX = 0f, startY = 0f, endX = 0f, endY = 2f)
        )
        val arc = MathClip(
            id = "arc",
            name = "Right Angle",
            zOrder = 5,
            mathObject = MathObject.AngleArc(
                vectorAClipId = "vA",
                vectorBClipId = "vB",
                arcRadius = 1.0f
            )
        )

        val project = MathProject(
            id = "hit-new",
            title = "Hit New Features",
            clips = listOf(curve, follower, vecA, vecB, arc)
        )

        // Glider is at u=0 -> (2, 0) on top of curve
        assertEquals(
            "glider",
            CanvasHitTester.hitTest(
                tapX = mapper.worldToScreenX(2f),
                tapY = mapper.worldToScreenY(0f),
                project = project,
                timeSec = 0.5f,
                mapper = mapper,
                latexBitmapCache = cache,
                expressionCache = expCache
            )
        )

        // Curve at u=PI/2 -> (0, 2)
        assertEquals(
            "pcurve",
            CanvasHitTester.hitTest(
                tapX = mapper.worldToScreenX(0f),
                tapY = mapper.worldToScreenY(2f),
                project = project,
                timeSec = 0.5f,
                mapper = mapper,
                latexBitmapCache = cache,
                expressionCache = expCache
            )
        )

        // AngleArc centered at (-4, 0) with radius 1 -> hit at (-3.5, 0.5)
        assertEquals(
            "arc",
            CanvasHitTester.hitTest(
                tapX = mapper.worldToScreenX(-3.5f),
                tapY = mapper.worldToScreenY(0.5f),
                project = project,
                timeSec = 0.5f,
                mapper = mapper,
                latexBitmapCache = cache,
                expressionCache = expCache
            )
        )
    }
}
