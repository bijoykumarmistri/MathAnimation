package com.bkm.mathanimation.engine

/**
 * Pure Kotlin utilities for converting `exp4j` / calculus formula strings to LaTeX
 * and sanitizing in-progress LaTeX strings for crash-free live keyboard previews.
 */
object ExpressionToLatex {

    private val PARAM_TAG_REGEX = Regex("""\{\{([a-zA-Z_][a-zA-Z0-9_]*)(?::[0-3])?\}\}""")

    private val GREEK_AND_CONSTANTS = mapOf(
        "pi" to "\\pi",
        "theta" to "\\theta",
        "omega" to "\\omega",
        "alpha" to "\\alpha",
        "beta" to "\\beta",
        "gamma" to "\\gamma",
        "lambda" to "\\lambda",
        "sigma" to "\\sigma",
        "delta" to "\\delta",
        "mu" to "\\mu",
        "phi" to "\\phi",
        "tau" to "\\tau",
        "rho" to "\\rho",
        "psi" to "\\psi",
        "eta" to "\\eta",
        "epsilon" to "\\epsilon",
        "infty" to "\\infty",
        "inf" to "\\infty"
    )

    private val STANDARD_TEX_FUNCTIONS = mapOf(
        "sin" to "\\sin",
        "cos" to "\\cos",
        "tan" to "\\tan",
        "csc" to "\\csc",
        "sec" to "\\sec",
        "cot" to "\\cot",
        "asin" to "\\arcsin",
        "acos" to "\\arccos",
        "atan" to "\\arctan",
        "sinh" to "\\sinh",
        "cosh" to "\\cosh",
        "tanh" to "\\tanh",
        "ln" to "\\ln",
        "log" to "\\log"
    )

    private val CALCULUS_SYMBOL_PREFIXES = listOf(
        "∫(" to CalcOp.INTEGRAL,
        "∂/∂x(" to CalcOp.DERIV_X,
        "∂/∂y(" to CalcOp.DERIV_Y,
        "∇²(" to CalcOp.LAPLACIAN,
        "∇(" to CalcOp.GRADIENT,
        "∑(" to CalcOp.SUM,
        "∏(" to CalcOp.PROD
    )

    private val CALCULUS_IDENT_PREFIXES = listOf(
        "d/dx(" to CalcOp.DERIV_X,
        "deriv(" to CalcOp.DERIV_X,
        "ddx(" to CalcOp.DERIV_X,
        "ddy(" to CalcOp.DERIV_Y,
        "grad(" to CalcOp.GRADIENT,
        "del(" to CalcOp.GRADIENT,
        "lap(" to CalcOp.LAPLACIAN,
        "int(" to CalcOp.INTEGRAL,
        "sum(" to CalcOp.SUM,
        "prod(" to CalcOp.PROD,
        "lim(" to CalcOp.LIMIT
    )

    private enum class CalcOp {
        INTEGRAL,
        DERIV_X,
        DERIV_Y,
        GRADIENT,
        LAPLACIAN,
        SUM,
        PROD,
        LIMIT
    }

    private sealed interface Node {
        data class Literal(val text: String) : Node
        data class Ident(val name: String) : Node
        data class Placeholder(val tex: String = "\\square") : Node
        data class Unary(val op: Char, val inner: Node) : Node
        data class Binary(val op: Char, val left: Node, val right: Node, val implicit: Boolean = false) : Node
        data class Group(val inner: Node) : Node
        data class Call(val name: String, val args: List<Node>) : Node
        data class Calculus(val op: CalcOp, val args: List<Node>) : Node
    }

    /**
     * Converts a formula expression string (e.g. `sin(sqrt(x^2 + y^2)) / (1 + x^2)`)
     * into mathematical LaTeX for crisp symbolic previewing.
     */
    fun convertFormulaToLatex(expr: String): String {
        val trimmed = expr.trim()
        if (trimmed.isEmpty()) return ""
        val normalized = normalizeFormulaSymbols(trimmed)
        val parser = FormulaParser(normalized)
        val ast = parser.parseExpression()
        return renderNode(ast)
    }

    /**
     * Produces a safe, renderable LaTeX copy for mid-typing states:
     * - Replaces `{{name:1}}` / `{{name}}` parameter tags with `\mathit{name}`
     * - Replaces empty `{}` / `()` slots with `\square`
     * - Auto-closes missing `}` or `)` and incomplete `\frac` / `\sqrt` / `^` / `\left`
     *   only on the returned preview string.
     */
    fun sanitizeLatexForLivePreview(rawLatex: String): String {
        val trimmed = rawLatex.trim()
        if (trimmed.isEmpty()) return ""

        // 1. Replace parameter placeholder tags {{name:N}} or {{name}} with clean math variables
        var s = PARAM_TAG_REGEX.replace(trimmed) { match ->
            "\\mathit{${match.groupValues[1]}}"
        }

        // 2. Strip trailing dangling single backslash (keep \\ line break)
        s = stripTrailingLoneBackslash(s)

        // 3. Fill empty slots so users see where their next token goes
        s = replaceEmptySlots(s)

        // 4. Complete trailing ^ or _ before balancing braces
        if (s.trimEnd().endsWith("^") || s.trimEnd().endsWith("_")) {
            s = "${s.trimEnd()}{\\square}"
        }

        // 5. Balance curly braces { } (ignoring escaped \{ and \}) and auto-close missing )
        s = balanceDelimitersForPreview(s)

        // 6. Re-fill any newly closed empty {} created during brace balancing (e.g. "\frac{")
        s = replaceEmptySlots(s)

        // 7. Patch incomplete \frac, \sqrt, \vec, and unclosed \left at preview time
        s = patchIncompleteTexCommands(s)

        return s
    }

    private fun normalizeFormulaSymbols(raw: String): String {
        return raw
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", "pi")
            .replace("√(", "sqrt(")
            .replace("∛(", "cbrt(")
    }

    private class FormulaParser(private val input: String) {
        private var pos = 0
        private val len = input.length

        fun parseExpression(): Node = parseAddSub()

        private fun skipSpaces() {
            while (pos < len && input[pos].isWhitespace()) pos++
        }

        private fun parseAddSub(): Node {
            var left = parseMulDiv()
            while (true) {
                skipSpaces()
                if (pos >= len) break
                val ch = input[pos]
                if (ch == '+' || ch == '-') {
                    pos++
                    skipSpaces()
                    val right = if (pos >= len || input[pos] == ')' || input[pos] == ',') {
                        Node.Placeholder()
                    } else {
                        parseMulDiv()
                    }
                    left = Node.Binary(ch, left, right)
                } else {
                    break
                }
            }
            return left
        }

        private fun parseMulDiv(): Node {
            var left = parseUnary()
            while (true) {
                skipSpaces()
                if (pos >= len) break
                val ch = input[pos]
                if (ch == '*' || ch == '/') {
                    pos++
                    skipSpaces()
                    val right = if (pos >= len || input[pos] == ')' || input[pos] == ',') {
                        Node.Placeholder()
                    } else {
                        parseUnary()
                    }
                    left = Node.Binary(ch, left, right)
                } else if (startsImplicitFactor()) {
                    val right = parseUnary()
                    left = Node.Binary('*', left, right, implicit = true)
                } else {
                    break
                }
            }
            return left
        }

        private fun startsImplicitFactor(): Boolean {
            if (pos >= len) return false
            val ch = input[pos]
            if (ch == '(') return true
            if (ch.isLetter() || ch == '_') return true
            return CALCULUS_SYMBOL_PREFIXES.any { input.startsWith(it.first, pos) }
        }

        private fun parseUnary(): Node {
            skipSpaces()
            if (pos < len && (input[pos] == '+' || input[pos] == '-')) {
                val op = input[pos]
                pos++
                skipSpaces()
                val inner = if (pos >= len || input[pos] == ')' || input[pos] == ',') {
                    Node.Placeholder()
                } else {
                    parseUnary()
                }
                return Node.Unary(op, inner)
            }
            return parsePower()
        }

        private fun parsePower(): Node {
            val base = parsePrimary()
            skipSpaces()
            if (pos < len && input[pos] == '^') {
                pos++
                skipSpaces()
                val exp = if (pos >= len || input[pos] == ')' || input[pos] == ',') {
                    Node.Placeholder()
                } else {
                    parseUnary()
                }
                return Node.Binary('^', base, exp)
            }
            return base
        }

        private fun parsePrimary(): Node {
            skipSpaces()
            if (pos >= len) return Node.Placeholder()

            val calcMatch = matchCalculusPrefix()
            if (calcMatch != null) {
                pos += calcMatch.first.length
                val args = parseArgList()
                return Node.Calculus(calcMatch.second, args)
            }

            val ch = input[pos]
            if (ch == '(') {
                pos++
                skipSpaces()
                if (pos < len && input[pos] == ')') {
                    pos++
                    return Node.Group(Node.Placeholder())
                }
                val inner = if (pos >= len) Node.Placeholder() else parseExpression()
                skipSpaces()
                if (pos < len && input[pos] == ')') pos++
                return Node.Group(inner)
            }

            if (ch.isDigit() || ch == '.') {
                val start = pos
                while (pos < len && (input[pos].isDigit() || input[pos] == '.')) {
                    pos++
                }
                // Scientific notation like 1e-3 or 2E5
                if (pos < len && (input[pos] == 'e' || input[pos] == 'E')) {
                    val save = pos
                    pos++
                    if (pos < len && (input[pos] == '+' || input[pos] == '-')) pos++
                    val expStart = pos
                    while (pos < len && input[pos].isDigit()) pos++
                    if (pos == expStart) {
                        pos = save
                    }
                }
                return Node.Literal(input.substring(start, pos))
            }

            if (ch.isLetter() || ch == '_') {
                val start = pos
                while (pos < len && (input[pos].isLetterOrDigit() || input[pos] == '_')) {
                    pos++
                }
                val name = input.substring(start, pos)
                skipSpaces()
                if (pos < len && input[pos] == '(') {
                    pos++
                    val args = parseArgList()
                    return Node.Call(name, args)
                }
                return Node.Ident(name)
            }

            // Fallback for unexpected characters during mid-typing
            pos++
            return Node.Literal(ch.toString())
        }

        private fun matchCalculusPrefix(): Pair<String, CalcOp>? {
            for (entry in CALCULUS_SYMBOL_PREFIXES) {
                if (input.startsWith(entry.first, pos)) return entry
            }
            val atBoundary = pos == 0 || (!input[pos - 1].isLetterOrDigit() && input[pos - 1] != '_')
            if (atBoundary) {
                for (entry in CALCULUS_IDENT_PREFIXES) {
                    if (input.startsWith(entry.first, pos)) return entry
                }
            }
            return null
        }

        private fun parseArgList(): List<Node> {
            val args = mutableListOf<Node>()
            skipSpaces()
            if (pos >= len) {
                args.add(Node.Placeholder())
                return args
            }
            if (input[pos] == ')') {
                pos++
                args.add(Node.Placeholder())
                return args
            }
            while (true) {
                skipSpaces()
                if (pos < len && (input[pos] == ',' || input[pos] == ')')) {
                    args.add(Node.Placeholder())
                } else {
                    args.add(parseExpression())
                }
                skipSpaces()
                if (pos < len && input[pos] == ',') {
                    pos++
                    skipSpaces()
                    if (pos >= len || input[pos] == ')') {
                        args.add(Node.Placeholder())
                        if (pos < len && input[pos] == ')') pos++
                        break
                    }
                } else {
                    if (pos < len && input[pos] == ')') pos++
                    break
                }
            }
            return args
        }
    }

    private fun unwrapGroup(node: Node): Node {
        var cur = node
        while (cur is Node.Group) {
            cur = cur.inner
        }
        return cur
    }

    private fun renderNode(node: Node): String {
        return when (node) {
            is Node.Literal -> node.text
            is Node.Placeholder -> node.tex
            is Node.Ident -> {
                val lower = node.name.lowercase()
                GREEK_AND_CONSTANTS[lower]
                    ?: if (node.name.length == 1) node.name else "\\mathit{${node.name}}"
            }
            is Node.Unary -> {
                val innerStr = renderNode(node.inner)
                if (node.op == '+') innerStr else "-$innerStr"
            }
            is Node.Group -> "\\left(${renderNode(node.inner)}\\right)"
            is Node.Binary -> when (node.op) {
                '+' -> "${renderNode(node.left)} + ${renderNode(node.right)}"
                '-' -> "${renderNode(node.left)} - ${renderNode(node.right)}"
                '*' -> if (node.implicit) {
                    "${renderNode(node.left)}${renderNode(node.right)}"
                } else {
                    "${renderNode(node.left)} \\cdot ${renderNode(node.right)}"
                }
                '/' -> {
                    val num = renderNode(unwrapGroup(node.left))
                    val den = renderNode(unwrapGroup(node.right))
                    "\\frac{$num}{$den}"
                }
                '^' -> {
                    val base = renderNode(node.left)
                    val exp = renderNode(unwrapGroup(node.right))
                    "$base^{$exp}"
                }
                else -> "${renderNode(node.left)} ${node.op} ${renderNode(node.right)}"
            }
            is Node.Call -> renderFunctionCall(node.name, node.args)
            is Node.Calculus -> renderCalculusOp(node.op, node.args)
        }
    }

    private fun renderFunctionCall(name: String, args: List<Node>): String {
        val lower = name.lowercase()
        val firstRaw = args.firstOrNull() ?: Node.Placeholder()
        val firstUnwrapped = renderNode(unwrapGroup(firstRaw))

        return when (lower) {
            "sqrt" -> "\\sqrt{$firstUnwrapped}"
            "cbrt" -> "\\sqrt[3]{$firstUnwrapped}"
            "abs" -> "\\left|$firstUnwrapped\\right|"
            "exp" -> "e^{$firstUnwrapped}"
            "log10" -> "\\log_{10}\\left($firstUnwrapped\\right)"
            "log2" -> "\\log_{2}\\left($firstUnwrapped\\right)"
            "floor" -> "\\lfloor $firstUnwrapped \\rfloor"
            "ceil" -> "\\lceil $firstUnwrapped \\rceil"
            "signum", "sign" -> "\\mathrm{sgn}\\left($firstUnwrapped\\right)"
            else -> {
                val texFn = STANDARD_TEX_FUNCTIONS[lower] ?: "\\mathrm{$name}"
                val joinedArgs = args.joinToString(", ") { renderNode(unwrapGroup(it)) }
                "$texFn\\left($joinedArgs\\right)"
            }
        }
    }

    private fun renderCalculusOp(op: CalcOp, args: List<Node>): String {
        val arg0 = renderNode(unwrapGroup(args.getOrNull(0) ?: Node.Placeholder()))
        return when (op) {
            CalcOp.DERIV_X -> "\\frac{d}{dx}\\left($arg0\\right)"
            CalcOp.DERIV_Y -> "\\frac{\\partial}{\\partial y}\\left($arg0\\right)"
            CalcOp.GRADIENT -> "\\nabla\\left($arg0\\right)"
            CalcOp.LAPLACIAN -> "\\nabla^{2}\\left($arg0\\right)"
            CalcOp.INTEGRAL -> when (args.size) {
                3 -> {
                    val a = renderNode(unwrapGroup(args[1]))
                    val b = renderNode(unwrapGroup(args[2]))
                    "\\int_{$a}^{$b} $arg0\\,dx"
                }
                4 -> {
                    val v = renderNode(unwrapGroup(args[1]))
                    val a = renderNode(unwrapGroup(args[2]))
                    val b = renderNode(unwrapGroup(args[3]))
                    "\\int_{$a}^{$b} $arg0\\,d$v"
                }
                else -> "\\int $arg0\\,dx"
            }
            CalcOp.SUM, CalcOp.PROD -> {
                val sym = if (op == CalcOp.PROD) "\\prod" else "\\sum"
                when (args.size) {
                    3 -> {
                        val a = renderNode(unwrapGroup(args[1]))
                        val b = renderNode(unwrapGroup(args[2]))
                        "${sym}_{k=$a}^{$b} $arg0"
                    }
                    4 -> {
                        val v = renderNode(unwrapGroup(args[1]))
                        val a = renderNode(unwrapGroup(args[2]))
                        val b = renderNode(unwrapGroup(args[3]))
                        "${sym}_{$v=$a}^{$b} $arg0"
                    }
                    else -> "$sym $arg0"
                }
            }
            CalcOp.LIMIT -> when (args.size) {
                2 -> {
                    val target = renderNode(unwrapGroup(args[1]))
                    "\\lim_{x \\to $target} $arg0"
                }
                3 -> {
                    val v = renderNode(unwrapGroup(args[1]))
                    val target = renderNode(unwrapGroup(args[2]))
                    "\\lim_{$v \\to $target} $arg0"
                }
                else -> "\\lim $arg0"
            }
        }
    }

    private fun stripTrailingLoneBackslash(input: String): String {
        var end = input.length
        while (end > 0 && input[end - 1].isWhitespace()) end--
        var backslashes = 0
        var idx = end - 1
        while (idx >= 0 && input[idx] == '\\') {
            backslashes++
            idx--
        }
        return if (backslashes % 2 == 1) {
            input.substring(0, end - 1)
        } else {
            input
        }
    }

    private fun replaceEmptySlots(input: String): String {
        val out = StringBuilder(input.length + 16)
        var i = 0
        val n = input.length
        while (i < n) {
            // Skip escaped \{ or \}
            if (input[i] == '\\' && i + 1 < n && (input[i + 1] == '{' || input[i + 1] == '}')) {
                out.append(input[i]).append(input[i + 1])
                i += 2
                continue
            }
            if (input.startsWith("\\left|\\right|", i)) {
                out.append("\\left|\\square\\right|")
                i += "\\left|\\right|".length
                continue
            }
            if (input[i] == '{' && i + 1 < n && input[i + 1] == '}') {
                out.append("{\\square}")
                i += 2
                continue
            }
            if (input[i] == '(' && i + 1 < n && input[i + 1] == ')') {
                out.append("(\\square)")
                i += 2
                continue
            }
            out.append(input[i])
            i++
        }
        return out.toString()
    }

    private fun balanceDelimitersForPreview(input: String): String {
        val out = StringBuilder(input.length + 8)
        var braceDepth = 0
        var parenDepth = 0
        var i = 0
        val n = input.length

        while (i < n) {
            val ch = input[i]
            if (ch == '\\' && i + 1 < n && (input[i + 1] == '{' || input[i + 1] == '}')) {
                out.append(ch).append(input[i + 1])
                i += 2
                continue
            }
            if (input.startsWith("\\left(", i)) {
                out.append("\\left(")
                i += "\\left(".length
                continue
            }
            if (input.startsWith("\\right)", i)) {
                out.append("\\right)")
                i += "\\right)".length
                continue
            }
            when (ch) {
                '{' -> {
                    braceDepth++
                    out.append(ch)
                }
                '}' -> {
                    if (braceDepth > 0) {
                        braceDepth--
                        out.append(ch)
                    }
                }
                '(' -> {
                    parenDepth++
                    out.append(ch)
                }
                ')' -> {
                    if (parenDepth > 0) {
                        parenDepth--
                        out.append(ch)
                    }
                }
                else -> out.append(ch)
            }
            i++
        }

        repeat(parenDepth) { out.append(')') }
        repeat(braceDepth) { out.append('}') }
        return out.toString()
    }

    private fun patchIncompleteTexCommands(input: String): String {
        var s = input

        // Patch trailing \frac{a} missing its second argument, or bare trailing \frac
        val trimmedEnd = s.trimEnd()
        if (trimmedEnd.endsWith("\\frac")) {
            s = "$trimmedEnd{\\square}{\\square}"
        } else {
            val lastFracIdx = s.lastIndexOf("\\frac")
            if (lastFracIdx >= 0) {
                var idx = lastFracIdx + "\\frac".length
                while (idx < s.length && s[idx].isWhitespace()) idx++
                if (idx < s.length && s[idx] == '{') {
                    val close1 = findMatchingBrace(s, idx)
                    if (close1 > idx) {
                        var nextIdx = close1 + 1
                        while (nextIdx < s.length && s[nextIdx].isWhitespace()) nextIdx++
                        if (nextIdx >= s.length) {
                            s = "$s{\\square}"
                        } else if (s[nextIdx] != '{') {
                            // Insert {\square} if user stopped after \frac{a}
                            s = "${s.substring(0, close1 + 1)}{\\square}${s.substring(close1 + 1)}"
                        }
                    }
                } else if (idx >= s.length) {
                    s = "$s{\\square}{\\square}"
                }
            }
        }

        // Patch trailing \sqrt or \vec missing argument
        val trimmedAfterFrac = s.trimEnd()
        if (trimmedAfterFrac.endsWith("\\sqrt") || trimmedAfterFrac.endsWith("\\vec")) {
            s = "$trimmedAfterFrac{\\square}"
        }

        // Balance \left ... \right
        val leftCount = countTexCommand(s, "\\left")
        val rightCount = countTexCommand(s, "\\right")
        if (leftCount > rightCount) {
            val sb = StringBuilder(s)
            repeat(leftCount - rightCount) {
                sb.append("\\right.")
            }
            s = sb.toString()
        }

        return s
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
}
