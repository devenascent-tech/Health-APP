package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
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
import java.util.UUID

class DinacharyaRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to sync your Dinacharya data.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, uid, OperationType.GET, path) }
        )
    }

    fun observeMeasurements(uid: String): Flow<List<MeasurementLog>> = flow {
        val path = "users/$uid/measurements"
        emitAll(
            userDoc(uid).collection("measurements")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MeasurementLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    fun observeChallenges(uid: String): Flow<List<ChallengeLog>> = flow {
        val path = "users/$uid/challenges"
        emitAll(
            userDoc(uid).collection("challenges")
                .orderBy("dateKey", Query.Direction.DESCENDING)
                .limit(14)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChallengeLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    fun observeStack(uid: String): Flow<List<PurchasedSupplement>> = flow {
        val path = "users/$uid/stack"
        emitAll(
            userDoc(uid).collection("stack")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PurchasedSupplement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    fun observeLatestAiPlan(uid: String, dateKey: String): Flow<AiDayPlan?> = flow {
        val path = "users/$uid/aiPlans/$dateKey"
        emitAll(
            userDoc(uid).collection("aiPlans").document(dateKey)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(AiDayPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, uid, OperationType.GET, path) }
        )
    }

    suspend fun saveProfile(profile: UserProfile): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val safeName = profile.displayName.trim().ifBlank { "Dinacharya Member" }.take(80)
            val safeAge = profile.age.coerceIn(13, 120)
            val safeSex = if (profile.sex.equals("Female", ignoreCase = true)) "Female" else "Male"
            val safeHeight = profile.heightCm.coerceIn(80.0, 250.0)
            val safeWeight = profile.weightKg.coerceIn(25.0, 300.0)
            val safeWaist = profile.waistCm.coerceIn(40.0, 200.0)
            val safeHips = profile.hipsCm.coerceIn(50.0, 220.0)
            val safeChest = profile.chestCm.coerceIn(50.0, 220.0)
            val safeDiet = DietPreference.fromKey(profile.dietPreference).key
            val safeGoal = FitnessGoal.fromKey(profile.goal).key
            val safeOwned = profile.purchasedSupplement.trim().take(100)
            val safeLevel = ExerciseLevel.fromKey(profile.exerciseLevel).key
            val safeAllergies = profile.allergies.map { it.trim().take(50) }.filter { it.isNotEmpty() }.take(15)
            val safeWake = profile.wakeTime.trim().ifBlank { profile.alarmTime.ifBlank { "6:30 AM" } }.take(16)
            val safeSleep = profile.sleepTime.trim().ifBlank { "10:30 PM" }.take(16)
            val safeGymFocus = profile.gymFocus.trim().ifBlank { "Full Body Conditioning" }.take(60)
            val safeAlarm = safeWake

            val existingSnap = ref.get().await()
            if (existingSnap.exists()) {
                val updates = mapOf(
                    "displayName" to safeName,
                    "age" to safeAge,
                    "sex" to safeSex,
                    "heightCm" to safeHeight,
                    "weightKg" to safeWeight,
                    "waistCm" to safeWaist,
                    "hipsCm" to safeHips,
                    "chestCm" to safeChest,
                    "dietPreference" to safeDiet,
                    "goal" to safeGoal,
                    "purchasedSupplement" to safeOwned,
                    "exerciseLevel" to safeLevel,
                    "allergies" to safeAllergies,
                    "medicalFlag" to profile.medicalFlag,
                    "alarmTime" to safeAlarm,
                    "wakeTime" to safeWake,
                    "sleepTime" to safeSleep,
                    "goesToGym" to profile.goesToGym,
                    "gymFocus" to safeGymFocus,
                    "notificationsEnabled" to profile.notificationsEnabled,
                    "onboardingDone" to profile.onboardingDone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "age" to safeAge,
                    "sex" to safeSex,
                    "heightCm" to safeHeight,
                    "weightKg" to safeWeight,
                    "waistCm" to safeWaist,
                    "hipsCm" to safeHips,
                    "chestCm" to safeChest,
                    "dietPreference" to safeDiet,
                    "goal" to safeGoal,
                    "purchasedSupplement" to safeOwned,
                    "exerciseLevel" to safeLevel,
                    "allergies" to safeAllergies,
                    "medicalFlag" to profile.medicalFlag,
                    "alarmTime" to safeAlarm,
                    "wakeTime" to safeWake,
                    "sleepTime" to safeSleep,
                    "goesToGym" to profile.goesToGym,
                    "gymFocus" to safeGymFocus,
                    "notificationsEnabled" to profile.notificationsEnabled,
                    "onboardingDone" to profile.onboardingDone,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun updateExerciseLevel(level: ExerciseLevel): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "exerciseLevel" to level.key,
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun updateDietPreference(diet: DietPreference): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "dietPreference" to diet.key,
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun updateNotificationsEnabled(enabled: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "notificationsEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun updateGymPreference(goesToGym: Boolean, gymFocus: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "goesToGym" to goesToGym,
                    "gymFocus" to gymFocus.trim().ifBlank { "Full Body Conditioning" }.take(60),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    fun observeAdminDoc(uid: String): Flow<Boolean> = flow {
        emitAll(
            db.collection("admins").document(uid)
                .snapshots()
                .map { snap -> snap.exists() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(false)
                }
        )
    }

    fun observeSpecialists(uid: String): Flow<List<SpecialistProfile>> = flow {
        val path = "specialists"
        emitAll(
            db.collection("specialists")
                .orderBy("name", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SpecialistProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    suspend fun saveSpecialist(specialist: SpecialistProfile): Result<Unit> {
        var path = "specialists"
        return try {
            val uid = requireUserId()
            val isNew = specialist.id.isBlank()
            val docId = if (isNew) {
                "sp_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            } else {
                specialist.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
            }
            val ref = db.collection("specialists").document(docId)
            path = ref.path
            val safeName = specialist.name.trim().take(80)
            val safeRole = if (specialist.role.equals("dietician", ignoreCase = true)) "dietician" else "trainer"
            val safeSpecialty = specialist.specialty.trim().take(100)
            val safeExp = specialist.experienceYears.coerceIn(0, 60)
            val safeCert = specialist.certification.trim().take(100)
            val safeFee = specialist.monthlyFee.trim().ifBlank { "₹2,499/mo" }.take(32)
            val safeAvailability = specialist.availability.trim().ifBlank { "Mon–Sat · 6 AM – 9 PM" }.take(60)
            val safeBio = specialist.bio.trim().take(400)

            require(safeName.length >= 2) { "Name must be at least 2 characters." }
            require(safeSpecialty.length >= 2) { "Specialty must be at least 2 characters." }

            if (isNew) {
                ref.set(
                    mapOf(
                        "name" to safeName,
                        "role" to safeRole,
                        "specialty" to safeSpecialty,
                        "experienceYears" to safeExp,
                        "certification" to safeCert,
                        "monthlyFee" to safeFee,
                        "availability" to safeAvailability,
                        "bio" to safeBio,
                        "active" to specialist.active,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "name" to safeName,
                        "role" to safeRole,
                        "specialty" to safeSpecialty,
                        "experienceYears" to safeExp,
                        "certification" to safeCert,
                        "monthlyFee" to safeFee,
                        "availability" to safeAvailability,
                        "bio" to safeBio,
                        "active" to specialist.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSpecialistActive(specialistId: String, active: Boolean): Result<Unit> {
        val path = "specialists/$specialistId"
        return try {
            requireUserId()
            db.collection("specialists").document(specialistId)
                .update(
                    mapOf(
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun deleteSpecialist(specialistId: String): Result<Unit> {
        val path = "specialists/$specialistId"
        return try {
            requireUserId()
            db.collection("specialists").document(specialistId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeMyCoachRequests(uid: String): Flow<List<CoachAssignmentRequest>> = flow {
        val path = "coachRequests"
        emitAll(
            db.collection("coachRequests")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CoachAssignmentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    fun observeAllCoachRequests(uid: String): Flow<List<CoachAssignmentRequest>> = flow {
        val path = "coachRequests"
        emitAll(
            db.collection("coachRequests")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CoachAssignmentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    suspend fun submitCoachRequest(
        userName: String,
        specialist: SpecialistProfile,
        notes: String
    ): Result<Unit> {
        var path = "coachRequests"
        return try {
            val uid = requireUserId()
            val docId = "cr_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val ref = db.collection("coachRequests").document(docId)
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "userName" to userName.trim().ifBlank { "Dinacharya Member" }.take(80),
                    "specialistId" to specialist.id,
                    "specialistName" to specialist.name.trim().take(80),
                    "specialistRole" to if (specialist.role.equals("dietician", ignoreCase = true)) "dietician" else "trainer",
                    "notes" to notes.trim().take(300),
                    "status" to "requested",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun updateCoachRequestStatus(requestId: String, status: String): Result<Unit> {
        val path = "coachRequests/$requestId"
        return try {
            requireUserId()
            val safeStatus = when (status) {
                "assigned", "declined" -> status
                else -> "requested"
            }
            db.collection("coachRequests").document(requestId)
                .update(
                    mapOf(
                        "status" to safeStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun deleteCoachRequest(requestId: String): Result<Unit> {
        val path = "coachRequests/$requestId"
        return try {
            requireUserId()
            db.collection("coachRequests").document(requestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun logMeasurement(
        dateLabel: String,
        weightKg: Double,
        waistCm: Double
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/measurements"
        return try {
            val uid = requireUserId()
            val docId = "m_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val ref = userDoc(uid).collection("measurements").document(docId)
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "dateLabel" to dateLabel.trim().ifBlank { DinacharyaCatalog.todayDateLabel() }.take(32),
                "weightKg" to weightKg.coerceIn(25.0, 300.0),
                "waistCm" to waistCm.coerceIn(40.0, 200.0),
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertChallengeStatus(
        dateKey: String,
        dateLabel: String,
        exerciseLevel: ExerciseLevel,
        alarmTimeLabel: String,
        status: ChallengeStatus
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/challenges/$dateKey"
        return try {
            val uid = requireUserId()
            val safeDateKey = dateKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "-").take(20)
            val ref = userDoc(uid).collection("challenges").document(safeDateKey)
            path = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "dateLabel" to dateLabel.take(32),
                        "exerciseLevel" to exerciseLevel.key,
                        "alarmTimeLabel" to alarmTimeLabel.take(20),
                        "status" to status.key,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to safeDateKey,
                        "dateLabel" to dateLabel.take(32),
                        "exerciseLevel" to exerciseLevel.key,
                        "alarmTimeLabel" to alarmTimeLabel.take(20),
                        "status" to status.key,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addPurchasedSupplement(
        productId: String,
        name: String,
        priceDisplay: String,
        channel: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/stack"
        return try {
            val uid = requireUserId()
            val docId = "s_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val ref = userDoc(uid).collection("stack").document(docId)
            path = ref.path
            val safeChannel = if (channel == "website") "website" else "in_app"
            val payload = mapOf(
                "userId" to uid,
                "productId" to productId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "supp" }.take(64),
                "name" to name.trim().ifBlank { "Supplement" }.take(100),
                "priceDisplay" to priceDisplay.trim().ifBlank { "₹0" }.take(32),
                "channel" to safeChannel,
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAiDayPlan(
        dateKey: String,
        summary: String,
        slots: List<AiPlanSlot>
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/aiPlans/$dateKey"
        return try {
            val uid = requireUserId()
            val safeDateKey = dateKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "-").take(20)
            val ref = userDoc(uid).collection("aiPlans").document(safeDateKey)
            path = ref.path
            val safeSlots = slots.take(12).map {
                mapOf(
                    "time" to it.time.trim().take(24),
                    "title" to it.title.trim().take(80),
                    "detail" to it.detail.trim().take(120)
                )
            }
            val safeSummary = summary.trim().take(500)
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "summary" to safeSummary,
                        "slots" to safeSlots
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to safeDateKey,
                        "summary" to safeSummary,
                        "slots" to safeSlots,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun handleStreamError(
        error: Throwable,
        uid: String,
        op: OperationType,
        path: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }
}
