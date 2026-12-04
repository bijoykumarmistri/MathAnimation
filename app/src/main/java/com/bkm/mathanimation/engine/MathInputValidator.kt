package com.bkm.mathanimation.engine

import net.objecthunter.exp4j.ExpressionBuilder
import net.objecthunter.exp4j.tokenizer.UnknownFunctionOrVariableException
import ru.noties.jlatexmath.JLatexMathDrawable

data class ValidationResult(
    val isValid: Boolean,
    val message: String
)

/**
 * Provides instant, beginner-friendly validation for both `FORMULA` (`exp4j` + calculus ops)
 * and `LATEX` (`JLatexMathDrawable`) inputs without leaking raw exception names.
 */
object MathInputValidator {

    private val BASE_FORMULA_VARS = setOf("x", "y", "z", "t", "u")
    private val TRAILING_OPS = setOf('+', '-', '*', '/', '^', ',')
    private val LEADING_BINARY_OPS = setOf('*', '/', '^', ',')
    private val IDENTIFIER_REGEX = Regex("^[a-zA-Z_][a-zA-Z0-9_]*$")

    private enum class CalcKind {
        INTEGRAL,
        DERIV,
        GRAD_OR_LAP,
        SERIES,
        LIMIT
    }

    private data class CalcSpec(val prefix: String, val kind: CalcKind)

    private val SYMBOL_CALC_OPS = listOf(
        CalcSpec("∫(", CalcKind.INTEGRAL),
        CalcSpec("∂/∂x(", CalcKind.DERIV),
        CalcSpec("∂/∂y(", CalcKind.DERIV),
        CalcSpec("∇²(", CalcKind.GRAD_OR_LAP),
        CalcSpec("∇(", CalcKind.GRAD_OR_LAP),
        CalcSpec("∑(", CalcKind.SERIES),
        CalcSpec("∏(", CalcKind.SERIES)
    )

    private val IDENT_CALC_OPS = listOf(
        CalcSpec("d/dx(", CalcKind.DERIV),
        CalcSpec("deriv(", CalcKind.DERIV),
        CalcSpec("ddx(", CalcKind.DERIV),
        CalcSpec("ddy(", CalcKind.DERIV),
        CalcSpec("grad(", CalcKind.GRAD_OR_LAP),
        CalcSpec("del(", CalcKind.GRAD_OR_LAP),
        CalcSpec("lap(", CalcKind.GRAD_OR_LAP),
        CalcSpec("int(", CalcKind.INTEGRAL),
        CalcSpec("sum(", CalcKind.SERIES),
        CalcSpec("prod(", CalcKind.SERIES),
        CalcSpec("lim(", CalcKind.LIMIT)
    )

    fun validateFormula(
        expr: String,
        paramNames: Set<String> = emptySet()
    ): ValidationResult {
        val trimmed = expr.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult(isValid = false, message = "Enter a formula")
        }

        val normalized = normalizeSymbols(trimmed)
        return validateNormalizedFormula(normalized, BASE_FORMULA_VARS + paramNames)
    }

    fun validateLatex(rawLatex: String): ValidationResult =
        validateLatex(rawLatex, ::canBuildJLatexDrawable)

    internal fun validateLatex(
        rawLatex: String,
        canBuildDrawable: (String) -> Boolean
    ): ValidationResult {
        val trimmed = rawLatex.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult(isValid = false, message = "Enter an equation")
        }

        // 1. Check balanced curly braces { vs }, ignoring escaped \{ and \}
        var braceDepth = 0
        var i = 0
        val n = trimmed.length
        while (i < n) {
            val ch = trimmed[i]
            if (ch == '\\' && i + 1 < n && (trimmed[i + 1] == '{' || trimmed[i + 1] == '}')) {
                i += 2
                continue
            }
            when (ch) {
                '{' -> braceDepth++
                '}' -> {
                    braceDepth--
                    if (braceDepth < 0) {
                        return ValidationResult(isValid = false, message = "Extra '}' brace")
                    }
                }
            }
            i++
        }
        if (braceDepth > 0) {
            return ValidationResult(isValid = false, message = "Unclosed '{' brace")
        }

        // 2. Check dangling trailing single backslash or trailing ^ / _
        if (hasTrailingLoneBackslash(trimmed)) {
            return ValidationResult(isValid = false, message = "Incomplete LaTeX command")
        }
        val trimmedNoWs = trimmed.trimEnd()
        if (trimmedNoWs.endsWith("^") || trimmedNoWs.endsWith("_")) {
            return ValidationResult(isValid = false, message = "Incomplete LaTeX command")
        }

        // 3. Check \left vs \right balance
        val leftCount = countTexCommand(trimmed, "\\left")
        val rightCount = countTexCommand(trimmed, "\\right")
        if (leftCount != rightCount) {
            return ValidationResult(isValid = false, message = "Incomplete LaTeX command")
        }

        // 4. Check incomplete \frac commands missing arguments
        if (hasIncompleteFrac(trimmed)) {
            return ValidationResult(isValid = false, message = "Incomplete LaTeX command")
        }

        // 5. Test building JLatexMathDrawable on the sanitized preview string
        val sanitized = ExpressionToLatex.sanitizeLatexForLivePreview(trimmed)
        if (sanitized.isBlank() || !canBuildDrawable(sanitized)) {
            return ValidationResult(isValid = false, message = "Incomplete LaTeX command")
        }

        return ValidationResult(isValid = true, message = "Valid equation")
    }

    private fun canBuildJLatexDrawable(latex: String): Boolean {
        return try {
            JLatexMathDrawable.builder(latex).build()
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun validateNormalizedFormula(
        normalized: String,
        allowedVars: Set<String>
    ): ValidationResult {
        if (normalized.isBlank()) {
            return ValidationResult(isValid = false, message = "Enter a formula")
        }

        // 1. Check parenthesis balance
        var depth = 0
        for (idx in normalized.indices) {
            when (normalized[idx]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth < 0) {
                        return ValidationResult(isValid = false, message = "Extra ')' parenthesis")
                    }
                }
            }
        }
        if (depth > 0) {
            return ValidationResult(isValid = false, message = "Close missing ')'")
        }

        // 2. Check empty "()" group
        if (normalized.contains("()")) {
            return ValidationResult(isValid = false, message = "Fill empty '()' group")
        }

        // 3. Check leading/trailing operators
        val firstChar = normalized.first()
        if (firstChar in LEADING_BINARY_OPS) {
            return ValidationResult(isValid = false, message = "Missing value before '$firstChar'")
        }
        val lastChar = normalized.last()
        if (lastChar in TRAILING_OPS) {
            return ValidationResult(isValid = false, message = "Finish expression after '$lastChar'")
        }

        // 4. Rewrite any supported calculus/series operators, recursively validating their arguments
        val extraOpVars = mutableListOf<String>()
        val rewritten = StringBuilder(normalized.length)
        var i = 0
        val n = normalized.length

        while (i < n) {
            val opMatch = matchCalcOpAt(normalized, i)
            if (opMatch != null) {
                val openIdx = opMatch.second
                val closeIdx = findMatchingParen(normalized, openIdx)
                if (closeIdx < 0) {
                    return ValidationResult(isValid = false, message = "Close missing ')'")
                }
                val innerRaw = normalized.substring(openIdx + 1, closeIdx)
                val args = splitTopLevelArgs(innerRaw)
                    ?: return ValidationResult(isValid = false, message = "Fill missing argument")

                val opResult = validateCalcArgs(opMatch.first.kind, args, allowedVars)
                if (!opResult.isValid) return opResult

                val opVar = "__op${extraOpVars.size}"
                extraOpVars.add(opVar)
                rewritten.append(opVar)
                i = closeIdx + 1
            } else {
                rewritten.append(normalized[i])
                i++
            }
        }

        val allVars = (allowedVars + extraOpVars).toTypedArray()
        return try {
            ExpressionBuilder(rewritten.toString())
                .variables(*allVars)
                .build()
            ValidationResult(isValid = true, message = "Valid formula")
        } catch (e: UnknownFunctionOrVariableException) {
            val token = e.token?.trim().orEmpty()
            val msg = if (token.isNotEmpty()) "Unknown symbol '$token'" else "Unknown symbol"
            ValidationResult(isValid = false, message = msg)
        } catch (_: Throwable) {
            ValidationResult(isValid = false, message = "Check formula syntax")
        }
    }

    private fun validateCalcArgs(
        kind: CalcKind,
        args: List<String>,
        allowedVars: Set<String>
    ): ValidationResult {
        return when (kind) {
            CalcKind.DERIV, CalcKind.GRAD_OR_LAP -> {
                if (args.size != 1) {
                    ValidationResult(isValid = false, message = "Expected 1 expression")
                } else {
                    validateNormalizedFormula(args[0], allowedVars)
                }
            }
            CalcKind.INTEGRAL -> when (args.size) {
                1 -> validateNormalizedFormula(args[0], allowedVars)
                3 -> {
                    validateNormalizedFormula(args[0], allowedVars)
                        .takeIf { !it.isValid }
                        ?: validateNormalizedFormula(args[1], allowedVars).takeIf { !it.isValid }
                        ?: validateNormalizedFormula(args[2], allowedVars)
                }
                4 -> {
                    val v = args[1].trim()
                    if (!IDENTIFIER_REGEX.matches(v)) {
                        ValidationResult(isValid = false, message = "Invalid variable '$v'")
                    } else {
                        validateNormalizedFormula(args[0], allowedVars + v)
                            .takeIf { !it.isValid }
                            ?: validateNormalizedFormula(args[2], allowedVars).takeIf { !it.isValid }
                            ?: validateNormalizedFormula(args[3], allowedVars)
                    }
                }
                else -> ValidationResult(isValid = false, message = "Expected 1, 3, or 4 arguments")
            }
            CalcKind.SERIES -> when (args.size) {
                3 -> {
                    validateNormalizedFormula(args[0], allowedVars + "k")
                        .takeIf { !it.isValid }
                        ?: validateNormalizedFormula(args[1], allowedVars).takeIf { !it.isValid }
                        ?: validateNormalizedFormula(args[2], allowedVars)
                }
                4 -> {
                    val v = args[1].trim()
                    if (!IDENTIFIER_REGEX.matches(v)) {
                        ValidationResult(isValid = false, message = "Invalid index '$v'")
                    } else {
                        validateNormalizedFormula(args[0], allowedVars + v)
                            .takeIf { !it.isValid }
                            ?: validateNormalizedFormula(args[2], allowedVars).takeIf { !it.isValid }
                            ?: validateNormalizedFormula(args[3], allowedVars)
                    }
                }
                else -> ValidationResult(isValid = false, message = "Expected 3 or 4 arguments")
            }
            CalcKind.LIMIT -> when (args.size) {
                2 -> {
                    validateNormalizedFormula(args[0], allowedVars)
                        .takeIf { !it.isValid }
                        ?: validateNormalizedFormula(args[1], allowedVars)
                }
                3 -> {
                    val v = args[1].trim()
                    if (!IDENTIFIER_REGEX.matches(v)) {
                        ValidationResult(isValid = false, message = "Invalid variable '$v'")
                    } else {
                        validateNormalizedFormula(args[0], allowedVars + v)
                            .takeIf { !it.isValid }
                            ?: validateNormalizedFormula(args[2], allowedVars)
                    }
                }
                else -> ValidationResult(isValid = false, message = "Expected 2 or 3 arguments")
            }
        }
    }

    private fun matchCalcOpAt(s: String, idx: Int): Pair<CalcSpec, Int>? {
        for (spec in SYMBOL_CALC_OPS) {
            if (s.startsWith(spec.prefix, idx)) {
                return spec to (idx + spec.prefix.length - 1)
            }
        }
        val atBoundary = idx == 0 || (!s[idx - 1].isLetterOrDigit() && s[idx - 1] != '_')
        if (atBoundary) {
            for (spec in IDENT_CALC_OPS) {
                if (s.startsWith(spec.prefix, idx)) {
                    return spec to (idx + spec.prefix.length - 1)
                }
            }
        }
        return null
    }

    private fun findMatchingParen(s: String, openIdx: Int): Int {
        var depth = 0
        for (i in openIdx until s.length) {
            when (s[i]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0) return i
                }
            }
        }
        return -1
    }

    private fun splitTopLevelArgs(raw: String): List<String>? {
        if (raw.isBlank()) return null
        val args = mutableListOf<String>()
        var depth = 0
        var start = 0
        for (i in raw.indices) {
            when (raw[i]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth < 0) return null
                }
                ',' -> if (depth == 0) {
                    val arg = raw.substring(start, i).trim()
                    if (arg.isEmpty()) return null
                    args.add(arg)
                    start = i + 1
                }
            }
        }
        if (depth != 0) return null
        val tail = raw.substring(start).trim()
        if (tail.isEmpty()) return null
        args.add(tail)
        return args
    }

    private fun normalizeSymbols(raw: String): String {
        return raw
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", "pi")
            .replace("√(", "sqrt(")
            .replace("∛(", "cbrt(")
    }

    private fun hasTrailingLoneBackslash(input: String): Boolean {
        var end = input.length
        while (end > 0 && input[end - 1].isWhitespace()) end--
        var backslashes = 0
        var idx = end - 1
        while (idx >= 0 && input[idx] == '\\') {
            backslashes++
            idx--
        }
        return backslashes % 2 == 1
    }

    private fun countTexCommand(s: String, cmd: String): Int {
        var count = 0
        var idx = 0
        while (idx < s.length) {
            val found = s.indexOf(cmd, idx)
            if (found < 0) break
            val after = found + cmd.length
            if (after >= s.length || !s[after].isLetter()) {
                count++
            }
            idx = after
        }
        return count
    }

    private fun hasIncompleteFrac(s: String): Boolean {
        var idx = 0
        while (idx < s.length) {
            val found = s.indexOf("\\frac", idx)
            if (found < 0) break
            val after = found + "\\frac".length
            if (after < s.length && s[after].isLetter()) {
                idx = after
                continue
            }
            var pos = after
            while (pos < s.length && s[pos].isWhitespace()) pos++
            if (pos >= s.length || s[pos] != '{') return true
            val close1 = findMatchingBrace(s, pos)
            if (close1 < 0) return true
            pos = close1 + 1
            while (pos < s.length && s[pos].isWhitespace()) pos++
            if (pos >= s.length || s[pos] != '{') return true
            val close2 = findMatchingBrace(s, pos)
            if (close2 < 0) return true
            idx = close2 + 1
        }
        return false
    }

    private fun findMatchingBrace(s: String, openIdx: Int): Int {
        var depth = 0
        var i = openIdx
        while (i < s.length) {
            if (s[i] == '\\' && i + 1 < s.length && (s[i + 1] == '{' || s[i + 1] == '}')) {
                i += 2
                continue
            }
            when (s[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return i
                }
            }
            i++
        }
        return -1
    }
}
