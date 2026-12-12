package com.example.bulksms.util

object PhoneUtils {

    /** Оставляет ведущий «+» и только цифры. */
    fun normalize(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val digits = trimmed.filter { it.isDigit() }
        return if (trimmed.startsWith("+")) "+$digits" else digits
    }

    fun isValid(number: String): Boolean {
        val digits = number.filter { it.isDigit() }
        return digits.length in 3..15
    }

    /**
     * Разбирает строку с номерами, разделёнными запятой, точкой с запятой
     * или переводом строки. Пробелы внутри номера сохраняются, поэтому
     * «+7 900 123-45-67» считается одним номером.
     */
    fun parseList(raw: String): List<String> =
        raw.split(',', ';', '\n', '\r')
            .map { normalize(it) }
            .filter { isValid(it) }
            .distinct()

    fun display(number: String): String = number
}
