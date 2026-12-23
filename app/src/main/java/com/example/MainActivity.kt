package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.LoanRepository
import com.example.data.ThemePreference
import com.example.data.ThemePreferencesStore
import com.example.ui.AppTab
import com.example.ui.LoanViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signOutUser
import com.example.ui.screens.ApplyLoanScreen
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.CompanyScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoanDetailScreen
import com.example.ui.screens.LoansScreen
import com.example.ui.theme.BdLoanSiteTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = applicationContext
            val themeStore = remember(context) { ThemePreferencesStore(context) }
            val themePreference by themeStore.themePreference.collectAsStateWithLifecycle(
                initialValue = ThemePreference.SYSTEM
            )
            val darkTheme = when (themePreference) {
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }
            BdLoanSiteTheme(darkTheme = darkTheme) {
                AppAuthGate(themeStore = themeStore)
            }
        }
    }
}

@Composable
private fun AppAuthGate(themeStore: ThemePreferencesStore) {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            val viewModel: LoanViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        LoanViewModel(
                            repository = LoanRepository(db = db, auth = auth),
                            themeStore = themeStore,
                            currentUserId = user.uid,
                        )
                    }
                },
            )
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val credentialManager = remember(context) { CredentialManager.create(context) }

            BdLoanAppRoot(
                viewModel = viewModel,
                userEmail = user.email,
                userDisplayName = user.displayName,
                onSignOut = {
                    signOutUser(
                        credentialManager = credentialManager,
                        scope = scope,
                    )
                },
            )
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val Destinations = listOf(
    NavDestination(AppTab.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavDestination(AppTab.APPLY, R.string.nav_apply, Icons.Rounded.Description, Icons.Outlined.Description, "nav_apply"),
    NavDestination(AppTab.CALCULATOR, R.string.nav_calculator, Icons.Rounded.Calculate, Icons.Outlined.Calculate, "nav_calculator"),
    NavDestination(AppTab.LOANS, R.string.nav_loans, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_loans"),
    NavDestination(AppTab.COMPANY, R.string.nav_company, Icons.Rounded.Business, Icons.Outlined.Business, "nav_company"),
)

@Composable
fun BdLoanAppRoot(
    viewModel: LoanViewModel,
    userEmail: String? = null,
    userDisplayName: String? = null,
    onSignOut: () -> Unit = {},
) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val allLoans by viewModel.allLoans.collectAsStateWithLifecycle()
    val filteredLoans by viewModel.filteredLoans.collectAsStateWithLifecycle()
    val dashboardStats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val statusFilter by viewModel.statusFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedLoan by viewModel.selectedLoan.collectAsStateWithLifecycle()
    val selectedRepayments by viewModel.selectedLoanRepayments.collectAsStateWithLifecycle()
    val companyProfile by viewModel.companyProfile.collectAsStateWithLifecycle()
    val themePreference by viewModel.themePreference.collectAsStateWithLifecycle()
    val applyPrefill by viewModel.applyPrefill.collectAsStateWithLifecycle()
    val cloudError by viewModel.cloudError.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(cloudError) {
        cloudError?.let { snackbarHostState.showSnackbar(it) }
    }

    val activeDetailLoan = selectedLoan
    if (activeDetailLoan != null) {
        LoanDetailScreen(
            loan = activeDetailLoan,
            repayments = selectedRepayments,
            snackbarHostState = snackbarHostState,
            onBack = { viewModel.closeLoanDetail() },
            onUpdateStatus = { status, note ->
                viewModel.updateLoanStatus(activeDetailLoan.id, status, note)
            },
            onRecordPayment = { amount, method, ref ->
                viewModel.recordRepayment(activeDetailLoan.id, amount, method, ref)
            },
            onDelete = { viewModel.deleteLoan(activeDetailLoan.id) },
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        Destinations.forEach { dest ->
                            val selected = currentTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                    ) {
                        Destinations.forEach { dest ->
                            val selected = currentTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        maxLines = 1,
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    Crossfade(
                        targetState = currentTab,
                        label = "tabTransition",
                    ) { tab ->
                        when (tab) {
                            AppTab.HOME -> HomeScreen(
                                companyProfile = companyProfile,
                                stats = dashboardStats,
                                recentLoans = allLoans,
                                onApplyClick = { category ->
                                    viewModel.openApplyWith(category = category)
                                },
                                onOpenCalculator = { viewModel.selectTab(AppTab.CALCULATOR) },
                                onViewAllLoans = { viewModel.openLoansWithFilter(null) },
                                onFilterLoans = { status -> viewModel.openLoansWithFilter(status) },
                                onLoanClick = { viewModel.openLoanDetail(it) },
                            )

                            AppTab.APPLY -> ApplyLoanScreen(
                                prefill = applyPrefill,
                                onSubmit = { cat, name, phone, nid, occ, income, addr, amt, tenure, method, acct, purpose, docUri ->
                                    viewModel.submitLoanApplication(
                                        category = cat,
                                        applicantName = name,
                                        phoneNumber = phone,
                                        nidNumber = nid,
                                        occupation = occ,
                                        monthlyIncome = income,
                                        address = addr,
                                        loanAmount = amt,
                                        tenureMonths = tenure,
                                        disbursementMethod = method,
                                        disbursementAccount = acct,
                                        purpose = purpose,
                                        documentUri = docUri,
                                        onSuccess = {},
                                    )
                                },
                            )

                            AppTab.CALCULATOR -> CalculatorScreen(
                                onApplyWithCalculation = { category, amount, tenure ->
                                    viewModel.openApplyWith(
                                        category = category,
                                        amount = amount,
                                        tenureMonths = tenure,
                                    )
                                },
                            )

                            AppTab.LOANS -> LoansScreen(
                                loans = filteredLoans,
                                selectedStatus = statusFilter,
                                searchQuery = searchQuery,
                                onStatusSelect = { viewModel.setStatusFilter(it) },
                                onSearchChange = { viewModel.setSearchQuery(it) },
                                onLoanClick = { viewModel.openLoanDetail(it) },
                                onNewApplication = { viewModel.openApplyWith() },
                            )

                            AppTab.COMPANY -> CompanyScreen(
                                companyProfile = companyProfile,
                                stats = dashboardStats,
                                themePreference = themePreference,
                                userEmail = userEmail,
                                userDisplayName = userDisplayName,
                                onSaveProfile = { viewModel.saveCompanyProfile(it) },
                                onThemeChange = { viewModel.setThemePreference(it) },
                                onSignOut = onSignOut,
                                onMessage = { viewModel.showMessage(it) },
                            )
                        }
                    }
                }
            }
        }
    }
}
