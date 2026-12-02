package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class AppLanguage(val label: String) {
    ENGLISH("English"),
    ROMAN_URDU("Roman Urdu");

    companion object {
        fun fromRaw(raw: String?): AppLanguage =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: ENGLISH
    }
}

enum class SkinType(val label: String, val summary: String) {
    OILY("Oily", "Excess sebum, shine-prone T-zone, visible pores"),
    DRY("Dry", "Tightness, flaky patches, needs barrier hydration"),
    COMBINATION("Combination", "Oily T-zone with normal to dry cheeks"),
    NORMAL("Normal", "Balanced hydration and minimal sensitivity"),
    SENSITIVE("Sensitive", "Easily reactive, redness-prone, needs gentle care");

    companion object {
        fun fromRaw(raw: String?): SkinType =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: COMBINATION
    }
}

enum class RoutinePeriod(val label: String) {
    MORNING("Morning"),
    EVENING("Evening");

    companion object {
        fun fromRaw(raw: String?): RoutinePeriod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MORNING
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserSkinProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "SkinCare Guest",
    val email: String = "",
    val ageRange: String = "25-34",
    val skinType: String = SkinType.COMBINATION.label,
    val concerns: List<String> = emptyList(),
    val currentProductsNote: String = "",
    val sensitivities: List<String> = emptyList(),
    val currentRoutineLevel: String = "Beginner",
    val skincareGoals: List<String> = emptyList(),
    val language: String = AppLanguage.ENGLISH.label,
    val onboardingCompleted: Boolean = false,
    val demoSeeded: Boolean = false,
    val morningReminderEnabled: Boolean = true,
    val eveningReminderEnabled: Boolean = true,
    val expirationReminderEnabled: Boolean = true,
    val trackingReminderEnabled: Boolean = false,
    val morningReminderTime: String = "07:30",
    val eveningReminderTime: String = "21:30",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "displayName" to displayName.trim().ifBlank { "SkinCare User" }.take(80),
        "email" to email.trim().take(120),
        "ageRange" to ageRange.trim().take(40),
        "skinType" to SkinType.fromRaw(skinType).label,
        "concerns" to concerns.take(10),
        "currentProductsNote" to currentProductsNote.trim().take(500),
        "sensitivities" to sensitivities.take(15),
        "currentRoutineLevel" to currentRoutineLevel.trim().take(60),
        "skincareGoals" to skincareGoals.take(10),
        "language" to AppLanguage.fromRaw(language).label,
        "onboardingCompleted" to onboardingCompleted,
        "demoSeeded" to demoSeeded,
        "morningReminderEnabled" to morningReminderEnabled,
        "eveningReminderEnabled" to eveningReminderEnabled,
        "expirationReminderEnabled" to expirationReminderEnabled,
        "trackingReminderEnabled" to trackingReminderEnabled,
        "morningReminderTime" to morningReminderTime.take(10),
        "eveningReminderTime" to eveningReminderTime.take(10),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "displayName" to displayName.trim().ifBlank { "SkinCare User" }.take(80),
        "email" to email.trim().take(120),
        "ageRange" to ageRange.trim().take(40),
        "skinType" to SkinType.fromRaw(skinType).label,
        "concerns" to concerns.take(10),
        "currentProductsNote" to currentProductsNote.trim().take(500),
        "sensitivities" to sensitivities.take(15),
        "currentRoutineLevel" to currentRoutineLevel.trim().take(60),
        "skincareGoals" to skincareGoals.take(10),
        "language" to AppLanguage.fromRaw(language).label,
        "onboardingCompleted" to onboardingCompleted,
        "demoSeeded" to demoSeeded,
        "morningReminderEnabled" to morningReminderEnabled,
        "eveningReminderEnabled" to eveningReminderEnabled,
        "expirationReminderEnabled" to expirationReminderEnabled,
        "trackingReminderEnabled" to trackingReminderEnabled,
        "morningReminderTime" to morningReminderTime.take(10),
        "eveningReminderTime" to eveningReminderTime.take(10),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class RoutineStep(
    @DocumentId val id: String = "",
    val userId: String = "",
    val period: String = RoutinePeriod.MORNING.name,
    val stepNumber: Long = 1L,
    val category: String = "",
    val productName: String = "",
    val instructions: String = "",
    val frequency: String = "Daily",
    val precautions: String = "",
    val completedDate: String = "",
    val demoItem: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun isCompletedOn(dateIso: String): Boolean = completedDate == dateIso

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "period" to RoutinePeriod.fromRaw(period).name,
        "stepNumber" to stepNumber.coerceIn(1L, 20L),
        "category" to category.trim().ifBlank { "Step" }.take(60),
        "productName" to productName.trim().ifBlank { "Skincare Product" }.take(120),
        "instructions" to instructions.trim().take(600),
        "frequency" to frequency.trim().ifBlank { "Daily" }.take(60),
        "precautions" to precautions.trim().take(400),
        "completedDate" to completedDate.take(16),
        "demoItem" to demoItem,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class SkincareProduct(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val brand: String = "",
    val category: String = "Cleanser",
    val ingredients: String = "",
    val usageInstructions: String = "",
    val dateStarted: String = "",
    val expirationDate: String = "",
    val notes: String = "",
    val demoItem: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to name.trim().ifBlank { "Unnamed Product" }.take(120),
        "brand" to brand.trim().take(80),
        "category" to category.trim().ifBlank { "Other" }.take(60),
        "ingredients" to ingredients.trim().take(1500),
        "usageInstructions" to usageInstructions.trim().take(600),
        "dateStarted" to dateStarted.trim().take(20),
        "expirationDate" to expirationDate.trim().take(20),
        "notes" to notes.trim().take(800),
        "demoItem" to demoItem,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class SkinProgressLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateIso: String = "",
    val overallScore: Long = 3L,
    val drynessLevel: Long = 2L,
    val oilinessLevel: Long = 2L,
    val irritationLevel: Long = 1L,
    val breakoutsLevel: Long = 2L,
    val notes: String = "",
    val localPhotoUri: String = "",
    val demoItem: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "dateIso" to dateIso.trim().take(20),
        "overallScore" to overallScore.coerceIn(1L, 5L),
        "drynessLevel" to drynessLevel.coerceIn(1L, 5L),
        "oilinessLevel" to oilinessLevel.coerceIn(1L, 5L),
        "irritationLevel" to irritationLevel.coerceIn(1L, 5L),
        "breakoutsLevel" to breakoutsLevel.coerceIn(1L, 5L),
        "notes" to notes.trim().take(1000),
        "localPhotoUri" to localPhotoUri.trim().take(600),
        "demoItem" to demoItem,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class RoutineCompletion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateIso: String = "",
    val morningCompletedCount: Long = 0L,
    val morningTotalCount: Long = 0L,
    val eveningCompletedCount: Long = 0L,
    val eveningTotalCount: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val totalPercentage: Int
        get() {
            val total = (morningTotalCount + eveningTotalCount).toInt()
            if (total <= 0) return 0
            val done = (morningCompletedCount + eveningCompletedCount).toInt()
            return ((done * 100f) / total).toInt().coerceIn(0, 100)
        }
}

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampLabel: String,
    val attachedImageUri: String? = null
)
