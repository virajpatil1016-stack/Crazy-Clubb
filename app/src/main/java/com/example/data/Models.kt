package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val SUPER_ADMIN_EMAIL = "virajpatil1016@gmail.com"

enum class UserRole(val key: String) {
    OWNER("owner"),
    MEMBER("member"),
    ADMIN("admin");

    companion object {
        fun fromKey(raw: String?): UserRole =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: OWNER
    }
}

enum class SaaSPlanTier(val displayName: String, val monthlyInr: Long, val memberLimit: Int) {
    STARTER("Starter", 999L, 150),
    PRO("Pro", 1999L, 500),
    PREMIUM("Premium", 3499L, 5000);

    companion object {
        fun fromName(raw: String?): SaaSPlanTier =
            entries.firstOrNull { it.name == raw } ?: STARTER
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "owner",
    val activeGymId: String = "",
    val preferredLang: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Gym(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val city: String = "",
    val address: String = "",
    val phone: String = "",
    val gymCode: String = "",
    val logoPreset: String = "crest",
    val logoUri: String = "",
    val planTier: String = "STARTER",
    val subscriptionStatus: String = "TRIAL",
    val trialEndsEpochMs: Long = 0L,
    val monthlyFeeInr: Long = 999L,
    val activeMembersCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GymMember(
    @DocumentId val id: String = "",
    val gymId: String = "",
    val ownerId: String = "",
    val memberUid: String = "",
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val planId: String = "",
    val planName: String = "",
    val feeAmountInr: Long = 0L,
    val paidAmountInr: Long = 0L,
    val dueAmountInr: Long = 0L,
    val status: String = "ACTIVE",
    val expiryEpochMs: Long = 0L,
    val joinEpochMs: Long = 0L,
    val assignedTrainerId: String = "",
    val assignedTrainerName: String = "",
    val workoutSplit: String = "Push Pull Legs",
    val qrToken: String = "",
    val reminderSentCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MembershipPlan(
    @DocumentId val id: String = "",
    val gymId: String = "",
    val ownerId: String = "",
    val name: String = "",
    val durationDays: Long = 30L,
    val priceInr: Long = 1500L,
    val description: String = "",
    val features: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Trainer(
    @DocumentId val id: String = "",
    val gymId: String = "",
    val ownerId: String = "",
    val name: String = "",
    val specialty: String = "",
    val phone: String = "",
    val shift: String = "Morning 6AM–11AM",
    val experienceYears: Long = 3L,
    val activeClients: Long = 0L,
    val rating: Double = 4.8,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val gymId: String = "",
    val ownerId: String = "",
    val memberId: String = "",
    val memberUid: String = "",
    val memberName: String = "",
    val planName: String = "",
    val amountInr: Long = 0L,
    val paymentMethod: String = "RAZORPAY",
    val status: String = "PAID",
    val receiptNo: String = "",
    val transactionRef: String = "",
    val paidEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val gymId: String = "",
    val ownerId: String = "",
    val memberId: String = "",
    val memberUid: String = "",
    val memberName: String = "",
    val checkInEpochMs: Long = 0L,
    val dateKey: String = "",
    val method: String = "QR",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkoutDay(
    @DocumentId val id: String = "",
    val gymId: String = "",
    val ownerId: String = "",
    val dayName: String = "",
    val focus: String = "",
    val exercises: String = "",
    val durationMins: Long = 60L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GymNotification(
    @DocumentId val id: String = "",
    val gymId: String = "",
    val ownerId: String = "",
    val memberId: String = "",
    val memberUid: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "SYSTEM",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val gymId: String = "",
    val gymName: String = "",
    val ownerId: String = "",
    val subject: String = "",
    val message: String = "",
    val status: String = "OPEN",
    val priority: String = "NORMAL",
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
