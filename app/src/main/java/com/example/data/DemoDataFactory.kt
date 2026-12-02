package com.example.data

import com.example.model.AppLanguage
import com.example.model.RoutineCompletion
import com.example.model.RoutinePeriod
import com.example.model.RoutineStep
import com.example.model.SkinProgressLog
import com.example.model.SkinType
import com.example.model.SkincareProduct
import com.example.model.UserSkinProfile

data class IngredientGuide(
    val name: String,
    val role: String,
    val explanation: String,
    val caution: String
)

object IngredientGlossary {
    val knownIngredients = listOf(
        IngredientGuide(
            name = "Niacinamide",
            role = "Barrier & Tone Support",
            explanation = "Vitamin B3 helps calm redness, balance surface oil, and support the skin barrier.",
            caution = "Start with 2%–5% concentrations; high strengths (10%+) can tingle on sensitive skin."
        ),
        IngredientGuide(
            name = "Hyaluronic Acid",
            role = "Humectant Hydrator",
            explanation = "Draws water into the top layers of skin for a plump, comfortable feel.",
            caution = "Apply on slightly damp skin and seal with moisturizer so it doesn't feel tight in dry air."
        ),
        IngredientGuide(
            name = "Salicylic Acid",
            role = "BHA Exfoliant",
            explanation = "Oil-soluble beta hydroxy acid that gently clears clogged pores and blackheads.",
            caution = "Use only 1–3 evenings per week for beginners. Avoid layering with retinoids or strong AHAs."
        ),
        IngredientGuide(
            name = "Retinol / Retinoid",
            role = "Evening Renewal",
            explanation = "Supports smoother texture and even tone over time by encouraging gentle skin turnover.",
            caution = "Introduce 1–2 nights a week using a pea-sized amount, moisturize well, and wear SPF daily."
        ),
        IngredientGuide(
            name = "Ceramides",
            role = "Barrier Repair",
            explanation = "Skin-identical lipids that lock in moisture and soothe dryness or irritation.",
            caution = "Generally very gentle and suitable for almost all skin types."
        ),
        IngredientGuide(
            name = "Glycerin",
            role = "Gentle Hydrator",
            explanation = "Classic humectant that hydrates reliably without clogging pores or stinging.",
            caution = "Safe for daily morning and evening use."
        ),
        IngredientGuide(
            name = "Panthenol",
            role = "Soothing Pro-Vitamin B5",
            explanation = "Calms redness, softens dry patches, and supports barrier recovery.",
            caution = "Very gentle; ideal when skin feels sensitized."
        ),
        IngredientGuide(
            name = "Zinc Oxide",
            role = "Mineral UV Filter",
            explanation = "Provides broad-spectrum UVA/UVB sun protection gently on sensitive skin.",
            caution = "Reapply every 2 hours when outdoors."
        ),
        IngredientGuide(
            name = "Vitamin C",
            role = "Antioxidant Brightener",
            explanation = "Helps brighten dullness and defend against daytime environmental stress.",
            caution = "Pure L-ascorbic acid can irritate sensitive skin; patch test and wear sunscreen."
        ),
        IngredientGuide(
            name = "Fragrance / Parfum",
            role = "Scent Additive",
            explanation = "Added for scent, not skin benefit.",
            caution = "Common trigger for redness or stinging in sensitive skin."
        )
    )

    fun findMatches(ingredientText: String): List<IngredientGuide> {
        if (ingredientText.isBlank()) return emptyList()
        val lower = ingredientText.lowercase()
        return knownIngredients.filter { guide ->
            val key = guide.name.substringBefore(" /").lowercase()
            key in lower || (guide.name.startsWith("Retinol") && ("retinol" in lower || "retinoid" in lower)) ||
                (guide.name.startsWith("Fragrance") && ("fragrance" in lower || "parfum" in lower))
        }
    }

    fun detectStrongActiveConflicts(steps: List<RoutineStep>): List<String> {
        val activeKeywords = mapOf(
            "Retinoid" to listOf("retinol", "retinoid", "tretinoin", "adapalene"),
            "Exfoliating Acid (AHA/BHA)" to listOf("salicylic", "glycolic", "lactic", "bha", "aha", "exfoliant"),
            "Benzoyl Peroxide" to listOf("benzoyl peroxide"),
            "Vitamin C" to listOf("vitamin c", "ascorbic")
        )
        val warnings = mutableListOf<String>()
        val byPeriod = steps.groupBy { it.period }
        byPeriod.forEach { (period, periodSteps) ->
            val foundActives = mutableSetOf<String>()
            periodSteps.forEach { step ->
                val text = "${step.category} ${step.productName} ${step.instructions}".lowercase()
                activeKeywords.forEach { (label, words) ->
                    if (words.any { it in text }) foundActives.add(label)
                }
            }
            if (foundActives.size >= 2) {
                val periodLabel = if (period == "MORNING") "Morning" else "Evening"
                warnings.add(
                    "$periodLabel routine has multiple strong actives (${foundActives.joinToString(" + ")}). Introduce one at a time or alternate nights to protect your skin barrier."
                )
            }
        }
        return warnings
    }
}

object DemoDataFactory {
    fun defaultProfile(uid: String, displayName: String, email: String): UserSkinProfile =
        UserSkinProfile(
            userId = uid,
            displayName = displayName.ifBlank { "Maya" },
            email = email,
            ageRange = "25-34",
            skinType = SkinType.COMBINATION.label,
            concerns = listOf("Dryness", "Dullness", "Occasional breakouts"),
            currentProductsNote = "Gentle hydrating cleanser, ceramide cream, mineral SPF 50",
            sensitivities = listOf("Fragrance", "High-strength alcohol"),
            currentRoutineLevel = "Beginner",
            skincareGoals = listOf("Balanced hydration", "Calm skin barrier"),
            language = AppLanguage.ENGLISH.label,
            onboardingCompleted = false,
            demoSeeded = true,
            morningReminderEnabled = true,
            eveningReminderEnabled = true,
            expirationReminderEnabled = true,
            trackingReminderEnabled = false,
            morningReminderTime = "07:30",
            eveningReminderTime = "21:30"
        )

    fun starterRoutineSteps(
        uid: String,
        skinType: SkinType = SkinType.COMBINATION,
        concerns: List<String> = emptyList(),
        isDemo: Boolean = true
    ): List<RoutineStep> {
        val cleanserName = when (skinType) {
            SkinType.OILY -> "Gentle Foaming Amino Cleanser"
            SkinType.DRY, SkinType.SENSITIVE -> "Soothing Cream Oat Cleanser"
            else -> "Hydrating Ceramide Gel Cleanser"
        }
        val moisturizerName = when (skinType) {
            SkinType.OILY -> "Oil-Free Panthenol Gel Moisturizer"
            SkinType.DRY -> "Rich Ceramide & Squalane Barrier Cream"
            else -> "Daily Lightweight Ceramide Lotion"
        }
        val eveningTreatment = when {
            concerns.any { it.contains("Acne", true) || it.contains("Blackhead", true) } ->
                RoutineStep(
                    id = "demo_pm_2",
                    userId = uid,
                    period = RoutinePeriod.EVENING.name,
                    stepNumber = 2L,
                    category = "Gentle Treatment",
                    productName = "2% Niacinamide + Zinc Calming Serum",
                    instructions = "Apply 2–3 drops to dry skin before moisturizer. Keep active steps gentle.",
                    frequency = "3–4 evenings/week",
                    precautions = "Patch test on jawline for 48 hours first. Avoid combining with strong scrubs.",
                    completedDate = "",
                    demoItem = isDemo
                )
            else ->
                RoutineStep(
                    id = "demo_pm_2",
                    userId = uid,
                    period = RoutinePeriod.EVENING.name,
                    stepNumber = 2L,
                    category = "Hydrating Serum",
                    productName = "Hyaluronic Acid + Panthenol Serum",
                    instructions = "Pat 2 drops onto slightly damp skin immediately after cleansing.",
                    frequency = "Daily PM",
                    precautions = "Follow immediately with moisturizer to lock in hydration.",
                    completedDate = "",
                    demoItem = isDemo
                )
        }

        val today = DateUtils.todayIso()
        return listOf(
            RoutineStep(
                id = "demo_am_1",
                userId = uid,
                period = RoutinePeriod.MORNING.name,
                stepNumber = 1L,
                category = "Gentle Cleanser",
                productName = cleanserName,
                instructions = "Massage gently with lukewarm water for 30 seconds and pat dry with a clean towel.",
                frequency = "Daily AM",
                precautions = "Avoid hot water or harsh rubbing.",
                completedDate = today,
                demoItem = isDemo
            ),
            RoutineStep(
                id = "demo_am_2",
                userId = uid,
                period = RoutinePeriod.MORNING.name,
                stepNumber = 2L,
                category = "Moisturizer",
                productName = moisturizerName,
                instructions = "Apply a pea-to-almond sized amount evenly over face and neck.",
                frequency = "Daily AM",
                precautions = "Wait 1 minute before sunscreen.",
                completedDate = "",
                demoItem = isDemo
            ),
            RoutineStep(
                id = "demo_am_3",
                userId = uid,
                period = RoutinePeriod.MORNING.name,
                stepNumber = 3L,
                category = "Broad-Spectrum Sunscreen",
                productName = "Mineral SPF 50 PA++++ Fluid",
                instructions = "Apply two finger-lengths generously 15 minutes before sun exposure.",
                frequency = "Daily AM",
                precautions = "Reapply every 2 hours when outdoors.",
                completedDate = "",
                demoItem = isDemo
            ),
            RoutineStep(
                id = "demo_pm_1",
                userId = uid,
                period = RoutinePeriod.EVENING.name,
                stepNumber = 1L,
                category = "Gentle Cleanser",
                productName = cleanserName,
                instructions = "Wash away sunscreen and daily buildup gently for 45 seconds.",
                frequency = "Daily PM",
                precautions = "Do not double-scrub sensitive areas.",
                completedDate = "",
                demoItem = isDemo
            ),
            eveningTreatment,
            RoutineStep(
                id = "demo_pm_3",
                userId = uid,
                period = RoutinePeriod.EVENING.name,
                stepNumber = 3L,
                category = "Moisturizer",
                productName = moisturizerName,
                instructions = "Seal in evening hydration with a generous layer across cheeks and forehead.",
                frequency = "Daily PM",
                precautions = "Keep eye area gentle.",
                completedDate = "",
                demoItem = isDemo
            )
        )
    }

    fun starterDemoProducts(uid: String): List<SkincareProduct> = listOf(
        SkincareProduct(
            id = "demo_prod_1",
            userId = uid,
            name = "Hydrating Ceramide Gel Cleanser",
            brand = "Sample Demo Brand",
            category = "Cleanser",
            ingredients = "Water, Glycerin, Cocamidopropyl Betaine, Ceramide NP, Panthenol",
            usageInstructions = "Massage gently onto damp skin morning and evening, then rinse with lukewarm water.",
            dateStarted = DateUtils.daysAgoIso(45),
            expirationDate = DateUtils.monthsFromNowIso(7),
            notes = "Sample demo item: leaves skin soft without tightness.",
            demoItem = true
        ),
        SkincareProduct(
            id = "demo_prod_2",
            userId = uid,
            name = "Soothing Barrier Cream",
            brand = "Sample Demo Brand",
            category = "Moisturizer",
            ingredients = "Water, Squalane, Glycerin, Ceramide NP, Niacinamide, Panthenol",
            usageInstructions = "Apply a dime-sized amount to face and neck after cleansing or serum.",
            dateStarted = DateUtils.daysAgoIso(30),
            expirationDate = DateUtils.daysFromNowIso(18), // triggers "Expiring Soon" demo reminder!
            notes = "Sample demo item: expiring soon reminder preview.",
            demoItem = true
        ),
        SkincareProduct(
            id = "demo_prod_3",
            userId = uid,
            name = "Mineral Daily UV Fluid SPF 50",
            brand = "Sample Demo Brand",
            category = "Sunscreen",
            ingredients = "Zinc Oxide, Water, Squalane, Glycerin, Tocopherol",
            usageInstructions = "Apply two finger-lengths as the final morning skincare step.",
            dateStarted = DateUtils.daysAgoIso(20),
            expirationDate = DateUtils.monthsFromNowIso(9),
            notes = "Sample demo item: fragrance-free mineral protection.",
            demoItem = true
        )
    )

    fun starterDemoLogs(uid: String): List<SkinProgressLog> = listOf(
        SkinProgressLog(
            id = "demo_log_1",
            userId = uid,
            dateIso = DateUtils.daysAgoIso(6),
            overallScore = 3L,
            drynessLevel = 4L,
            oilinessLevel = 2L,
            irritationLevel = 3L,
            breakoutsLevel = 3L,
            notes = "Demo entry: cheeks felt slightly tight after trying a stronger cleanser.",
            localPhotoUri = "",
            demoItem = true
        ),
        SkinProgressLog(
            id = "demo_log_2",
            userId = uid,
            dateIso = DateUtils.daysAgoIso(3),
            overallScore = 4L,
            drynessLevel = 3L,
            oilinessLevel = 2L,
            irritationLevel = 2L,
            breakoutsLevel = 2L,
            notes = "Demo entry: switched back to gentle cleanser + ceramide moisturizer; redness calming down.",
            localPhotoUri = "",
            demoItem = true
        ),
        SkinProgressLog(
            id = "demo_log_3",
            userId = uid,
            dateIso = DateUtils.daysAgoIso(1),
            overallScore = 4L,
            drynessLevel = 2L,
            oilinessLevel = 2L,
            irritationLevel = 1L,
            breakoutsLevel = 2L,
            notes = "Demo entry: skin feels hydrated and comfortable all day with SPF.",
            localPhotoUri = "",
            demoItem = true
        )
    )

    fun starterDemoCompletions(uid: String): List<RoutineCompletion> {
        val counts = listOf(6 to 4, 5 to 5, 4 to 3, 3 to 6, 2 to 5, 1 to 6, 0 to 1)
        return counts.map { (daysAgo, done) ->
            val iso = DateUtils.daysAgoIso(daysAgo)
            val am = done.coerceAtMost(3).toLong()
            val pm = (done - am.toInt()).coerceAtLeast(0).toLong()
            RoutineCompletion(
                id = iso,
                userId = uid,
                dateIso = iso,
                morningCompletedCount = am,
                morningTotalCount = 3L,
                eveningCompletedCount = pm,
                eveningTotalCount = 3L
            )
        }
    }
}
