package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class LoanCategory(
    val id: String,
    val titleBn: String,
    val subtitleBn: String,
    val minAmount: Double,
    val maxAmount: Double,
    val annualRatePercent: Double,
    val processingFeePercent: Double,
    val maxTenureMonths: Int,
) {
    PERSONAL(
        id = "PERSONAL",
        titleBn = "ব্যক্তিগত লোন",
        subtitleBn = "ব্যক্তিগত বা পারিবারিক প্রয়োজনে দ্রুত অর্থায়ন",
        minAmount = 10_000.0,
        maxAmount = 5_00_000.0,
        annualRatePercent = 12.0,
        processingFeePercent = 1.0,
        maxTenureMonths = 36,
    ),
    BUSINESS(
        id = "BUSINESS",
        titleBn = "ব্যবসা লোন",
        subtitleBn = "দোকান, এসএমই ও নতুন ব্যবসার মূলধন সম্প্রসারণ",
        minAmount = 50_000.0,
        maxAmount = 20_00_000.0,
        annualRatePercent = 11.5,
        processingFeePercent = 1.0,
        maxTenureMonths = 48,
    ),
    EMERGENCY(
        id = "EMERGENCY",
        titleBn = "জরুরি লোন",
        subtitleBn = "চিকিৎসা বা জরুরি খরচে সহজ শর্তে দ্রুত সমাধান",
        minAmount = 5_000.0,
        maxAmount = 2_00_000.0,
        annualRatePercent = 10.5,
        processingFeePercent = 0.75,
        maxTenureMonths = 24,
    ),
    EDUCATION(
        id = "EDUCATION",
        titleBn = "শিক্ষা লোন",
        subtitleBn = "টিউশন ফি, ভর্তি ও উচ্চশিক্ষার জন্য সহায়ক লোন",
        minAmount = 15_000.0,
        maxAmount = 8_00_000.0,
        annualRatePercent = 9.0,
        processingFeePercent = 0.5,
        maxTenureMonths = 48,
    );

    companion object {
        fun fromId(id: String): LoanCategory =
            entries.firstOrNull { it.id == id } ?: PERSONAL
    }
}

enum class LoanStatus(val id: String, val labelBn: String) {
    PENDING("PENDING", "অপেক্ষমাণ"),
    APPROVED("APPROVED", "অনুমোদিত"),
    PAID("PAID", "পরিশোধিত"),
    REJECTED("REJECTED", "বাতিল");

    companion object {
        fun fromId(id: String): LoanStatus =
            entries.firstOrNull { it.id == id } ?: PENDING
    }
}

enum class DisbursementMethod(val id: String, val labelBn: String) {
    BKASH("BKASH", "bKash"),
    NAGAD("NAGAD", "Nagad"),
    ROCKET("ROCKET", "Rocket"),
    BANK("BANK", "ব্যাংক"),
    CASH("CASH", "নগদ");

    companion object {
        fun fromId(id: String): DisbursementMethod =
            entries.firstOrNull { it.id == id } ?: BKASH

        val applicationMethods = listOf(BKASH, NAGAD, ROCKET, BANK)
    }
}

enum class ThemePreference(val id: String, val labelBn: String) {
    SYSTEM("SYSTEM", "সিস্টেম"),
    LIGHT("LIGHT", "লাইট"),
    DARK("DARK", "ডার্ক");

    companion object {
        fun fromId(id: String): ThemePreference =
            entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

@Keep
@IgnoreExtraProperties
data class LoanApplicationEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val trackingCode: String = "",
    val categoryId: String = LoanCategory.PERSONAL.id,
    val applicantName: String = "",
    val phoneNumber: String = "",
    val nidNumber: String = "",
    val occupation: String = "",
    val monthlyIncome: Double = 0.0,
    val address: String = "",
    val loanAmount: Double = 0.0,
    val tenureMonths: Long = 12L,
    val annualRatePercent: Double = 12.0,
    val processingFee: Double = 0.0,
    val monthlyEmi: Double = 0.0,
    val totalInterest: Double = 0.0,
    val totalPayable: Double = 0.0,
    val paidAmount: Double = 0.0,
    val disbursementMethodId: String = DisbursementMethod.BKASH.id,
    val disbursementAccount: String = "",
    val purpose: String = "",
    val documentUri: String? = null,
    val statusId: String = LoanStatus.PENDING.id,
    val reviewNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val category: LoanCategory get() = LoanCategory.fromId(categoryId)
    val status: LoanStatus get() = LoanStatus.fromId(statusId)
    val disbursementMethod: DisbursementMethod get() = DisbursementMethod.fromId(disbursementMethodId)
    val tenureMonthsInt: Int get() = tenureMonths.toInt()
    val createdAtMillis: Long get() = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    val updatedAtMillis: Long get() = updatedAt?.toDate()?.time ?: createdAtMillis
    val remainingAmount: Double get() = (totalPayable - paidAmount).coerceAtLeast(0.0)
    val progressFraction: Float
        get() = if (totalPayable <= 0.0) 0f else (paidAmount / totalPayable).toFloat().coerceIn(0f, 1f)
}

@Keep
@IgnoreExtraProperties
data class RepaymentEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val amount: Double = 0.0,
    val methodId: String = DisbursementMethod.BKASH.id,
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val method: DisbursementMethod get() = DisbursementMethod.fromId(methodId)
    val paidAtMillis: Long get() = createdAt?.toDate()?.time ?: System.currentTimeMillis()
}

@Keep
@IgnoreExtraProperties
data class CompanyProfileEntity(
    val userId: String = "",
    val companyName: String = "BD LOAN SITE",
    val tagline: String = "সহজ ও স্বচ্ছ লোন ব্যবস্থাপনা",
    val hotline: String = "+880 1700-000000",
    val email: String = "support@bdloansite.com",
    val officeAddress: String = "মতিঝিল বাণিজ্যিক এলাকা, ঢাকা-১০০০",
    val businessHours: String = "রবি – বৃহঃ, সকাল ৯:৩০ – সন্ধ্যা ৬:০০",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
