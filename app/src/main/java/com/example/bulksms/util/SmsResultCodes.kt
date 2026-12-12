package com.example.bulksms.util

import android.telephony.SmsManager

object SmsResultCodes {

    fun describe(code: Int): String = when (code) {
        SmsManager.RESULT_ERROR_GENERIC_FAILURE -> "Ошибка отправки (generic failure)"
        SmsManager.RESULT_ERROR_NO_SERVICE -> "Нет сети"
        SmsManager.RESULT_ERROR_NULL_PDU -> "Ошибка PDU"
        SmsManager.RESULT_ERROR_RADIO_OFF -> "Радиомодуль выключен"
        else -> "Ошибка отправки (код $code)"
    }
}
