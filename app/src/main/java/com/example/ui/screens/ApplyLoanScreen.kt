package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DisbursementMethod
import com.example.data.LoanCalculator
import com.example.data.LoanCategory
import com.example.ui.ApplyPrefill
import com.example.ui.components.icon
import com.example.ui.theme.BdLoanTheme
import com.example.ui.theme.PlusJakartaSansFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApplyLoanScreen(
    prefill: ApplyPrefill,
    onSubmit: (
        category: LoanCategory,
        applicantName: String,
        phoneNumber: String,
        nidNumber: String,
        occupation: String,
        monthlyIncome: Double,
        address: String,
        loanAmount: Double,
        tenureMonths: Int,
        disbursementMethod: DisbursementMethod,
        disbursementAccount: String,
        purpose: String,
        documentUri: String?,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    var selectedCategory by remember { mutableStateOf(prefill.category) }
    var applicantName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var nidNumber by remember { mutableStateOf("") }
    var occupation by remember { mutableStateOf("") }
    var monthlyIncomeText by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var loanAmount by remember { mutableDoubleStateOf(prefill.amount) }
    var loanAmountText by remember { mutableStateOf(prefill.amount.toLong().toString()) }
    var tenureMonths by remember { mutableIntStateOf(prefill.tenureMonths) }
    var disbursementMethod by remember { mutableStateOf(DisbursementMethod.BKASH) }
    var disbursementAccount by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf("") }
    var documentUri by remember { mutableStateOf<String?>(null) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var nidError by remember { mutableStateOf<String?>(null) }
    var incomeError by remember { mutableStateOf<String?>(null) }
    var addressError by remember { mutableStateOf<String?>(null) }
    var amountError by remember { mutableStateOf<String?>(null) }
    var accountError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(prefill.version) {
        if (prefill.version > 0) {
            selectedCategory = prefill.category
            loanAmount = prefill.amount.coerceIn(prefill.category.minAmount, prefill.category.maxAmount)
            loanAmountText = loanAmount.toLong().toString()
            tenureMonths = prefill.tenureMonths.coerceIn(3, prefill.category.maxTenureMonths)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                } catch (_: SecurityException) {
                    // Transient picker URI remains readable for the current session.
                }
                documentUri = uri.toString()
            }
        },
    )

    val liveCalc = remember(selectedCategory, loanAmount, tenureMonths) {
        LoanCalculator.calculate(
            principal = loanAmount.coerceIn(selectedCategory.minAmount, selectedCategory.maxAmount),
            annualRatePercent = selectedCategory.annualRatePercent,
            tenureMonths = tenureMonths,
            processingFeePercent = selectedCategory.processingFeePercent,
        )
    }

    val tenureOptions = remember(selectedCategory) {
        listOf(3, 6, 12, 18, 24, 36, 48).filter { it <= selectedCategory.maxTenureMonths }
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
                        text = stringResource(R.string.apply_screen_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "BD LOAN SITE — সহজ ফর্মে আবেদন জমা দিন",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Package selection
            item {
                FormCard(title = stringResource(R.string.apply_select_package)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LoanCategory.entries.forEach { category ->
                            val selected = selectedCategory == category
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedCategory = category
                                    val clamped = loanAmount.coerceIn(category.minAmount, category.maxAmount)
                                    loanAmount = clamped
                                    loanAmountText = clamped.toLong().toString()
                                    if (tenureMonths > category.maxTenureMonths) {
                                        tenureMonths = category.maxTenureMonths
                                    }
                                    amountError = null
                                },
                                label = { Text(category.titleBn, fontWeight = FontWeight.Medium) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (selected) Icons.Rounded.Check else category.icon(),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                modifier = Modifier.testTag("apply_cat_${category.id}"),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${selectedCategory.subtitleBn} • বার্ষিক সুদ ${LoanCalculator.formatRate(selectedCategory.annualRatePercent)} • প্রসেসিং ফি ${LoanCalculator.formatRate(selectedCategory.processingFeePercent)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Live EMI Summary
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "সম্ভাব্য মাসিক কিস্তি (EMI)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                                )
                                Text(
                                    text = LoanCalculator.formatBdt(liveCalc.monthlyEmi),
                                    fontFamily = PlusJakartaSansFamily,
                                    style = MaterialTheme.typography.displayMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BdLoanTheme.extendedColors.goldContainer,
                            ) {
                                Text(
                                    text = "$tenureMonths মাস",
                                    fontFamily = PlusJakartaSansFamily,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = BdLoanTheme.extendedColors.onGoldContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            SummaryMiniItem("মোট সুদ", LoanCalculator.formatBdt(liveCalc.totalInterest))
                            SummaryMiniItem("মোট পরিশোধ", LoanCalculator.formatBdt(liveCalc.totalPayable))
                            SummaryMiniItem("প্রসেসিং ফি", LoanCalculator.formatBdt(liveCalc.processingFee))
                        }
                    }
                }
            }

            // Loan details
            item {
                FormCard(title = stringResource(R.string.apply_section_loan)) {
                    OutlinedTextField(
                        value = loanAmountText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() }
                            loanAmountText = clean
                            clean.toDoubleOrNull()?.let { loanAmount = it }
                            amountError = null
                        },
                        label = { Text(stringResource(R.string.apply_field_amount)) },
                        leadingIcon = { Icon(Icons.Rounded.Payments, contentDescription = null) },
                        supportingText = {
                            Text(
                                text = amountError
                                    ?: "সীমা: ${LoanCalculator.formatBdt(selectedCategory.minAmount)} – ${LoanCalculator.formatBdt(selectedCategory.maxAmount)}",
                            )
                        },
                        isError = amountError != null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apply_amount_input"),
                    )

                    Slider(
                        value = loanAmount.toFloat().coerceIn(
                            selectedCategory.minAmount.toFloat(),
                            selectedCategory.maxAmount.toFloat(),
                        ),
                        onValueChange = { v ->
                            val stepped = ((v / 1000f).roundToInt() * 1000).toDouble()
                                .coerceIn(selectedCategory.minAmount, selectedCategory.maxAmount)
                            loanAmount = stepped
                            loanAmountText = stepped.toLong().toString()
                            amountError = null
                        },
                        valueRange = selectedCategory.minAmount.toFloat()..selectedCategory.maxAmount.toFloat(),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.apply_field_tenure),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        tenureOptions.forEach { months ->
                            FilterChip(
                                selected = tenureMonths == months,
                                onClick = { tenureMonths = months },
                                label = { Text("$months মাস") },
                                modifier = Modifier.testTag("apply_tenure_$months"),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = purpose,
                        onValueChange = { purpose = it },
                        label = { Text(stringResource(R.string.apply_field_purpose)) },
                        singleLine = false,
                        maxLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apply_purpose_input"),
                    )
                }
            }

            // Applicant details
            item {
                FormCard(title = stringResource(R.string.apply_section_applicant)) {
                    OutlinedTextField(
                        value = applicantName,
                        onValueChange = { applicantName = it; nameError = null },
                        label = { Text(stringResource(R.string.apply_field_name)) },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        isError = nameError != null,
                        supportingText = nameError?.let { msg -> { Text(msg) } },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apply_name_input"),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = {
                            val clean = it.filter { c -> c.isDigit() }.take(11)
                            phoneNumber = clean
                            phoneError = null
                        },
                        label = { Text(stringResource(R.string.apply_field_phone)) },
                        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                        isError = phoneError != null,
                        supportingText = phoneError?.let { msg -> { Text(msg) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apply_phone_input"),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = nidNumber,
                        onValueChange = {
                            nidNumber = it.filter { c -> c.isDigit() }.take(17)
                            nidError = null
                        },
                        label = { Text(stringResource(R.string.apply_field_nid)) },
                        leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                        isError = nidError != null,
                        supportingText = nidError?.let { msg -> { Text(msg) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apply_nid_input"),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = occupation,
                        onValueChange = { occupation = it },
                        label = { Text(stringResource(R.string.apply_field_occupation)) },
                        leadingIcon = { Icon(Icons.Rounded.Work, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apply_occupation_input"),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = monthlyIncomeText,
                        onValueChange = {
                            monthlyIncomeText = it.filter { c -> c.isDigit() }
                            incomeError = null
                        },
                        label = { Text(stringResource(R.string.apply_field_income)) },
                        leadingIcon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
                        isError = incomeError != null,
                        supportingText = incomeError?.let { msg -> { Text(msg) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apply_income_input"),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it; addressError = null },
                        label = { Text(stringResource(R.string.apply_field_address)) },
                        leadingIcon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                        isError = addressError != null,
                        supportingText = addressError?.let { msg -> { Text(msg) } },
                        maxLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apply_address_input"),
                    )
                }
            }

            // Disbursement
            item {
                FormCard(title = stringResource(R.string.apply_section_disbursement)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DisbursementMethod.applicationMethods.forEach { method ->
                            FilterChip(
                                selected = disbursementMethod == method,
                                onClick = { disbursementMethod = method },
                                label = { Text(method.labelBn) },
                                modifier = Modifier.testTag("apply_method_${method.id}"),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = disbursementAccount,
                        onValueChange = { disbursementAccount = it; accountError = null },
                        label = {
                            Text(
                                if (disbursementMethod == DisbursementMethod.BANK) {
                                    "ব্যাংক নাম ও অ্যাকাউন্ট নম্বর"
                                } else {
                                    "${disbursementMethod.labelBn} নম্বর"
                                },
                            )
                        },
                        isError = accountError != null,
                        supportingText = accountError?.let { msg -> { Text(msg) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (disbursementMethod == DisbursementMethod.BANK) {
                                KeyboardType.Text
                            } else {
                                KeyboardType.Phone
                            },
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apply_account_input"),
                    )
                }
            }

            // Optional zero-permission Photo Picker for document
            item {
                FormCard(title = stringResource(R.string.apply_section_document)) {
                    if (documentUri != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            AsyncImage(
                                model = documentUri,
                                contentDescription = stringResource(R.string.cd_attached_doc),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            IconButton(
                                onClick = { documentUri = null },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                        shape = RoundedCornerShape(50),
                                    ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_remove_document),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("apply_pick_doc_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (documentUri == null) {
                                stringResource(R.string.action_pick_document)
                            } else {
                                "অন্য ছবি নির্বাচন করুন"
                            },
                        )
                    }
                }
            }

            // Submit Button
            item {
                Button(
                    onClick = {
                        val income = monthlyIncomeText.toDoubleOrNull() ?: 0.0
                        val requestedAmount = loanAmountText.toDoubleOrNull() ?: 0.0
                        val nidLen = nidNumber.length

                        nameError = if (applicantName.trim().length < 2) "পূর্ণ নাম লিখুন" else null
                        phoneError = if (!Regex("^01[3-9]\\d{8}$").matches(phoneNumber.trim())) {
                            "সঠিক ১১ ডিজিটের মোবাইল নম্বর দিন (01…)"
                        } else null
                        nidError = if (nidLen != 10 && nidLen != 13 && nidLen != 17) {
                            "১০, ১৩ বা ১৭ ডিজিটের সঠিক NID নম্বর দিন"
                        } else null
                        incomeError = if (income < 1_000.0) "সঠিক মাসিক আয় লিখুন" else null
                        addressError = if (address.trim().length < 4) "বর্তমান ঠিকানা লিখুন" else null
                        amountError = if (requestedAmount < selectedCategory.minAmount || requestedAmount > selectedCategory.maxAmount) {
                            "সীমা: ${LoanCalculator.formatBdt(selectedCategory.minAmount)} – ${LoanCalculator.formatBdt(selectedCategory.maxAmount)}"
                        } else null
                        accountError = if (disbursementAccount.trim().length < 5) "অ্যাকাউন্ট / মোবাইল নম্বর দিন" else null

                        val hasError = listOf(
                            nameError, phoneError, nidError, incomeError, addressError, amountError, accountError
                        ).any { it != null }

                        if (!hasError) {
                            onSubmit(
                                selectedCategory,
                                applicantName,
                                phoneNumber,
                                nidNumber,
                                occupation.ifBlank { "উল্লেখ করা হয়নি" },
                                income,
                                address,
                                requestedAmount,
                                tenureMonths,
                                disbursementMethod,
                                disbursementAccount,
                                purpose.ifBlank { selectedCategory.titleBn },
                                documentUri,
                            )
                            applicantName = ""
                            phoneNumber = ""
                            nidNumber = ""
                            occupation = ""
                            monthlyIncomeText = ""
                            address = ""
                            disbursementAccount = ""
                            purpose = ""
                            documentUri = null
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("apply_submit_button"),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_submit),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun FormCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SummaryMiniItem(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f),
        )
        Text(
            text = value,
            fontFamily = PlusJakartaSansFamily,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
}
