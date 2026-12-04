package com.bkm.mathanimation

import com.bkm.mathanimation.engine.CameraState
import com.bkm.mathanimation.engine.CanvasHitTester
import com.bkm.mathanimation.engine.EvaluatedTransform
import com.bkm.mathanimation.engine.ExpressionCache
import com.bkm.mathanimation.engine.InkStrokeMath
import com.bkm.mathanimation.engine.LatexBitmapCache
import com.bkm.mathanimation.engine.Solid3DMeshGenerator
import com.bkm.mathanimation.engine.WorldCoordinateMapper
import com.bkm.mathanimation.model.InkBrushStyle
import com.bkm.mathanimation.model.InkStroke
import com.bkm.mathanimation.model.MathClip
import com.bkm.mathanimation.model.MathObject
import com.bkm.mathanimation.model.MathProject
import com.bkm.mathanimation.model.Solid3DType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class FreehandAndSolid3DTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `FreehandDrawing and Solid3D round-trip cleanly through kotlinx serialization`() {
        val project = MathProject(
            id = "freehand-solid-test",
            title = "Freehand and Solid3D",
            is3DMode = true,
            clips = listOf(
                MathClip(
                    id = "fh1",
                    name = "Sketch / Chalk",
                    mathObject = MathObject.FreehandDrawing(
                        strokes = listOf(
                            InkStroke(
                                id = "s1",
                                points = listOf(0f, 0f, 1.5f, 1.0f, 2.5f, -0.5f),
                                colorHex = 0xFFFFFF00L,
                                widthScale = 1.4f,
                                brushStyle = InkBrushStyle.CHALK,
                                hasArrowHead = true
                            )
                        ),
                        sequentialReplay = false,
                        smoothingStrength = 0.75f
                    )
                ),
                MathClip(
                    id = "solid1",
                    name = "3D Diamond",
                    mathObject = MathObject.Solid3D(
                        solidType = Solid3DType.DIAMOND,
                        radius = 1.8f,
                        height = 2.4f,
                        secondaryParam = 0.4f,
                        segments = 8,
                        rotXDeg = 15f,
                        rotYDeg = -20f,
                        rotZDeg = 30f,
                        autoSpinSpeedDeg = 45f,
                        fillAlpha = 0.65f,
                        showWireframe = true,
                        wireframeColorHex = 0xFF58C4DDL,
                        enableLighting = false
                    )
                )
            )
        )

        val encoded = json.encodeToString(project)
        val decoded = json.decodeFromString<MathProject>(encoded)
        assertEquals(2, decoded.clips.size)

        val fh = decoded.clips[0].mathObject as MathObject.FreehandDrawing
        assertEquals(1, fh.strokes.size)
        assertEquals("s1", fh.strokes[0].id)
        assertEquals(InkBrushStyle.CHALK, fh.strokes[0].brushStyle)
        assertTrue(fh.strokes[0].hasArrowHead)
        assertEquals(false, fh.sequentialReplay)
        assertEquals(0.75f, fh.smoothingStrength, 1e-4f)

        val solid = decoded.clips[1].mathObject as MathObject.Solid3D
        assertEquals(Solid3DType.DIAMOND, solid.solidType)
        assertEquals(1.8f, solid.radius, 1e-4f)
        assertEquals(2.4f, solid.height, 1e-4f)
        assertEquals(8, solid.segments)
        assertEquals(45f, solid.autoSpinSpeedDeg, 1e-4f)
        assertEquals(false, solid.enableLighting)
    }

    @Test
    fun `InkStrokeMath filters smooths measures hits and inverts world transforms accurately`() {
        val pts = mutableListOf<Float>()
        InkStrokeMath.appendFilteredPoint(pts, 0f, 0f, minSpacingWorld = 0.1f)
        InkStrokeMath.appendFilteredPoint(pts, 0.02f, 0.02f, minSpacingWorld = 0.1f) // filtered out
        InkStrokeMath.appendFilteredPoint(pts, 1.0f, 0.0f, minSpacingWorld = 0.1f)
        InkStrokeMath.appendFilteredPoint(pts, 2.0f, 1.0f, minSpacingWorld = 0.1f)
        InkStrokeMath.appendFilteredPoint(pts, 3.0f, 0.0f, minSpacingWorld = 0.1f)
        assertEquals(8, pts.size)

        val smoothed = InkStrokeMath.smoothStrokePoints(pts, iterations = 2, strength = 0.6f)
        assertTrue(smoothed.size >= pts.size)
        assertTrue(smoothed.size / 2 <= 240)
        // Endpoints preserved exactly
        assertEquals(0f, smoothed[0], 1e-5f)
        assertEquals(0f, smoothed[1], 1e-5f)
        assertEquals(3f, smoothed[smoothed.size - 2], 1e-5f)
        assertEquals(0f, smoothed[smoothed.size - 1], 1e-5f)

        // Downsampling cap check (>240 points)
        val dense = (0..300).flatMap { i -> listOf(i * 0.05f, sin(i * 0.1f)) }
        val capped = InkStrokeMath.smoothStrokePoints(dense, iterations = 2, strength = 0.6f)
        assertTrue(capped.size / 2 <= 240)

        val s1 = InkStroke(id = "dot", points = listOf(5f, 5f))
        val s2 = InkStroke(id = "seg", points = listOf(0f, 0f, 3f, 4f))
        val lengths = InkStrokeMath.computeStrokeLengths(listOf(s1, s2))
        assertEquals(0.01f, lengths[0], 1e-5f)
        assertEquals(5.0f, lengths[1], 1e-4f)

        assertEquals("seg", InkStrokeMath.hitTestStroke(1.5f, 2.0f, listOf(s1, s2)))
        assertEquals("dot", InkStrokeMath.hitTestStroke(5.05f, 4.95f, listOf(s1, s2)))
        assertNull(InkStrokeMath.hitTestStroke(-4f, -4f, listOf(s1, s2)))

        // Inverse transform matches forward world rotation (-rotationDeg)
        val worldTf = EvaluatedTransform(x = 1.5f, y = -0.5f, scale = 2.0f, rotationDeg = 35f)
        val localX = 1.25f
        val localY = -0.75f
        val fwdRad = -Math.toRadians(worldTf.rotationDeg.toDouble())
        val wx = worldTf.x + worldTf.scale * (localX * cos(fwdRad).toFloat() - localY * sin(fwdRad).toFloat())
        val wy = worldTf.y + worldTf.scale * (localX * sin(fwdRad).toFloat() + localY * cos(fwdRad).toFloat())
        val (invX, invY) = InkStrokeMath.worldToClipLocal(wx, wy, worldTf)
        assertEquals(localX, invX, 1e-4f)
        assertEquals(localY, invY, 1e-4f)
    }

    @Test
    fun `Solid3DMeshGenerator builds valid cached meshes for all 8 solid types`() {
        for (type in Solid3DType.entries) {
            val mesh = Solid3DMeshGenerator.getMesh(
                type = type,
                radius = 1.5f,
                height = 2.2f,
                secondaryParam = 0.42f,
                segments = 16
            )
            assertTrue("${type.name} should have vertices", mesh.vertices.isNotEmpty())
            assertTrue("${type.name} should have faces", mesh.faces.isNotEmpty())
            for (face in mesh.faces) {
                assertTrue("${type.name} face should have >=3 indices", face.size >= 3)
                for (idx in face) {
                    assertTrue("${type.name} index $idx out of bounds", idx in mesh.vertices.indices)
                }
            }

            // Cache hit returns identical object
            val cached = Solid3DMeshGenerator.getMesh(
                type = type,
                radius = 1.5f,
                height = 2.2f,
                secondaryParam = 0.42f,
                segments = 16
            )
            assertSame(mesh, cached)
        }
    }

    @Test
    fun `CanvasHitTester hits FreehandDrawing and Solid3D in both 2D and 3D`() {
        val fhClip = MathClip(
            id = "fh-hit",
            name = "Sketch",
            startTimeSec = 0f,
            durationSec = 5f,
            x = -2.5f,
            y = 0f,
            mathObject = MathObject.FreehandDrawing(
                strokes = listOf(
                    InkStroke(id = "st1", points = listOf(-0.8f, -0.5f, 0.8f, 0.5f))
                )
            )
        )
        val solidClip = MathClip(
            id = "solid-hit",
            name = "3D Cube",
            startTimeSec = 0f,
            durationSec = 5f,
            x = 2.5f,
            y = 0f,
            mathObject = MathObject.Solid3D(solidType = Solid3DType.CUBE, radius = 1.2f, height = 2.0f)
        )
        val project = MathProject(
            id = "hit-test",
            title = "Hit Test",
            clips = listOf(fhClip, solidClip)
        )

        val exprCache = ExpressionCache()
        val latexCache = LatexBitmapCache()

        // 2D mode
        val mapper2D = WorldCoordinateMapper(1920, 1080, CameraState(), is3DMode = false)
        assertEquals(
            "fh-hit",
            CanvasHitTester.hitTest(
                tapX = mapper2D.worldToScreenX(-2.5f),
                tapY = mapper2D.worldToScreenY(0f),
                project = project,
                timeSec = 1f,
                mapper = mapper2D,
                latexBitmapCache = latexCache,
                expressionCache = exprCache
            )
        )
        assertEquals(
            "solid-hit",
            CanvasHitTester.hitTest(
                tapX = mapper2D.worldToScreenX(2.5f),
                tapY = mapper2D.worldToScreenY(0f),
                project = project,
                timeSec = 1f,
                mapper = mapper2D,
                latexBitmapCache = latexCache,
                expressionCache = exprCache
            )
        )
        assertNull(
            CanvasHitTester.hitTest(
                tapX = mapper2D.worldToScreenX(0f),
                tapY = mapper2D.worldToScreenY(3.5f),
                project = project,
                timeSec = 1f,
                mapper = mapper2D,
                latexBitmapCache = latexCache,
                expressionCache = exprCache
            )
        )

        // 3D mode
        val mapper3D = WorldCoordinateMapper(1920, 1080, CameraState(pitchDeg = 55f, yawDeg = -45f), is3DMode = true)
        val fhPt3D = mapper3D.project3D(-2.5f, 0f, 0f)
        val solidPt3D = mapper3D.project3D(2.5f, 0f, 0f)
        assertEquals(
            "fh-hit",
            CanvasHitTester.hitTest(
                tapX = fhPt3D.screenX,
                tapY = fhPt3D.screenY,
                project = project,
                timeSec = 1f,
                mapper = mapper3D,
                latexBitmapCache = latexCache,
                expressionCache = exprCache
            )
        )
        assertEquals(
            "solid-hit",
            CanvasHitTester.hitTest(
                tapX = solidPt3D.screenX,
                tapY = solidPt3D.screenY,
                project = project,
                timeSec = 1f,
                mapper = mapper3D,
                latexBitmapCache = latexCache,
                expressionCache = exprCache
            )
        )
    }
}
