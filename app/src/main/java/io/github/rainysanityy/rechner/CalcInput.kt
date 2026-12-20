package io.github.rainysanityy.rechner

import io.github.rainysanityy.rechner.engine.CalcEngine

/**
 * Regeln für die Tasteneingabe. Verhindert offensichtlich ungültige Ausdrücke
 * schon beim Tippen; die eigentliche Prüfung macht immer der [CalcEngine].
 */
object CalcInput {

    const val MINUS = '\u2212' // −
    const val TIMES = '\u00D7' // ×
    const val DIVIDE = '\u00F7' // ÷
    const val SQRT = '\u221A' // √
    const val PI = '\u03C0' // π
    const val EULER = 'e'

    val FUNCTIONS: List<String> = listOf("sin", "cos", "tan", "ln", "log")

    private const val NONE = '\u0000'
    private const val BINARY_OPS = "+\u2212\u00D7\u00F7^"

    private fun endsOperand(c: Char): Boolean =
        c.isDigit() || c == ')' || c == '%' || c == '.' || c == '!' || c == PI || c == EULER

    /** Hängt ein Zeichen an, wenn es an dieser Stelle sinnvoll ist; sonst bleibt der Ausdruck unverändert. */
    fun append(expr: String, key: Char): String {
        if (expr.length >= CalcEngine.MAX_LENGTH) return expr
        val last: Char = expr.lastOrNull() ?: NONE

        return when (key) {
            in '0'..'9' -> expr + key

            '.' -> {
                val segment = expr.takeLastWhile { it.isDigit() || it == '.' || it == 'E' }
                when {
                    segment.contains('.') || segment.contains('E') -> expr
                    segment.isEmpty() -> expr + "0."
                    else -> expr + key
                }
            }

            MINUS -> if (last == '+' || last == MINUS) expr.dropLast(1) + key else expr + key

            '+', TIMES, DIVIDE, '^' -> when {
                last == NONE || last == '(' || last == SQRT -> expr
                BINARY_OPS.contains(last) -> {
                    val trimmed = expr.trimEnd { BINARY_OPS.contains(it) }
                    val before: Char = trimmed.lastOrNull() ?: NONE
                    if (before == NONE || before == '(' || before == SQRT) expr else trimmed + key
                }
                else -> expr + key
            }

            '%', '!' -> if (endsOperand(last)) expr + key else expr

            SQRT, '(', PI, EULER -> expr + key

            ')' -> {
                val open = expr.count { it == '(' } - expr.count { it == ')' }
                if (open > 0 && endsOperand(last)) expr + key else expr
            }

            else -> expr
        }
    }

    /** Fügt eine Funktion samt öffnender Klammer ein, z. B. "sin(". */
    fun appendFunction(expr: String, name: String): String {
        if (name !in FUNCTIONS) return expr
        if (expr.length + name.length + 1 > CalcEngine.MAX_LENGTH) return expr
        return "$expr$name("
    }

    /** Löscht ein Zeichen – eine Funktion wie "sin(" wird als Ganzes entfernt. */
    fun backspace(expr: String): String {
        for (name in FUNCTIONS) {
            val token = "$name("
            if (expr.endsWith(token)) return expr.dropLast(token.length)
        }
        return expr.dropLast(1)
    }

    /** Die kombinierte Klammertaste: schließt, wenn das gerade sinnvoll ist, sonst öffnet sie. */
    fun smartParen(expr: String): Char {
        val last: Char = expr.lastOrNull() ?: NONE
        val open = expr.count { it == '(' } - expr.count { it == ')' }
        return if (open > 0 && endsOperand(last)) ')' else '('
    }
}
