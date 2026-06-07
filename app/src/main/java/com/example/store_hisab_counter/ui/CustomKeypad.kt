package com.example.store_hisab_counter.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CustomKeypad(
    onAction: (KeypadAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFFEEEEEE))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Organized Rows
        val rows = listOf(
            listOf("AC", "%", "DEL", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "-"),
            listOf("1", "2", "3", "+"),
            listOf("00", "0", ".", "=")
        )

        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { label ->
                    KeypadButton(
                        label = label,
                        onClick = {
                            val action = when (label) {
                                "AC" -> KeypadAction.Clear
                                "DEL" -> KeypadAction.Delete
                                "=" -> KeypadAction.Calculate
                                "÷" -> KeypadAction.Operator("/")
                                "×" -> KeypadAction.Operator("*")
                                "%", "+", "-" -> KeypadAction.Operator(label)
                                else -> KeypadAction.Digit(label) // Handles 00, ., and 0-9
                            }
                            onAction(action)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun KeypadButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(54.dp),
        shape = RoundedCornerShape(8.dp),
        color = when (label) {
            "AC" -> Color(0xFFE57373)
            "DEL" -> Color(0xFFFFB74D)
            "=", "÷", "×", "-", "+", "%" -> Color(0xFF0277BD)
            else -> Color.White
        },
        shadowElevation = 2.dp
    ) {
        Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
            Text(
                text = label,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = if (label == "AC" || label == "DEL" || "=%÷×-+".contains(label)) Color.White else Color.Black
            )
        }
    }
}

sealed class KeypadAction {
    data class Digit(val value: String) : KeypadAction()
    data class Operator(val op: String) : KeypadAction()
    object Clear : KeypadAction()
    object Delete : KeypadAction()
    object Calculate : KeypadAction()
}

fun handleKeypadAction(
    currentValue: TextFieldValue,
    action: KeypadAction,
    evaluate: (String) -> Double
): TextFieldValue {
    return when (action) {
        is KeypadAction.Digit -> {
            val newText = currentValue.text.substring(0, currentValue.selection.start) +
                    action.value +
                    currentValue.text.substring(currentValue.selection.end)
            val newSelection = TextRange(currentValue.selection.start + action.value.length)
            currentValue.copy(text = newText, selection = newSelection)
        }
        is KeypadAction.Operator -> {
            val newText = currentValue.text.substring(0, currentValue.selection.start) +
                    action.op +
                    currentValue.text.substring(currentValue.selection.end)
            val newSelection = TextRange(currentValue.selection.start + action.op.length)
            currentValue.copy(text = newText, selection = newSelection)
        }
        KeypadAction.Clear -> TextFieldValue("", TextRange.Zero)
        KeypadAction.Delete -> {
            if (currentValue.selection.length > 0) {
                val newText = currentValue.text.removeRange(currentValue.selection.start, currentValue.selection.end)
                currentValue.copy(text = newText, selection = TextRange(currentValue.selection.start))
            } else if (currentValue.selection.start > 0) {
                val newText = currentValue.text.removeRange(currentValue.selection.start - 1, currentValue.selection.start)
                currentValue.copy(text = newText, selection = TextRange(currentValue.selection.start - 1))
            } else {
                currentValue
            }
        }
        KeypadAction.Calculate -> {
            val result = evaluate(currentValue.text)
            val resultStr = if (result % 1 == 0.0) result.toLong().toString() else String.format("%.2f", result)
            TextFieldValue(resultStr, TextRange(resultStr.length))
        }
    }
}
