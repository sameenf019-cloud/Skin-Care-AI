package com.example.data

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.RoutineCompletion
import com.example.model.RoutineStep
import com.example.model.SkinProgressLog
import com.example.model.SkincareProduct
import com.example.model.UserSkinProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

val Context.skinCareDataStore: DataStore<Preferences> by preferencesDataStore(name = "skincare_ai_prefs")

class GuestLocalStore(private val context: Context) {
    private object Keys {
        val GUEST_ACTIVE = booleanPreferencesKey("guest_mode_active")
        val PROFILE_JSON = stringPreferencesKey("guest_profile_json")
        val ROUTINE_JSON = stringPreferencesKey("guest_routine_json")
        val PRODUCTS_JSON = stringPreferencesKey("guest_products_json")
        val LOGS_JSON = stringPreferencesKey("guest_logs_json")
        val COMPLETIONS_JSON = stringPreferencesKey("guest_completions_json")
        val INITIALIZED = booleanPreferencesKey("guest_initialized")
    }

    val isGuestMode: Flow<Boolean> = context.skinCareDataStore.data.map { prefs ->
        prefs[Keys.GUEST_ACTIVE] ?: false
    }

    suspend fun setGuestMode(active: Boolean) {
        context.skinCareDataStore.edit { prefs ->
            prefs[Keys.GUEST_ACTIVE] = active
        }
        if (active) {
            ensureInitialized()
        }
    }

    suspend fun ensureInitialized() {
        val prefs = context.skinCareDataStore.data.first()
        if (prefs[Keys.INITIALIZED] == true) return
        val guestUid = "guest_local"
        val profile = DemoDataFactory.defaultProfile(guestUid, "Guest", "")
        val steps = DemoDataFactory.starterRoutineSteps(guestUid, isDemo = true)
        val products = DemoDataFactory.starterDemoProducts(guestUid)
        val logs = DemoDataFactory.starterDemoLogs(guestUid)
        val completions = DemoDataFactory.starterDemoCompletions(guestUid)

        context.skinCareDataStore.edit { editPrefs ->
            editPrefs[Keys.INITIALIZED] = true
            editPrefs[Keys.PROFILE_JSON] = encodeProfile(profile)
            editPrefs[Keys.ROUTINE_JSON] = encodeRoutineSteps(steps)
            editPrefs[Keys.PRODUCTS_JSON] = encodeProducts(products)
            editPrefs[Keys.LOGS_JSON] = encodeLogs(logs)
            editPrefs[Keys.COMPLETIONS_JSON] = encodeCompletions(completions)
        }
    }

    fun observeProfile(): Flow<UserSkinProfile> = context.skinCareDataStore.data.map { prefs ->
        prefs[Keys.PROFILE_JSON]?.let(::decodeProfile)
            ?: DemoDataFactory.defaultProfile("guest_local", "Guest", "")
    }

    fun observeRoutineSteps(): Flow<List<RoutineStep>> = context.skinCareDataStore.data.map { prefs ->
        prefs[Keys.ROUTINE_JSON]?.let(::decodeRoutineSteps) ?: emptyList()
    }

    fun observeProducts(): Flow<List<SkincareProduct>> = context.skinCareDataStore.data.map { prefs ->
        prefs[Keys.PRODUCTS_JSON]?.let(::decodeProducts) ?: emptyList()
    }

    fun observeLogs(): Flow<List<SkinProgressLog>> = context.skinCareDataStore.data.map { prefs ->
        prefs[Keys.LOGS_JSON]?.let(::decodeLogs) ?: emptyList()
    }

    fun observeCompletions(): Flow<List<RoutineCompletion>> = context.skinCareDataStore.data.map { prefs ->
        prefs[Keys.COMPLETIONS_JSON]?.let(::decodeCompletions) ?: emptyList()
    }

    suspend fun saveProfile(profile: UserSkinProfile) {
        context.skinCareDataStore.edit { prefs ->
            prefs[Keys.INITIALIZED] = true
            prefs[Keys.PROFILE_JSON] = encodeProfile(profile)
        }
    }

    suspend fun saveRoutineSteps(steps: List<RoutineStep>) {
        context.skinCareDataStore.edit { prefs ->
            prefs[Keys.ROUTINE_JSON] = encodeRoutineSteps(steps)
        }
    }

    suspend fun saveProducts(products: List<SkincareProduct>) {
        context.skinCareDataStore.edit { prefs ->
            prefs[Keys.PRODUCTS_JSON] = encodeProducts(products)
        }
    }

    suspend fun saveLogs(logs: List<SkinProgressLog>) {
        context.skinCareDataStore.edit { prefs ->
            prefs[Keys.LOGS_JSON] = encodeLogs(logs)
        }
    }

    suspend fun saveCompletions(completions: List<RoutineCompletion>) {
        context.skinCareDataStore.edit { prefs ->
            prefs[Keys.COMPLETIONS_JSON] = encodeCompletions(completions)
        }
    }

    suspend fun clearAllLocalData() {
        deleteAllPrivatePhotos(context)
        context.skinCareDataStore.edit { it.clear() }
    }

    companion object {
        suspend fun copyPhotoToAppPrivateStorage(context: Context, sourceUri: Uri): String =
            withContext(Dispatchers.IO) {
                val dir = File(context.filesDir, "skin_progress_photos").apply { mkdirs() }
                val dest = File(dir, "progress_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    dest.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: throw IllegalStateException("Could not read selected photo")
                Uri.fromFile(dest).toString()
            }

        suspend fun deleteAllPrivatePhotos(context: Context) = withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "skin_progress_photos")
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    private fun encodeProfile(p: UserSkinProfile): String = JSONObject().apply {
        put("userId", p.userId)
        put("displayName", p.displayName)
        put("email", p.email)
        put("ageRange", p.ageRange)
        put("skinType", p.skinType)
        put("concerns", JSONArray(p.concerns))
        put("currentProductsNote", p.currentProductsNote)
        put("sensitivities", JSONArray(p.sensitivities))
        put("currentRoutineLevel", p.currentRoutineLevel)
        put("skincareGoals", JSONArray(p.skincareGoals))
        put("language", p.language)
        put("onboardingCompleted", p.onboardingCompleted)
        put("demoSeeded", p.demoSeeded)
        put("morningReminderEnabled", p.morningReminderEnabled)
        put("eveningReminderEnabled", p.eveningReminderEnabled)
        put("expirationReminderEnabled", p.expirationReminderEnabled)
        put("trackingReminderEnabled", p.trackingReminderEnabled)
        put("morningReminderTime", p.morningReminderTime)
        put("eveningReminderTime", p.eveningReminderTime)
    }.toString()

    private fun decodeProfile(raw: String): UserSkinProfile = try {
        val o = JSONObject(raw)
        UserSkinProfile(
            id = o.optString("userId", "guest_local"),
            userId = o.optString("userId", "guest_local"),
            displayName = o.optString("displayName", "Guest"),
            email = o.optString("email", ""),
            ageRange = o.optString("ageRange", "25-34"),
            skinType = o.optString("skinType", "Combination"),
            concerns = o.optJSONArray("concerns").toStringList(),
            currentProductsNote = o.optString("currentProductsNote", ""),
            sensitivities = o.optJSONArray("sensitivities").toStringList(),
            currentRoutineLevel = o.optString("currentRoutineLevel", "Beginner"),
            skincareGoals = o.optJSONArray("skincareGoals").toStringList(),
            language = o.optString("language", "English"),
            onboardingCompleted = o.optBoolean("onboardingCompleted", false),
            demoSeeded = o.optBoolean("demoSeeded", true),
            morningReminderEnabled = o.optBoolean("morningReminderEnabled", true),
            eveningReminderEnabled = o.optBoolean("eveningReminderEnabled", true),
            expirationReminderEnabled = o.optBoolean("expirationReminderEnabled", true),
            trackingReminderEnabled = o.optBoolean("trackingReminderEnabled", false),
            morningReminderTime = o.optString("morningReminderTime", "07:30"),
            eveningReminderTime = o.optString("eveningReminderTime", "21:30")
        )
    } catch (_: Exception) {
        DemoDataFactory.defaultProfile("guest_local", "Guest", "")
    }

    private fun encodeRoutineSteps(list: List<RoutineStep>): String = JSONArray().apply {
        list.forEach { s ->
            put(JSONObject().apply {
                put("id", s.id)
                put("userId", s.userId)
                put("period", s.period)
                put("stepNumber", s.stepNumber)
                put("category", s.category)
                put("productName", s.productName)
                put("instructions", s.instructions)
                put("frequency", s.frequency)
                put("precautions", s.precautions)
                put("completedDate", s.completedDate)
                put("demoItem", s.demoItem)
            })
        }
    }.toString()

    private fun decodeRoutineSteps(raw: String): List<RoutineStep> = try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            RoutineStep(
                id = o.optString("id"),
                userId = o.optString("userId", "guest_local"),
                period = o.optString("period", "MORNING"),
                stepNumber = o.optLong("stepNumber", (i + 1).toLong()),
                category = o.optString("category"),
                productName = o.optString("productName"),
                instructions = o.optString("instructions"),
                frequency = o.optString("frequency", "Daily"),
                precautions = o.optString("precautions"),
                completedDate = o.optString("completedDate"),
                demoItem = o.optBoolean("demoItem", false)
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun encodeProducts(list: List<SkincareProduct>): String = JSONArray().apply {
        list.forEach { p ->
            put(JSONObject().apply {
                put("id", p.id)
                put("userId", p.userId)
                put("name", p.name)
                put("brand", p.brand)
                put("category", p.category)
                put("ingredients", p.ingredients)
                put("usageInstructions", p.usageInstructions)
                put("dateStarted", p.dateStarted)
                put("expirationDate", p.expirationDate)
                put("notes", p.notes)
                put("demoItem", p.demoItem)
            })
        }
    }.toString()

    private fun decodeProducts(raw: String): List<SkincareProduct> = try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            SkincareProduct(
                id = o.optString("id"),
                userId = o.optString("userId", "guest_local"),
                name = o.optString("name"),
                brand = o.optString("brand"),
                category = o.optString("category", "Cleanser"),
                ingredients = o.optString("ingredients"),
                usageInstructions = o.optString("usageInstructions"),
                dateStarted = o.optString("dateStarted"),
                expirationDate = o.optString("expirationDate"),
                notes = o.optString("notes"),
                demoItem = o.optBoolean("demoItem", false)
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun encodeLogs(list: List<SkinProgressLog>): String = JSONArray().apply {
        list.forEach { l ->
            put(JSONObject().apply {
                put("id", l.id)
                put("userId", l.userId)
                put("dateIso", l.dateIso)
                put("overallScore", l.overallScore)
                put("drynessLevel", l.drynessLevel)
                put("oilinessLevel", l.oilinessLevel)
                put("irritationLevel", l.irritationLevel)
                put("breakoutsLevel", l.breakoutsLevel)
                put("notes", l.notes)
                put("localPhotoUri", l.localPhotoUri)
                put("demoItem", l.demoItem)
            })
        }
    }.toString()

    private fun decodeLogs(raw: String): List<SkinProgressLog> = try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            SkinProgressLog(
                id = o.optString("id"),
                userId = o.optString("userId", "guest_local"),
                dateIso = o.optString("dateIso"),
                overallScore = o.optLong("overallScore", 3L),
                drynessLevel = o.optLong("drynessLevel", 2L),
                oilinessLevel = o.optLong("oilinessLevel", 2L),
                irritationLevel = o.optLong("irritationLevel", 1L),
                breakoutsLevel = o.optLong("breakoutsLevel", 2L),
                notes = o.optString("notes"),
                localPhotoUri = o.optString("localPhotoUri"),
                demoItem = o.optBoolean("demoItem", false)
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun encodeCompletions(list: List<RoutineCompletion>): String = JSONArray().apply {
        list.forEach { c ->
            put(JSONObject().apply {
                put("id", c.id)
                put("userId", c.userId)
                put("dateIso", c.dateIso)
                put("morningCompletedCount", c.morningCompletedCount)
                put("morningTotalCount", c.morningTotalCount)
                put("eveningCompletedCount", c.eveningCompletedCount)
                put("eveningTotalCount", c.eveningTotalCount)
            })
        }
    }.toString()

    private fun decodeCompletions(raw: String): List<RoutineCompletion> = try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            RoutineCompletion(
                id = o.optString("id"),
                userId = o.optString("userId", "guest_local"),
                dateIso = o.optString("dateIso"),
                morningCompletedCount = o.optLong("morningCompletedCount", 0L),
                morningTotalCount = o.optLong("morningTotalCount", 0L),
                eveningCompletedCount = o.optLong("eveningCompletedCount", 0L),
                eveningTotalCount = o.optLong("eveningTotalCount", 0L)
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { idx -> optString(idx).takeIf { it.isNotBlank() } }
    }
}
