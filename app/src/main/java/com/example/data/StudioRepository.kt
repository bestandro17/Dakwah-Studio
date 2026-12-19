package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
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

class StudioRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Silakan masuk dengan akun Google terlebih dahulu.")

    fun observeBrandKit(userId: String): Flow<BrandKit?> = flow {
        val path = "users/$userId/brand_kit/profile"
        emitAll(
            db.collection("users").document(userId)
                .collection("brand_kit").document("profile")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            BrandKit::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val logTarget = firestoreError ?: (error as? Exception)
                    if (logTarget != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(logTarget, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveBrandKit(
        studioName: String,
        accountHandle: String,
        tagline: String,
        defaultTone: ContentTone,
        defaultCta: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/brand_kit/profile"
        return try {
            val uid = requireUserId()
            val cleanName = studioName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Nama studio tidak boleh kosong." }
            val cleanHandle = accountHandle.trim().take(50)
            val cleanTagline = tagline.trim().take(120)
            val cleanCta = defaultCta.trim().take(200)

            val docRef = db.collection("users").document(uid)
                .collection("brand_kit").document("profile")
            docPath = docRef.path

            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "studioName" to cleanName,
                        "accountHandle" to cleanHandle,
                        "tagline" to cleanTagline,
                        "defaultTone" to defaultTone.name,
                        "defaultCta" to cleanCta,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "studioName" to cleanName,
                        "accountHandle" to cleanHandle,
                        "tagline" to cleanTagline,
                        "defaultTone" to defaultTone.name,
                        "defaultCta" to cleanCta,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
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

    fun observeDrafts(userId: String): Flow<List<DakwahDraft>> = flow {
        val path = "users/$userId/drafts"
        emitAll(
            db.collection("users").document(userId)
                .collection("drafts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DakwahDraft::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val logTarget = firestoreError ?: (error as? Exception)
                    if (logTarget != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(logTarget, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveDraft(
        draftType: DraftType,
        title: String,
        category: String,
        framework: String,
        content: String,
        promptSummary: String = ""
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/drafts"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(140)
            val cleanContent = content.trim().take(12000)
            require(cleanTitle.isNotEmpty()) { "Judul draf tidak boleh kosong." }
            require(cleanContent.isNotEmpty()) { "Isi draf tidak boleh kosong." }

            val docRef = db.collection("users").document(uid)
                .collection("drafts").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "draftType" to draftType.name,
                "title" to cleanTitle,
                "category" to category.trim().take(60),
                "framework" to framework.trim().take(60),
                "content" to cleanContent,
                "promptSummary" to promptSummary.trim().take(400),
                "favorite" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(draftId: String, favorite: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/drafts/$draftId"
        return try {
            val uid = requireUserId()
            require(draftId.isNotBlank()) { "ID draf tidak valid." }
            val docRef = db.collection("users").document(uid)
                .collection("drafts").document(draftId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "favorite" to favorite,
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

    suspend fun deleteDraft(draftId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/drafts/$draftId"
        return try {
            val uid = requireUserId()
            require(draftId.isNotBlank()) { "ID draf tidak valid." }
            val docRef = db.collection("users").document(uid)
                .collection("drafts").document(draftId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
