package com.bkm.mathanimation.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bkm.mathanimation.model.MathObject
import com.bkm.mathanimation.model.MathParameter
import com.bkm.mathanimation.ui.components.StudioHairlineDivider
import com.bkm.mathanimation.ui.theme.studioSurface
import com.bkm.mathanimation.ui.theme.studioSurfaceHigh
import com.bkm.mathanimation.ui.theme.studioSurfaceLow

@Composable
fun MatrixEditorDialog(
    matrix: MathObject.MathMatrixTable,
    parameters: List<MathParameter>,
    onDismiss: () -> Unit,
    onApply: (MathObject.MathMatrixTable) -> Unit
) {
    val rows = matrix.rows.coerceIn(1, 6)
    val cols = matrix.cols.coerceIn(1, 6)

    var cells by remember(matrix) {
        mutableStateOf(
            List(rows * cols) { idx -> matrix.cells.getOrNull(idx).orEmpty() }
        )
    }
    var highlightedRows by remember(matrix) { mutableStateOf(matrix.highlightedRows.toSet()) }
    var highlightedCols by remember(matrix) { mutableStateOf(matrix.highlightedCols.toSet()) }
    var selectedCellIdx by remember { mutableIntStateOf(0) }
    var showFormulaKeyboard by remember { mutableStateOf(false) }

    val hlColor = Color(matrix.highlightColorHex)
    val currentText = cells.getOrNull(selectedCellIdx).orEmpty()
    val selRow = (selectedCellIdx / cols) + 1
    val selCol = (selectedCellIdx % cols) + 1
    val cs = MaterialTheme.colorScheme

    fun updateSelectedCell(newValue: String) {
        if (selectedCellIdx in cells.indices) {
            cells = cells.toMutableList().also { it[selectedCellIdx] = newValue }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f),
            shape = RoundedCornerShape(24.dp),
            color = cs.studioSurface,
            border = BorderStroke(0.5.dp, cs.outlineVariant),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Edit Matrix / Table",
                            color = cs.onSurface,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Start with = for live math (e.g. =cos(t)) or {{a:1}}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = {
                            onApply(
                                matrix.copy(
                                    cells = cells,
                                    highlightedRows = highlightedRows.filter { it in 0 until rows }.sorted(),
                                    highlightedCols = highlightedCols.filter { it in 0 until cols }.sorted()
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary
                        ),
                        shape = CircleShape
                    ) {
                        Text("Done", fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(Modifier.height(10.dp))
                StudioHairlineDivider()
                Spacer(Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(Modifier.width(52.dp))
                            for (c in 0 until cols) {
                                val isColHl = c in highlightedCols
                                FilterChip(
                                    selected = isColHl,
                                    onClick = {
                                        highlightedCols = if (isColHl) highlightedCols - c else highlightedCols + c
                                    },
                                    label = { Text("C${c + 1}", fontSize = 11.sp) },
                                    modifier = Modifier.width(84.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = cs.studioSurfaceLow,
                                        labelColor = cs.onSurfaceVariant,
                                        selectedContainerColor = hlColor.copy(alpha = 0.28f),
                                        selectedLabelColor = hlColor
                                    )
                                )
                            }
                        }

                        for (r in 0 until rows) {
                            val isRowHl = r in highlightedRows
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = isRowHl,
                                    onClick = {
                                        highlightedRows = if (isRowHl) highlightedRows - r else highlightedRows + r
                                    },
                                    label = { Text("R${r + 1}", fontSize = 11.sp) },
                                    modifier = Modifier.width(52.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = cs.studioSurfaceLow,
                                        labelColor = cs.onSurfaceVariant,
                                        selectedContainerColor = hlColor.copy(alpha = 0.28f),
                                        selectedLabelColor = hlColor
                                    )
                                )

                                for (c in 0 until cols) {
                                    val idx = r * cols + c
                                    val isSelected = idx == selectedCellIdx
                                    val isHl = isRowHl || (c in highlightedCols)
                                    val cellBg = if (isHl) hlColor.copy(alpha = 0.22f) else cs.studioSurfaceHigh
                                    val border = when {
                                        isSelected -> BorderStroke(2.dp, cs.primary)
                                        isHl -> BorderStroke(1.dp, hlColor.copy(alpha = 0.6f))
                                        else -> BorderStroke(0.5.dp, cs.outlineVariant)
                                    }

                                    Surface(
                                        onClick = { selectedCellIdx = idx },
                                        shape = RoundedCornerShape(12.dp),
                                        color = cellBg,
                                        border = border,
                                        modifier = Modifier
                                            .width(84.dp)
                                            .heightIn(min = 44.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = cells.getOrNull(idx).orEmpty().ifBlank { "·" },
                                                color = cs.onSurface,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (parameters.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        parameters.forEach { param ->
                            val p = param.name
                            AssistChip(
                                onClick = { updateSelectedCell("=$p") },
                                label = { Text("=$p", fontSize = 11.sp) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = cs.studioSurfaceHigh,
                                    labelColor = cs.onSurface
                                )
                            )
                            AssistChip(
                                onClick = { updateSelectedCell("$currentText{{$p:1}}") },
                                label = { Text("{{$p:1}}", fontSize = 11.sp) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = cs.primaryContainer,
                                    labelColor = cs.onPrimaryContainer
                                )
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = currentText,
                        onValueChange = { updateSelectedCell(it) },
                        label = { Text("Cell (R$selRow, C$selCol)", fontSize = 11.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = cs.primary,
                            unfocusedBorderColor = cs.outlineVariant,
                            focusedContainerColor = cs.studioSurfaceLow,
                            unfocusedContainerColor = cs.studioSurfaceLow,
                            focusedTextColor = cs.onSurface,
                            unfocusedTextColor = cs.onSurface,
                            focusedLabelColor = cs.primary,
                            unfocusedLabelColor = cs.onSurfaceVariant,
                            cursorColor = cs.primary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = { showFormulaKeyboard = true },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = cs.primaryContainer,
                            contentColor = cs.onPrimaryContainer
                        )
                    ) {
                        Icon(Icons.Rounded.Functions, contentDescription = "Formula Keyboard")
                        Spacer(Modifier.width(4.dp))
                        Text("fx", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showFormulaKeyboard) {
        val initialExpr = currentText.removePrefix("=")
        MathKeyboardDialog(
            title = "Edit Cell (R$selRow, C$selCol)",
            initialValue = initialExpr,
            mode = MathInputMode.FORMULA,
            parameters = parameters,
            onConfirm = { newExpr ->
                val trimmed = newExpr.trim()
                updateSelectedCell(if (trimmed.isEmpty()) "" else "=$trimmed")
                showFormulaKeyboard = false
            },
            onDismiss = { showFormulaKeyboard = false }
        )
    }
}
