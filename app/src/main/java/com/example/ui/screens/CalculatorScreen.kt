package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LoanCalculator
import com.example.data.LoanCategory
import com.example.ui.components.EmiDonutChart
import com.example.ui.components.LegendDot
import com.example.ui.theme.BdLoanTheme
import com.example.ui.theme.PlusJakartaSansFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalculatorScreen(
    onApplyWithCalculation: (LoanCategory, Double, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCategory by remember { mutableStateOf(LoanCategory.PERSONAL) }
    var amount by remember { mutableDoubleStateOf(100_000.0) }
    var annualRate by remember { mutableDoubleStateOf(LoanCategory.PERSONAL.annualRatePercent) }
    var tenureMonths by remember { mutableIntStateOf(12) }
    var showSchedule by remember { mutableStateOf(false) }

    val result = remember(amount, annualRate, tenureMonths, selectedCategory) {
        LoanCalculator.calculate(
            principal = amount,
            annualRatePercent = annualRate,
            tenureMonths = tenureMonths,
            processingFeePercent = selectedCategory.processingFeePercent,
        )
    }

    val schedule = remember(amount, annualRate, tenureMonths, showSchedule) {
        if (showSchedule) {
            LoanCalculator.buildSchedule(amount, annualRate, tenureMonths)
        } else {
            emptyList()
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Text(
                        text = stringResource(R.string.calc_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.calc_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LoanCategory.entries.forEach { category ->
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = {
                                    selectedCategory = category
                                    annualRate = category.annualRatePercent
                                    amount = amount.coerceIn(category.minAmount, category.maxAmount)
                                    tenureMonths = tenureMonths.coerceIn(3, category.maxTenureMonths)
                                },
                                label = { Text(category.titleBn) },
                                modifier = Modifier.testTag("calc_preset_${category.id}"),
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.calc_monthly_emi),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = LoanCalculator.formatBdt(result.monthlyEmi),
                            fontFamily = PlusJakartaSansFamily,
                            style = MaterialTheme.typography.displayLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            EmiDonutChart(
                                principal = result.principal,
                                interest = result.totalInterest,
                                size = 140.dp,
                                strokeWidth = 18.dp,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                LegendDot(
                                    color = MaterialTheme.colorScheme.primary,
                                    label = stringResource(R.string.calc_principal),
                                    value = LoanCalculator.formatBdt(result.principal),
                                )
                                LegendDot(
                                    color = BdLoanTheme.extendedColors.gold,
                                    label = stringResource(R.string.calc_interest),
                                    value = LoanCalculator.formatBdt(result.totalInterest),
                                )
                                LegendDot(
                                    color = MaterialTheme.colorScheme.secondary,
                                    label = stringResource(R.string.calc_total_payable),
                                    value = LoanCalculator.formatBdt(result.totalPayable),
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        CalcSliderBlock(
                            label = "লোনের পরিমাণ",
                            valueDisplay = LoanCalculator.formatBdt(amount),
                            value = amount.toFloat(),
                            valueRange = 10_000f..2_000_000f,
                            steps = 0,
                            onValueChange = {
                                amount = ((it / 5_000f).roundToInt() * 5_000).toDouble().coerceIn(10_000.0, 2_000_000.0)
                            },
                            testTag = "calc_amount_slider",
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        CalcSliderBlock(
                            label = stringResource(R.string.calc_annual_rate),
                            valueDisplay = LoanCalculator.formatRate(annualRate),
                            value = annualRate.toFloat(),
                            valueRange = 6f..24f,
                            steps = 35,
                            onValueChange = {
                                annualRate = ((it * 2f).roundToInt() / 2.0).coerceIn(6.0, 24.0)
                            },
                            testTag = "calc_rate_slider",
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        CalcSliderBlock(
                            label = "পরিশোধের মেয়াদ",
                            valueDisplay = "$tenureMonths মাস",
                            value = tenureMonths.toFloat(),
                            valueRange = 3f..60f,
                            steps = 56,
                            onValueChange = {
                                tenureMonths = it.roundToInt().coerceIn(3, 60)
                            },
                            testTag = "calc_tenure_slider",
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = {
                                onApplyWithCalculation(
                                    selectedCategory,
                                    amount.coerceIn(selectedCategory.minAmount, selectedCategory.maxAmount),
                                    tenureMonths.coerceIn(3, selectedCategory.maxTenureMonths),
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("calc_apply_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.action_apply_with_amount),
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { showSchedule = !showSchedule },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("calc_toggle_schedule"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(
                        text = stringResource(R.string.calc_schedule_title),
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = if (showSchedule) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                    )
                }
            }

            if (showSchedule) {
                item {
                    Surface(
                        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = "মাস",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(0.6f),
                            )
                            Text(
                                text = "মূল",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "সুদ",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(0.9f),
                            )
                            Text(
                                text = "বাকি",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1.1f),
                            )
                        }
                    }
                }

                items(schedule, key = { it.month }) { row ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${row.month}",
                                fontFamily = PlusJakartaSansFamily,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(0.6f),
                            )
                            Text(
                                text = LoanCalculator.formatBdt(row.principalPaid),
                                fontFamily = PlusJakartaSansFamily,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = LoanCalculator.formatBdt(row.interestPaid),
                                fontFamily = PlusJakartaSansFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = BdLoanTheme.extendedColors.gold,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(0.9f),
                            )
                            Text(
                                text = LoanCalculator.formatBdt(row.remainingBalance),
                                fontFamily = PlusJakartaSansFamily,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1.1f),
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun CalcSliderBlock(
    label: String,
    valueDisplay: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    testTag: String,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = valueDisplay,
                    fontFamily = PlusJakartaSansFamily,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier.testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
        )
    }
}
