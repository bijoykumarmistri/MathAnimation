package com.bkm.mathanimation.engine

import net.objecthunter.exp4j.Expression
import net.objecthunter.exp4j.ExpressionBuilder
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Compiles and caches exp4j expressions with variables ("x", "y", "t", custom parameters)
 * as well as functional calculus/vector operators:
 * - Definite / indefinite integrals: ∫(expr), ∫(expr, a, b), ∫(expr, var, a, b), int(...)
 * - Derivatives: d/dx(expr), ∂/∂x(expr), ∂/∂y(expr), ddx(expr), ddy(expr), deriv(expr)
 * - Del / Gradient & Laplacian: ∇(expr), grad(expr), del(expr), ∇²(expr), lap(expr)
 * - Series & Limits: ∑(expr, a, b), ∑(expr, k, a, b), ∏(...), lim(expr, x0)
 *
 * Invalid expressions are safely cached as null so typing partial formulas never crashes rendering.
 */
class ExpressionCache(private val maxEntries: Int = 160) {

    private enum class OpKind {
        INTEGRAL,
        DERIV_X,
        DERIV_Y,
        GRADIENT,
        LAPLACIAN,
        SUM,
        PROD,
        LIMIT
    }

    private sealed interface OpNode {
        data class Integral(
            val body: CompiledPlan,
            val varName: String,
            val lower: CompiledPlan?,
            val upper: CompiledPlan?
        ) : OpNode

        data class Deriv(
            val body: CompiledPlan,
            val wrtY: Boolean
        ) : OpNode

        data class Gradient(val body: CompiledPlan) : OpNode
        data class Laplacian(val body: CompiledPlan) : OpNode

        data class Series(
            val isProduct: Boolean,
            val body: CompiledPlan,
            val varName: String,
            val lower: CompiledPlan,
            val upper: CompiledPlan
        ) : OpNode

        data class Limit(
            val body: CompiledPlan,
            val varName: String,
            val target: CompiledPlan
        ) : OpNode
    }

    private data class CompiledPlan(
        val expression: Expression,
        val ops: List<OpNode>
    )

    private data class ExprKey(val expression: String, val sortedVars: List<String>)
    private class CachedEntry(val plan: CompiledPlan?)

    private val cache = object : LinkedHashMap<ExprKey, CachedEntry>(maxEntries, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<ExprKey, CachedEntry>?): Boolean {
            return size > maxEntries
        }
    }
    private val evalLock = Any()

    fun evaluate(
        rawExpression: String,
        x: Double = 0.0,
        t: Double = 0.0,
        params: Map<String, Double> = emptyMap()
    ): Double? = evaluate(rawExpression, x = x, y = 0.0, t = t, params = params)

    fun evaluate(
        rawExpression: String,
        x: Double,
        y: Double,
        t: Double,
        params: Map<String, Double> = emptyMap()
    ): Double? {
        val plan = getCompiledPlan(rawExpression, params.keys) ?: return null
        return synchronized(evalLock) {
            evalPlan(plan, x, y, t, params, u = 0.0)
        }
    }

    fun evaluateParametric(
        rawExpression: String,
        u: Double,
        t: Double = 0.0,
        params: Map<String, Double> = emptyMap()
    ): Double? {
        val plan = getCompiledPlan(rawExpression, params.keys) ?: return null
        return synchronized(evalLock) {
            evalPlan(plan, x = 0.0, y = 0.0, t = t, params = params, u = u)
        }
    }

    fun isValid(rawExpression: String, paramNames: Set<String> = emptySet()): Boolean =
        getCompiledPlan(rawExpression, paramNames) != null

    fun clear() = synchronized(evalLock) { cache.clear() }

    private fun evalPlan(
        plan: CompiledPlan,
        x: Double,
        y: Double,
        t: Double,
        params: Map<String, Double>,
        u: Double = 0.0
    ): Double? {
        val opValues = if (plan.ops.isEmpty()) {
            EMPTY_DOUBLE_ARRAY
        } else {
            DoubleArray(plan.ops.size).also { arr ->
                for (i in plan.ops.indices) {
                    val v = evalOp(plan.ops[i], x, y, t, params, u) ?: return null
                    if (!v.isFinite()) return null
                    arr[i] = v
                }
            }
        }

        return try {
            val expr = plan.expression
            for ((name, value) in params) {
                expr.setVariable(name, value)
            }
            expr.setVariable("x", x)
            expr.setVariable("y", y)
            expr.setVariable("t", t)
            expr.setVariable("u", u)
            for (i in opValues.indices) {
                expr.setVariable("__op$i", opValues[i])
            }
            val result = expr.evaluate()
            if (result.isNaN() || result.isInfinite()) null else result
        } catch (_: Throwable) {
            null
        }
    }

    private fun evalOp(
        node: OpNode,
        x: Double,
        y: Double,
        t: Double,
        params: Map<String, Double>,
        u: Double
    ): Double? {
        return when (node) {
            is OpNode.Deriv -> {
                val h = 1e-4
                if (!node.wrtY) {
                    val fp = evalPlan(node.body, x + h, y, t, params, u) ?: return null
                    val fm = evalPlan(node.body, x - h, y, t, params, u) ?: return null
                    (fp - fm) / (2.0 * h)
                } else {
                    val fp = evalPlan(node.body, x, y + h, t, params, u) ?: return null
                    val fm = evalPlan(node.body, x, y - h, t, params, u) ?: return null
                    (fp - fm) / (2.0 * h)
                }
            }

            is OpNode.Gradient -> {
                val h = 1e-4
                val fxPlus = evalPlan(node.body, x + h, y, t, params, u) ?: return null
                val fxMinus = evalPlan(node.body, x - h, y, t, params, u) ?: return null
                val fyPlus = evalPlan(node.body, x, y + h, t, params, u) ?: return null
                val fyMinus = evalPlan(node.body, x, y - h, t, params, u) ?: return null
                val dfdx = (fxPlus - fxMinus) / (2.0 * h)
                val dfdy = (fyPlus - fyMinus) / (2.0 * h)
                hypot(dfdx, dfdy)
            }

            is OpNode.Laplacian -> {
                val h = 1e-3
                val f0 = evalPlan(node.body, x, y, t, params, u) ?: return null
                val fxp = evalPlan(node.body, x + h, y, t, params, u) ?: return null
                val fxm = evalPlan(node.body, x - h, y, t, params, u) ?: return null
                val fyp = evalPlan(node.body, x, y + h, t, params, u) ?: return null
                val fym = evalPlan(node.body, x, y - h, t, params, u) ?: return null
                val d2x = (fxp - 2.0 * f0 + fxm) / (h * h)
                val d2y = (fyp - 2.0 * f0 + fym) / (h * h)
                d2x + d2y
            }

            is OpNode.Integral -> {
                val a = if (node.lower != null) evalPlan(node.lower, x, y, t, params, u) ?: return null else 0.0
                val b = if (node.upper != null) evalPlan(node.upper, x, y, t, params, u) ?: return null else x
                if (!a.isFinite() || !b.isFinite()) return null
                val span = b - a
                if (abs(span) <= 1e-12) return 0.0

                val subIntervals = 24
                val step = span / subIntervals
                var sum = 0.0
                for (i in 0..subIntervals) {
                    val sampleU = a + i * step
                    val weight = when {
                        i == 0 || i == subIntervals -> 1.0
                        i % 2 == 1 -> 4.0
                        else -> 2.0
                    }
                    val sample = evalWithVar(node.body, node.varName, sampleU, x, y, t, params, u) ?: return null
                    sum += weight * sample
                }
                sum * (step / 3.0)
            }

            is OpNode.Series -> {
                val aVal = evalPlan(node.lower, x, y, t, params, u) ?: return null
                val bVal = evalPlan(node.upper, x, y, t, params, u) ?: return null
                if (!aVal.isFinite() || !bVal.isFinite()) return null
                val start = aVal.roundToInt()
                val end = min(bVal.roundToInt(), start + 199)
                if (end < start) return if (node.isProduct) 1.0 else 0.0

                val localParams = HashMap<String, Double>(params.size + 1).apply { putAll(params) }
                var acc = if (node.isProduct) 1.0 else 0.0
                for (k in start..end) {
                    val term = evalWithVar(node.body, node.varName, k.toDouble(), x, y, t, localParams, u) ?: return null
                    if (!term.isFinite()) return null
                    if (node.isProduct) acc *= term else acc += term
                }
                acc
            }

            is OpNode.Limit -> {
                val x0 = evalPlan(node.target, x, y, t, params, u) ?: return null
                if (!x0.isFinite()) return null
                val delta = 1e-5
                val left = evalWithVar(node.body, node.varName, x0 - delta, x, y, t, params, u)
                val right = evalWithVar(node.body, node.varName, x0 + delta, x, y, t, params, u)
                when {
                    left != null && right != null -> 0.5 * (left + right)
                    left != null -> left
                    right != null -> right
                    else -> null
                }
            }
        }
    }

    private fun evalWithVar(
        plan: CompiledPlan,
        varName: String,
        value: Double,
        x: Double,
        y: Double,
        t: Double,
        params: Map<String, Double>,
        u: Double
    ): Double? {
        return when (varName) {
            "x" -> evalPlan(plan, value, y, t, params, u)
            "y" -> evalPlan(plan, x, value, t, params, u)
            "t" -> evalPlan(plan, x, y, value, params, u)
            "u" -> evalPlan(plan, x, y, t, params, value)
            else -> {
                val map = if (params is HashMap) params else HashMap(params)
                val prev = map[varName]
                map[varName] = value
                val res = evalPlan(plan, x, y, t, map, u)
                if (prev != null) map[varName] = prev else map.remove(varName)
                res
            }
        }
    }

    private fun getCompiledPlan(rawExpression: String, paramNames: Set<String>): CompiledPlan? {
        val trimmed = rawExpression.trim()
        if (trimmed.isEmpty()) return null

        val sortedVars = (paramNames + "x" + "y" + "t" + "u").sorted()
        val key = ExprKey(trimmed, sortedVars)

        synchronized(evalLock) {
            cache[key]?.let { return it.plan }
            val compiled = compilePlan(trimmed, paramNames)
            cache[key] = CachedEntry(compiled)
            return compiled
        }
    }

    private fun compilePlan(rawExpression: String, paramNames: Set<String>): CompiledPlan? {
        val normalized = normalizeSymbols(rawExpression.trim())
        if (normalized.isEmpty()) return null

        val ops = mutableListOf<OpNode>()
        val rewritten = StringBuilder(normalized.length)
        var i = 0
        val n = normalized.length

        while (i < n) {
            val match = matchOperatorAt(normalized, i)
            if (match != null) {
                val openIdx = match.openParenIndex
                val closeIdx = findMatchingParen(normalized, openIdx)
                if (closeIdx < 0) return null

                val innerRaw = normalized.substring(openIdx + 1, closeIdx)
                val args = splitTopLevelArgs(innerRaw) ?: return null
                val opNode = buildOpNode(match.kind, args, paramNames) ?: return null

                val opVar = "__op${ops.size}"
                ops.add(opNode)
                rewritten.append(opVar)
                i = closeIdx + 1
            } else {
                rewritten.append(normalized[i])
                i++
            }
        }

        val allVars = HashSet<String>(paramNames.size + 4 + ops.size).apply {
            addAll(paramNames)
            add("x")
            add("y")
            add("t")
            add("u")
            for (idx in ops.indices) {
                add("__op$idx")
            }
        }

        val expr = try {
            ExpressionBuilder(rewritten.toString())
                .variables(allVars)
                .build()
        } catch (_: Throwable) {
            return null
        }

        return CompiledPlan(expression = expr, ops = ops)
    }

    private fun buildOpNode(
        kind: OpKind,
        args: List<String>,
        paramNames: Set<String>
    ): OpNode? {
        return when (kind) {
            OpKind.DERIV_X, OpKind.DERIV_Y -> {
                if (args.size != 1) return null
                val body = compilePlan(args[0], paramNames) ?: return null
                OpNode.Deriv(body = body, wrtY = kind == OpKind.DERIV_Y)
            }

            OpKind.GRADIENT -> {
                if (args.size != 1) return null
                val body = compilePlan(args[0], paramNames) ?: return null
                OpNode.Gradient(body = body)
            }

            OpKind.LAPLACIAN -> {
                if (args.size != 1) return null
                val body = compilePlan(args[0], paramNames) ?: return null
                OpNode.Laplacian(body = body)
            }

            OpKind.INTEGRAL -> when (args.size) {
                1 -> {
                    val body = compilePlan(args[0], paramNames) ?: return null
                    OpNode.Integral(body = body, varName = "x", lower = null, upper = null)
                }
                3 -> {
                    val body = compilePlan(args[0], paramNames) ?: return null
                    val lower = compilePlan(args[1], paramNames) ?: return null
                    val upper = compilePlan(args[2], paramNames) ?: return null
                    OpNode.Integral(body = body, varName = "x", lower = lower, upper = upper)
                }
                4 -> {
                    val varName = args[1].trim()
                    if (!IDENTIFIER_REGEX.matches(varName)) return null
                    val body = compilePlan(args[0], paramNames + varName) ?: return null
                    val lower = compilePlan(args[2], paramNames) ?: return null
                    val upper = compilePlan(args[3], paramNames) ?: return null
                    OpNode.Integral(body = body, varName = varName, lower = lower, upper = upper)
                }
                else -> null
            }

            OpKind.SUM, OpKind.PROD -> when (args.size) {
                3 -> {
                    val body = compilePlan(args[0], paramNames + "k") ?: return null
                    val lower = compilePlan(args[1], paramNames) ?: return null
                    val upper = compilePlan(args[2], paramNames) ?: return null
                    OpNode.Series(
                        isProduct = kind == OpKind.PROD,
                        body = body,
                        varName = "k",
                        lower = lower,
                        upper = upper
                    )
                }
                4 -> {
                    val varName = args[1].trim()
                    if (!IDENTIFIER_REGEX.matches(varName)) return null
                    val body = compilePlan(args[0], paramNames + varName) ?: return null
                    val lower = compilePlan(args[2], paramNames) ?: return null
                    val upper = compilePlan(args[3], paramNames) ?: return null
                    OpNode.Series(
                        isProduct = kind == OpKind.PROD,
                        body = body,
                        varName = varName,
                        lower = lower,
                        upper = upper
                    )
                }
                else -> null
            }

            OpKind.LIMIT -> when (args.size) {
                2 -> {
                    val body = compilePlan(args[0], paramNames) ?: return null
                    val target = compilePlan(args[1], paramNames) ?: return null
                    OpNode.Limit(body = body, varName = "x", target = target)
                }
                3 -> {
                    val varName = args[1].trim()
                    if (!IDENTIFIER_REGEX.matches(varName)) return null
                    val body = compilePlan(args[0], paramNames + varName) ?: return null
                    val target = compilePlan(args[2], paramNames) ?: return null
                    OpNode.Limit(body = body, varName = varName, target = target)
                }
                else -> null
            }
        }
    }

    private data class OpMatch(val kind: OpKind, val openParenIndex: Int)

    private fun matchOperatorAt(s: String, idx: Int): OpMatch? {
        for (spec in SYMBOL_OPS) {
            if (s.startsWith(spec.prefix, idx)) {
                return OpMatch(spec.kind, idx + spec.prefix.length - 1)
            }
        }
        val atBoundary = idx == 0 || (!s[idx - 1].isLetterOrDigit() && s[idx - 1] != '_')
        if (atBoundary) {
            for (spec in IDENT_OPS) {
                if (s.startsWith(spec.prefix, idx)) {
                    return OpMatch(spec.kind, idx + spec.prefix.length - 1)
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
        if (raw.none { it == '×' || it == '÷' || it == '−' || it == 'π' || it == '√' || it == '∛' }) {
            return raw
        }
        return raw
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", "pi")
            .replace("√(", "sqrt(")
            .replace("∛(", "cbrt(")
    }

    private data class OpSpec(val prefix: String, val kind: OpKind)

    private companion object {
        val EMPTY_DOUBLE_ARRAY = DoubleArray(0)
        val IDENTIFIER_REGEX = Regex("^[a-zA-Z_][a-zA-Z0-9_]*$")

        val SYMBOL_OPS = listOf(
            OpSpec("∫(", OpKind.INTEGRAL),
            OpSpec("∂/∂x(", OpKind.DERIV_X),
            OpSpec("∂/∂y(", OpKind.DERIV_Y),
            OpSpec("∇²(", OpKind.LAPLACIAN),
            OpSpec("∇(", OpKind.GRADIENT),
            OpSpec("∑(", OpKind.SUM),
            OpSpec("∏(", OpKind.PROD)
        )

        val IDENT_OPS = listOf(
            OpSpec("d/dx(", OpKind.DERIV_X),
            OpSpec("deriv(", OpKind.DERIV_X),
            OpSpec("ddx(", OpKind.DERIV_X),
            OpSpec("ddy(", OpKind.DERIV_Y),
            OpSpec("grad(", OpKind.GRADIENT),
            OpSpec("del(", OpKind.GRADIENT),
            OpSpec("lap(", OpKind.LAPLACIAN),
            OpSpec("int(", OpKind.INTEGRAL),
            OpSpec("sum(", OpKind.SUM),
            OpSpec("prod(", OpKind.PROD),
            OpSpec("lim(", OpKind.LIMIT)
        )
    }
}
