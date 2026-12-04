package com.bkm.mathanimation.engine

import java.util.Locale
import kotlin.math.abs

object MatrixMath {

    /**
     * Resizes a row-major flat cell list while preserving existing entries at (r, c).
     * Newly created cells default to "1" on the main diagonal when square, otherwise "0".
     */
    fun resizeCells(
        oldCells: List<String>,
        oldRows: Int,
        oldCols: Int,
        newRows: Int,
        newCols: Int
    ): List<String> {
        val rNew = newRows.coerceIn(1, 6)
        val cNew = newCols.coerceIn(1, 6)
        val isSquare = rNew == cNew
        val result = ArrayList<String>(rNew * cNew)

        for (r in 0 until rNew) {
            for (c in 0 until cNew) {
                val oldIdx = r * oldCols + c
                val value = if (r < oldRows && c < oldCols && oldIdx in oldCells.indices) {
                    oldCells[oldIdx]
                } else if (isSquare && r == c) {
                    "1"
                } else {
                    "0"
                }
                result.add(value)
            }
        }
        return result
    }

    /**
     * Evaluates a single matrix/table cell string for display:
     * - Leading '=' triggers live exp4j evaluation via ExpressionCache.
     * - Otherwise applies ParameterEngine.substituteLatexParameters for {{param:decimals}} templates.
     */
    fun evaluateCellDisplay(
        raw: String,
        t: Double,
        params: Map<String, Double>,
        expressionCache: ExpressionCache = ExpressionCache()
    ): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""

        if (trimmed.startsWith("=")) {
            val expr = trimmed.drop(1).trim()
            if (expr.isEmpty()) return ""
            return try {
                val v = expressionCache.evaluate(expr, x = 0.0, t = t, params = params)
                if (v == null || !v.isFinite()) {
                    "?"
                } else if (abs(v) < 1e-4) {
                    "0"
                } else {
                    val formatted = String.format(Locale.US, "%.2f", v)
                        .trimEnd('0')
                        .trimEnd('.')
                    if (formatted == "-0" || formatted.isEmpty()) "0" else formatted
                }
            } catch (_: Throwable) {
                "?"
            }
        }

        return ParameterEngine.substituteLatexParameters(trimmed, params)
    }
}
