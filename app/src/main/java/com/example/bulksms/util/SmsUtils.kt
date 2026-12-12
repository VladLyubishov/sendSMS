package com.example.bulksms.util

import kotlin.math.ceil

object SmsUtils {

    /**
     * Грубая оценка количества SMS-частей. Кириллица кодируется в UCS-2
     * (70 символов на часть), латиница — обычно в GSM-7 (160 символов).
     */
    fun estimateParts(text: String): Int {
        if (text.isEmpty()) return 0
        val unicode = text.any { it.code > 127 }
        val perPart = if (unicode) 70 else 160
        val length = text.length
        if (length <= perPart) return 1
        val perConcatenated = if (unicode) 67 else 153
        return ceil(length.toDouble() / perConcatenated).toInt()
    }
}
