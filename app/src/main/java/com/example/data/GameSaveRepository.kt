package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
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

class GameSaveRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing cloud saves.")

    fun observeSaveSlots(userId: String): Flow<List<SaveSlot>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/saveSlots"
        emitAll(
            db.collection("users").document(userId).collection("saveSlots")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SaveSlot::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeEndings(userId: String): Flow<List<UnlockedEnding>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/endings"
        emitAll(
            db.collection("users").document(userId).collection("endings")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UnlockedEnding::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveToSlot(userId: String, slotId: String, slot: SaveSlot): Result<Unit> {
        val docPath = "users/$userId/saveSlots/$slotId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(slotId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "Invalid save slot ID" }
            val docRef = db.collection("users").document(uid).collection("saveSlots").document(slotId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(slot.toUpdateMap()).await()
            } else {
                docRef.set(slot.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSaveSlot(userId: String, slotId: String): Result<Unit> {
        val docPath = "users/$userId/saveSlots/$slotId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            require(slotId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "Invalid save slot ID" }
            db.collection("users").document(uid).collection("saveSlots").document(slotId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordEnding(
        userId: String,
        endingType: EndingType,
        completionSeconds: Long,
        notesCollected: Int
    ): Result<Unit> {
        val docId = endingType.name
        val docPath = "users/$userId/endings/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection("users").document(uid).collection("endings").document(docId)
            val model = UnlockedEnding(
                id = docId,
                userId = uid,
                endingType = endingType.name,
                completionSeconds = completionSeconds,
                notesCollected = notesCollected.toLong()
            )
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(model.toUpdateMap()).await()
            } else {
                docRef.set(model.toCreateMap(uid)).await()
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
