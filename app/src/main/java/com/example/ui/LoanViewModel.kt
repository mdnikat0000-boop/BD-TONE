package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CompanyProfileEntity
import com.example.data.DisbursementMethod
import com.example.data.LoanApplicationEntity
import com.example.data.LoanCategory
import com.example.data.LoanRepository
import com.example.data.LoanStatus
import com.example.data.RepaymentEntity
import com.example.data.ThemePreference
import com.example.data.ThemePreferencesStore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val labelResId: String) {
    HOME("home"),
    APPLY("apply"),
    CALCULATOR("calculator"),
    LOANS("loans"),
    COMPANY("company"),
}

data class ApplyPrefill(
    val category: LoanCategory = LoanCategory.PERSONAL,
    val amount: Double = 50_000.0,
    val tenureMonths: Int = 12,
    val version: Int = 0,
)

data class DashboardStats(
    val totalApplications: Int = 0,
    val pendingCount: Int = 0,
    val approvedCount: Int = 0,
    val paidCount: Int = 0,
    val rejectedCount: Int = 0,
    val totalBorrowed: Double = 0.0,
    val totalPaid: Double = 0.0,
    val totalRemaining: Double = 0.0,
    val nextDueLoan: LoanApplicationEntity? = null,
)

class LoanViewModel(
    private val repository: LoanRepository,
    private val themeStore: ThemePreferencesStore,
    private val currentUserId: String,
) : ViewModel() {

    private val _currentTab = MutableStateFlow(AppTab.HOME)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _selectedLoanId = MutableStateFlow<String?>(null)
    val selectedLoanId: StateFlow<String?> = _selectedLoanId.asStateFlow()

    private val _statusFilter = MutableStateFlow<LoanStatus?>(null)
    val statusFilter: StateFlow<LoanStatus?> = _statusFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _applyPrefill = MutableStateFlow(ApplyPrefill())
    val applyPrefill: StateFlow<ApplyPrefill> = _applyPrefill.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _cloudError = MutableStateFlow<String?>(null)
    val cloudError: StateFlow<String?> = _cloudError.asStateFlow()

    val allLoans: StateFlow<List<LoanApplicationEntity>> = repository.observeLoans(currentUserId)
        .map { loans ->
            _cloudError.value = null
            loans
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing loans", rootError)
            _cloudError.value = "ক্লাউড ডেটা লোড করা যায়নি। ইন্টারনেট সংযোগ পরীক্ষা করুন।"
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val companyProfile: StateFlow<CompanyProfileEntity> = repository.observeCompanyProfile(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing company profile", firestoreError ?: error)
            emit(CompanyProfileEntity())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CompanyProfileEntity())

    val themePreference: StateFlow<ThemePreference> = themeStore.themePreference
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ThemePreference.SYSTEM)

    val dashboardStats: StateFlow<DashboardStats> = allLoans
        .map { loans ->
            val approvedOrPaid = loans.filter {
                it.status == LoanStatus.APPROVED || it.status == LoanStatus.PAID
            }
            val activeLoans = loans.filter { it.status == LoanStatus.APPROVED && it.remainingAmount > 0.0 }
            DashboardStats(
                totalApplications = loans.size,
                pendingCount = loans.count { it.status == LoanStatus.PENDING },
                approvedCount = loans.count { it.status == LoanStatus.APPROVED },
                paidCount = loans.count { it.status == LoanStatus.PAID },
                rejectedCount = loans.count { it.status == LoanStatus.REJECTED },
                totalBorrowed = approvedOrPaid.sumOf { it.loanAmount },
                totalPaid = approvedOrPaid.sumOf { it.paidAmount },
                totalRemaining = activeLoans.sumOf { it.remainingAmount },
                nextDueLoan = activeLoans.minByOrNull { it.createdAtMillis },
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DashboardStats())

    val filteredLoans: StateFlow<List<LoanApplicationEntity>> = combine(
        allLoans,
        statusFilter,
        searchQuery,
    ) { loans, filter, query ->
        val trimmed = query.trim().lowercase()
        loans.filter { loan ->
            val statusMatches = filter == null || loan.status == filter
            val queryMatches = trimmed.isEmpty() ||
                loan.applicantName.lowercase().contains(trimmed) ||
                loan.trackingCode.lowercase().contains(trimmed) ||
                loan.phoneNumber.contains(trimmed) ||
                loan.category.titleBn.lowercase().contains(trimmed)
            statusMatches && queryMatches
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedLoan: StateFlow<LoanApplicationEntity?> = _selectedLoanId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) {
                flowOf(null)
            } else {
                repository.observeLoan(currentUserId, id)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing selected loan", firestoreError ?: error)
                        emit(null)
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedLoanRepayments: StateFlow<List<RepaymentEntity>> = _selectedLoanId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observeRepayments(currentUserId, id)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing repayments", firestoreError ?: error)
                        emit(emptyList())
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun openLoanDetail(loanId: String) {
        _selectedLoanId.value = loanId
    }

    fun closeLoanDetail() {
        _selectedLoanId.value = null
    }

    fun setStatusFilter(status: LoanStatus?) {
        _statusFilter.value = status
    }

    fun openLoansWithFilter(status: LoanStatus?) {
        _statusFilter.value = status
        _selectedLoanId.value = null
        _currentTab.value = AppTab.LOANS
    }

    fun showMessage(message: String) {
        viewModelScope.launch {
            _events.emit(message)
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openApplyWith(
        category: LoanCategory = LoanCategory.PERSONAL,
        amount: Double = category.minAmount.coerceAtLeast(50_000.0).coerceAtMost(category.maxAmount),
        tenureMonths: Int = 12,
    ) {
        val clampedAmount = amount.coerceIn(category.minAmount, category.maxAmount)
        val clampedTenure = tenureMonths.coerceIn(3, category.maxTenureMonths)
        _applyPrefill.value = ApplyPrefill(
            category = category,
            amount = clampedAmount,
            tenureMonths = clampedTenure,
            version = _applyPrefill.value.version + 1,
        )
        _selectedLoanId.value = null
        _currentTab.value = AppTab.APPLY
    }

    fun submitLoanApplication(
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
        onSuccess: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val result = repository.submitApplication(
                userId = currentUserId,
                category = category,
                applicantName = applicantName,
                phoneNumber = phoneNumber,
                nidNumber = nidNumber,
                occupation = occupation,
                monthlyIncome = monthlyIncome,
                address = address,
                loanAmount = loanAmount,
                tenureMonths = tenureMonths,
                disbursementMethod = disbursementMethod,
                disbursementAccount = disbursementAccount,
                purpose = purpose,
                documentUri = documentUri,
            )
            result.onSuccess { newId ->
                _events.emit("আবেদন সফলভাবে ক্লাউডে জমা হয়েছে!")
                _statusFilter.value = null
                _currentTab.value = AppTab.LOANS
                onSuccess(newId)
            }.onFailure {
                _events.emit("আবেদন জমা দেওয়া যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।")
            }
        }
    }

    fun updateLoanStatus(loanId: String, status: LoanStatus, note: String = "") {
        viewModelScope.launch {
            val result = repository.updateLoanStatus(currentUserId, loanId, status, note)
            result.onSuccess {
                val msg = when (status) {
                    LoanStatus.APPROVED -> "লোন আবেদনটি অনুমোদিত হয়েছে"
                    LoanStatus.REJECTED -> "লোন আবেদনটি বাতিল করা হয়েছে"
                    LoanStatus.PAID -> "লোনটি সম্পূর্ণ পরিশোধিত হিসেবে চিহ্নিত হয়েছে"
                    LoanStatus.PENDING -> "লোনটি অপেক্ষমাণ অবস্থায় নেওয়া হয়েছে"
                }
                _events.emit(msg)
            }.onFailure {
                _events.emit("অবস্থা পরিবর্তন করা যায়নি। আবার চেষ্টা করুন।")
            }
        }
    }

    fun recordRepayment(
        loanId: String,
        amount: Double,
        method: DisbursementMethod,
        referenceId: String,
    ) {
        viewModelScope.launch {
            val result = repository.recordRepayment(currentUserId, loanId, amount, method, referenceId)
            result.onSuccess {
                _events.emit("কিস্তি পরিশোধ সফলভাবে সংরক্ষিত হয়েছে")
            }.onFailure {
                _events.emit("কিস্তি সংরক্ষণ করা যায়নি। আবার চেষ্টা করুন।")
            }
        }
    }

    fun deleteLoan(loanId: String) {
        viewModelScope.launch {
            val result = repository.deleteLoan(currentUserId, loanId)
            result.onSuccess {
                if (_selectedLoanId.value == loanId) {
                    _selectedLoanId.value = null
                }
                _events.emit("লোন আবেদনটি মুছে ফেলা হয়েছে")
            }.onFailure {
                _events.emit("আবেদনটি মুছে ফেলা যায়নি। আবার চেষ্টা করুন।")
            }
        }
    }

    fun saveCompanyProfile(profile: CompanyProfileEntity) {
        viewModelScope.launch {
            val result = repository.saveCompanyProfile(currentUserId, profile)
            result.onSuccess {
                _events.emit("কোম্পানির তথ্য ক্লাউডে হালনাগাদ হয়েছে")
            }.onFailure {
                _events.emit("কোম্পানির তথ্য সংরক্ষণ করা যায়নি।")
            }
        }
    }

    fun setThemePreference(preference: ThemePreference) {
        viewModelScope.launch {
            themeStore.setThemePreference(preference)
        }
    }

    private companion object {
        const val TAG = "LoanVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
