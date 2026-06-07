
package com.example.store_hisab_counter.ui

import androidx.compose.ui.graphics.Color
import java.util.Locale

val avatarColors = listOf(
    Color(0xFFFFECB3), // Amber 100
    Color(0xFFE1F5FE), // Light Blue 100
    Color(0xFFF8BBD0), // Pink 100
    Color(0xFFDCEDC8), // Light Green 100
    Color(0xFFD1C4E9), // Deep Purple 100
    Color(0xFFFFCCBC), // Deep Orange 100
)

fun getCustomerColor(customerId: Int): Color {
    return avatarColors[customerId % avatarColors.size]
}

fun formatAmount(number: Double, language: AppLanguage): String {
    val usFormat = String.format(Locale.US, "%,.2f", kotlin.math.abs(number))
    if (language == AppLanguage.ENG) return usFormat
    
    return usFormat.replace('0', '০')
        .replace('1', '১')
        .replace('2', '২')
        .replace('3', '৩')
        .replace('4', '৪')
        .replace('5', '৫')
        .replace('6', '৬')
        .replace('7', '৭')
        .replace('8', '৮')
        .replace('9', '৯')
}

fun formatBengali(number: Double): String {
    return formatAmount(number, AppLanguage.BN)
}

fun formatRelativeTime(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    
    val seconds = diff / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    val days = hours / 24
    val months = days / 30
    val years = days / 365

    val result = when {
        seconds < 60 -> "${seconds.toInt()} সেকেন্ড আগে"
        minutes < 60 -> "${minutes.toInt()} মিনিট আগে"
        hours < 24 -> "${hours.toInt()} ঘণ্টা আগে"
        days < 30 -> "${days.toInt()} দিন আগে"
        months < 12 -> "${months.toInt()} মাস আগে"
        else -> "${years.toInt()} বছর আগে"
    }

    return "($result)".replace('0', '০')
        .replace('1', '১')
        .replace('2', '২')
        .replace('3', '৩')
        .replace('4', '৪')
        .replace('5', '৫')
        .replace('6', '৬')
        .replace('7', '৭')
        .replace('8', '৮')
        .replace('9', '৯')
}

fun evaluateExpression(expression: String): Double {
    return try {
        val sanitized = expression.replace(" ", "")
            .replace("÷", "/")
            .replace("×", "*")
            .replace("X", "*")
            .replace("x", "*")
            .replace("%", "/100*") 
        
        if (sanitized.isEmpty()) return 0.0
        
        val cleanExpr = if (sanitized.endsWith("*") || sanitized.endsWith("/") || sanitized.endsWith("+") || sanitized.endsWith("-")) {
            sanitized.dropLast(1)
        } else {
            sanitized
        }

        object : Any() {
            var pos = -1
            var ch = 0

            fun nextChar() {
                ch = if (++pos < cleanExpr.length) cleanExpr[pos].code else -1
            }

            fun eat(charToEat: Int): Boolean {
                while (ch == ' '.code) nextChar()
                if (ch == charToEat) {
                    nextChar()
                    return true
                }
                return false
            }

            fun parse(): Double {
                nextChar()
                val x = parseExpression()
                if (pos < cleanExpr.length) return x
                return x
            }

            fun parseExpression(): Double {
                var x = parseTerm()
                while (true) {
                    if (eat('+'.code)) x += parseTerm()
                    else if (eat('-'.code)) x -= parseTerm()
                    else return x
                }
            }

            fun parseTerm(): Double {
                var x = parseFactor()
                while (true) {
                    if (eat('*'.code)) x *= parseFactor()
                    else if (eat('/'.code)) x /= parseFactor()
                    else return x
                }
            }

            fun parseFactor(): Double {
                if (eat('+'.code)) return parseFactor()
                if (eat('-'.code)) return -parseFactor()
                val x: Double
                val startPos = pos
                if (eat('('.code)) {
                    x = parseExpression()
                    eat(')'.code)
                } else if (ch >= '0'.code && ch <= '9'.code || ch == '.'.code) {
                    while (ch >= '0'.code && ch <= '9'.code || ch == '.'.code) nextChar()
                    x = cleanExpr.substring(startPos, pos).toDouble()
                } else {
                    return 0.0
                }
                return x
            }
        }.parse()
    } catch (e: Exception) {
        0.0
    }
}
