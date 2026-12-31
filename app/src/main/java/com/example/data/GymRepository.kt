package com.example.data

import com.example.core.FormatUtils
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class GymRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val ex = fsError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    // --- User Profile ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> if (snap.exists()) snap.toObject(UserProfile::class.java, est) else null }
                .logFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    suspend fun upsertUserProfile(
        displayName: String,
        email: String,
        role: String,
        preferredLang: String,
        activeGymId: String = "",
        phone: String = ""
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val existing = ref.get().await()
            val safeRole = if (role == "member") "member" else "owner"
            val safeLang = if (preferredLang == "mr") "mr" else "en"
            val safeName = displayName.trim().ifBlank { "Member" }.take(100)
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "role" to safeRole,
                    "preferredLang" to safeLang,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (email.isNotBlank()) updates["email"] = email.trim().take(160)
                if (phone.isNotBlank()) updates["phone"] = phone.trim().take(30)
                if (activeGymId.isNotBlank()) updates["activeGymId"] = activeGymId.trim().take(128)
                ref.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email.trim().take(160),
                    "phone" to phone.trim().take(30),
                    "role" to safeRole,
                    "activeGymId" to activeGymId.trim().take(128),
                    "preferredLang" to safeLang,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLanguage(langCode: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "preferredLang" to if (langCode == "mr") "mr" else "en",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Gyms ---
    fun observeMyGyms(): Flow<List<Gym>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("gyms")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap -> snap.toObjects(Gym::class.java, est).sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
                .logFirestoreErrors(OperationType.LIST, "gyms", uid)
        )
    }

    fun observeAllGymsForAdmin(): Flow<List<Gym>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("gyms")
                .snapshots()
                .map { snap -> snap.toObjects(Gym::class.java, est).sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
                .logFirestoreErrors(OperationType.LIST, "gyms", uid)
        )
    }

    suspend fun createGym(
        name: String,
        city: String,
        address: String,
        phone: String,
        logoUri: String = "",
        logoPreset: String = "crest",
        planTier: SaaSPlanTier = SaaSPlanTier.PRO,
        loadDemoData: Boolean = true
    ): Result<String> {
        var path = "gyms"
        return try {
            val uid = requireUserId()
            val safeName = name.trim().take(80)
            val safeCity = city.trim().take(60)
            require(safeName.length >= 2) { "Gym name must be at least 2 characters" }
            require(safeCity.isNotEmpty()) { "City is required" }

            val gymRef = db.collection("gyms").document()
            path = gymRef.path
            val gymId = gymRef.id
            val trialEnd = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(14)

            val payload = mapOf(
                "ownerId" to uid,
                "name" to safeName,
                "city" to safeCity,
                "address" to address.trim().take(200),
                "phone" to phone.trim().take(30),
                "gymCode" to FormatUtils.generateGymCode(),
                "logoPreset" to if (logoUri.isNotBlank()) "custom" else logoPreset,
                "logoUri" to logoUri.trim().take(500),
                "planTier" to planTier.name,
                "subscriptionStatus" to "TRIAL",
                "trialEndsEpochMs" to trialEnd,
                "monthlyFeeInr" to planTier.monthlyInr,
                "activeMembersCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            gymRef.set(payload).await()

            // Save activeGymId on user profile
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (userSnap.exists()) {
                userRef.update(
                    mapOf("activeGymId" to gymId, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            } else {
                userRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to (auth.currentUser?.displayName ?: "Gym Owner").take(100),
                        "email" to (auth.currentUser?.email ?: "").take(160),
                        "phone" to phone.trim().take(30),
                        "role" to "owner",
                        "activeGymId" to gymId,
                        "preferredLang" to "en",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            if (loadDemoData) {
                seedDemoGymData(gymId, uid)
            }
            Result.success(gymId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGymProfile(
        gymId: String,
        name: String,
        city: String,
        address: String,
        phone: String,
        logoUri: String,
        logoPreset: String
    ): Result<Unit> {
        val path = "gyms/$gymId"
        return try {
            requireUserId()
            db.collection("gyms").document(gymId).update(
                mapOf(
                    "name" to name.trim().take(80),
                    "city" to city.trim().take(60),
                    "address" to address.trim().take(200),
                    "phone" to phone.trim().take(30),
                    "logoUri" to logoUri.trim().take(500),
                    "logoPreset" to logoPreset,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGymSubscription(
        gymId: String,
        planTier: SaaSPlanTier,
        status: String,
        extendDays: Int = 30
    ): Result<Unit> {
        val path = "gyms/$gymId"
        return try {
            requireUserId()
            val endEpoch = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(extendDays.toLong())
            db.collection("gyms").document(gymId).update(
                mapOf(
                    "planTier" to planTier.name,
                    "subscriptionStatus" to status,
                    "monthlyFeeInr" to planTier.monthlyInr,
                    "trialEndsEpochMs" to endEpoch,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Subcollection Observers (all filtered by ownerId for rule alignment) ---
    fun observeMembers(gymId: String): Flow<List<GymMember>> = flow {
        val uid = requireUserId()
        val path = "gyms/$gymId/members"
        emitAll(
            db.collection("gyms").document(gymId).collection("members")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap -> snap.toObjects(GymMember::class.java, est).sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observePlans(gymId: String): Flow<List<MembershipPlan>> = flow {
        val uid = requireUserId()
        val path = "gyms/$gymId/plans"
        emitAll(
            db.collection("gyms").document(gymId).collection("plans")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap -> snap.toObjects(MembershipPlan::class.java, est).sortedBy { it.priceInr } }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeTrainers(gymId: String): Flow<List<Trainer>> = flow {
        val uid = requireUserId()
        val path = "gyms/$gymId/trainers"
        emitAll(
            db.collection("gyms").document(gymId).collection("trainers")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap -> snap.toObjects(Trainer::class.java, est).sortedByDescending { it.rating } }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observePayments(gymId: String): Flow<List<PaymentRecord>> = flow {
        val uid = requireUserId()
        val path = "gyms/$gymId/payments"
        emitAll(
            db.collection("gyms").document(gymId).collection("payments")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap -> snap.toObjects(PaymentRecord::class.java, est).sortedByDescending { it.paidEpochMs } }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeAttendance(gymId: String): Flow<List<AttendanceRecord>> = flow {
        val uid = requireUserId()
        val path = "gyms/$gymId/attendance"
        emitAll(
            db.collection("gyms").document(gymId).collection("attendance")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap -> snap.toObjects(AttendanceRecord::class.java, est).sortedByDescending { it.checkInEpochMs } }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeWorkouts(gymId: String): Flow<List<WorkoutDay>> = flow {
        val uid = requireUserId()
        val path = "gyms/$gymId/workouts"
        emitAll(
            db.collection("gyms").document(gymId).collection("workouts")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap -> snap.toObjects(WorkoutDay::class.java, est) }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeNotifications(gymId: String): Flow<List<GymNotification>> = flow {
        val uid = requireUserId()
        val path = "gyms/$gymId/notifications"
        emitAll(
            db.collection("gyms").document(gymId).collection("notifications")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap -> snap.toObjects(GymNotification::class.java, est).sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeMySupportTickets(): Flow<List<SupportTicket>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("support_tickets")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap -> snap.toObjects(SupportTicket::class.java, est).sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
                .logFirestoreErrors(OperationType.LIST, "support_tickets", uid)
        )
    }

    fun observeAllSupportTicketsForAdmin(): Flow<List<SupportTicket>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("support_tickets")
                .snapshots()
                .map { snap -> snap.toObjects(SupportTicket::class.java, est).sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
                .logFirestoreErrors(OperationType.LIST, "support_tickets", uid)
        )
    }

    // --- Member CRUD ---
    suspend fun addMember(
        gymId: String,
        fullName: String,
        phone: String,
        email: String,
        plan: MembershipPlan?,
        paidAmountInr: Long,
        trainer: Trainer?,
        workoutSplit: String,
        linkCurrentUser: Boolean = false
    ): Result<String> {
        var path = "gyms/$gymId/members"
        return try {
            val uid = requireUserId()
            val safeName = fullName.trim().take(100)
            val safePhone = phone.trim().take(25)
            require(safeName.length >= 2) { "Enter member name" }
            require(safePhone.length >= 5) { "Enter valid mobile number" }

            val docRef = db.collection("gyms").document(gymId).collection("members").document()
            path = docRef.path
            val fee = plan?.priceInr ?: 1500L
            val paid = paidAmountInr.coerceIn(0L, fee)
            val due = (fee - paid).coerceAtLeast(0L)
            val now = System.currentTimeMillis()
            val duration = plan?.durationDays ?: 30L
            val expiry = now + TimeUnit.DAYS.toMillis(duration)
            val status = if (TimeUnit.MILLISECONDS.toDays(expiry - now) <= 7) "EXPIRING" else "ACTIVE"
            val qrToken = "CC-${gymId.take(6).uppercase()}-${docRef.id.take(6).uppercase()}"

            val payload = mapOf(
                "gymId" to gymId,
                "ownerId" to uid,
                "memberUid" to if (linkCurrentUser) uid else "",
                "fullName" to safeName,
                "phone" to safePhone,
                "email" to email.trim().take(160),
                "planId" to (plan?.id ?: ""),
                "planName" to (plan?.name ?: "Monthly Gold").take(80),
                "feeAmountInr" to fee,
                "paidAmountInr" to paid,
                "dueAmountInr" to due,
                "status" to status,
                "expiryEpochMs" to expiry,
                "joinEpochMs" to now,
                "assignedTrainerId" to (trainer?.id ?: ""),
                "assignedTrainerName" to (trainer?.name ?: "Head Coach").take(100),
                "workoutSplit" to workoutSplit.trim().take(120),
                "qrToken" to qrToken,
                "reminderSentCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()

            if (paid > 0L) {
                recordPayment(
                    gymId = gymId,
                    memberId = docRef.id,
                    memberName = safeName,
                    planName = plan?.name ?: "Monthly Gold",
                    amountInr = paid,
                    method = "UPI",
                    memberUid = if (linkCurrentUser) uid else ""
                )
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMember(
        gymId: String,
        memberId: String,
        fullName: String,
        phone: String,
        email: String,
        planName: String,
        status: String,
        assignedTrainerName: String,
        workoutSplit: String,
        dueAmountInr: Long,
        paidAmountInr: Long
    ): Result<Unit> {
        val path = "gyms/$gymId/members/$memberId"
        return try {
            requireUserId()
            db.collection("gyms").document(gymId).collection("members").document(memberId).update(
                mapOf(
                    "fullName" to fullName.trim().take(100),
                    "phone" to phone.trim().take(25),
                    "email" to email.trim().take(160),
                    "planName" to planName.trim().take(80),
                    "status" to status,
                    "assignedTrainerName" to assignedTrainerName.trim().take(100),
                    "workoutSplit" to workoutSplit.trim().take(120),
                    "dueAmountInr" to dueAmountInr.coerceAtLeast(0L),
                    "paidAmountInr" to paidAmountInr.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMember(gymId: String, memberId: String): Result<Unit> {
        val path = "gyms/$gymId/members/$memberId"
        return try {
            requireUserId()
            db.collection("gyms").document(gymId).collection("members").document(memberId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sendExpiryReminder(gymId: String, member: GymMember): Result<Unit> {
        val path = "gyms/$gymId/notifications"
        return try {
            val uid = requireUserId()
            val notifRef = db.collection("gyms").document(gymId).collection("notifications").document()
            val days = FormatUtils.daysRemaining(member.expiryEpochMs)
            val msg = if (days < 0) {
                "${member.fullName}'s ${member.planName} expired ${-days} day(s) ago. Pending due: ${FormatUtils.formatInr(member.dueAmountInr)}."
            } else {
                "Reminder sent to ${member.fullName}: ${member.planName} expires in $days day(s). Due: ${FormatUtils.formatInr(member.dueAmountInr)}."
            }
            notifRef.set(
                mapOf(
                    "gymId" to gymId,
                    "ownerId" to uid,
                    "memberId" to member.id,
                    "memberUid" to member.memberUid,
                    "title" to "Membership Expiry Reminder",
                    "message" to msg.take(400),
                    "category" to "EXPIRY",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            db.collection("gyms").document(gymId).collection("members").document(member.id).update(
                mapOf(
                    "reminderSentCount" to (member.reminderSentCount + 1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Payments ---
    suspend fun recordPayment(
        gymId: String,
        memberId: String,
        memberName: String,
        planName: String,
        amountInr: Long,
        method: String,
        memberUid: String = "",
        transactionRef: String = ""
    ): Result<PaymentRecord> {
        var path = "gyms/$gymId/payments"
        return try {
            val uid = requireUserId()
            val ref = db.collection("gyms").document(gymId).collection("payments").document()
            path = ref.path
            val now = System.currentTimeMillis()
            val receiptNo = FormatUtils.generateReceiptNo()
            val txRef = transactionRef.ifBlank { "RZP_${(100000..999999).random()}" }
            val safeMethod = method.takeIf { it in listOf("RAZORPAY", "UPI", "CASH", "CARD") } ?: "RAZORPAY"

            ref.set(
                mapOf(
                    "gymId" to gymId,
                    "ownerId" to uid,
                    "memberId" to memberId,
                    "memberUid" to memberUid,
                    "memberName" to memberName.trim().take(100),
                    "planName" to planName.trim().take(80),
                    "amountInr" to amountInr.coerceAtLeast(0L),
                    "paymentMethod" to safeMethod,
                    "status" to "PAID",
                    "receiptNo" to receiptNo,
                    "transactionRef" to txRef.take(120),
                    "paidEpochMs" to now,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            // Also reduce member's due balance if member doc exists
            val memRef = db.collection("gyms").document(gymId).collection("members").document(memberId)
            val memSnap = memRef.get().await()
            if (memSnap.exists()) {
                val curPaid = memSnap.getLong("paidAmountInr") ?: 0L
                val curDue = memSnap.getLong("dueAmountInr") ?: 0L
                val newPaid = curPaid + amountInr
                val newDue = (curDue - amountInr).coerceAtLeast(0L)
                val curExpiry = memSnap.getLong("expiryEpochMs") ?: now
                val newExpiry = if (curExpiry < now) now + TimeUnit.DAYS.toMillis(30) else curExpiry
                memRef.update(
                    mapOf(
                        "paidAmountInr" to newPaid,
                        "dueAmountInr" to newDue,
                        "status" to "ACTIVE",
                        "expiryEpochMs" to newExpiry,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            Result.success(
                PaymentRecord(
                    id = ref.id,
                    gymId = gymId,
                    ownerId = uid,
                    memberId = memberId,
                    memberUid = memberUid,
                    memberName = memberName,
                    planName = planName,
                    amountInr = amountInr,
                    paymentMethod = safeMethod,
                    status = "PAID",
                    receiptNo = receiptNo,
                    transactionRef = txRef,
                    paidEpochMs = now,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Plans & Trainers ---
    suspend fun addPlan(
        gymId: String,
        name: String,
        durationDays: Long,
        priceInr: Long,
        description: String,
        features: String
    ): Result<Unit> {
        var path = "gyms/$gymId/plans"
        return try {
            val uid = requireUserId()
            val ref = db.collection("gyms").document(gymId).collection("plans").document()
            path = ref.path
            ref.set(
                mapOf(
                    "gymId" to gymId,
                    "ownerId" to uid,
                    "name" to name.trim().take(80),
                    "durationDays" to durationDays.coerceIn(1L, 1825L),
                    "priceInr" to priceInr.coerceAtLeast(0L),
                    "description" to description.trim().take(300),
                    "features" to features.trim().take(400),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePlan(gymId: String, planId: String): Result<Unit> = runCatching {
        requireUserId()
        db.collection("gyms").document(gymId).collection("plans").document(planId).delete().await()
        Unit
    }.onFailure { if (it is CancellationException) throw it; handleFirestoreError(it, OperationType.DELETE, "gyms/$gymId/plans/$planId") }

    suspend fun addTrainer(
        gymId: String,
        name: String,
        specialty: String,
        phone: String,
        shift: String,
        experienceYears: Long
    ): Result<Unit> {
        var path = "gyms/$gymId/trainers"
        return try {
            val uid = requireUserId()
            val ref = db.collection("gyms").document(gymId).collection("trainers").document()
            path = ref.path
            ref.set(
                mapOf(
                    "gymId" to gymId,
                    "ownerId" to uid,
                    "name" to name.trim().take(100),
                    "specialty" to specialty.trim().take(100),
                    "phone" to phone.trim().take(25),
                    "shift" to shift.trim().take(60),
                    "experienceYears" to experienceYears.coerceIn(0L, 60L),
                    "activeClients" to 0L,
                    "rating" to 4.8,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTrainer(gymId: String, trainerId: String): Result<Unit> = runCatching {
        requireUserId()
        db.collection("gyms").document(gymId).collection("trainers").document(trainerId).delete().await()
        Unit
    }.onFailure { if (it is CancellationException) throw it; handleFirestoreError(it, OperationType.DELETE, "gyms/$gymId/trainers/$trainerId") }

    // --- Attendance ---
    suspend fun logAttendance(
        gymId: String,
        member: GymMember,
        method: String = "QR"
    ): Result<Unit> {
        var path = "gyms/$gymId/attendance"
        return try {
            val uid = requireUserId()
            val ref = db.collection("gyms").document(gymId).collection("attendance").document()
            path = ref.path
            val now = System.currentTimeMillis()
            ref.set(
                mapOf(
                    "gymId" to gymId,
                    "ownerId" to uid,
                    "memberId" to member.id,
                    "memberUid" to member.memberUid,
                    "memberName" to member.fullName.take(100),
                    "checkInEpochMs" to now,
                    "dateKey" to FormatUtils.dateKeyFor(now),
                    "method" to if (method == "MANUAL") "MANUAL" else "QR",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Support Tickets ---
    suspend fun createSupportTicket(
        gymId: String,
        gymName: String,
        subject: String,
        message: String,
        priority: String = "NORMAL"
    ): Result<Unit> {
        var path = "support_tickets"
        return try {
            val uid = requireUserId()
            val ref = db.collection("support_tickets").document()
            path = ref.path
            ref.set(
                mapOf(
                    "gymId" to gymId,
                    "gymName" to gymName.trim().take(80),
                    "ownerId" to uid,
                    "subject" to subject.trim().take(120),
                    "message" to message.trim().take(600),
                    "status" to "OPEN",
                    "priority" to priority,
                    "adminReply" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun replySupportTicket(ticketId: String, reply: String, status: String = "RESOLVED"): Result<Unit> {
        val path = "support_tickets/$ticketId"
        return try {
            requireUserId()
            db.collection("support_tickets").document(ticketId).update(
                mapOf(
                    "adminReply" to reply.trim().take(500),
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(gymId: String, notifId: String): Result<Unit> = runCatching {
        requireUserId()
        db.collection("gyms").document(gymId).collection("notifications").document(notifId).update(
            mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it; handleFirestoreError(it, OperationType.UPDATE, "gyms/$gymId/notifications/$notifId") }

    // --- Realistic Indian Multi-Gym Demo Data Seeder ---
    suspend fun seedDemoGymData(gymId: String, uid: String) {
        val now = System.currentTimeMillis()
        val dayMs = TimeUnit.DAYS.toMillis(1)
        val batch = db.batch()
        val gymRef = db.collection("gyms").document(gymId)

        // Plans
        val planIds = listOf("plan_monthly", "plan_quarterly", "plan_annual")
        val planDefs = listOf(
            Triple("Gold Monthly", 30L, 1800L) to "Strength, Cardio & Locker Access",
            Triple("Pro Quarterly", 90L, 4800L) to "Includes Diet Chart & 2 PT Sessions",
            Triple("Royal Annual", 365L, 14500L) to "VIP Access, Steam, PT & Body Scan"
        )
        planIds.forEachIndexed { idx, pid ->
            val (triple, feat) = planDefs[idx]
            batch.set(
                gymRef.collection("plans").document(pid),
                mapOf(
                    "gymId" to gymId,
                    "ownerId" to uid,
                    "name" to triple.first,
                    "durationDays" to triple.second,
                    "priceInr" to triple.third,
                    "description" to "All-access luxury training tier",
                    "features" to feat,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        // Trainers
        data class SeedTrainer(
            val id: String, val name: String, val specialty: String, val phone: String,
            val shift: String, val exp: Long, val clients: Long, val rating: Double
        )
        val trainerList = listOf(
            SeedTrainer("tr_vikram", "Vikram Shinde", "Strength & Hypertrophy", "+91 98220 44110", "Morning 6AM–11AM", 7L, 18L, 4.9),
            SeedTrainer("tr_sneha", "Sneha Kulkarni", "Functional & HIIT", "+91 97650 88212", "Evening 4PM–9PM", 5L, 14L, 4.8),
            SeedTrainer("tr_arjun", "Arjun Jadhav", "Fat Loss & Mobility", "+91 98500 33198", "Full Day 7AM–8PM", 4L, 12L, 4.7),
        )
        trainerList.forEach { t ->
            batch.set(
                gymRef.collection("trainers").document(t.id),
                mapOf(
                    "gymId" to gymId,
                    "ownerId" to uid,
                    "name" to t.name,
                    "specialty" to t.specialty,
                    "phone" to t.phone,
                    "shift" to t.shift,
                    "experienceYears" to t.exp,
                    "activeClients" to t.clients,
                    "rating" to t.rating,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        // Realistic Indian Members
        data class SeedMember(
            val id: String, val name: String, val phone: String, val email: String,
            val planId: String, val planName: String, val fee: Long, val paid: Long,
            val daysLeft: Long, val status: String, val trId: String, val trName: String, val split: String
        )
        val members = listOf(
            SeedMember("mem_1", "Rohan Deshmukh", "+91 98220 11223", "rohan.d@example.in", "plan_annual", "Royal Annual", 14500L, 14500L, 180L, "ACTIVE", "tr_vikram", "Vikram Shinde", "Push Pull Legs"),
            SeedMember("mem_2", "Priya Sawant", "+91 98901 33445", "priya.s@example.in", "plan_quarterly", "Pro Quarterly", 4800L, 3000L, 5L, "EXPIRING", "tr_sneha", "Sneha Kulkarni", "HIIT + Core"),
            SeedMember("mem_3", "Aditya Patil", "+91 97640 55667", "aditya.p@example.in", "plan_monthly", "Gold Monthly", 1800L, 1800L, 22L, "ACTIVE", "tr_vikram", "Vikram Shinde", "Upper Lower"),
            SeedMember("mem_4", "Neha Joshi", "+91 98502 77889", "neha.j@example.in", "plan_quarterly", "Pro Quarterly", 4800L, 2400L, -3L, "EXPIRED", "tr_arjun", "Arjun Jadhav", "Fat Loss Circuit"),
            SeedMember("mem_5", "Siddharth Pawar", "+91 94230 99001", "sid.p@example.in", "plan_annual", "Royal Annual", 14500L, 10000L, 4L, "EXPIRING", "tr_vikram", "Vikram Shinde", "Strength 5x5"),
            SeedMember("mem_6", "Tanvi Gokhale", "+91 96570 22334", "tanvi.g@example.in", "plan_monthly", "Gold Monthly", 1800L, 1800L, 16L, "ACTIVE", "tr_sneha", "Sneha Kulkarni", "Glutes & Conditioning"),
        )
        members.forEach { m ->
            val expiry = now + m.daysLeft * dayMs
            batch.set(
                gymRef.collection("members").document(m.id),
                mapOf(
                    "gymId" to gymId,
                    "ownerId" to uid,
                    "memberUid" to if (m.id == "mem_1") uid else "",
                    "fullName" to m.name,
                    "phone" to m.phone,
                    "email" to m.email,
                    "planId" to m.planId,
                    "planName" to m.planName,
                    "feeAmountInr" to m.fee,
                    "paidAmountInr" to m.paid,
                    "dueAmountInr" to (m.fee - m.paid).coerceAtLeast(0L),
                    "status" to m.status,
                    "expiryEpochMs" to expiry,
                    "joinEpochMs" to (now - 45L * dayMs),
                    "assignedTrainerId" to m.trId,
                    "assignedTrainerName" to m.trName,
                    "workoutSplit" to m.split,
                    "qrToken" to "CC-${gymId.take(6).uppercase()}-${m.id.uppercase()}",
                    "reminderSentCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        // Payments
        data class SeedPayment(
            val id: String, val memberId: String, val memberName: String, val planName: String,
            val amount: Long, val method: String, val receiptNo: String, val txRef: String, val daysAgo: Long
        )
        val paySeeds = listOf(
            SeedPayment("pay_1", "mem_1", "Rohan Deshmukh", "Royal Annual", 14500L, "RAZORPAY", "CC-26-4102", "pay_Rzp89K12", 2L),
            SeedPayment("pay_2", "mem_2", "Priya Sawant", "Pro Quarterly", 3000L, "UPI", "CC-26-4108", "upi_50412981", 5L),
            SeedPayment("pay_3", "mem_3", "Aditya Patil", "Gold Monthly", 1800L, "RAZORPAY", "CC-26-4115", "pay_Rzp77M09", 9L),
            SeedPayment("pay_4", "mem_5", "Siddharth Pawar", "Royal Annual", 10000L, "CARD", "CC-26-4121", "crd_88312412", 14L),
            SeedPayment("pay_5", "mem_6", "Tanvi Gokhale", "Gold Monthly", 1800L, "CASH", "CC-26-4129", "CASH-DESK-09", 18L),
        )
        paySeeds.forEach { p ->
            batch.set(
                gymRef.collection("payments").document(p.id),
                mapOf(
                    "gymId" to gymId,
                    "ownerId" to uid,
                    "memberId" to p.memberId,
                    "memberUid" to if (p.memberId == "mem_1") uid else "",
                    "memberName" to p.memberName,
                    "planName" to p.planName,
                    "amountInr" to p.amount,
                    "paymentMethod" to p.method,
                    "status" to "PAID",
                    "receiptNo" to p.receiptNo,
                    "transactionRef" to p.txRef,
                    "paidEpochMs" to (now - p.daysAgo * dayMs),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        // Attendance Logs (last 7 days)
        val attSeeds = listOf(
            Triple("att_1", "mem_1", 0L), Triple("att_2", "mem_2", 0L), Triple("att_3", "mem_3", 0L),
            Triple("att_4", "mem_6", 0L), Triple("att_5", "mem_1", 1L), Triple("att_6", "mem_3", 1L),
            Triple("att_7", "mem_5", 2L), Triple("att_8", "mem_2", 2L), Triple("att_9", "mem_1", 3L),
            Triple("att_10", "mem_6", 4L), Triple("att_11", "mem_3", 5L), Triple("att_12", "mem_1", 6L),
        )
        attSeeds.forEachIndexed { idx, (aid, mid, daysAgo) ->
            val m = members.first { it.id == mid }
            val ts = now - daysAgo * dayMs - (idx % 3) * 3600000L
            batch.set(
                gymRef.collection("attendance").document(aid),
                mapOf(
                    "gymId" to gymId,
                    "ownerId" to uid,
                    "memberId" to m.id,
                    "memberUid" to if (m.id == "mem_1") uid else "",
                    "memberName" to m.name,
                    "checkInEpochMs" to ts,
                    "dateKey" to FormatUtils.dateKeyFor(ts),
                    "method" to if (idx % 4 == 0) "MANUAL" else "QR",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        // Weekly Workout Schedule
        val workouts = listOf(
            Triple("w_mon", "Monday", "Chest & Triceps") to "Barbell Bench Press 4x10 • Incline DB Press 3x12 • Cable Fly 3x15 • Rope Pushdown 3x12",
            Triple("w_tue", "Tuesday", "Back & Biceps") to "Pull-Ups 4x8 • Lat Pulldown 4x12 • Barbell Row 4x10 • Hammer Curls 3x12",
            Triple("w_wed", "Wednesday", "Legs & Glutes") to "Barbell Squats 4x10 • Romanian Deadlift 3x12 • Leg Press 3x15 • Walking Lunges 3x12",
            Triple("w_thu", "Thursday", "Shoulders & Abs") to "Overhead Press 4x10 • Lateral Raises 4x15 • Face Pulls 3x15 • Hanging Leg Raise 3x15",
            Triple("w_fri", "Friday", "Arms & HIIT") to "EZ Bar Curl 4x12 • Skullcrushers 4x12 • Sled Push 5 rounds • Treadmill Intervals 15m",
            Triple("w_sat", "Saturday", "Mobility & Core") to "Foam Rolling 10m • Kettlebell Swings 4x15 • Plank Variations 3x60s • Steam Recovery",
        )
        workouts.forEachIndexed { idx, (triple, ex) ->
            batch.set(
                gymRef.collection("workouts").document(triple.first),
                mapOf(
                    "gymId" to gymId,
                    "ownerId" to uid,
                    "dayName" to triple.second,
                    "focus" to triple.third,
                    "exercises" to ex,
                    "durationMins" to if (idx == 5) 45L else 60L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        // Notifications
        val notifs = listOf(
            Triple("n_1", "Expiry Alert: Priya Sawant", "Pro Quarterly expires in 5 days. Pending due ₹1,800.") to "EXPIRY",
            Triple("n_2", "Payment Received: ₹14,500", "Rohan Deshmukh renewed Royal Annual via Razorpay.") to "PAYMENT",
            Triple("n_3", "Overdue Fee: Neha Joshi", "Membership expired 3 days ago. Send a quick reminder.") to "EXPIRY",
        )
        notifs.forEachIndexed { _, (triple, cat) ->
            batch.set(
                gymRef.collection("notifications").document(triple.first),
                mapOf(
                    "gymId" to gymId,
                    "ownerId" to uid,
                    "memberId" to "",
                    "memberUid" to uid,
                    "title" to triple.second,
                    "message" to triple.third,
                    "category" to cat,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        batch.commit().await()
    }
}
