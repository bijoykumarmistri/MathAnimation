package com.bkm.mathanimation

import com.bkm.mathanimation.engine.ExpressionToLatex
import com.bkm.mathanimation.engine.MathInputValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MathKeyboardEngineTest {

    @Test
    fun `convertFormulaToLatex handles nested functions fractions and powers`() {
        val result = ExpressionToLatex.convertFormulaToLatex("sin(sqrt(x^2 + y^2)) / (1 + x^2)")
        assertEquals(
            "\\frac{\\sin\\left(\\sqrt{x^{2} + y^{2}}\\right)}{1 + x^{2}}",
            result
        )
    }

    @Test
    fun `convertFormulaToLatex handles exponents abs exp and constants`() {
        assertEquals("x^{a + b}", ExpressionToLatex.convertFormulaToLatex("x^(a+b)"))
        assertEquals("\\left|x - 1\\right|", ExpressionToLatex.convertFormulaToLatex("abs(x - 1)"))
        assertEquals("e^{-x^{2}}", ExpressionToLatex.convertFormulaToLatex("exp(-x^2)"))
        assertEquals(
            "2 \\cdot \\pi \\cdot \\sin\\left(\\theta\\right)",
            ExpressionToLatex.convertFormulaToLatex("2 * pi * sin(theta)")
        )
    }

    @Test
    fun `convertFormulaToLatex maps greek symbols and trig hyperbolic functions`() {
        assertEquals(
            "\\alpha + \\beta + \\gamma + \\lambda + \\sigma + \\delta + \\mu + \\omega",
            ExpressionToLatex.convertFormulaToLatex("alpha + beta + gamma + lambda + sigma + delta + mu + omega")
        )
        assertEquals(
            "\\arcsin\\left(x\\right) + \\sinh\\left(y\\right) + \\ln\\left(t\\right) + \\log\\left(z\\right)",
            ExpressionToLatex.convertFormulaToLatex("asin(x) + sinh(y) + ln(t) + log(z)")
        )
    }

    @Test
    fun `convertFormulaToLatex handles incomplete typing gracefully`() {
        assertEquals("\\frac{1}{\\square}", ExpressionToLatex.convertFormulaToLatex("1 / "))
        assertEquals("\\sqrt{\\square}", ExpressionToLatex.convertFormulaToLatex("sqrt()"))
        assertEquals("x^{\\square}", ExpressionToLatex.convertFormulaToLatex("x^"))
        assertEquals("\\sin\\left(\\square\\right)", ExpressionToLatex.convertFormulaToLatex("sin("))
    }

    @Test
    fun `sanitizeLatexForLivePreview replaces empty slots closes braces and cleans param tags`() {
        assertEquals(
            "\\frac{\\square}{\\square}",
            ExpressionToLatex.sanitizeLatexForLivePreview("\\frac{}{}")
        )
        assertEquals(
            "\\frac{1}{2}",
            ExpressionToLatex.sanitizeLatexForLivePreview("\\frac{1}{2")
        )
        assertEquals(
            "\\frac{1}{\\square}",
            ExpressionToLatex.sanitizeLatexForLivePreview("\\frac{1")
        )
        assertEquals(
            "\\left|\\square\\right|",
            ExpressionToLatex.sanitizeLatexForLivePreview("\\left|\\right|")
        )
        assertEquals(
            "\\mathit{amp} + \\mathit{freq}",
            ExpressionToLatex.sanitizeLatexForLivePreview("{{amp:1}} + {{freq}}")
        )
        assertEquals(
            "\\{x\\} + e^{\\square}",
            ExpressionToLatex.sanitizeLatexForLivePreview("\\{x\\} + e^{")
        )
    }

    @Test
    fun `validateFormula checks empty parens trailing ops unknown symbols and valid vars`() {
        val empty = MathInputValidator.validateFormula("   ")
        assertFalse(empty.isValid)
        assertEquals("Enter a formula", empty.message)

        val unclosed = MathInputValidator.validateFormula("sin(x")
        assertFalse(unclosed.isValid)
        assertEquals("Close missing ')'", unclosed.message)

        val trailingPlus = MathInputValidator.validateFormula("x +")
        assertFalse(trailingPlus.isValid)
        assertEquals("Finish expression after '+'", trailingPlus.message)

        val unknown = MathInputValidator.validateFormula("x + unknownVar")
        assertFalse(unknown.isValid)
        assertTrue(unknown.message.startsWith("Unknown symbol"))
        assertFalse(unknown.message.contains("Exception"))

        val validWithZAndParam = MathInputValidator.validateFormula("sin(x) + y * z + amp", setOf("amp"))
        assertTrue(validWithZAndParam.isValid)
        assertEquals("Valid formula", validWithZAndParam.message)

        val validCalculus = MathInputValidator.validateFormula("d/dx(sin(x)) + ∑(sin(k*x)/k, k, 1, 5)")
        assertTrue(validCalculus.isValid)
    }

    @Test
    fun `validateLatex checks brace balance and incomplete commands`() {
        val empty = MathInputValidator.validateLatex("") { true }
        assertFalse(empty.isValid)

        val unclosedBrace = MathInputValidator.validateLatex("\\frac{1}{2") { true }
        assertFalse(unclosedBrace.isValid)
        assertEquals("Unclosed '{' brace", unclosedBrace.message)

        val extraBrace = MathInputValidator.validateLatex("\\frac{1}}{2}") { true }
        assertFalse(extraBrace.isValid)
        assertEquals("Extra '}' brace", extraBrace.message)

        val incompleteFrac = MathInputValidator.validateLatex("\\frac{1}") { true }
        assertFalse(incompleteFrac.isValid)
        assertEquals("Incomplete LaTeX command", incompleteFrac.message)

        val badCommand = MathInputValidator.validateLatex("\\notacommand") { false }
        assertFalse(badCommand.isValid)
        assertEquals("Incomplete LaTeX command", badCommand.message)

        val valid = MathInputValidator.validateLatex("\\frac{1}{2}") { true }
        assertTrue(valid.isValid)
        assertEquals("Valid equation", valid.message)
    }
}
