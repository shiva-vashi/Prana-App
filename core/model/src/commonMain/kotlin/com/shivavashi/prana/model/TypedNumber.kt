package com.shivavashi.prana.model

/**
 * The digits in what was typed in a number field, [maxDigits] at most. Hindi and other keyboards type
 * digits of their own, such as ५ for 5; they become 0 to 9.
 */
fun typedDigits(text: String, maxDigits: Int): String = text.mapNotNull(::plainDigit).take(maxDigits).joinToString("")

/**
 * Like [typedDigits], for a number that can have 2 decimals; [maxDigits] is for the part before them.
 * Some keyboards offer only a comma for the decimals.
 */
fun typedDecimal(text: String, maxDigits: Int): String {
    val number = text.mapNotNull { if (it == ',' || it == '.') '.' else plainDigit(it) }.joinToString("")
    return Regex("""^\d{0,$maxDigits}(\.\d{0,2})?""").find(number)?.value.orEmpty()
}

private fun plainDigit(char: Char): Char? = char.digitToIntOrNull()?.digitToChar()
