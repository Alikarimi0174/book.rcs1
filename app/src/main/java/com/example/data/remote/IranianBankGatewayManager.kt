package com.example.data.remote

import com.example.model.PaymentReceipt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Exam Access Manager for unlocking educational exams via instructor class access code
 * or free learner scholarship without collecting bank card credentials in-app.
 */
object IranianBankGatewayManager {

    enum class GatewayType(val code: String, val persianName: String) {
        FREE_SCHOLARSHIP("FREE_SCHOLARSHIP", "فعال‌سازی رایگان آموزشی (بورسیه فراگیر)"),
        INSTRUCTOR_CLASS_CODE("INSTRUCTOR_CODE", "ثبت کد کلاسی مربی")
    }

    data class ExamUnlockRequest(
        val method: GatewayType,
        val amountRials: Long,
        val nationalCode: String,
        val description: String,
        val invoiceId: String = UUID.randomUUID().toString().take(8).uppercase(Locale.US)
    )

    fun verifyExamUnlock(
        request: ExamUnlockRequest,
        examTitle: String,
        accessLabel: String
    ): PaymentReceipt {
        val trackingCode = "ACT-${(100000..999999).random()}"
        val formattedDate = SimpleDateFormat("yyyy/MM/dd - HH:mm", Locale.US).format(Date())

        return PaymentReceipt(
            transactionId = "ACT-${System.currentTimeMillis()}",
            trackingCode = trackingCode,
            amountRials = request.amountRials,
            title = examTitle,
            date = formattedDate,
            status = "فعال‌سازی موفق",
            cardNumberMasked = accessLabel,
            gatewayProvider = request.method.persianName
        )
    }
}
