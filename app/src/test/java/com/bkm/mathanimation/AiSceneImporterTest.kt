package com.bkm.mathanimation

import com.bkm.mathanimation.data.AiParseResult
import com.bkm.mathanimation.data.AiScenePromptGenerator
import com.bkm.mathanimation.data.AiSceneScriptParser
import com.bkm.mathanimation.model.AnimationType
import com.bkm.mathanimation.model.EasingType
import com.bkm.mathanimation.model.IntegralStyle
import com.bkm.mathanimation.model.MathObject
import com.bkm.mathanimation.model.ShapeCutMode
import com.bkm.mathanimation.model.Solid3DType
import com.bkm.mathanimation.ui.theme.MathPalette
import com.bkm.mathanimation.viewmodel.EditorViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiSceneImporterTest {

    @Test
    fun `prompt generator includes schema, all types, example, and user request`() {
        val prompt = AiScenePromptGenerator.buildPrompt("Animate a sine wave with tangent")
        assertTrue(prompt.contains("TOP-LEVEL SCHEMA"))
        assertTrue(prompt.contains("\"grid\""))
        assertTrue(prompt.contains("\"doubleslit\""))
        assertTrue(prompt.contains("\"solid3d\""))
        assertTrue(prompt.contains("SCENE REQUEST:\nAnimate a sine wave with tangent"))

        val emptyPrompt = AiScenePromptGenerator.buildPrompt("")
        assertFalse(emptyPrompt.contains("SCENE REQUEST:"))
    }

    @Test
    fun `parser strips markdown fences, resolves symbolic aliases, and lays out tracks`() {
        val aiResponse = """
            Sure! Here is your math animation scene:
            ```json
            {
              "title": "Sine & Tangent Orbit",
              "durationSec": 8.0,
              "is3D": true,
              "sliders": [
                { "name": "k", "default": 1.0, "min": 0.5, "max": 3.0, "keys": [{ "time": 0, "value": 1.0 }, { "time": 6, "value": 2.5 }] }
              ],
              "camera": [
                { "time": 0, "x": 0, "y": 0, "zoom": 1.0, "pitch": 40, "yaw": -30, "easing": "smooth" },
                { "time": 6, "x": 0, "y": 0, "zoom": 1.3, "pitch": 55, "yaw": 45, "easing": "overshoot" }
              ],
              "clips": [
                { "id": "grid1", "type": "grid", "start": 0, "duration": 8, "color": "blue" },
                { "id": "wave", "type": "graph", "start": 0.5, "duration": 7.5, "color": "#58C4DD", "entry": "draw", "expression": "sin(k*x)" },
                { "id": "tan1", "type": "tangent", "start": 1.0, "duration": 7.0, "color": "red", "targetGraphClipId": "wave", "xExpr": "t", "showSecant": false },
                { "id": "area1", "type": "integral", "start": 1.0, "duration": 7.0, "color": "green", "targetGraphClipId": "wave", "xStartExpr": "0", "xEndExpr": "3.14", "numRectangles": 16, "method": "MIDPOINT" },
                { "id": "eq1", "type": "latex", "start": 0.5, "duration": 7.5, "x": 0, "y": 3.0, "color": "white", "latex": "y = \\sin({{k:1}}x)", "parentId": "wave" },
                { "id": "pie1", "type": "shape", "start": 0, "duration": 4, "shapeType": "CIRCLE", "cutMode": "pie", "cutCount": 6 },
                { "id": "dia1", "type": "solid3d", "start": 0, "duration": 8, "solidType": "DIAMOND" }
              ]
            }
            ```
            Hope you enjoy this animation!
        """.trimIndent()

        val result = AiSceneScriptParser.parse(aiResponse)
        assertTrue("Expected Success, got $result", result is AiParseResult.Success)
        val success = result as AiParseResult.Success

        assertEquals(7, success.clipCount)
        assertEquals(1, success.sliderCount)
        assertEquals(2, success.cameraKeyCount)
        assertTrue(success.project.is3DMode)
        assertEquals(EasingType.EASE_OUT_BACK, success.project.cameraKeyframes[1].easingToNext)

        val grid = success.project.clips.first { it.mathObject is MathObject.CoordinateGrid }
        val wave = success.project.clips.first { it.mathObject is MathObject.FunctionGraph }
        val tangent = success.project.clips.first { it.mathObject is MathObject.TangentSecantLine }
        val integral = success.project.clips.first { it.mathObject is MathObject.RiemannIntegral }
        val latex = success.project.clips.first { it.mathObject is MathObject.LatexEquation }
        val pie = success.project.clips.first { it.mathObject is MathObject.GeometricShape }
        val diamond = success.project.clips.first { it.mathObject is MathObject.Solid3D }

        assertEquals(0, grid.trackIndex)
        assertEquals(MathPalette.BLUE_INT, grid.color)
        assertEquals(AnimationType.DRAW_ON, wave.entryAnim)

        // Two-pass alias resolution
        assertNotEquals("wave", wave.id)
        assertEquals(wave.id, (tangent.mathObject as MathObject.TangentSecantLine).targetGraphClipId)
        assertEquals(wave.id, (integral.mathObject as MathObject.RiemannIntegral).targetGraphClipId)
        assertEquals(wave.id, latex.parentClipId)

        assertEquals(IntegralStyle.RIEMANN_MIDPOINT, (integral.mathObject as MathObject.RiemannIntegral).style)
        assertEquals("16", (integral.mathObject as MathObject.RiemannIntegral).subdivisionsExpr)
        assertEquals(ShapeCutMode.RADIAL_SLICES, (pie.mathObject as MathObject.GeometricShape).cutMode)
        assertEquals(Solid3DType.DIAMOND, (diamond.mathObject as MathObject.Solid3D).solidType)

        // All clips stay inside valid timeline tracks
        assertTrue(success.project.clips.all { it.trackIndex in 0 until EditorViewModel.MAX_TRACKS })
    }

    @Test
    fun `parser resolves connector and angle arc aliases and breaks parent cycles`() {
        val json = """
            {
              "title": "Cycle & Links",
              "clips": [
                { "id": "a", "type": "vector", "parentId": "b", "endX": 2, "endY": 0 },
                { "id": "b", "type": "vector", "parentId": "a", "endX": 0, "endY": 2 },
                { "id": "conn", "type": "connector", "fromClipId": "a", "toClipId": "b" },
                { "id": "arc", "type": "anglearc", "vectorAClipId": "a", "vectorBClipId": "b" }
              ]
            }
        """.trimIndent()

        val result = AiSceneScriptParser.parse(json) as AiParseResult.Success
        val vecA = result.project.clips[0]
        val vecB = result.project.clips[1]
        val conn = result.project.clips[2].mathObject as MathObject.SmartConnector
        val arc = result.project.clips[3].mathObject as MathObject.AngleArc

        assertEquals(vecA.id, conn.fromClipId)
        assertEquals(vecB.id, conn.toClipId)
        assertEquals(vecA.id, arc.vectorAClipId)
        assertEquals(vecB.id, arc.vectorBClipId)
        // One side of the cycle must be broken
        assertTrue(vecA.parentClipId.isEmpty() || vecB.parentClipId.isEmpty())
        assertTrue(result.warnings.any { it.contains("cyclic", ignoreCase = true) })
    }

    @Test
    fun `parser returns friendly errors for malformed input`() {
        val noJson = AiSceneScriptParser.parse("hello world without braces")
        assertTrue(noJson is AiParseResult.Error)

        val missingType = AiSceneScriptParser.parse("""{ "clips": [ { "start": 0 } ] }""")
        assertTrue(missingType is AiParseResult.Error)
        assertTrue((missingType as AiParseResult.Error).friendlyMessage.contains("type"))

        val emptyClips = AiSceneScriptParser.parse("""{ "clips": [] }""")
        assertTrue(emptyClips is AiParseResult.Error)
    }

    @Test
    fun `parser repairs unescaped LaTeX backslashes, comments, trailing commas, and prose braces`() {
        val rawAiOutput = """
            Here is your Double-Slit scene! Note you can tweak {{d:1}} and {{lam:2}}.
            ```json
            {
              "title": "Double slit experiment",
              "durationSec": 12.0,
              "sliders": [
                { "name": "d", "default": 1.8, "min": 0.6, "max": 4.0 },
                { "name": "lam", "default": 0.75, "min": 0.3, "max": 1.5, },
              ],
              "clips": [
                // Double-slit simulation
                {
                  "id": "slits",
                  "type": "doubleslit",
                  "start": 0,
                  "duration": 12,
                  "slitSeparation": "d",
                  "wavelength": "lam",
                  "showIntensityGraph": true,
                },
                /* Unescaped LaTeX backslashes as emitted by external LLMs */
                {
                  "id": "eq_intensity",
                  "type": "latex",
                  "start": 1.0,
                  "duration": 11.0,
                  "latex": "I(\theta) = I_0 \cos^2\!\left(\frac{\pi d \sin\theta}{\lambda}\right)",
                  "fontSize": 64,
                  "stages": [
                    { "latex": "\Delta x = \frac{\lambda L}{d}", "timeOffset": 0.0 },
                    { "latex": "\\nabla \cdot \mathbf{E} = \beta \underline{u} + \u03B8", "timeOffset": 4.0 }
                  ]
                },
                {
                  "id": "eq_readout",
                  "type": "latex",
                  "start": 1.5,
                  "duration": 10.5,
                  "latex": "d = {{d:1}},\; \lambda = {{lam:2}}",
                  "fontSize": 56
                },
                {
                  "id": "curve_norm",
                  "type": "graph",
                  "start": 0,
                  "duration": 6,
                  "expression": "Math.sin(x) + x**2 * np.pi"
                }
              ]
            }
            ```
        """.trimIndent()

        val result = AiSceneScriptParser.parse(rawAiOutput)
        assertTrue("Expected Success, got $result", result is AiParseResult.Success)
        val success = result as AiParseResult.Success

        assertEquals("Double slit experiment", success.project.title)
        assertEquals(4, success.clipCount)
        assertEquals(2, success.sliderCount)

        val eq1 = success.project.clips.first { it.name == "Equation" }.mathObject as MathObject.LatexEquation
        assertEquals(
            """I(\theta) = I_0 \cos^2\!\left(\frac{\pi d \sin\theta}{\lambda}\right)""",
            eq1.latex
        )
        assertEquals("""\Delta x = \frac{\lambda L}{d}""", eq1.stages[0].latex)
        assertEquals("""\nabla \cdot \mathbf{E} = \beta \underline{u} + θ""", eq1.stages[1].latex)

        val eqReadout = success.project.clips
            .mapNotNull { it.mathObject as? MathObject.LatexEquation }[1]
        assertEquals("""d = {{d:1}},\; \lambda = {{lam:2}}""", eqReadout.latex)

        val graph = success.project.clips.first { it.mathObject is MathObject.FunctionGraph }.mathObject as MathObject.FunctionGraph
        assertEquals("sin(x) + x^2 * pi", graph.expression)

        val slits = success.project.clips.first { it.mathObject is MathObject.WaveInterferenceField }.mathObject as MathObject.WaveInterferenceField
        assertEquals("d", slits.slitSeparationExpr)
        assertEquals("lam", slits.wavelengthExpr)
    }
}
