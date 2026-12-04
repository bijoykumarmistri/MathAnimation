package com.bkm.mathanimation.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bkm.mathanimation.ui.theme.AccentPrimary
import com.bkm.mathanimation.ui.theme.AccentPrimaryOnDark
import com.bkm.mathanimation.ui.theme.CanvasBackdrop
import com.bkm.mathanimation.ui.theme.CardSurface
import com.bkm.mathanimation.ui.theme.CardSurfaceActive
import com.bkm.mathanimation.ui.theme.PanelSurface
import com.bkm.mathanimation.ui.theme.SubtleDivider
import com.bkm.mathanimation.ui.theme.TextMuted
import com.bkm.mathanimation.ui.theme.TextPrimary
import com.bkm.mathanimation.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.abs

/**
 * Compact dark-studio numeric keypad dialog (`width = 260.dp`) designed for landscape
 * touchscreens so exact numbers can be entered without opening the full-screen QWERTY IME.
 */
@Composable
fun NumberPadDialog(
    title: String,
    initialValue: Float,
    range: ClosedFloatingPointRange<Float>,
    onApply: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val initialText = remember(initialValue) { formatEditableFloat(initialValue) }
    var input by remember(initialValue) { mutableStateOf(initialText) }
    var replaceOnNextDigit by remember(initialValue) { mutableStateOf(true) }

    val parsed = input.toFloatOrNull()
    val canApply = parsed != null

    fun appendDigit(digit: String) {
        if (replaceOnNextDigit) {
            input = digit
            replaceOnNextDigit = false
        } else if (input == "0") {
            input = digit
        } else if (input == "-0") {
            input = "-$digit"
        } else if (input.length < 10) {
            input += digit
        }
    }

    fun appendDot() {
        if (replaceOnNextDigit) {
            input = "0."
            replaceOnNextDigit = false
        } else if (!input.contains('.')) {
            input = when {
                input.isEmpty() -> "0."
                input == "-" -> "-0."
                else -> "$input."
            }
        }
    }

    fun toggleSign() {
        replaceOnNextDigit = false
        input = when {
            input.startsWith("-") -> input.drop(1)
            input.isEmpty() -> "-"
            input == "0" -> "-"
            else -> "-$input"
        }
    }

    fun backspace() {
        replaceOnNextDigit = false
        if (input.isNotEmpty()) {
            input = input.dropLast(1)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PanelSurface,
            border = BorderStroke(0.5.dp, SubtleDivider),
            modifier = Modifier.width(260.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Title + range hint
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${formatEditableFloat(range.start)} to ${formatEditableFloat(range.endInclusive)}",
                        color = TextMuted,
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1
                    )
                }

                // Display box with inline Backspace button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CanvasBackdrop)
                        .border(
                            width = 1.dp,
                            color = if (replaceOnNextDigit) AccentPrimary.copy(alpha = 0.55f) else SubtleDivider,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = input.ifEmpty { "0" },
                        color = if (input.isEmpty()) TextMuted else TextPrimary,
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = ::backspace,
                        shape = RoundedCornerShape(8.dp),
                        color = CardSurface,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "Backspace",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // 4-row finger-friendly numeric grid
                val rows = listOf(
                    listOf("7", "8", "9"),
                    listOf("4", "5", "6"),
                    listOf("1", "2", "3"),
                    listOf("±", "0", ".")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rows.forEach { rowKeys ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowKeys.forEach { key ->
                                val isSymbol = key == "±" || key == "."
                                Surface(
                                    onClick = {
                                        when (key) {
                                            "±" -> toggleSign()
                                            "." -> appendDot()
                                            else -> appendDigit(key)
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSymbol) CardSurfaceActive else CardSurface,
                                    border = BorderStroke(0.5.dp, SubtleDivider),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = key,
                                            color = if (isSymbol) AccentPrimary else TextPrimary,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Cancel & Apply actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Button(
                        onClick = {
                            val value = parsed ?: return@Button
                            onApply(value.coerceIn(range.start, range.endInclusive))
                            onDismiss()
                        },
                        enabled = canApply,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentPrimary,
                            contentColor = AccentPrimaryOnDark,
                            disabledContainerColor = CardSurfaceActive,
                            disabledContentColor = TextMuted
                        ),
                        contentPadding = PaddingValues(vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                    ) {
                        Text(
                            text = "Apply",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private fun formatEditableFloat(value: Float): String {
    val clean = if (abs(value) < 1e-4f) 0f else value
    val formatted = String.format(Locale.US, "%.2f", clean)
    return if (formatted.contains('.')) {
        formatted.trimEnd('0').trimEnd('.')
    } else {
        formatted
    }
}
