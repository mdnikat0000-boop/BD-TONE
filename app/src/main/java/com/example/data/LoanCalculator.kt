package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToLong

data class EmiCalculationResult(
    val principal: Double,
    val annualRatePercent: Double,
    val tenureMonths: Int,
    val processingFeePercent: Double,
    val processingFee: Double,
    val monthlyEmi: Double,
    val totalInterest: Double,
    val totalPayable: Double,
)

data class AmortizationRow(
    val month: Int,
    val emi: Double,
    val principalPaid: Double,
    val interestPaid: Double,
    val remainingBalance: Double,
)

object LoanCalculator {

    fun calculate(
        principal: Double,
        annualRatePercent: Double,
        tenureMonths: Int,
        processingFeePercent: Double = 1.0,
    ): EmiCalculationResult {
        val safePrincipal = principal.coerceAtLeast(0.0)
        val safeMonths = tenureMonths.coerceAtLeast(1)
        val safeRate = annualRatePercent.coerceAtLeast(0.0)
        val monthlyRate = safeRate / 12.0 / 100.0

        val emi = if (monthlyRate == 0.0) {
            safePrincipal / safeMonths
        } else {
            val factor = (1.0 + monthlyRate).pow(safeMonths.toDouble())
            safePrincipal * monthlyRate * factor / (factor - 1.0)
        }

        val roundedEmi = emi.roundToLong().toDouble()
        val totalPayable = roundedEmi * safeMonths
        val totalInterest = (totalPayable - safePrincipal).coerceAtLeast(0.0)
        val fee = (safePrincipal * processingFeePercent / 100.0).roundToLong().toDouble()

        return EmiCalculationResult(
            principal = safePrincipal,
            annualRatePercent = safeRate,
            tenureMonths = safeMonths,
            processingFeePercent = processingFeePercent,
            processingFee = fee,
            monthlyEmi = roundedEmi,
            totalInterest = totalInterest,
            totalPayable = totalPayable,
        )
    }

    fun buildSchedule(
        principal: Double,
        annualRatePercent: Double,
        tenureMonths: Int,
    ): List<AmortizationRow> {
        val result = calculate(principal, annualRatePercent, tenureMonths)
        val monthlyRate = annualRatePercent.coerceAtLeast(0.0) / 12.0 / 100.0
        var balance = principal.coerceAtLeast(0.0)
        val rows = mutableListOf<AmortizationRow>()

        for (month in 1..tenureMonths.coerceAtLeast(1)) {
            val interestForMonth = (balance * monthlyRate).roundToLong().toDouble()
            val principalForMonth = if (month == tenureMonths) {
                balance
            } else {
                (result.monthlyEmi - interestForMonth).coerceAtLeast(0.0).coerceAtMost(balance)
            }
            balance = (balance - principalForMonth).coerceAtLeast(0.0)
            val actualEmi = if (month == tenureMonths) {
                principalForMonth + interestForMonth
            } else {
                result.monthlyEmi
            }
            rows.add(
                AmortizationRow(
                    month = month,
                    emi = actualEmi,
                    principalPaid = principalForMonth,
                    interestPaid = interestForMonth,
                    remainingBalance = balance,
                )
            )
        }
        return rows
    }

    fun formatBdt(amount: Double): String {
        val negative = amount < 0
        val rounded = kotlin.math.abs(amount).roundToLong()
        val formatted = formatSouthAsianGrouping(rounded)
        return if (negative) "-৳$formatted" else "৳$formatted"
    }

    fun formatNumber(value: Long): String = formatSouthAsianGrouping(value)

    private fun formatSouthAsianGrouping(number: Long): String {
        val digits = number.toString()
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        var remaining = digits.dropLast(3)
        val parts = mutableListOf<String>()
        while (remaining.length > 2) {
            parts.add(0, remaining.takeLast(2))
            remaining = remaining.dropLast(2)
        }
        if (remaining.isNotEmpty()) {
            parts.add(0, remaining)
        }
        return "${parts.joinToString(",")},$lastThree"
    }

    fun formatRate(rate: Double): String {
        return if (rate % 1.0 == 0.0) {
            "${rate.toInt()}%"
        } else {
            String.format(Locale.US, "%.2f%%", rate).trimEnd('0').trimEnd('.')
                .let { if (it.endsWith("%")) it else "$it%" }
        }
    }

    fun formatDate(millis: Long): String {
        val formatter = SimpleDateFormat("dd MMM yyyy", Locale.US)
        return formatter.format(Date(millis))
    }

    fun nextDueDateMillis(createdAtMillis: Long, paidAmount: Double, monthlyEmi: Double): Long {
        val paidInstallments = if (monthlyEmi > 0) (paidAmount / monthlyEmi).toInt() else 0
        val calendar = Calendar.getInstance().apply {
            timeInMillis = createdAtMillis
            add(Calendar.MONTH, paidInstallments + 1)
        }
        return calendar.timeInMillis
    }

    fun generateTrackingCode(sequenceNumber: Long): String {
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val suffix = (1000L + sequenceNumber).toString()
        return "BDL-$year-$suffix"
    }
}
