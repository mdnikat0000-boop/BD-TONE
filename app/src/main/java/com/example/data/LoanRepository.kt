package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import kotlin.random.Random

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "bd_loan_settings")

class ThemePreferencesStore(private val context: Context) {
    private object PrefKeys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val themePreference: Flow<ThemePreference> = context.settingsDataStore.data.map { prefs ->
        ThemePreference.fromId(prefs[PrefKeys.THEME_MODE] ?: ThemePreference.SYSTEM.id)
    }

    suspend fun setThemePreference(preference: ThemePreference) {
        context.settingsDataStore.edit { prefs ->
            prefs[PrefKeys.THEME_MODE] = preference.id
        }
    }
}

class LoanRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(com.example.R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Google সাইন ইন করা নেই।")
    }

    private fun loansCollection(uid: String) =
        db.collection("users").document(uid).collection("loans")

    private fun companyDoc(uid: String) =
        db.collection("users").document(uid).collection("settings").document("company")

    fun observeLoans(userId: String): Flow<List<LoanApplicationEntity>> = flow {
        val path = "users/$userId/loans"
        emitAll(
            loansCollection(userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LoanApplicationEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLoan(userId: String, loanId: String): Flow<LoanApplicationEntity?> = flow {
        val path = "users/$userId/loans/$loanId"
        emitAll(
            loansCollection(userId)
                .document(loanId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            LoanApplicationEntity::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeRepayments(userId: String, loanId: String): Flow<List<RepaymentEntity>> = flow {
        val path = "users/$userId/loans/$loanId/repayments"
        emitAll(
            loansCollection(userId)
                .document(loanId)
                .collection("repayments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RepaymentEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCompanyProfile(userId: String): Flow<CompanyProfileEntity> = flow {
        val path = "users/$userId/settings/company"
        emitAll(
            companyDoc(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CompanyProfileEntity::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        ) ?: CompanyProfileEntity()
                    } else {
                        CompanyProfileEntity()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitApplication(
        userId: String,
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
    ): Result<String> {
        var docPath = "users/$userId/loans"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "অ্যাকাউন্ট পরিবর্তিত হয়েছে; অনুগ্রহ করে আবার চেষ্টা করুন।" }
            val calc = LoanCalculator.calculate(
                principal = loanAmount,
                annualRatePercent = category.annualRatePercent,
                tenureMonths = tenureMonths,
                processingFeePercent = category.processingFeePercent,
            )
            val docRef = loansCollection(uid).document()
            docPath = docRef.path
            val year = Calendar.getInstance().get(Calendar.YEAR)
            val codeSuffix = Random.nextInt(1000, 9999)
            val trackingCode = "BDL-$year-$codeSuffix"

            val rawPayload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "trackingCode" to trackingCode,
                "categoryId" to category.id,
                "applicantName" to applicantName.trim().take(120),
                "phoneNumber" to phoneNumber.trim().take(20),
                "nidNumber" to nidNumber.trim().take(20),
                "occupation" to occupation.trim().take(120),
                "monthlyIncome" to monthlyIncome.coerceIn(0.0, 1_000_000_000.0),
                "address" to address.trim().take(300),
                "loanAmount" to calc.principal.coerceIn(1.0, 100_000_000.0),
                "tenureMonths" to calc.tenureMonths.coerceIn(1, 60).toLong(),
                "annualRatePercent" to calc.annualRatePercent.coerceIn(0.0, 100.0),
                "processingFee" to calc.processingFee.coerceIn(0.0, 10_000_000.0),
                "monthlyEmi" to calc.monthlyEmi.coerceIn(0.0, 100_000_000.0),
                "totalInterest" to calc.totalInterest.coerceIn(0.0, 500_000_000.0),
                "totalPayable" to calc.totalPayable.coerceIn(0.0, 600_000_000.0),
                "paidAmount" to 0.0,
                "disbursementMethodId" to disbursementMethod.id,
                "disbursementAccount" to disbursementAccount.trim().take(120),
                "purpose" to purpose.trim().take(300),
                "documentUri" to documentUri?.takeIf { it.isNotBlank() }?.take(1000),
                "statusId" to LoanStatus.PENDING.id,
                "reviewNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            @Suppress("UNCHECKED_CAST")
            val payload = rawPayload.filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLoanStatus(
        userId: String,
        loanId: String,
        newStatus: LoanStatus,
        note: String = "",
    ): Result<Unit> {
        val docPath = "users/$userId/loans/$loanId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "অ্যাকাউন্ট পরিবর্তিত হয়েছে।" }
            require(loanId.isNotBlank()) { "Loan ID ফাঁকা হতে পারে না।" }
            loansCollection(uid).document(loanId)
                .update(
                    mapOf(
                        "statusId" to newStatus.id,
                        "reviewNote" to note.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordRepayment(
        userId: String,
        loanId: String,
        amount: Double,
        method: DisbursementMethod,
        referenceId: String,
    ): Result<Unit> {
        val loanPath = "users/$userId/loans/$loanId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "অ্যাকাউন্ট পরিবর্তিত হয়েছে।" }
            require(loanId.isNotBlank()) { "Loan ID ফাঁকা হতে পারে না।" }
            require(amount > 0.0) { "কিস্তির পরিমাণ শূন্যের বেশি হতে হবে।" }

            val loanRef = loansCollection(uid).document(loanId)
            val repaymentRef = loanRef.collection("repayments").document()

            db.runTransaction { tx ->
                val snapshot = tx.get(loanRef)
                val totalPayable = (snapshot.get("totalPayable") as? Number)?.toDouble() ?: 0.0
                val currentPaid = (snapshot.get("paidAmount") as? Number)?.toDouble() ?: 0.0
                val statusId = snapshot.getString("statusId") ?: LoanStatus.PENDING.id
                check(statusId == LoanStatus.APPROVED.id) { "শুধুমাত্র অনুমোদিত লোনে কিস্তি পরিশোধ করা যায়।" }

                val remaining = (totalPayable - currentPaid).coerceAtLeast(0.0)
                val appliedAmount = amount.coerceAtLeast(0.0).coerceAtMost(remaining)
                check(appliedAmount > 0.0) { "কোনো বকেয়া নেই।" }

                val newPaid = (currentPaid + appliedAmount).coerceAtMost(totalPayable)
                val newStatus = if (newPaid >= totalPayable - 0.5) {
                    LoanStatus.PAID.id
                } else {
                    LoanStatus.APPROVED.id
                }

                tx.set(
                    repaymentRef,
                    mapOf(
                        "userId" to uid,
                        "amount" to appliedAmount,
                        "methodId" to method.id,
                        "referenceId" to referenceId.trim().ifEmpty { "MANUAL" }.take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.update(
                    loanRef,
                    mapOf(
                        "paidAmount" to newPaid,
                        "statusId" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, loanPath)
            Result.failure(e)
        }
    }

    suspend fun deleteLoan(userId: String, loanId: String): Result<Unit> {
        val loanPath = "users/$userId/loans/$loanId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "অ্যাকাউন্ট পরিবর্তিত হয়েছে।" }
            require(loanId.isNotBlank()) { "Loan ID ফাঁকা হতে পারে না।" }
            val loanRef = loansCollection(uid).document(loanId)
            val repaymentsSnapshot = loanRef.collection("repayments").get().await()
            val batch = db.batch()
            repaymentsSnapshot.documents.forEach { batch.delete(it.reference) }
            batch.delete(loanRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, loanPath)
            Result.failure(e)
        }
    }

    suspend fun saveCompanyProfile(userId: String, profile: CompanyProfileEntity): Result<Unit> {
        val docPath = "users/$userId/settings/company"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "অ্যাকাউন্ট পরিবর্তিত হয়েছে।" }
            val ref = companyDoc(uid)
            val existing = ref.get().await()
            val cleanName = profile.companyName.trim().ifEmpty { "BD LOAN SITE" }.take(120)
            val cleanTagline = profile.tagline.trim().ifEmpty { "সহজ ও স্বচ্ছ লোন ব্যবস্থাপনা" }.take(200)
            val cleanHotline = profile.hotline.trim().take(40)
            val cleanEmail = profile.email.trim().take(120)
            val cleanAddress = profile.officeAddress.trim().take(300)
            val cleanHours = profile.businessHours.trim().take(150)

            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "companyName" to cleanName,
                        "tagline" to cleanTagline,
                        "hotline" to cleanHotline,
                        "email" to cleanEmail,
                        "officeAddress" to cleanAddress,
                        "businessHours" to cleanHours,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "companyName" to cleanName,
                        "tagline" to cleanTagline,
                        "hotline" to cleanHotline,
                        "email" to cleanEmail,
                        "officeAddress" to cleanAddress,
                        "businessHours" to cleanHours,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
