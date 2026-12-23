package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CompanyProfileEntity
import com.example.data.LoanApplicationEntity
import com.example.data.LoanCalculator
import com.example.data.LoanCategory
import com.example.data.LoanStatus
import com.example.ui.DashboardStats
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LoanApplicationCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.icon
import com.example.ui.theme.BdLoanTheme
import com.example.ui.theme.PlusJakartaSansFamily

@Composable
fun HomeScreen(
    companyProfile: CompanyProfileEntity,
    stats: DashboardStats,
    recentLoans: List<LoanApplicationEntity>,
    onApplyClick: (LoanCategory) -> Unit,
    onOpenCalculator: () -> Unit,
    onViewAllLoans: () -> Unit,
    onFilterLoans: (LoanStatus) -> Unit,
    onLoanClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                HeroDashboardBanner(
                    companyProfile = companyProfile,
                    stats = stats,
                    onApplyClick = { onApplyClick(LoanCategory.PERSONAL) },
                    onCalculatorClick = onOpenCalculator,
                )
            }

            item {
                QuickSummaryGrid(
                    stats = stats,
                    onFilterClick = onFilterLoans,
                )
            }

            val nextDue = stats.nextDueLoan
            if (nextDue != null) {
                item {
                    NextDueCard(
                        loan = nextDue,
                        onClick = { onLoanClick(nextDue.id) },
                    )
                }
            }

            item {
                SectionHeader(title = stringResource(R.string.dashboard_packages_title))
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LoanCategory.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { category ->
                                LoanPackageTile(
                                    category = category,
                                    onClick = { onApplyClick(category) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = stringResource(R.string.dashboard_recent_title),
                    actionLabel = if (recentLoans.isNotEmpty()) stringResource(R.string.action_view_all) else null,
                    onAction = if (recentLoans.isNotEmpty()) onViewAllLoans else null,
                )
            }

            if (recentLoans.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = stringResource(R.string.dashboard_empty_title),
                        subtitle = stringResource(R.string.dashboard_empty_subtitle),
                        actionLabel = stringResource(R.string.action_apply_now),
                        onAction = { onApplyClick(LoanCategory.PERSONAL) },
                    )
                }
            } else {
                items(recentLoans.take(4), key = { it.id }) { loan ->
                    LoanApplicationCard(
                        loan = loan,
                        onClick = { onLoanClick(loan.id) },
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun HeroDashboardBanner(
    companyProfile: CompanyProfileEntity,
    stats: DashboardStats,
    onApplyClick: () -> Unit,
    onCalculatorClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp)),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_loan_hero_bg_1798018733802),
            contentDescription = stringResource(R.string.cd_hero_bg),
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xD9023322),
                            Color(0x99044D32),
                            Color(0x33045E3E),
                        )
                    )
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0x33FFFFFF)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = Color(0xFFF3CE6B),
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column {
                    Text(
                        text = companyProfile.companyName,
                        fontFamily = PlusJakartaSansFamily,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 0.8.sp,
                    )
                    Text(
                        text = companyProfile.tagline,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD5EDE1),
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = stringResource(R.string.dashboard_remaining),
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFCDE9DA),
            )
            Text(
                text = LoanCalculator.formatBdt(stats.totalRemaining),
                fontFamily = PlusJakartaSansFamily,
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "মোট অনুমোদিত: ${LoanCalculator.formatBdt(stats.totalBorrowed)} • পরিশোধিত: ${LoanCalculator.formatBdt(stats.totalPaid)}",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFE0F3EA),
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onApplyClick,
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("home_apply_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE7BD52),
                        contentColor = Color(0xFF1A2506),
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "লোন আবেদন",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                OutlinedButton(
                    onClick = onCalculatorClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_calculator_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0x26FFFFFF),
                        contentColor = Color.White,
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        width = 1.dp,
                        color = Color(0x66FFFFFF),
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "EMI হিসাব",
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickSummaryGrid(
    stats: DashboardStats,
    onFilterClick: (LoanStatus) -> Unit,
) {
    val ext = BdLoanTheme.extendedColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StatMiniCard(
            label = "অপেক্ষমাণ",
            value = "${stats.pendingCount}",
            icon = Icons.Rounded.HourglassTop,
            iconTint = ext.pendingFg,
            iconBg = ext.pendingBg,
            onClick = { onFilterClick(LoanStatus.PENDING) },
            modifier = Modifier
                .weight(1f)
                .testTag("home_stat_pending"),
        )
        StatMiniCard(
            label = "চলমান লোন",
            value = "${stats.approvedCount}",
            icon = Icons.Rounded.CheckCircle,
            iconTint = ext.approvedFg,
            iconBg = ext.approvedBg,
            onClick = { onFilterClick(LoanStatus.APPROVED) },
            modifier = Modifier
                .weight(1f)
                .testTag("home_stat_approved"),
        )
        StatMiniCard(
            label = "পরিশোধিত",
            value = "${stats.paidCount}",
            icon = Icons.Rounded.VerifiedUser,
            iconTint = ext.paidFg,
            iconBg = ext.paidBg,
            onClick = { onFilterClick(LoanStatus.PAID) },
            modifier = Modifier
                .weight(1f)
                .testTag("home_stat_paid"),
        )
    }
}

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column {
                Text(
                    text = value,
                    fontFamily = PlusJakartaSansFamily,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun NextDueCard(
    loan: LoanApplicationEntity,
    onClick: () -> Unit,
) {
    val dueMillis = LoanCalculator.nextDueDateMillis(
        createdAtMillis = loan.createdAtMillis,
        paidAmount = loan.paidAmount,
        monthlyEmi = loan.monthlyEmi,
    )
    val nextAmount = loan.monthlyEmi.coerceAtMost(loan.remainingAmount)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = BdLoanTheme.extendedColors.goldContainer,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BdLoanTheme.extendedColors.gold.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = BdLoanTheme.extendedColors.onGoldContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.dashboard_next_due),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = BdLoanTheme.extendedColors.onGoldContainer.copy(alpha = 0.8f),
                )
                Text(
                    text = "${loan.applicantName} • ${LoanCalculator.formatDate(dueMillis)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = BdLoanTheme.extendedColors.onGoldContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = LoanCalculator.formatBdt(nextAmount),
                fontFamily = PlusJakartaSansFamily,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = BdLoanTheme.extendedColors.onGoldContainer,
            )
        }
    }
}

@Composable
private fun LoanPackageTile(
    category: LoanCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .testTag("package_card_${category.id}")
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = category.icon(),
                        contentDescription = category.titleBn,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = "${LoanCalculator.formatRate(category.annualRatePercent)} বার্ষিক",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = category.titleBn,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${LoanCalculator.formatBdt(category.minAmount)} – ${LoanCalculator.formatBdt(category.maxAmount)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "আবেদন করুন",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
