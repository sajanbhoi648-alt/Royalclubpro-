package com.example.data.firebase

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.domain.model.AdminProfile
import com.example.domain.model.AnnouncementItem
import com.example.domain.model.BidReferenceItem
import com.example.domain.model.DepositRecord
import com.example.domain.model.MarketDataSanitizer
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.MemberProfile
import com.example.domain.model.MembershipTier
import com.example.domain.model.NotificationCategory
import com.example.domain.model.NotificationItem
import com.example.domain.model.PassbookReferenceItem
import com.example.domain.model.PayoutDetails
import com.example.domain.model.SupportCategory
import com.example.domain.model.SupportTicket
import com.example.domain.model.TicketPriority
import com.example.domain.model.TicketStatus
import com.example.domain.model.UserRole
import com.example.domain.model.WithdrawalRecord
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class FirestoreUserDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberId: String = "",
    val fullName: String = "Royal Club Member",
    val email: String = "",
    val phone: String = "",
    val tier: String = MembershipTier.ROYAL_SILVER.name,
    val walletBalance: Double = 0.0,
    val upiIdOrPhone: String = "",
    val accountHolderName: String = "",
    val bankAccountNumber: String = "",
    val ifscCode: String = "",
    val bankName: String = "",
    val appLanguage: String = "हिन्दी",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toMemberProfile(): MemberProfile {
        val resolvedTier = MembershipTier.entries.firstOrNull { it.name == tier } ?: MembershipTier.ROYAL_SILVER
        val rounded = kotlin.math.round(walletBalance * 10.0) / 10.0
        val badgeVal = if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
        val resolvedMemberId = memberId.ifBlank {
            if (userId.isNotBlank()) "RCP-${userId.take(6).uppercase()}" else ""
        }
        return MemberProfile(
            memberId = resolvedMemberId,
            fullName = fullName,
            email = email,
            phone = phone,
            tier = resolvedTier,
            memberSince = "2026",
            statusLabel = "ACTIVE MEMBER",
            securityScore = 95,
            isEmailVerified = email.isNotBlank(),
            isPhoneVerified = phone.isNotBlank(),
            role = UserRole.MEMBER,
            referenceBadgeValue = badgeVal
        )
    }

    fun toPayoutDetails(): PayoutDetails = PayoutDetails(
        upiIdOrPhone = upiIdOrPhone,
        accountHolderName = accountHolderName.ifBlank { fullName },
        bankAccountNumber = bankAccountNumber,
        ifscCode = ifscCode,
        bankName = bankName
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreBidDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val marketName: String = "",
    val sessionLabel: String = "OPEN",
    val referenceValue: String = "",
    val dateLabel: String = "",
    val statusLabel: String = "PLACED",
    val gameType: String = "",
    val numberValue: String = "",
    val amount: Double = 10.0,
    val multiplier: Long = 95L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): BidReferenceItem = BidReferenceItem(
        id = id,
        marketName = marketName,
        sessionLabel = sessionLabel,
        referenceValue = referenceValue,
        dateLabel = dateLabel,
        statusLabel = statusLabel,
        gameType = gameType,
        numberValue = numberValue,
        amount = amount,
        multiplier = multiplier.toInt()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestorePassbookDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val referenceCode: String = "",
    val dateTimeLabel: String = "",
    val categoryLabel: String = "DEBIT",
    val transactionType: String = "BID PLACED",
    val gameType: String = "",
    val session: String = "OPEN",
    val numberValue: String = "-",
    val debit: Boolean = true,
    val amount: Double = 0.0,
    val balanceBefore: Double = 0.0,
    val balanceAfter: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): PassbookReferenceItem = PassbookReferenceItem(
        id = id,
        title = title,
        referenceCode = referenceCode,
        dateTimeLabel = dateTimeLabel,
        categoryLabel = categoryLabel,
        transactionType = transactionType,
        gameType = gameType,
        session = session,
        numberValue = numberValue,
        isDebit = debit,
        amount = amount,
        balanceBefore = balanceBefore,
        balanceAfter = balanceAfter
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreDepositDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val method: String = "UPI",
    val amount: Double = 0.0,
    val status: String = "CREDITED",
    val timestampLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): DepositRecord = DepositRecord(
        id = id,
        method = method,
        amount = amount,
        status = status,
        timestamp = timestampLabel
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreWithdrawalDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val destination: String = "",
    val amount: Double = 0.0,
    val status: String = "PENDING",
    val timestampLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): WithdrawalRecord = WithdrawalRecord(
        id = id,
        destination = destination,
        amount = amount,
        status = status,
        timestamp = timestampLabel
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreSupportTicketDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "",
    val category: String = SupportCategory.ACCOUNT_ACCESS.name,
    val priority: String = TicketPriority.NORMAL.name,
    val message: String = "",
    val status: String = TicketStatus.OPEN.name,
    val createdAtLabel: String = "",
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): SupportTicket = SupportTicket(
        id = id,
        subject = subject,
        category = SupportCategory.entries.firstOrNull { it.name == category } ?: SupportCategory.ACCOUNT_ACCESS,
        priority = TicketPriority.entries.firstOrNull { it.name == priority } ?: TicketPriority.NORMAL,
        message = message,
        status = TicketStatus.entries.firstOrNull { it.name == status } ?: TicketStatus.OPEN,
        createdAt = createdAtLabel,
        adminReply = adminReply
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreNotificationDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = NotificationCategory.ANNOUNCEMENT.name,
    val dateLabel: String = "",
    val timeLabel: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): NotificationItem = NotificationItem(
        id = id,
        title = title,
        description = description,
        category = NotificationCategory.entries.firstOrNull { it.name == category }
            ?: NotificationCategory.ANNOUNCEMENT,
        dateLabel = dateLabel,
        timeLabel = timeLabel,
        isRead = read
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreMarketDoc(
    @DocumentId val id: String? = null,
    val marketName: String? = null,
    val openTime: String? = null,
    val closeTime: String? = null,
    val resultDisplay: String? = null,
    val openStatus: Boolean? = null,
    val chartRows: List<String?>? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(fallbackIndex: Int = 0): MarketScheduleItem {
        val raw = MarketScheduleItem(
            id = id.orEmpty(),
            marketName = marketName.orEmpty(),
            openTime = openTime.orEmpty(),
            closeTime = closeTime.orEmpty(),
            resultDisplay = resultDisplay.orEmpty(),
            isOpen = openStatus ?: true,
            chartRows = chartRows.orEmpty().mapNotNull { entry ->
                val cleanEntry = entry ?: return@mapNotNull null
                val idx = cleanEntry.indexOf('|')
                if (idx <= 0) null else cleanEntry.substring(0, idx) to cleanEntry.substring(idx + 1)
            }
        )
        return MarketDataSanitizer.sanitizeItem(raw, fallbackIndex)
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreAnnouncementDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val summary: String = "",
    val fullContent: String = "",
    val badge: String = "OFFICIAL",
    val timestampLabel: String = "",
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): AnnouncementItem = AnnouncementItem(
        id = id,
        title = title,
        summary = summary,
        fullContent = fullContent,
        badge = badge,
        timestamp = timestampLabel,
        isPinned = pinned
    )
}

class FirebaseFirestoreRepository(
    private val db: FirebaseFirestore?,
    private val auth: FirebaseAuth?
) {
    constructor(context: Context) : this(
        safeFirebaseFirestore(context),
        safeFirebaseAuth(context)
    )

    private fun requireDb(): FirebaseFirestore {
        return db ?: throw IllegalStateException("Cloud Firestore is not initialized in this build.")
    }

    private fun requireUserId(): String {
        return auth?.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.take(120).ifBlank { "doc_${System.currentTimeMillis()}" }
    }

    fun observeUserAccount(userId: String): Flow<FirestoreUserDoc?> {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val firestore = db ?: return emptyFlow()
        val path = "users/$userId"
        return firestore.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(FirestoreUserDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                handleStreamError(error, OperationType.GET, path, userId)
                throw error
            }
    }

    fun observeBids(userId: String): Flow<List<BidReferenceItem>> {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val firestore = db ?: return emptyFlow()
        val path = "users/$userId/bids"
        return firestore.collection("users").document(userId).collection("bids")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FirestoreBidDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    fun observePassbook(userId: String): Flow<List<PassbookReferenceItem>> {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val firestore = db ?: return emptyFlow()
        val path = "users/$userId/passbook"
        return firestore.collection("users").document(userId).collection("passbook")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FirestorePassbookDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    fun observeDeposits(userId: String): Flow<List<DepositRecord>> {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val firestore = db ?: return emptyFlow()
        val path = "users/$userId/deposits"
        return firestore.collection("users").document(userId).collection("deposits")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FirestoreDepositDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    fun observeWithdrawals(userId: String): Flow<List<WithdrawalRecord>> {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val firestore = db ?: return emptyFlow()
        val path = "users/$userId/withdrawals"
        return firestore.collection("users").document(userId).collection("withdrawals")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FirestoreWithdrawalDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    fun observeSupportTickets(userId: String): Flow<List<SupportTicket>> {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val firestore = db ?: return emptyFlow()
        val path = "users/$userId/supportTickets"
        return firestore.collection("users").document(userId).collection("supportTickets")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FirestoreSupportTicketDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    fun observeNotifications(userId: String): Flow<List<NotificationItem>> {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val firestore = db ?: return emptyFlow()
        val path = "users/$userId/notifications"
        return firestore.collection("users").document(userId).collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FirestoreNotificationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    fun observeMarkets(userId: String): Flow<List<MarketScheduleItem>> {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val firestore = db ?: return emptyFlow()
        val path = "markets"
        return firestore.collection("markets")
            .snapshots()
            .map { snapshot ->
                val rawItems = snapshot.documents.mapIndexedNotNull { idx, doc ->
                    runCatching {
                        doc.toObject(
                            FirestoreMarketDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.toDomain(idx)
                    }.getOrNull()
                }
                MarketDataSanitizer.sanitizeList(rawItems)
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    fun observeAnnouncements(userId: String): Flow<List<AnnouncementItem>> {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val firestore = db ?: return emptyFlow()
        val path = "announcements"
        return firestore.collection("announcements")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FirestoreAnnouncementDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    private fun handleStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: error
        if (auth?.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun ensureUserAccountInitialized(
        user: FirebaseUser,
        overrideFullName: String = "",
        overridePhone: String = ""
    ): Result<Unit> {
        val uid = user.uid
        val docPath = "users/$uid"
        return try {
            val firestore = requireDb()
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user changed; refusing cross-user bootstrap." }
            val userRef = firestore.collection("users").document(uid)
            val existing = userRef.get().await()
            if (!existing.exists()) {
                val safeName = overrideFullName.trim()
                    .ifBlank { user.displayName ?: user.email?.substringBefore("@") ?: "Royal Member" }
                    .trim()
                    .take(120)
                    .ifBlank { "Royal Member" }
                val safePhone = overridePhone.trim().ifBlank { user.phoneNumber ?: "" }.take(32)
                val memberCode = "RCP-${uid.take(4).uppercase(Locale.US)}-VIP"
                val nowFmt = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date())
                val timeFmt = SimpleDateFormat("hh:mm a", Locale.US).format(Date())

                val batch = firestore.batch()
                val userPayload = mapOf(
                    "userId" to uid,
                    "memberId" to memberCode,
                    "fullName" to safeName,
                    "email" to (user.email ?: "").take(160),
                    "phone" to safePhone,
                    "tier" to MembershipTier.ROYAL_GOLD.name,
                    "walletBalance" to 0.0,
                    "upiIdOrPhone" to "",
                    "accountHolderName" to safeName,
                    "bankAccountNumber" to "",
                    "ifscCode" to "",
                    "bankName" to "",
                    "appLanguage" to "हिन्दी",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(userRef, userPayload)

                val welcomeNotifRef = userRef.collection("notifications").document("notif_welcome")
                batch.set(
                    welcomeNotifRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Welcome to ROYAL CLUB PRO",
                        "description" to "Your account is connected to Cloud Firestore for secure wallet, bids, and passbook persistence.",
                        "category" to NotificationCategory.SECURITY.name,
                        "dateLabel" to nowFmt,
                        "timeLabel" to timeFmt,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun verifyAdminAccess(user: FirebaseUser): Result<AdminProfile> {
        val uid = user.uid
        val docPath = "admins/$uid"
        return try {
            val firestore = requireDb()
            val adminSnap = firestore.collection("admins").document(uid).get().await()
            val isSuperAdminEmail = user.email.equals("sitarambhagavandhole@gmail.com", ignoreCase = true) && user.isEmailVerified
            if (adminSnap.exists() || isSuperAdminEmail) {
                val nowFmt = SimpleDateFormat("dd MMM • hh:mm a", Locale.US).format(Date())
                Result.success(
                    AdminProfile(
                        adminId = uid,
                        fullName = adminSnap.getString("fullName")
                            ?: user.displayName
                            ?: user.email?.substringBefore("@")
                            ?: "Royal Admin",
                        email = user.email.orEmpty(),
                        roleLabel = adminSnap.getString("roleLabel") ?: "Super Administrator",
                        lastLoginAt = nowFmt
                    )
                )
            } else {
                Result.failure(SecurityException("This account does not have Administrator permissions in Firestore."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordBidsAndPassbook(
        uid: String,
        newBalance: Double,
        bids: List<BidReferenceItem>,
        ledgerEntries: List<PassbookReferenceItem>
    ): Result<Unit> {
        val docPath = "users/$uid/bids"
        return try {
            val firestore = requireDb()
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user changed; refusing cross-user write." }
            val userRef = firestore.collection("users").document(uid)
            val batch = firestore.batch()
            batch.update(
                userRef,
                mapOf(
                    "walletBalance" to newBalance.coerceAtLeast(0.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            bids.forEach { bid ->
                val bidRef = userRef.collection("bids").document(sanitizeId(bid.id))
                batch.set(
                    bidRef,
                    mapOf(
                        "userId" to uid,
                        "marketName" to bid.marketName.take(80),
                        "sessionLabel" to bid.sessionLabel.take(32),
                        "referenceValue" to bid.referenceValue.take(40),
                        "dateLabel" to bid.dateLabel.take(64),
                        "statusLabel" to bid.statusLabel,
                        "gameType" to bid.gameType.take(80),
                        "numberValue" to bid.numberValue.take(40),
                        "amount" to bid.amount.coerceIn(1.0, 1000000.0),
                        "multiplier" to bid.multiplier.toLong().coerceIn(1L, 100000L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            ledgerEntries.forEach { txn ->
                val txnRef = userRef.collection("passbook").document(sanitizeId(txn.id))
                batch.set(
                    txnRef,
                    mapOf(
                        "userId" to uid,
                        "title" to txn.title.take(120),
                        "referenceCode" to txn.referenceCode.take(64),
                        "dateTimeLabel" to txn.dateTimeLabel.take(64),
                        "categoryLabel" to txn.categoryLabel,
                        "transactionType" to txn.transactionType.take(48),
                        "gameType" to txn.gameType.take(80),
                        "session" to txn.session.take(32),
                        "numberValue" to txn.numberValue.take(40),
                        "debit" to txn.isDebit,
                        "amount" to txn.amount.coerceIn(1.0, 10000000.0),
                        "balanceBefore" to txn.balanceBefore.coerceAtLeast(0.0),
                        "balanceAfter" to txn.balanceAfter.coerceAtLeast(0.0),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordDeposit(
        uid: String,
        newBalance: Double,
        deposit: DepositRecord,
        ledger: PassbookReferenceItem
    ): Result<Unit> {
        val docPath = "users/$uid/deposits/${deposit.id}"
        return try {
            val firestore = requireDb()
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user changed; refusing cross-user write." }
            val userRef = firestore.collection("users").document(uid)
            val batch = firestore.batch()
            batch.update(
                userRef,
                mapOf(
                    "walletBalance" to newBalance.coerceAtLeast(0.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("deposits").document(sanitizeId(deposit.id)),
                mapOf(
                    "userId" to uid,
                    "method" to deposit.method.take(64),
                    "amount" to deposit.amount.coerceIn(10.0, 10000000.0),
                    "status" to deposit.status,
                    "timestampLabel" to deposit.timestamp.take(64),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("passbook").document(sanitizeId(ledger.id)),
                mapOf(
                    "userId" to uid,
                    "title" to ledger.title.take(120),
                    "referenceCode" to ledger.referenceCode.take(64),
                    "dateTimeLabel" to ledger.dateTimeLabel.take(64),
                    "categoryLabel" to ledger.categoryLabel,
                    "transactionType" to ledger.transactionType.take(48),
                    "gameType" to ledger.gameType.take(80),
                    "session" to ledger.session.take(32),
                    "numberValue" to ledger.numberValue.take(40),
                    "debit" to ledger.isDebit,
                    "amount" to ledger.amount.coerceIn(1.0, 10000000.0),
                    "balanceBefore" to ledger.balanceBefore.coerceAtLeast(0.0),
                    "balanceAfter" to ledger.balanceAfter.coerceAtLeast(0.0),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordWithdrawal(
        uid: String,
        newBalance: Double,
        withdrawal: WithdrawalRecord,
        ledger: PassbookReferenceItem
    ): Result<Unit> {
        val docPath = "users/$uid/withdrawals/${withdrawal.id}"
        return try {
            val firestore = requireDb()
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user changed; refusing cross-user write." }
            val userRef = firestore.collection("users").document(uid)
            val batch = firestore.batch()
            batch.update(
                userRef,
                mapOf(
                    "walletBalance" to newBalance.coerceAtLeast(0.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("withdrawals").document(sanitizeId(withdrawal.id)),
                mapOf(
                    "userId" to uid,
                    "destination" to withdrawal.destination.take(120),
                    "amount" to withdrawal.amount.coerceIn(100.0, 10000000.0),
                    "status" to "PENDING",
                    "timestampLabel" to withdrawal.timestamp.take(64),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("passbook").document(sanitizeId(ledger.id)),
                mapOf(
                    "userId" to uid,
                    "title" to ledger.title.take(120),
                    "referenceCode" to ledger.referenceCode.take(64),
                    "dateTimeLabel" to ledger.dateTimeLabel.take(64),
                    "categoryLabel" to ledger.categoryLabel,
                    "transactionType" to ledger.transactionType.take(48),
                    "gameType" to ledger.gameType.take(80),
                    "session" to ledger.session.take(32),
                    "numberValue" to ledger.numberValue.take(40),
                    "debit" to ledger.isDebit,
                    "amount" to ledger.amount.coerceIn(1.0, 10000000.0),
                    "balanceBefore" to ledger.balanceBefore.coerceAtLeast(0.0),
                    "balanceAfter" to ledger.balanceAfter.coerceAtLeast(0.0),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfileDetails(
        uid: String,
        fullName: String,
        email: String,
        phone: String
    ): Result<Unit> {
        val docPath = "users/$uid"
        return try {
            val firestore = requireDb()
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user changed; refusing cross-user write." }
            firestore.collection("users").document(uid).update(
                mapOf(
                    "fullName" to fullName.trim().take(120),
                    "email" to email.trim().take(160),
                    "phone" to phone.trim().take(32),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePayoutDetails(
        uid: String,
        details: PayoutDetails
    ): Result<Unit> {
        val docPath = "users/$uid"
        return try {
            val firestore = requireDb()
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user changed; refusing cross-user write." }
            firestore.collection("users").document(uid).update(
                mapOf(
                    "upiIdOrPhone" to details.upiIdOrPhone.take(120),
                    "accountHolderName" to details.accountHolderName.take(120),
                    "bankAccountNumber" to details.bankAccountNumber.take(64),
                    "ifscCode" to details.ifscCode.take(32),
                    "bankName" to details.bankName.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAppLanguage(uid: String, language: String): Result<Unit> {
        val docPath = "users/$uid"
        return try {
            val firestore = requireDb()
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user changed; refusing cross-user write." }
            firestore.collection("users").document(uid).update(
                mapOf(
                    "appLanguage" to language.take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createSupportTicket(uid: String, ticket: SupportTicket): Result<Unit> {
        val docPath = "users/$uid/supportTickets/${ticket.id}"
        return try {
            val firestore = requireDb()
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user changed; refusing cross-user write." }
            firestore.collection("users").document(uid)
                .collection("supportTickets")
                .document(sanitizeId(ticket.id))
                .set(
                    mapOf(
                        "userId" to uid,
                        "subject" to ticket.subject.take(160),
                        "category" to ticket.category.name,
                        "priority" to ticket.priority.name,
                        "message" to ticket.message.take(2000),
                        "status" to TicketStatus.OPEN.name,
                        "createdAtLabel" to ticket.createdAt.take(64),
                        "adminReply" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(uid: String, notificationId: String): Result<Unit> {
        val safeId = sanitizeId(notificationId)
        val docPath = "users/$uid/notifications/$safeId"
        return try {
            val firestore = requireDb()
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user changed; refusing cross-user write." }
            firestore.collection("users").document(uid)
                .collection("notifications")
                .document(safeId)
                .update(
                    mapOf(
                        "read" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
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
}
