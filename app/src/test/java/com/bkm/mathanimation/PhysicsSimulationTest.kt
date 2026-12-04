package com.bkm.mathanimation

import com.bkm.mathanimation.engine.VectorFieldEngine
import com.bkm.mathanimation.engine.WaveInterferenceRenderer
import com.bkm.mathanimation.engine.evalScalarExpr
import com.bkm.mathanimation.model.MathClip
import com.bkm.mathanimation.model.MathObject
import com.bkm.mathanimation.model.MathProject
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhysicsSimulationTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `physics simulation MathObjects round-trip through kotlinx serialization`() {
        val project = MathProject(
            id = "sim-test",
            title = "Physics Demo",
            is3DMode = true,
            clips = listOf(
                MathClip(
                    id = "c1",
                    name = "Lorenz",
                    mathObject = MathObject.DynamicalSystem(
                        dxDtExpr = "10 * (y - x)",
                        dyDtExpr = "x * (28 - z) - y",
                        dzDtExpr = "x * y - 2.667 * z",
                        showVelocityVector = true
                    )
                ),
                MathClip(
                    id = "c2",
                    name = "Vortex",
                    mathObject = MathObject.VectorField(
                        fxExpr = "-y",
                        fyExpr = "x",
                        gridSpacing = 0.8f
                    )
                ),
                MathClip(
                    id = "c3",
                    name = "Double-Slit",
                    mathObject = MathObject.WaveInterferenceField(
                        slitCount = 2,
                        slitSeparationExpr = "d",
                        wavelengthExpr = "0.75"
                    )
                )
            )
        )

        val encoded = json.encodeToString(project)
        val decoded = json.decodeFromString<MathProject>(encoded)
        assertEquals(3, decoded.clips.size)
        assertTrue(decoded.clips[0].mathObject is MathObject.DynamicalSystem)
        assertTrue(decoded.clips[1].mathObject is MathObject.VectorField)
        assertTrue(decoded.clips[2].mathObject is MathObject.WaveInterferenceField)
        val wave = decoded.clips[2].mathObject as MathObject.WaveInterferenceField
        assertEquals("d", wave.slitSeparationExpr)
    }

    @Test
    fun `VectorFieldEngine evaluates and traces deterministic RK2 streamlines`() {
        val field = VectorFieldEngine.compile("-y", "x", emptyMap())
        assertNotNull(field)
        val out = FloatArray((VectorFieldEngine.STREAMLINE_STEPS + 1) * 2)
        val scratch = DoubleArray(2)

        val written = VectorFieldEngine.traceStreamlineRk2(
            field = field!!,
            startX = 1.0,
            startY = 0.0,
            simTime = 0.0,
            cycleTime = 1.0,
            steps = VectorFieldEngine.STREAMLINE_STEPS,
            outPoints = out,
            scratch = scratch
        )

        assertEquals(VectorFieldEngine.STREAMLINE_STEPS + 1, written)
        // Rotating counter-clockwise from (1, 0) for 1 radian should move into Q1 (+x, +y)
        val endX = out[(written - 1) * 2]
        val endY = out[(written - 1) * 2 + 1]
        assertTrue("Expected positive Y after CCW rotation, got $endY", endY > 0.5f)
        assertTrue("Expected radius near 1.0, got ${endX * endX + endY * endY}", (endX * endX + endY * endY) in 0.9f..1.1f)
    }

    @Test
    fun `WaveInterferenceRenderer computes central maximum for double slit and links scalar params`() {
        val renderer = WaveInterferenceRenderer()
        val ys = FloatArray(5)
        assertEquals(2, renderer.computeSourcePositions(2, 1.8f, ys))
        assertEquals(-0.9f, ys[0], 1e-4f)
        assertEquals(0.9f, ys[1], 1e-4f)

        // Single slit uses 5 Huygens sub-sources
        assertEquals(5, renderer.computeSourcePositions(1, 2.0f, ys))

        // Double slit central fringe at y = 0 always has constructive interference = 1.0
        val centerIntensity = renderer.computePhasorIntensity(
            wy = 0f,
            barrierX = -3.2f,
            screenX = 3.8f,
            slitCount = 2,
            slitSeparation = 1.8f,
            wavelength = 0.75f
        )
        assertEquals(1.0f, centerIntensity, 1e-4f)

        val linkedVal = evalScalarExpr("d * 2", mapOf("d" to 1.25), 0.5f)
        assertEquals(2.5f, linkedVal, 1e-4f)
    }
}
