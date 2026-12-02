package com.example.data

import android.content.Context
import com.example.model.RoutineCompletion
import com.example.model.RoutinePeriod
import com.example.model.RoutineStep
import com.example.model.SkinProgressLog
import com.example.model.SkinType
import com.example.model.SkincareProduct
import com.example.model.UserSkinProfile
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

interface SkincareRepository {
    fun observeProfile(userId: String): Flow<UserSkinProfile?>
    fun observeRoutineSteps(userId: String): Flow<List<RoutineStep>>
    fun observeProducts(userId: String): Flow<List<SkincareProduct>>
    fun observeProgressLogs(userId: String): Flow<List<SkinProgressLog>>
    fun observeCompletions(userId: String): Flow<List<RoutineCompletion>>

    suspend fun ensureUserInitialized(userId: String, displayName: String, email: String): Result<Unit>
    suspend fun saveProfile(userId: String, profile: UserSkinProfile): Result<Unit>
    suspend fun saveRoutineStep(userId: String, step: RoutineStep): Result<Unit>
    suspend fun toggleRoutineStepCompletion(userId: String, step: RoutineStep, dateIso: String, allSteps: List<RoutineStep>): Result<Unit>
    suspend fun deleteRoutineStep(userId: String, stepId: String): Result<Unit>
    suspend fun regenerateStarterRoutine(userId: String, skinType: SkinType, concerns: List<String>): Result<Unit>

    suspend fun saveProduct(userId: String, product: SkincareProduct): Result<Unit>
    suspend fun deleteProduct(userId: String, productId: String): Result<Unit>

    suspend fun saveProgressLog(userId: String, log: SkinProgressLog): Result<Unit>
    suspend fun deleteProgressLog(userId: String, logId: String): Result<Unit>

    suspend fun clearAllProgressPhotos(userId: String, logs: List<SkinProgressLog>): Result<Unit>
    suspend fun clearDemoData(userId: String): Result<Unit>
    suspend fun deleteAllUserData(userId: String): Result<Unit>
}

class FirestoreSkincareRepository(
    private val db: FirebaseFirestore,
    private val appContext: Context,
    private val auth: FirebaseAuth = Firebase.auth
) : SkincareRepository {

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    override fun observeProfile(userId: String): Flow<UserSkinProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserSkinProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, OperationType.GET, path, uid) }
        )
    }

    override fun observeRoutineSteps(userId: String): Flow<List<RoutineStep>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/routine_steps"
        emitAll(
            userDoc(uid).collection("routine_steps").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RoutineStep::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<RoutineStep> { it.period }.thenBy { it.stepNumber })
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    override fun observeProducts(userId: String): Flow<List<SkincareProduct>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/products"
        emitAll(
            userDoc(uid).collection("products").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SkincareProduct::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    override fun observeProgressLogs(userId: String): Flow<List<SkinProgressLog>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/progress_logs"
        emitAll(
            userDoc(uid).collection("progress_logs").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SkinProgressLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateIso }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    override fun observeCompletions(userId: String): Flow<List<RoutineCompletion>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/routine_completions"
        emitAll(
            userDoc(uid).collection("routine_completions").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RoutineCompletion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.dateIso }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    private fun handleStreamError(error: Throwable, op: OperationType, path: String, uid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, op, path)
        }
        throw error
    }

    override suspend fun ensureUserInitialized(userId: String, displayName: String, email: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val snap = userDoc(uid).get().await()
            if (!snap.exists()) {
                val starterProfile = DemoDataFactory.defaultProfile(uid, displayName, email)
                val batch = db.batch()
                batch.set(userDoc(uid), starterProfile.toCreateMap(uid))
                DemoDataFactory.starterRoutineSteps(uid, isDemo = true).forEach { step ->
                    val ref = userDoc(uid).collection("routine_steps").document(step.id)
                    batch.set(ref, step.toCreateMap(uid))
                }
                DemoDataFactory.starterDemoProducts(uid).forEach { product ->
                    val ref = userDoc(uid).collection("products").document(product.id)
                    batch.set(ref, product.toCreateMap(uid))
                }
                DemoDataFactory.starterDemoLogs(uid).forEach { log ->
                    val ref = userDoc(uid).collection("progress_logs").document(log.id)
                    batch.set(ref, log.toCreateMap(uid))
                }
                DemoDataFactory.starterDemoCompletions(uid).forEach { comp ->
                    val ref = userDoc(uid).collection("routine_completions").document(comp.dateIso)
                    batch.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "dateIso" to comp.dateIso,
                            "morningCompletedCount" to comp.morningCompletedCount,
                            "morningTotalCount" to comp.morningTotalCount,
                            "eveningCompletedCount" to comp.eveningCompletedCount,
                            "eveningTotalCount" to comp.eveningTotalCount,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveProfile(userId: String, profile: UserSkinProfile): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(profile.toUpdateMap()).await()
            } else {
                docRef.set(profile.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveRoutineStep(userId: String, step: RoutineStep): Result<Unit> {
        var path = "users/$userId/routine_steps"
        return try {
            val uid = requireUserId(userId)
            require(step.productName.isNotBlank()) { "Product name is required." }
            val col = userDoc(uid).collection("routine_steps")
            if (step.id.isBlank()) {
                val docRef = col.document()
                path = docRef.path
                docRef.set(step.toCreateMap(uid)).await()
            } else {
                val docRef = col.document(step.id)
                path = docRef.path
                val snap = docRef.get().await()
                if (snap.exists()) {
                    docRef.update(
                        mapOf(
                            "period" to RoutinePeriod.fromRaw(step.period).name,
                            "stepNumber" to step.stepNumber.coerceIn(1L, 20L),
                            "category" to step.category.trim().ifBlank { "Step" }.take(60),
                            "productName" to step.productName.trim().take(120),
                            "instructions" to step.instructions.trim().take(600),
                            "frequency" to step.frequency.trim().ifBlank { "Daily" }.take(60),
                            "precautions" to step.precautions.trim().take(400),
                            "completedDate" to step.completedDate.take(16),
                            "demoItem" to step.demoItem,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    docRef.set(step.toCreateMap(uid)).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleRoutineStepCompletion(
        userId: String,
        step: RoutineStep,
        dateIso: String,
        allSteps: List<RoutineStep>
    ): Result<Unit> {
        var path = "users/$userId/routine_steps/${step.id}"
        return try {
            val uid = requireUserId(userId)
            require(step.id.isNotBlank()) { "Step ID cannot be blank" }
            val newCompletedDate = if (step.completedDate == dateIso) "" else dateIso
            val docRef = userDoc(uid).collection("routine_steps").document(step.id)
            docRef.update(
                mapOf(
                    "completedDate" to newCompletedDate,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val updatedSteps = allSteps.map {
                if (it.id == step.id) it.copy(completedDate = newCompletedDate) else it
            }
            val amSteps = updatedSteps.filter { it.period == RoutinePeriod.MORNING.name }
            val pmSteps = updatedSteps.filter { it.period == RoutinePeriod.EVENING.name }
            val compRef = userDoc(uid).collection("routine_completions").document(dateIso)
            path = compRef.path
            val compSnap = compRef.get().await()
            if (compSnap.exists()) {
                compRef.update(
                    mapOf(
                        "morningCompletedCount" to amSteps.count { it.isCompletedOn(dateIso) }.toLong(),
                        "morningTotalCount" to amSteps.size.toLong(),
                        "eveningCompletedCount" to pmSteps.count { it.isCompletedOn(dateIso) }.toLong(),
                        "eveningTotalCount" to pmSteps.size.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                compRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateIso" to dateIso,
                        "morningCompletedCount" to amSteps.count { it.isCompletedOn(dateIso) }.toLong(),
                        "morningTotalCount" to amSteps.size.toLong(),
                        "eveningCompletedCount" to pmSteps.count { it.isCompletedOn(dateIso) }.toLong(),
                        "eveningTotalCount" to pmSteps.size.toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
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

    override suspend fun deleteRoutineStep(userId: String, stepId: String): Result<Unit> {
        val path = "users/$userId/routine_steps/$stepId"
        return try {
            val uid = requireUserId(userId)
            require(stepId.isNotBlank()) { "Step ID cannot be blank" }
            userDoc(uid).collection("routine_steps").document(stepId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun regenerateStarterRoutine(userId: String, skinType: SkinType, concerns: List<String>): Result<Unit> {
        val path = "users/$userId/routine_steps"
        return try {
            val uid = requireUserId(userId)
            val col = userDoc(uid).collection("routine_steps")
            val existing = col.get().await()
            val batch = db.batch()
            existing.documents.forEach { batch.delete(it.reference) }
            DemoDataFactory.starterRoutineSteps(uid, skinType, concerns, isDemo = false).forEach { step ->
                val ref = col.document()
                batch.set(ref, step.copy(id = "").toCreateMap(uid))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveProduct(userId: String, product: SkincareProduct): Result<Unit> {
        var path = "users/$userId/products"
        return try {
            val uid = requireUserId(userId)
            require(product.name.isNotBlank()) { "Product name is required." }
            val col = userDoc(uid).collection("products")
            if (product.id.isBlank()) {
                val docRef = col.document()
                path = docRef.path
                docRef.set(product.toCreateMap(uid)).await()
            } else {
                val docRef = col.document(product.id)
                path = docRef.path
                val snap = docRef.get().await()
                if (snap.exists()) {
                    docRef.update(
                        mapOf(
                            "name" to product.name.trim().take(120),
                            "brand" to product.brand.trim().take(80),
                            "category" to product.category.trim().ifBlank { "Other" }.take(60),
                            "ingredients" to product.ingredients.trim().take(1500),
                            "usageInstructions" to product.usageInstructions.trim().take(600),
                            "dateStarted" to product.dateStarted.trim().take(20),
                            "expirationDate" to product.expirationDate.trim().take(20),
                            "notes" to product.notes.trim().take(800),
                            "demoItem" to product.demoItem,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    docRef.set(product.toCreateMap(uid)).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteProduct(userId: String, productId: String): Result<Unit> {
        val path = "users/$userId/products/$productId"
        return try {
            val uid = requireUserId(userId)
            require(productId.isNotBlank()) { "Product ID cannot be blank" }
            userDoc(uid).collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveProgressLog(userId: String, log: SkinProgressLog): Result<Unit> {
        var path = "users/$userId/progress_logs"
        return try {
            val uid = requireUserId(userId)
            require(log.dateIso.isNotBlank()) { "Date is required." }
            val col = userDoc(uid).collection("progress_logs")
            if (log.id.isBlank()) {
                val docRef = col.document()
                path = docRef.path
                docRef.set(log.toCreateMap(uid)).await()
            } else {
                val docRef = col.document(log.id)
                path = docRef.path
                val snap = docRef.get().await()
                if (snap.exists()) {
                    docRef.update(
                        mapOf(
                            "dateIso" to log.dateIso.trim().take(20),
                            "overallScore" to log.overallScore.coerceIn(1L, 5L),
                            "drynessLevel" to log.drynessLevel.coerceIn(1L, 5L),
                            "oilinessLevel" to log.oilinessLevel.coerceIn(1L, 5L),
                            "irritationLevel" to log.irritationLevel.coerceIn(1L, 5L),
                            "breakoutsLevel" to log.breakoutsLevel.coerceIn(1L, 5L),
                            "notes" to log.notes.trim().take(1000),
                            "localPhotoUri" to log.localPhotoUri.trim().take(600),
                            "demoItem" to log.demoItem,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    docRef.set(log.toCreateMap(uid)).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteProgressLog(userId: String, logId: String): Result<Unit> {
        val path = "users/$userId/progress_logs/$logId"
        return try {
            val uid = requireUserId(userId)
            require(logId.isNotBlank()) { "Log ID cannot be blank" }
            userDoc(uid).collection("progress_logs").document(logId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun clearAllProgressPhotos(userId: String, logs: List<SkinProgressLog>): Result<Unit> {
        val path = "users/$userId/progress_logs"
        return try {
            val uid = requireUserId(userId)
            GuestLocalStore.deleteAllPrivatePhotos(appContext)
            val batch = db.batch()
            logs.filter { it.localPhotoUri.isNotBlank() && it.id.isNotBlank() }.forEach { log ->
                val ref = userDoc(uid).collection("progress_logs").document(log.id)
                batch.update(ref, mapOf("localPhotoUri" to "", "updatedAt" to FieldValue.serverTimestamp()))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun clearDemoData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val batch = db.batch()
            listOf("routine_steps", "products", "progress_logs").forEach { sub ->
                val docs = userDoc(uid).collection(sub).get().await().documents
                docs.filter { it.getBoolean("demoItem") == true }.forEach { batch.delete(it.reference) }
            }
            batch.update(userDoc(uid), mapOf("demoSeeded" to false, "updatedAt" to FieldValue.serverTimestamp()))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteAllUserData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            GuestLocalStore.deleteAllPrivatePhotos(appContext)
            val batch = db.batch()
            listOf("routine_steps", "products", "progress_logs", "routine_completions").forEach { sub ->
                val docs = userDoc(uid).collection(sub).get().await().documents
                docs.forEach { batch.delete(it.reference) }
            }
            batch.delete(userDoc(uid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}

class LocalGuestSkincareRepository(
    private val store: GuestLocalStore
) : SkincareRepository {
    override fun observeProfile(userId: String): Flow<UserSkinProfile?> = store.observeProfile()

    override fun observeRoutineSteps(userId: String): Flow<List<RoutineStep>> =
        store.observeRoutineSteps().map { steps ->
            steps.sortedWith(compareBy<RoutineStep> { it.period }.thenBy { it.stepNumber })
        }

    override fun observeProducts(userId: String): Flow<List<SkincareProduct>> =
        store.observeProducts().map { list -> list.sortedBy { it.name.lowercase() } }

    override fun observeProgressLogs(userId: String): Flow<List<SkinProgressLog>> =
        store.observeLogs().map { list -> list.sortedByDescending { it.dateIso } }

    override fun observeCompletions(userId: String): Flow<List<RoutineCompletion>> =
        store.observeCompletions().map { list -> list.sortedBy { it.dateIso } }

    override suspend fun ensureUserInitialized(userId: String, displayName: String, email: String): Result<Unit> {
        store.ensureInitialized()
        return Result.success(Unit)
    }

    override suspend fun saveProfile(userId: String, profile: UserSkinProfile): Result<Unit> {
        store.saveProfile(profile.copy(userId = userId))
        return Result.success(Unit)
    }

    override suspend fun saveRoutineStep(userId: String, step: RoutineStep): Result<Unit> {
        val current = store.observeRoutineSteps().first().toMutableList()
        val id = step.id.ifBlank { "local_step_${UUID.randomUUID().toString().take(8)}" }
        val normalized = step.copy(id = id, userId = userId)
        val idx = current.indexOfFirst { it.id == id }
        if (idx >= 0) current[idx] = normalized else current.add(normalized)
        store.saveRoutineSteps(current)
        return Result.success(Unit)
    }

    override suspend fun toggleRoutineStepCompletion(
        userId: String,
        step: RoutineStep,
        dateIso: String,
        allSteps: List<RoutineStep>
    ): Result<Unit> {
        val current = store.observeRoutineSteps().first().toMutableList()
        val newCompletedDate = if (step.completedDate == dateIso) "" else dateIso
        val updatedSteps = current.map { if (it.id == step.id) it.copy(completedDate = newCompletedDate) else it }
        store.saveRoutineSteps(updatedSteps)

        val amSteps = updatedSteps.filter { it.period == RoutinePeriod.MORNING.name }
        val pmSteps = updatedSteps.filter { it.period == RoutinePeriod.EVENING.name }
        val compList = store.observeCompletions().first().toMutableList()
        val newComp = RoutineCompletion(
            id = dateIso,
            userId = userId,
            dateIso = dateIso,
            morningCompletedCount = amSteps.count { it.isCompletedOn(dateIso) }.toLong(),
            morningTotalCount = amSteps.size.toLong(),
            eveningCompletedCount = pmSteps.count { it.isCompletedOn(dateIso) }.toLong(),
            eveningTotalCount = pmSteps.size.toLong()
        )
        val idx = compList.indexOfFirst { it.dateIso == dateIso }
        if (idx >= 0) compList[idx] = newComp else compList.add(newComp)
        store.saveCompletions(compList)
        return Result.success(Unit)
    }

    override suspend fun deleteRoutineStep(userId: String, stepId: String): Result<Unit> {
        val current = store.observeRoutineSteps().first().filterNot { it.id == stepId }
        store.saveRoutineSteps(current)
        return Result.success(Unit)
    }

    override suspend fun regenerateStarterRoutine(userId: String, skinType: SkinType, concerns: List<String>): Result<Unit> {
        val generated = DemoDataFactory.starterRoutineSteps(userId, skinType, concerns, isDemo = false)
            .mapIndexed { idx, step -> step.copy(id = "gen_step_${idx}_${System.currentTimeMillis()}") }
        store.saveRoutineSteps(generated)
        return Result.success(Unit)
    }

    override suspend fun saveProduct(userId: String, product: SkincareProduct): Result<Unit> {
        val current = store.observeProducts().first().toMutableList()
        val id = product.id.ifBlank { "local_prod_${UUID.randomUUID().toString().take(8)}" }
        val normalized = product.copy(id = id, userId = userId)
        val idx = current.indexOfFirst { it.id == id }
        if (idx >= 0) current[idx] = normalized else current.add(normalized)
        store.saveProducts(current)
        return Result.success(Unit)
    }

    override suspend fun deleteProduct(userId: String, productId: String): Result<Unit> {
        val current = store.observeProducts().first().filterNot { it.id == productId }
        store.saveProducts(current)
        return Result.success(Unit)
    }

    override suspend fun saveProgressLog(userId: String, log: SkinProgressLog): Result<Unit> {
        val current = store.observeLogs().first().toMutableList()
        val id = log.id.ifBlank { "local_log_${UUID.randomUUID().toString().take(8)}" }
        val normalized = log.copy(id = id, userId = userId)
        val idx = current.indexOfFirst { it.id == id }
        if (idx >= 0) current[idx] = normalized else current.add(normalized)
        store.saveLogs(current)
        return Result.success(Unit)
    }

    override suspend fun deleteProgressLog(userId: String, logId: String): Result<Unit> {
        val current = store.observeLogs().first().filterNot { it.id == logId }
        store.saveLogs(current)
        return Result.success(Unit)
    }

    override suspend fun clearAllProgressPhotos(userId: String, logs: List<SkinProgressLog>): Result<Unit> {
        val current = store.observeLogs().first().map { it.copy(localPhotoUri = "") }
        store.saveLogs(current)
        return Result.success(Unit)
    }

    override suspend fun clearDemoData(userId: String): Result<Unit> {
        val profile = store.observeProfile().first().copy(demoSeeded = false)
        store.saveProfile(profile)
        store.saveRoutineSteps(store.observeRoutineSteps().first().filterNot { it.demoItem })
        store.saveProducts(store.observeProducts().first().filterNot { it.demoItem })
        store.saveLogs(store.observeLogs().first().filterNot { it.demoItem })
        return Result.success(Unit)
    }

    override suspend fun deleteAllUserData(userId: String): Result<Unit> {
        store.clearAllLocalData()
        return Result.success(Unit)
    }
}
