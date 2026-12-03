package com.bkm.mathanimation.engine

import com.bkm.mathanimation.model.MathParameter
import com.bkm.mathanimation.model.applyEasing
import java.util.Locale

object ParameterEngine {

    private val IDENTIFIER_REGEX = Regex("^[a-zA-Z_][a-zA-Z0-9_]*$")
    private val RESERVED_NAMES = setOf("x", "y", "t")
    private val PLACEHOLDER_REGEX = Regex("""\{\{([a-zA-Z_][a-zA-Z0-9_]*)(?::([0-3]))?\}\}""")

    fun isValidParameterName(name: String): Boolean {
        val trimmed = name.trim()
        return IDENTIFIER_REGEX.matches(trimmed) && trimmed.lowercase(Locale.US) !in RESERVED_NAMES
    }

    fun evaluateParameter(param: MathParameter, timeSec: Float): Double {
        val keyframes = param.keyframes
        if (keyframes.isEmpty()) return param.defaultValue.toDouble()

        val sorted = keyframes.sortedBy { it.timeSec }
        val first = sorted.first()
        if (timeSec <= first.timeSec) return first.value.toDouble()

        val last = sorted.last()
        if (timeSec >= last.timeSec) return last.value.toDouble()

        for (i in 0 until sorted.lastIndex) {
            val k0 = sorted[i]
            val k1 = sorted[i + 1]
            if (timeSec <= k1.timeSec) {
                val span = k1.timeSec - k0.timeSec
                if (span <= 1e-6f) return k1.value.toDouble()
                val u = ((timeSec - k0.timeSec) / span).coerceIn(0f, 1f)
                val e = applyEasing(u, k0.easingToNext)
                return (k0.value + (k1.value - k0.value) * e).toDouble()
            }
        }
        return last.value.toDouble()
    }

    fun evaluateParameters(parameters: List<MathParameter>, timeSec: Float): Map<String, Double> {
        if (parameters.isEmpty()) return emptyMap()
        val map = LinkedHashMap<String, Double>(parameters.size)
        for (p in parameters) {
            if (isValidParameterName(p.name)) {
                map[p.name.trim()] = evaluateParameter(p, timeSec)
            }
        }
        return map
    }

    /**
     * Replaces {{name}} (default 2 decimals) or {{name:N}} (0..3 decimals) with live values.
     */
    fun substituteLatexParameters(latex: String, params: Map<String, Double>): String {
        if (params.isEmpty() || !latex.contains("{{")) return latex
        return PLACEHOLDER_REGEX.replace(latex) { match ->
            val name = match.groupValues[1]
            val value = params[name] ?: return@replace match.value
            val decimals = match.groupValues[2].toIntOrNull()?.coerceIn(0, 3) ?: 2
            String.format(Locale.US, "%.${decimals}f", value)
        }
    }
}

object LatexTokenizer {

    private val MULTI_CHAR_OPS = listOf("\\approx", "\\to", "\\le", "\\ge")
    private val SINGLE_CHAR_OPS = setOf('+', '-', '=')

    fun tokenize(latex: String): List<String> {
        if (latex.isBlank()) return emptyList()

        // Explicit pipe grouping overrides auto-splitting
        if (latex.contains('|')) {
            return latex.split('|').map { it.trim() }.filter { it.isNotEmpty() }
        }

        val tokens = mutableListOf<String>()
        val buf = StringBuilder()
        var braceDepth = 0
        var i = 0
        val n = latex.length

        fun flushBuffer() {
            val s = buf.toString().trim()
            if (s.isNotEmpty()) tokens.add(s)
            buf.setLength(0)
        }

        while (i < n) {
            val ch = latex[i]

            // Handle escaped braces \{ and \}
            if (ch == '\\' && i + 1 < n && (latex[i + 1] == '{' || latex[i + 1] == '}')) {
                buf.append(ch).append(latex[i + 1])
                i += 2
                continue
            }

            when (ch) {
                '{' -> {
                    braceDepth++
                    buf.append(ch)
                    i++
                }
                '}' -> {
                    braceDepth = (braceDepth - 1).coerceAtLeast(0)
                    buf.append(ch)
                    i++
                }
                else -> {
                    if (braceDepth == 0) {
                        val matchedCmd = matchCommandOp(latex, i)
                        if (matchedCmd != null) {
                            flushBuffer()
                            tokens.add(matchedCmd)
                            i += matchedCmd.length
                            continue
                        }
                        if (ch in SINGLE_CHAR_OPS) {
                            flushBuffer()
                            tokens.add(ch.toString())
                            i++
                            continue
                        }
                    }
                    buf.append(ch)
                    i++
                }
            }
        }
        flushBuffer()
        return tokens
    }

    private fun matchCommandOp(s: String, index: Int): String? {
        if (s[index] != '\\') return null
        for (cmd in MULTI_CHAR_OPS) {
            if (s.startsWith(cmd, index)) {
                val end = index + cmd.length
                // Ensure we don't split inside a longer command like \left or \top
                if (end >= s.length || !s[end].isLetter()) {
                    return cmd
                }
            }
        }
        return null
    }
}
