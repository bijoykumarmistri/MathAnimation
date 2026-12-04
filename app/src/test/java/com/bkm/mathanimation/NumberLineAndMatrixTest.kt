package com.bkm.mathanimation

import com.bkm.mathanimation.engine.CameraState
import com.bkm.mathanimation.engine.CanvasHitTester
import com.bkm.mathanimation.engine.ExpressionCache
import com.bkm.mathanimation.engine.LatexBitmapCache
import com.bkm.mathanimation.engine.MatrixMath
import com.bkm.mathanimation.engine.NumberLineMath
import com.bkm.mathanimation.engine.WorldCoordinateMapper
import com.bkm.mathanimation.model.MathClip
import com.bkm.mathanimation.model.MathObject
import com.bkm.mathanimation.model.MathProject
import com.bkm.mathanimation.model.MatrixBracketStyle
import com.bkm.mathanimation.model.MatrixRevealMode
import com.bkm.mathanimation.model.NumberLineInterval
import com.bkm.mathanimation.model.NumberLinePointer
import com.bkm.mathanimation.model.NumberLineUnitFormat
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class NumberLineAndMatrixTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `NumberLine and MathMatrixTable round-trip cleanly through kotlinx serialization`() {
        val project = MathProject(
            id = "nl-mat-test",
            title = "Number Line and Matrix Test",
            clips = listOf(
                MathClip(
                    id = "nl1",
                    name = "Number Line",
                    mathObject = MathObject.NumberLine(
                        minVal = -6.2832f,
                        maxVal = 6.2832f,
                        tickStep = 1.5708f,
                        minorSubdivisions = 2,
                        visualLength = 10f,
                        unitFormat = NumberLineUnitFormat.PI_MULTIPLES,
                        pointers = listOf(
                            NumberLinePointer(
                                id = "p1",
                                valueExpr = "t",
                                label = "θ",
                                showAbove = false
                            )
                        ),
                        intervals = listOf(
                            NumberLineInterval(
                                id = "i1",
                                startExpr = "-3.1416",
                                endExpr = "3.1416",
                                includeStart = true,
                                includeEnd = false,
                                label = "[-π, π)"
                            )
                        )
                    )
                ),
                MathClip(
                    id = "mat1",
                    name = "Rotation Matrix",
                    mathObject = MathObject.MathMatrixTable(
                        rows = 2,
                        cols = 2,
                        cells = listOf("=cos(t)", "=-sin(t)", "=sin(t)", "=cos(t)"),
                        bracketStyle = MatrixBracketStyle.ROUND,
                        revealMode = MatrixRevealMode.CELL_BY_CELL,
                        highlightedRows = listOf(0),
                        highlightedCols = listOf(1),
                        colorBasisColumns = true
                    )
                )
            )
        )

        val encoded = json.encodeToString(project)
        val decoded = json.decodeFromString<MathProject>(encoded)
        assertEquals(2, decoded.clips.size)

        val nl = decoded.clips[0].mathObject as MathObject.NumberLine
        assertEquals(NumberLineUnitFormat.PI_MULTIPLES, nl.unitFormat)
        assertEquals(1, nl.pointers.size)
        assertEquals("θ", nl.pointers[0].label)
        assertEquals(1, nl.intervals.size)
        assertEquals("[-π, π)", nl.intervals[0].label)

        val mat = decoded.clips[1].mathObject as MathObject.MathMatrixTable
        assertEquals(MatrixBracketStyle.ROUND, mat.bracketStyle)
        assertEquals(MatrixRevealMode.CELL_BY_CELL, mat.revealMode)
        assertEquals(listOf("=cos(t)", "=-sin(t)", "=sin(t)", "=cos(t)"), mat.cells)
        assertEquals(listOf(0), mat.highlightedRows)
        assertEquals(listOf(1), mat.highlightedCols)
        assertTrue(mat.colorBasisColumns)
    }

    @Test
    fun `NumberLineMath maps values generates capped ticks and formats labels cleanly`() {
        assertEquals(-4.5f, NumberLineMath.valueToLocalX(-5f, -5f, 5f, 9f), 1e-4f)
        assertEquals(0f, NumberLineMath.valueToLocalX(0f, -5f, 5f, 9f), 1e-4f)
        assertEquals(4.5f, NumberLineMath.valueToLocalX(5f, -5f, 5f, 9f), 1e-4f)

        val standardTicks = NumberLineMath.generateTickValues(-2f, 2f, 1f)
        assertEquals(listOf(-2f, -1f, 0f, 1f, 2f), standardTicks)

        val cappedTicks = NumberLineMath.generateTickValues(-50f, 50f, 0.1f)
        assertTrue(cappedTicks.size <= 80)
        assertTrue(cappedTicks.isNotEmpty())

        assertEquals("0", NumberLineMath.formatTickLabel(-0.00001f, NumberLineUnitFormat.DECIMAL))
        assertEquals("-3", NumberLineMath.formatTickLabel(-3f, NumberLineUnitFormat.INTEGER))
        assertEquals("2.5", NumberLineMath.formatTickLabel(2.5f, NumberLineUnitFormat.DECIMAL))
        assertEquals("π", NumberLineMath.formatTickLabel(PI.toFloat(), NumberLineUnitFormat.PI_MULTIPLES))
        assertEquals("-π/2", NumberLineMath.formatTickLabel((-PI / 2.0).toFloat(), NumberLineUnitFormat.PI_MULTIPLES))
        assertEquals("2π", NumberLineMath.formatTickLabel((2.0 * PI).toFloat(), NumberLineUnitFormat.PI_MULTIPLES))
    }

    @Test
    fun `MatrixMath resizes cells and evaluates formulas and templates`() {
        val cache = ExpressionCache()
        val resized = MatrixMath.resizeCells(
            oldCells = listOf("2", "3", "4", "5"),
            oldRows = 2,
            oldCols = 2,
            newRows = 3,
            newCols = 3
        )
        assertEquals(
            listOf("2", "3", "0", "4", "5", "0", "0", "0", "1"),
            resized
        )

        val shrunk = MatrixMath.resizeCells(resized, 3, 3, 2, 2)
        assertEquals(listOf("2", "3", "4", "5"), shrunk)

        assertEquals("1", MatrixMath.evaluateCellDisplay("=cos(t)", 0.0, emptyMap(), cache))
        assertEquals("0", MatrixMath.evaluateCellDisplay("=cos(t)", PI / 2.0, emptyMap(), cache))
        assertEquals("?", MatrixMath.evaluateCellDisplay("=1/0", 0.0, emptyMap(), cache))
        assertEquals("a = 2.5", MatrixMath.evaluateCellDisplay("a = {{a:1}}", 0.0, mapOf("a" to 2.5), cache))
    }

    @Test
    fun `CanvasHitTester hits NumberLine and MathMatrixTable in both 2D and 3D`() {
        val cache = LatexBitmapCache()
        val expCache = ExpressionCache()

        val nlClip = MathClip(
            id = "nl",
            name = "Number Line",
            x = -2f,
            y = 1.5f,
            mathObject = MathObject.NumberLine(visualLength = 6f)
        )
        val matClip = MathClip(
            id = "mat",
            name = "Matrix",
            x = 2.5f,
            y = -1f,
            mathObject = MathObject.MathMatrixTable(rows = 2, cols = 2, cellWidth = 1.25f, cellHeight = 0.85f)
        )
        val proj2D = MathProject(id = "hit2d", title = "Hit 2D", clips = listOf(nlClip, matClip))

        val mapper2D = WorldCoordinateMapper(1920, 1080, CameraState(), is3DMode = false)
        assertEquals(
            "nl",
            CanvasHitTester.hitTest(
                mapper2D.worldToScreenX(-2f),
                mapper2D.worldToScreenY(1.5f),
                proj2D,
                0.5f,
                mapper2D,
                cache,
                expCache
            )
        )
        assertEquals(
            "mat",
            CanvasHitTester.hitTest(
                mapper2D.worldToScreenX(2.5f),
                mapper2D.worldToScreenY(-1f),
                proj2D,
                0.5f,
                mapper2D,
                cache,
                expCache
            )
        )
        assertNull(
            CanvasHitTester.hitTest(
                mapper2D.worldToScreenX(6.5f),
                mapper2D.worldToScreenY(3.5f),
                proj2D,
                0.5f,
                mapper2D,
                cache,
                expCache
            )
        )

        val mapper3D = WorldCoordinateMapper(
            1920,
            1080,
            CameraState(pitchDeg = 45f, yawDeg = 20f),
            is3DMode = true
        )
        val nlCenter3D = mapper3D.project3D(-2f, 1.5f, 0f)
        assertEquals(
            "nl",
            CanvasHitTester.hitTest(nlCenter3D.screenX, nlCenter3D.screenY, proj2D, 0.5f, mapper3D, cache, expCache)
        )
        val matCenter3D = mapper3D.project3D(2.5f, -1f, 0f)
        assertEquals(
            "mat",
            CanvasHitTester.hitTest(matCenter3D.screenX, matCenter3D.screenY, proj2D, 0.5f, mapper3D, cache, expCache)
        )
    }
}
