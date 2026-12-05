package com.bkm.mathanimation.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.KeyboardTab
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bkm.mathanimation.engine.ExpressionToLatex
import com.bkm.mathanimation.engine.LatexBitmapCache
import com.bkm.mathanimation.engine.MathInputValidator
import com.bkm.mathanimation.engine.ParameterEngine
import com.bkm.mathanimation.model.MathParameter
import com.bkm.mathanimation.ui.components.StudioHairlineDivider
import com.bkm.mathanimation.ui.components.StudioSegmentedToggle
import com.bkm.mathanimation.ui.theme.AccentGold
import com.bkm.mathanimation.ui.theme.StudioTheme
import com.bkm.mathanimation.ui.theme.studioSurface
import com.bkm.mathanimation.ui.theme.studioSurfaceHigh
import com.bkm.mathanimation.ui.theme.studioSurfaceLow

enum class MathInputMode {
    LATEX,
    FORMULA
}

private enum class MathKeyTab(val label: String) {
    BASIC("123"),
    FUNCTIONS("f(x)"),
    CALCULUS("∫ α θ"),
    TEMPLATES("★")
}

private data class KeySpec(
    val display: String,
    val snippet: String,
    val accent: Boolean = false
)

private data class FormulaPreset(
    val title: String,
    val code: String
)

@Composable
fun MathKeyboardDialog(
    title: String,
    initialValue: String,
    mode: MathInputMode,
    parameters: List<MathParameter>,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var fieldValue by remember(initialValue) {
        mutableStateOf(
            TextFieldValue(
                text = initialValue,
                selection = TextRange(initialValue.length)
            )
        )
    }
    var activeTab by remember { mutableStateOf(MathKeyTab.BASIC) }
    var useSystemKeyboard by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val cs = MaterialTheme.colorScheme

    val latexCache = remember { LatexBitmapCache(maxSizeKb = 4 * 1024) }

    DisposableEffect(latexCache) {
        onDispose { latexCache.clear() }
    }

    LaunchedEffect(useSystemKeyboard) {
        if (useSystemKeyboard) {
            kotlinx.coroutines.delay(40L)
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
        } else {
            keyboardController?.hide()
        }
    }

    val paramNames = remember(parameters) { parameters.map { it.name }.toSet() }
    val paramPreviewValues = remember(parameters) {
        ParameterEngine.evaluateParameters(parameters, 0f)
    }

    val validation = remember(fieldValue.text, mode, paramNames) {
        if (mode == MathInputMode.FORMULA) {
            MathInputValidator.validateFormula(fieldValue.text, paramNames)
        } else {
            MathInputValidator.validateLatex(fieldValue.text)
        }
    }

    val previewLatex = remember(fieldValue.text, mode, paramPreviewValues) {
        if (fieldValue.text.isBlank()) {
            ""
        } else if (mode == MathInputMode.LATEX) {
            val substituted = ParameterEngine.substituteLatexParameters(fieldValue.text, paramPreviewValues)
            ExpressionToLatex.sanitizeLatexForLivePreview(substituted)
        } else {
            val converted = ExpressionToLatex.convertFormulaToLatex(fieldValue.text)
            ExpressionToLatex.sanitizeLatexForLivePreview(converted)
        }
    }

    val currentBitmap = remember(previewLatex) {
        if (previewLatex.isNotBlank()) {
            latexCache.getOrRenderOrNull(previewLatex, 56f, 0xFFFFFFFF.toInt())?.asImageBitmap()
        } else {
            null
        }
    }

    var lastValidBitmap by remember(mode) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(fieldValue.text, currentBitmap) {
        if (fieldValue.text.isBlank()) {
            lastValidBitmap = null
        } else if (currentBitmap != null) {
            lastValidBitmap = currentBitmap
        }
    }

    val displayBitmap = currentBitmap ?: if (fieldValue.text.isNotBlank()) lastValidBitmap else null
    val previewAlpha = if (currentBitmap != null) 1f else 0.45f
    val canConfirm = fieldValue.text.isNotBlank() && (mode != MathInputMode.FORMULA || validation.isValid)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = cs.studioSurface,
                border = BorderStroke(0.5.dp, cs.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 0. TOP ACTION HEADER (Title + ABC/Math + Cancel + Done)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            color = cs.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        Surface(
                            onClick = { useSystemKeyboard = !useSystemKeyboard },
                            shape = CircleShape,
                            color = if (useSystemKeyboard) cs.primaryContainer else cs.studioSurfaceHigh,
                            border = BorderStroke(
                                0.5.dp,
                                if (useSystemKeyboard) cs.primary else cs.outlineVariant
                            ),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Keyboard,
                                    contentDescription = "Toggle System Keyboard",
                                    tint = if (useSystemKeyboard) cs.onPrimaryContainer else cs.onSurface,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (useSystemKeyboard) "Math" else "ABC",
                                    color = if (useSystemKeyboard) cs.onPrimaryContainer else cs.onSurface,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        TextButton(
                            onClick = onDismiss,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("Cancel", color = cs.onSurfaceVariant, fontSize = 12.sp)
                        }

                        Button(
                            onClick = {
                                if (canConfirm) {
                                    onConfirm(fieldValue.text)
                                    onDismiss()
                                }
                            },
                            enabled = canConfirm,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary,
                                disabledContainerColor = cs.studioSurfaceHigh,
                                disabledContentColor = cs.onSurfaceVariant.copy(alpha = 0.4f)
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("Done", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    // 1. SYMBOLIC PREVIEW STAGE (Pure dark canvas for crisp white LaTeX)
                    val previewBorderColor = when {
                        fieldValue.text.isBlank() -> cs.outlineVariant
                        validation.isValid -> StudioTheme.AccentGreen.copy(alpha = 0.65f)
                        else -> AccentGold.copy(alpha = 0.7f)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF09090D))
                            .border(1.dp, previewBorderColor, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (displayBitmap != null) {
                            Image(
                                bitmap = displayBitmap,
                                contentDescription = "Live equation preview",
                                contentScale = ContentScale.Fit,
                                alpha = previewAlpha,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        } else {
                            Text(
                                text = if (mode == MathInputMode.LATEX) {
                                    "Tap keys below to build equation"
                                } else {
                                    "Tap keys below to build formula"
                                },
                                color = cs.onSurfaceVariant,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }

                        val pillAccent = if (validation.isValid) StudioTheme.AccentGreen else AccentGold
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF09090D).copy(alpha = 0.88f),
                            border = BorderStroke(0.75.dp, pillAccent.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                        ) {
                            Text(
                                text = if (validation.isValid) "✓ Valid" else "⚠ ${validation.message}",
                                color = pillAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // 2. FULL-WIDTH EDITABLE INPUT
                    OutlinedTextField(
                        value = fieldValue,
                        onValueChange = { next -> fieldValue = next },
                        readOnly = !useSystemKeyboard,
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = if (mode == MathInputMode.LATEX) {
                                    "Tap keys to build equation..."
                                } else {
                                    "Tap keys to write formula..."
                                },
                                color = cs.onSurfaceVariant.copy(alpha = 0.65f),
                                fontSize = 12.sp
                            )
                        },
                        textStyle = LocalTextStyle.current.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            color = cs.onSurface
                        ),
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (canConfirm) {
                                    onConfirm(fieldValue.text)
                                    onDismiss()
                                }
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = cs.primary,
                            unfocusedBorderColor = cs.outlineVariant,
                            focusedContainerColor = cs.studioSurfaceLow,
                            unfocusedContainerColor = cs.studioSurfaceLow,
                            focusedTextColor = cs.onSurface,
                            unfocusedTextColor = cs.onSurface,
                            cursorColor = cs.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .focusRequester(focusRequester)
                    )

                    // 3. FULL-WIDTH SEGMENTED CATEGORY TABS
                    StudioSegmentedToggle(
                        options = MathKeyTab.entries.map { it to it.label },
                        selected = activeTab,
                        onSelect = { activeTab = it },
                        height = 36.dp,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 4. KEYPAD NAVIGATION STRIP
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NavUtilityButton(
                            label = null,
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Cursor Left",
                            modifier = Modifier.weight(1f),
                            onClick = { fieldValue = moveCursor(fieldValue, -1) }
                        )
                        NavUtilityButton(
                            label = null,
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Cursor Right",
                            modifier = Modifier.weight(1f),
                            onClick = { fieldValue = moveCursor(fieldValue, 1) }
                        )
                        NavUtilityButton(
                            label = "⇥ Next",
                            icon = Icons.AutoMirrored.Rounded.KeyboardTab,
                            contentDescription = "Next Slot",
                            modifier = Modifier.weight(1.45f),
                            accent = true,
                            onClick = { fieldValue = jumpToNextSlot(fieldValue) }
                        )
                        NavUtilityButton(
                            label = null,
                            icon = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = "Backspace",
                            modifier = Modifier.weight(1f),
                            onClick = { fieldValue = backspaceAtCursor(fieldValue) }
                        )
                        NavUtilityButton(
                            label = "Clear",
                            icon = Icons.Rounded.Close,
                            contentDescription = "Clear All",
                            modifier = Modifier.weight(1.25f),
                            danger = true,
                            onClick = {
                                fieldValue = TextFieldValue(text = "", selection = TextRange(0))
                            }
                        )
                    }

                    StudioHairlineDivider()

                    // 5. PORTRAIT FINGER-FRIENDLY KEY GRID (height >= 44.dp per key)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        when (activeTab) {
                            MathKeyTab.BASIC -> BasicKeyGrid(
                                mode = mode,
                                onInsert = { snippet -> fieldValue = insertMathSnippet(fieldValue, snippet) }
                            )
                            MathKeyTab.FUNCTIONS -> FunctionsKeyGrid(
                                mode = mode,
                                onInsert = { snippet -> fieldValue = insertMathSnippet(fieldValue, snippet) }
                            )
                            MathKeyTab.CALCULUS -> CalculusKeyGrid(
                                mode = mode,
                                onInsert = { snippet -> fieldValue = insertMathSnippet(fieldValue, snippet) }
                            )
                            MathKeyTab.TEMPLATES -> TemplatesAndSlidersGrid(
                                mode = mode,
                                parameters = parameters,
                                onInsertSlider = { snippet -> fieldValue = insertMathSnippet(fieldValue, snippet) },
                                onApplyPreset = { code ->
                                    fieldValue = TextFieldValue(text = code, selection = TextRange(code.length))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// Portrait Tab Key Grids (4- or 5-column rows, >= 44.dp key height)
// =============================================================================
@Composable
private fun BasicKeyGrid(
    mode: MathInputMode,
    onInsert: (String) -> Unit
) {
    val rows = remember(mode) {
        if (mode == MathInputMode.LATEX) {
            listOf(
                listOf(
                    KeySpec("7", "7"), KeySpec("8", "8"), KeySpec("9", "9"),
                    KeySpec("÷", "\\div "), KeySpec("x", "x", accent = true)
                ),
                listOf(
                    KeySpec("4", "4"), KeySpec("5", "5"), KeySpec("6", "6"),
                    KeySpec("×", "\\cdot "), KeySpec("y", "y", accent = true)
                ),
                listOf(
                    KeySpec("1", "1"), KeySpec("2", "2"), KeySpec("3", "3"),
                    KeySpec("−", "-"), KeySpec("t", "t", accent = true)
                ),
                listOf(
                    KeySpec("0", "0"), KeySpec(".", "."), KeySpec("=", "="),
                    KeySpec("+", "+"), KeySpec("a/b", "\\frac{}{}", accent = true)
                ),
                listOf(
                    KeySpec("( )", "()", accent = true), KeySpec("√", "\\sqrt{}", accent = true),
                    KeySpec("x²", "^{2}", accent = true), KeySpec("xⁿ", "^{}", accent = true),
                    KeySpec("π", "\\pi", accent = true)
                ),
                listOf(
                    KeySpec("u", "u", accent = true), KeySpec("e", "e", accent = true),
                    KeySpec(",", ","), KeySpec("|x|", "\\left|\\right|"), KeySpec("±", "\\pm ")
                )
            )
        } else {
            listOf(
                listOf(
                    KeySpec("7", "7"), KeySpec("8", "8"), KeySpec("9", "9"),
                    KeySpec("÷", "/"), KeySpec("x", "x", accent = true)
                ),
                listOf(
                    KeySpec("4", "4"), KeySpec("5", "5"), KeySpec("6", "6"),
                    KeySpec("×", "*"), KeySpec("y", "y", accent = true)
                ),
                listOf(
                    KeySpec("1", "1"), KeySpec("2", "2"), KeySpec("3", "3"),
                    KeySpec("−", "-"), KeySpec("t", "t", accent = true)
                ),
                listOf(
                    KeySpec("0", "0"), KeySpec(".", "."), KeySpec(",", ","),
                    KeySpec("+", "+"), KeySpec("a/b", "()/()", accent = true)
                ),
                listOf(
                    KeySpec("( )", "()", accent = true), KeySpec("√", "sqrt()", accent = true),
                    KeySpec("x²", "^2", accent = true), KeySpec("xⁿ", "^()", accent = true),
                    KeySpec("π", "pi", accent = true)
                ),
                listOf(
                    KeySpec("u", "u", accent = true), KeySpec("e", "e", accent = true),
                    KeySpec("|x|", "abs()"), KeySpec("sin", "sin()"), KeySpec("cos", "cos()")
                )
            )
        }
    }

    KeyRowsColumn(rows = rows, onInsert = onInsert)
}

@Composable
private fun FunctionsKeyGrid(
    mode: MathInputMode,
    onInsert: (String) -> Unit
) {
    val rows = remember(mode) {
        if (mode == MathInputMode.LATEX) {
            listOf(
                listOf(KeySpec("sin", "\\sin()"), KeySpec("cos", "\\cos()"), KeySpec("tan", "\\tan()"), KeySpec("cot", "\\cot()")),
                listOf(KeySpec("csc", "\\csc()"), KeySpec("sec", "\\sec()"), KeySpec("ln", "\\ln()"), KeySpec("log", "\\log()")),
                listOf(KeySpec("eˣ", "e^{}"), KeySpec("|x|", "\\left|\\right|"), KeySpec("π", "\\pi", accent = true), KeySpec("∞", "\\infty", accent = true)),
                listOf(KeySpec("≤", "\\le "), KeySpec("≥", "\\ge "), KeySpec("≠", "\\neq "), KeySpec("≈", "\\approx ")),
                listOf(KeySpec("√", "\\sqrt{}"), KeySpec("a/b", "\\frac{}{}"), KeySpec("( )", "()"), KeySpec("xⁿ", "^{}"))
            )
        } else {
            listOf(
                listOf(KeySpec("sin", "sin()"), KeySpec("cos", "cos()"), KeySpec("tan", "tan()"), KeySpec("cot", "1/tan()")),
                listOf(KeySpec("csc", "1/sin()"), KeySpec("sec", "1/cos()"), KeySpec("ln", "log()"), KeySpec("log₁₀", "log10()")),
                listOf(KeySpec("eˣ", "exp()"), KeySpec("|x|", "abs()"), KeySpec("π", "pi", accent = true), KeySpec("e", "e", accent = true)),
                listOf(KeySpec("√", "sqrt()"), KeySpec("x²", "^2"), KeySpec("xⁿ", "^()"), KeySpec("a/b", "()/()")),
                listOf(KeySpec("( )", "()"), KeySpec("t", "t", accent = true), KeySpec("x", "x", accent = true), KeySpec("y", "y", accent = true))
            )
        }
    }

    KeyRowsColumn(rows = rows, onInsert = onInsert)
}

@Composable
private fun CalculusKeyGrid(
    mode: MathInputMode,
    onInsert: (String) -> Unit
) {
    val rows = remember(mode) {
        if (mode == MathInputMode.LATEX) {
            listOf(
                listOf(
                    KeySpec("∫", "\\int ", accent = true),
                    KeySpec("∫ₐᵇ", "\\int_{}^{}", accent = true),
                    KeySpec("∬", "\\iint ", accent = true),
                    KeySpec("∮", "\\oint ", accent = true)
                ),
                listOf(
                    KeySpec("d/dx", "\\frac{d}{dx}", accent = true),
                    KeySpec("∂/∂x", "\\frac{\\partial}{\\partial x}", accent = true),
                    KeySpec("∂/∂y", "\\frac{\\partial}{\\partial y}", accent = true),
                    KeySpec("∇", "\\nabla ", accent = true)
                ),
                listOf(
                    KeySpec("∑", "\\sum_{}^{}", accent = true),
                    KeySpec("∏", "\\prod_{}^{}", accent = true),
                    KeySpec("lim", "\\lim_{{} \\to {}}", accent = true),
                    KeySpec("∂", "\\partial ", accent = true)
                ),
                listOf(
                    KeySpec("→", "\\to "), KeySpec("±", "\\pm "),
                    KeySpec("Δ", "\\Delta "), KeySpec("θ", "\\theta")
                ),
                listOf(
                    KeySpec("α", "\\alpha"), KeySpec("β", "\\beta"),
                    KeySpec("γ", "\\gamma"), KeySpec("λ", "\\lambda")
                ),
                listOf(
                    KeySpec("ω", "\\omega"), KeySpec("μ", "\\mu"),
                    KeySpec("σ", "\\sigma"), KeySpec("v⃗", "\\vec{}", accent = true)
                )
            )
        } else {
            listOf(
                listOf(
                    KeySpec("∫", "∫()", accent = true),
                    KeySpec("∫ₐᵇ", "∫(, 0, x)", accent = true),
                    KeySpec("d/dx", "d/dx()", accent = true),
                    KeySpec("∇", "∇()", accent = true)
                ),
                listOf(
                    KeySpec("∂/∂x", "∂/∂x()", accent = true),
                    KeySpec("∂/∂y", "∂/∂y()", accent = true),
                    KeySpec("∇²", "∇²()", accent = true),
                    KeySpec("∑", "∑(, k, 1, 5)", accent = true)
                ),
                listOf(
                    KeySpec("∏", "∏(, k, 1, 5)", accent = true),
                    KeySpec("lim", "lim(, 0)", accent = true),
                    KeySpec("∛x", "cbrt()"),
                    KeySpec("|x|", "abs()")
                ),
                listOf(
                    KeySpec("asin", "asin()"), KeySpec("acos", "acos()"),
                    KeySpec("atan", "atan()"), KeySpec("sinh", "sinh()")
                ),
                listOf(
                    KeySpec("cosh", "cosh()"), KeySpec("tanh", "tanh()"),
                    KeySpec("floor", "floor()"), KeySpec("ceil", "ceil()")
                ),
                listOf(
                    KeySpec("round", "round()"), KeySpec("sign", "signum()"),
                    KeySpec("π", "pi", accent = true), KeySpec("e", "e", accent = true)
                )
            )
        }
    }

    KeyRowsColumn(rows = rows, onInsert = onInsert)
}

@Composable
private fun TemplatesAndSlidersGrid(
    mode: MathInputMode,
    parameters: List<MathParameter>,
    onInsertSlider: (String) -> Unit,
    onApplyPreset: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val latexPresets = remember {
        listOf(
            FormulaPreset("Quadratic Formula", "x = \\frac{-b \\pm \\sqrt{b^2 - 4ac}}{2a}"),
            FormulaPreset("Euler's Identity", "e^{i\\pi} + 1 = 0"),
            FormulaPreset("Pythagoras", "a^2 + b^2 = c^2"),
            FormulaPreset("Definite Integral", "\\int_{a}^{b} f(x)\\,dx"),
            FormulaPreset("Newton's 2nd Law", "\\vec{F} = m\\vec{a}"),
            FormulaPreset("Wave Equation", "y = A\\sin(kx - \\omega t)"),
            FormulaPreset("Derivative Def.", "\\lim_{h \\to 0}\\frac{f(x+h)-f(x)}{h}")
        )
    }

    val formulaPresets = remember {
        listOf(
            FormulaPreset("sin(x)", "sin(x)"),
            FormulaPreset("cos(x)", "cos(x)"),
            FormulaPreset("x²", "x^2"),
            FormulaPreset("x³ − 3x", "x^3 - 3*x"),
            FormulaPreset("Bell Curve", "exp(-x^2)"),
            FormulaPreset("Traveling Wave", "sin(x + t)"),
            FormulaPreset("Scaled Sine", "a * sin(k * x)"),
            FormulaPreset("Derivative", "d/dx(sin(x))"),
            FormulaPreset("Integral", "∫(cos(x))"),
            FormulaPreset("Fourier Sum", "∑(sin(k*x)/k, k, 1, 5)"),
            FormulaPreset("Gradient |∇f|", "∇(sin(x)*cos(y))"),
            FormulaPreset("3D Saddle", "x^2 - y^2"),
            FormulaPreset("3D Ripple", "sin(sqrt(x^2 + y^2) - t)"),
            FormulaPreset("3D Paraboloid", "0.25 * (x^2 + y^2)")
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "My Animated Sliders",
            color = cs.onSurfaceVariant,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
        )

        if (parameters.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.studioSurfaceLow,
                border = BorderStroke(0.5.dp, cs.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = AccentGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "No sliders yet — add one from the Sliders button in the bottom dock.",
                        color = cs.onSurfaceVariant,
                        fontSize = 11.5.sp
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                parameters.forEach { param ->
                    val insertText = if (mode == MathInputMode.LATEX) "{{${param.name}:1}}" else param.name
                    Surface(
                        onClick = { onInsertSlider(insertText) },
                        shape = CircleShape,
                        color = AccentGold.copy(alpha = 0.14f),
                        border = BorderStroke(0.5.dp, AccentGold.copy(alpha = 0.7f)),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = AccentGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (mode == MathInputMode.LATEX) "${param.name} (live)" else param.name,
                                color = AccentGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = if (mode == MathInputMode.LATEX) "Classroom Equation Templates" else "Quick Curve Presets",
            color = cs.onSurfaceVariant,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
        )

        val presets = if (mode == MathInputMode.LATEX) latexPresets else formulaPresets
        presets.chunked(2).forEach { rowPresets ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowPresets.forEach { preset ->
                    Surface(
                        onClick = { onApplyPreset(preset.code) },
                        shape = RoundedCornerShape(14.dp),
                        color = cs.studioSurfaceLow,
                        border = BorderStroke(0.5.dp, cs.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = preset.title,
                                color = cs.onSurface,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = preset.code,
                                color = cs.onSurfaceVariant,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (rowPresets.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

// =============================================================================
// Reusable Key Components
// =============================================================================
@Composable
private fun KeyRowsColumn(
    rows: List<List<KeySpec>>,
    onInsert: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        rows.forEach { rowKeys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowKeys.forEach { key ->
                    MathKeyButton(
                        key = key,
                        onClick = { onInsert(key.snippet) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MathKeyButton(
    key: KeySpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (key.accent) cs.primaryContainer else cs.studioSurfaceHigh,
        border = BorderStroke(
            0.5.dp,
            if (key.accent) cs.primary.copy(alpha = 0.55f) else cs.outlineVariant
        ),
        modifier = modifier.height(46.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = key.display,
                color = if (key.accent) cs.onPrimaryContainer else cs.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NavUtilityButton(
    label: String?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val tint = when {
        danger -> cs.error
        accent -> cs.onPrimaryContainer
        else -> cs.onSurface
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = when {
            danger -> cs.errorContainer.copy(alpha = 0.45f)
            accent -> cs.primaryContainer
            else -> cs.studioSurfaceLow
        },
        border = BorderStroke(
            0.5.dp,
            when {
                danger -> cs.error.copy(alpha = 0.5f)
                accent -> cs.primary.copy(alpha = 0.55f)
                else -> cs.outlineVariant
            }
        ),
        modifier = modifier.height(36.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (label == null) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(17.dp)
                )
            } else {
                Text(
                    text = label,
                    color = tint,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

// =============================================================================
// Smart Cursor Placement & Slot Navigation Helpers
// =============================================================================
internal fun insertMathSnippet(current: TextFieldValue, snippet: String): TextFieldValue {
    val text = current.text
    val start = current.selection.min.coerceIn(0, text.length)
    val end = current.selection.max.coerceIn(start, text.length)

    val newText = buildString(text.length + snippet.length) {
        append(text, 0, start)
        append(snippet)
        append(text, end, text.length)
    }

    val braceSlotIdx = snippet.indexOf("{}")
    val parenSlotIdx = snippet.indexOf("()")
    val argSlotIdx = snippet.indexOf("(,")
    val absSlotIdx = snippet.indexOf("\\left|\\right|")
    val slotCandidates = listOfNotNull(
        braceSlotIdx.takeIf { it >= 0 }?.let { it to (it + 1) },
        parenSlotIdx.takeIf { it >= 0 }?.let { it to (it + 1) },
        argSlotIdx.takeIf { it >= 0 }?.let { it to (it + 1) },
        absSlotIdx.takeIf { it >= 0 }?.let { it to (it + "\\left|".length) }
    )
    val innerOffset = slotCandidates.minByOrNull { it.first }?.second ?: snippet.length

    val newCursor = (start + innerOffset).coerceIn(0, newText.length)
    return TextFieldValue(text = newText, selection = TextRange(newCursor))
}

internal fun jumpToNextSlot(current: TextFieldValue): TextFieldValue {
    val text = current.text
    val cursor = current.selection.max.coerceIn(0, text.length)

    // 1. Prefer jumping inside the next empty "{}", "()", "(,", or "\left|\right|" slot at or after cursor
    val nextEmptyBrace = text.indexOf("{}", startIndex = cursor)
    val nextEmptyParen = text.indexOf("()", startIndex = cursor)
    val nextArgSlot = text.indexOf("(,", startIndex = cursor)
    val nextAbsSlot = text.indexOf("\\left|\\right|", startIndex = cursor)
    val nextEmptyTargets = listOfNotNull(
        nextEmptyBrace.takeIf { it >= 0 }?.let { it to (it + 1) },
        nextEmptyParen.takeIf { it >= 0 }?.let { it to (it + 1) },
        nextArgSlot.takeIf { it >= 0 }?.let { it to (it + 1) },
        nextAbsSlot.takeIf { it >= 0 }?.let { it to (it + "\\left|".length) }
    )
    val nextEmpty = nextEmptyTargets.minByOrNull { it.first }

    // 2. Otherwise jump past the next comma argument separator or closing '}' / ')'
    val nextCloseBrace = text.indexOf('}', startIndex = cursor)
    val nextCloseParen = text.indexOf(')', startIndex = cursor)
    val nextClose = listOf(nextCloseBrace, nextCloseParen)
        .filter { it >= 0 }
        .minOrNull()
    val nextComma = text.indexOf(',', startIndex = cursor)

    val targetCursor = when {
        nextEmpty != null && (nextComma < 0 || nextEmpty.first < nextComma) -> nextEmpty.second
        nextComma >= 0 && (nextClose == null || nextComma < nextClose) -> {
            val afterComma = nextComma + 1
            if (afterComma < text.length && text[afterComma] == ' ') afterComma + 1 else afterComma
        }
        nextClose != null -> (nextClose + 1).coerceAtMost(text.length)
        else -> text.length
    }

    return current.copy(selection = TextRange(targetCursor.coerceIn(0, text.length)))
}

internal fun moveCursor(current: TextFieldValue, delta: Int): TextFieldValue {
    val base = if (delta < 0) current.selection.min else current.selection.max
    val nextPos = (base + delta).coerceIn(0, current.text.length)
    return current.copy(selection = TextRange(nextPos))
}

internal fun backspaceAtCursor(current: TextFieldValue): TextFieldValue {
    val text = current.text
    val start = current.selection.min.coerceIn(0, text.length)
    val end = current.selection.max.coerceIn(start, text.length)

    if (start != end) {
        val updated = text.removeRange(start, end)
        return TextFieldValue(text = updated, selection = TextRange(start))
    }
    if (start == 0) return current
    val updated = text.removeRange(start - 1, start)
    return TextFieldValue(text = updated, selection = TextRange(start - 1))
}
