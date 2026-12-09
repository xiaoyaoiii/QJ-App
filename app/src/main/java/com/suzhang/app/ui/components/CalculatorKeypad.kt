package com.suzhang.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suzhang.app.ui.theme.LocalHapticEnabled
import com.suzhang.app.ui.theme.WeReadBackground
import com.suzhang.app.ui.theme.WeReadBlue
import com.suzhang.app.ui.theme.WeReadCard
import com.suzhang.app.ui.theme.WeReadSurfaceGray
import com.suzhang.app.ui.theme.WeReadTextPrimary
import com.suzhang.app.ui.theme.WeReadTextSecondary
import com.suzhang.app.util.MoneyUtils

@Composable
fun CalculatorKeypad(
    expression: String,
    onExpressionChange: (String) -> Unit,
    onSaveAndClose: () -> Unit,
    onSaveAndAnother: () -> Unit,
    showSaveAnother: Boolean = true,
    modifier: Modifier = Modifier
) {
    val hasOperator = MoneyUtils.hasPendingOperator(expression)
    val view = LocalView.current
    val hapticEnabled = LocalHapticEnabled.current

    fun tickHaptic() {
        if (hapticEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    fun appendDigitOrDot(token: String) {
        tickHaptic()
        if (token == ".") {
            val lastPart = expression.split('+', '-').lastOrNull().orEmpty()
            if (lastPart.contains('.')) return
            if (lastPart.isEmpty()) {
                onExpressionChange(expression + "0.")
            } else {
                onExpressionChange(expression + ".")
            }
            return
        }

        val lastPart = expression.split('+', '-').lastOrNull().orEmpty()
        val dotIndex = lastPart.indexOf('.')
        if (dotIndex >= 0 && lastPart.length - dotIndex - 1 >= 2) {
            return
        }
        if (lastPart == "0") {
            onExpressionChange(expression.dropLast(1) + token)
        } else if (lastPart.length < 9) {
            onExpressionChange(expression + token)
        }
    }

    fun appendOperator(op: Char) {
        tickHaptic()
        if (expression.isEmpty()) return
        val last = expression.last()
        if (last == '+' || last == '-' || last == '.') {
            onExpressionChange(expression.dropLast(1) + op)
        } else {
            onExpressionChange(expression + op)
        }
    }

    fun backspace() {
        tickHaptic()
        if (expression.isNotEmpty()) {
            onExpressionChange(expression.dropLast(1))
        }
    }

    fun evaluateInline() {
        tickHaptic()
        val cents = MoneyUtils.evaluateExpressionToCents(expression, allowZero = true)
        if (cents != null) {
            val formatted = MoneyUtils.formatCents(cents, hide = false, withGrouping = false)
                .removeSuffix(".00")
            onExpressionChange(formatted)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(WeReadBackground)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            KeypadCell("7", Modifier.weight(1f)) { appendDigitOrDot("7") }
            KeypadCell("8", Modifier.weight(1f)) { appendDigitOrDot("8") }
            KeypadCell("9", Modifier.weight(1f)) { appendDigitOrDot("9") }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(WeReadSurfaceGray)
                    .clickable { backspace() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                    contentDescription = "退格",
                    tint = WeReadTextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            KeypadCell("4", Modifier.weight(1f)) { appendDigitOrDot("4") }
            KeypadCell("5", Modifier.weight(1f)) { appendDigitOrDot("5") }
            KeypadCell("6", Modifier.weight(1f)) { appendDigitOrDot("6") }
            KeypadCell("+", Modifier.weight(1f), bg = WeReadSurfaceGray) { appendOperator('+') }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            KeypadCell("1", Modifier.weight(1f)) { appendDigitOrDot("1") }
            KeypadCell("2", Modifier.weight(1f)) { appendDigitOrDot("2") }
            KeypadCell("3", Modifier.weight(1f)) { appendDigitOrDot("3") }
            KeypadCell("-", Modifier.weight(1f), bg = WeReadSurfaceGray) { appendOperator('-') }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            KeypadCell(".", Modifier.weight(1f)) { appendDigitOrDot(".") }
            KeypadCell("0", Modifier.weight(1f)) { appendDigitOrDot("0") }
            if (showSaveAnother) {
                KeypadCell(
                    label = "再记",
                    modifier = Modifier.weight(1f),
                    bg = WeReadSurfaceGray,
                    textColor = WeReadTextSecondary,
                    fontSizeSp = 14
                ) {
                    if (hasOperator) {
                        evaluateInline()
                    } else {
                        tickHaptic()
                        onSaveAndAnother()
                    }
                }
            } else {
                KeypadCell(
                    label = "清空",
                    modifier = Modifier.weight(1f),
                    bg = WeReadSurfaceGray,
                    textColor = WeReadTextSecondary,
                    fontSizeSp = 14
                ) {
                    tickHaptic()
                    onExpressionChange("")
                }
            }

            KeypadCell(
                label = if (hasOperator) "=" else "完成",
                modifier = Modifier.weight(1f),
                bg = WeReadBlue,
                textColor = Color.White,
                fontSizeSp = if (hasOperator) 20 else 15
            ) {
                if (hasOperator) {
                    evaluateInline()
                } else {
                    tickHaptic()
                    onSaveAndClose()
                }
            }
        }
    }
}

@Composable
private fun KeypadCell(
    label: String,
    modifier: Modifier = Modifier,
    bg: Color = WeReadCard,
    textColor: Color = WeReadTextPrimary,
    fontSizeSp: Int = 20,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
