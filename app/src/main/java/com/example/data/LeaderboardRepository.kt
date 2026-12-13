package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val airportIcao: String = "UTAM",
    val visibility: String = "public",
    val totalScore: Long = 0L,
    val quizCorrectCount: Long = 0L,
    val phraseologyPassCount: Long = 0L,
    val emergencyPassCount: Long = 0L,
    val rankTitle: String = "Täze Başlaýan Dispetçer",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TrainingLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val module: String = "QUIZ",
    val title: String = "",
    val scoreAwarded: Long = 0L,
    val passed: Boolean = false,
    val protocol: String = "ICAO",
    @ServerTimestamp val createdAt: Timestamp? = null
)

class LeaderboardRepository(
    private val db: FirebaseFirestore? = null,
    private val auth: FirebaseAuth? = null
) {
    private fun requireUserId(): String {
        return auth?.currentUser?.uid
            ?: throw IllegalStateException("Ulanyjy Google bilen girmeli (Sign-in required).")
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val firestore = db
        if (firestore == null || auth == null) {
            emit(emptyList())
            return@flow
        }
        val uid = requireUserId()
        val path = "leaderboard"
        emitAll(
            firestore.collection(path)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.totalScore }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTrainingLogs(userId: String): Flow<List<TrainingLog>> = flow {
        val firestore = db
        if (firestore == null || auth == null) {
            emit(emptyList())
            return@flow
        }
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId/training_logs"
        emitAll(
            firestore.collection("users").document(userId).collection("training_logs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TrainingLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        defaultDisplayName: String,
        forceUpdateName: Boolean = false
    ): Result<Unit> {
        val firestore = db ?: return Result.success(Unit)
        val docPath = "leaderboard/$userId"
        var currentOp = OperationType.GET
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = firestore.collection("leaderboard").document(userId)
            val snap = docRef.get().await()
            val safeName = sanitizeDisplayName(defaultDisplayName)
            if (!snap.exists()) {
                currentOp = OperationType.CREATE
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "airportIcao" to "UTAM",
                    "visibility" to "public",
                    "totalScore" to 0L,
                    "quizCorrectCount" to 0L,
                    "phraseologyPassCount" to 0L,
                    "emergencyPassCount" to 0L,
                    "rankTitle" to computeRankTitle(0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else if (forceUpdateName && defaultDisplayName.isNotBlank() && snap.getString("displayName") != safeName) {
                currentOp = OperationType.UPDATE
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, currentOp, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordTrainingResult(
        userId: String,
        displayName: String,
        module: String,
        title: String,
        scoreAwarded: Int,
        passed: Boolean,
        protocol: String
    ): Result<Unit> {
        val firestore = db ?: return Result.success(Unit)
        val clampedPoints = scoreAwarded.coerceIn(0, 500)
        val safeModule = if (module in listOf("QUIZ", "PHRASEOLOGY", "EMERGENCY", "TOWER", "RADAR")) module else "QUIZ"
        val safeTitle = title.trim().take(150).ifEmpty { "UTAM Drill" }
        val safeProtocol = protocol.trim().take(30).ifEmpty { "ICAO" }
        val logPath = "users/$userId/training_logs"
        val boardPath = "leaderboard/$userId"

        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }

            // 1. Append training log
            val logRef = firestore.collection("users").document(uid).collection("training_logs").document()
            val logPayload = mapOf(
                "userId" to uid,
                "module" to safeModule,
                "title" to safeTitle,
                "scoreAwarded" to clampedPoints.toLong(),
                "passed" to passed,
                "protocol" to safeProtocol,
                "createdAt" to FieldValue.serverTimestamp()
            )
            logRef.set(logPayload).await()

            // 2. Update or initialize leaderboard entry
            val boardRef = firestore.collection("leaderboard").document(uid)
            val existingSnap = boardRef.get().await()
            if (!existingSnap.exists()) {
                val initialScore = clampedPoints.toLong()
                val createPayload = mapOf(
                    "userId" to uid,
                    "displayName" to sanitizeDisplayName(displayName),
                    "airportIcao" to "UTAM",
                    "visibility" to "public",
                    "totalScore" to initialScore,
                    "quizCorrectCount" to if (safeModule == "QUIZ" && passed) 1L else 0L,
                    "phraseologyPassCount" to if (safeModule == "PHRASEOLOGY" && passed) 1L else 0L,
                    "emergencyPassCount" to if (safeModule == "EMERGENCY" && passed) 1L else 0L,
                    "rankTitle" to computeRankTitle(initialScore),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                boardRef.set(createPayload).await()
            } else {
                val prevTotal = (existingSnap.get("totalScore") as? Number)?.toLong() ?: 0L
                val prevQuiz = (existingSnap.get("quizCorrectCount") as? Number)?.toLong() ?: 0L
                val prevPhrase = (existingSnap.get("phraseologyPassCount") as? Number)?.toLong() ?: 0L
                val prevEmerg = (existingSnap.get("emergencyPassCount") as? Number)?.toLong() ?: 0L

                val newTotal = (prevTotal + clampedPoints).coerceAtMost(1_000_000L)
                val newQuiz = prevQuiz + if (safeModule == "QUIZ" && passed) 1L else 0L
                val newPhrase = prevPhrase + if (safeModule == "PHRASEOLOGY" && passed) 1L else 0L
                val newEmerg = prevEmerg + if (safeModule == "EMERGENCY" && passed) 1L else 0L

                boardRef.update(
                    mapOf(
                        "displayName" to sanitizeDisplayName(existingSnap.getString("displayName") ?: displayName),
                        "airportIcao" to "UTAM",
                        "totalScore" to newTotal,
                        "quizCorrectCount" to newQuiz,
                        "phraseologyPassCount" to newPhrase,
                        "emergencyPassCount" to newEmerg,
                        "rankTitle" to computeRankTitle(newTotal),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$boardPath / $logPath")
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(userId: String, newName: String): Result<Unit> {
        val firestore = db ?: return Result.success(Unit)
        val docPath = "leaderboard/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeName = sanitizeDisplayName(newName)
            val docRef = firestore.collection("leaderboard").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ensureUserProfile(uid, safeName)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private fun sanitizeDisplayName(raw: String): String {
        val trimmed = raw.trim().take(75)
        return if (trimmed.isNotEmpty()) trimmed else "UTAM Dispetçer"
    }

    private fun computeRankTitle(score: Long): String = when {
        score >= 300 -> "Baş Awiadispetçer (Senior ATC)"
        score >= 150 -> "Kämil UTAM Dispetçeri"
        score >= 50 -> "Tälimçi Dispetçer"
        else -> "Täze Başlaýan Dispetçer"
    }
}
