package mob.alarm.solupp.features.common.alarm_tasks.cardRetype

import android.util.Log
import mob.alarm.solupp.features.card_vault.data.CardRetypeSentence
import mob.alarm.solupp.features.card_vault.data.CardVaultRepository
import mob.alarm.solupp.features.card_vault.data.SentenceWithTags
import mob.alarm.solupp.features.common.alarm_tasks.data.CardRetypeConfig
import mob.alarm.solupp.features.common.alarm_tasks.data.CardRetypeConfig.Weights.StageWeights
import mob.alarm.solupp.features.common.alarm_tasks.data.ShiftMultipliers
import kotlin.random.Random

enum class Stage {
    NEW,        // 0 reviews
    LEARNING,   // 1-2 reviews
    MATURING,   // 3-5 reviews
    OLD;        // 6+ reviews

//    companion object {
//        fun fromReviewCount(count: Int): Stage = when (count) {
//            0 -> NEW
//            in 1..2 -> LEARNING
//            in 3..5 -> MATURING
//            else -> OLD
//        }
//    }
}

/**
 * Result of card selection
 */
sealed class CardSelectionResult {
    data class Success(val card: CardRetypeSentence) : CardSelectionResult()
    data class FallbackSuccess(val card: CardRetypeSentence) : CardSelectionResult()
    object NoCardsAvailable : CardSelectionResult()
}

/**
 * Card Retype Resolver - handles card selection with weighted stages
 */
class CardRetypeResolver(
    private val repository: CardVaultRepository,
    private val configProvider: () -> CardRetypeConfig
) {
    // Track available stages (excluded when no cards found)
    private var availableStages: MutableSet<Stage> = Stage.entries.toMutableSet()

    // Cache filtered sentence IDs
    private var includedSentenceIds: List<Long>? = null  // null = no filter
    private var excludedSentenceIds: List<Long>? = null  // null = no filter

    // Cache cooldown thresholds (recalculated on config change)
    private var cooldownCache: MutableMap<Stage, Long> = mutableMapOf()

    // Cached variation factors per stage (applied at session start)
    private var variationCache: MutableMap<Stage, Double> = mutableMapOf()

    // Always get fresh config
    private val config: CardRetypeConfig
        get() = configProvider()

    // Cache invalidation on config change
    private var configHash: String = ""

    private suspend fun checkConfigChanged() {
        val newHash = config.getChangeKey()
        if (configHash != newHash) {
            configHash = newHash
            availableStages = Stage.entries.toMutableSet()

            // Update tag filters
            updateTagFilters()

            Log.d(
                "CardResolver",
                "Config changed - Include tags: ${config.tags.include}, Exclude tags: ${config.tags.exclude}"
            )
        }
    }




    private suspend fun updateTagFilters() {
        // Get included sentence IDs - null means no include filter
        includedSentenceIds = if (config.tags.include.isNotEmpty()) {
            val ids = repository.getSentenceIdsWithAllTags(
                config.tags.include.toList(),
                config.tags.include.size
            )
            ids  // Could be empty if no sentences match
        } else {
            null  // No include filter at all
        }

        // Get excluded sentence IDs - null means no exclude filter
        excludedSentenceIds = if (config.tags.exclude.isNotEmpty()) {
            val ids = repository.getSentenceIdsWithAnyTags(config.tags.exclude.toList())
            ids  // Could be empty if no sentences have excluded tags
        } else {
            null  // No exclude filter at all
        }

        Log.d(
            "CardResolver",
            "Updated filters - Included: ${includedSentenceIds?.size ?: "null"}, Excluded: ${excludedSentenceIds?.size ?: "null"}"
        )
    }

//    private fun recalculateCooldowns() {
//        Stage.entries.forEach { stage ->
//            cooldownCache[stage] = calculateCooldownThreshold(stage)
//        }
//        Log.d("CardResolver", "Cooldowns recalculated")
//    }
//
//    private fun recalculateVariations() {
//        val variation = config.variation
//        Stage.entries.forEach { stage ->
//            val factor = 1.0 + Random.nextDouble(-variation, variation)
//            variationCache[stage] = factor
//            Log.d(
//                "CardResolver",
//                "Variation for ${stage.name}: ${String.format("%.3f", factor)}"
//            )
//        }
//        Log.d("CardResolver", "Variations recalculated")
//    }

    suspend fun selectNextCard(index: Int): CardSelectionResult {
        checkConfigChanged()

        Log.d("CardResolver", "========== SELECTING CARD AT INDEX $index ==========")

        // Log filter status
//        val includeEmpty = includedSentenceIds == null || includedSentenceIds!!.isEmpty()
//        val excludeEmpty = excludedSentenceIds == null || excludedSentenceIds!!.isEmpty()

        if (includedSentenceIds == null && excludedSentenceIds == null) {
            Log.d("CardResolver", "No tag filters applied")
        } else {
            Log.d(
                "CardResolver",
                "Tag filters - Included: ${includedSentenceIds?.size ?: "null"}, Excluded: ${excludedSentenceIds?.size ?: "null"}"
            )
        }

        // Check if we have include filter and no cards match
        if (includedSentenceIds != null && includedSentenceIds!!.isEmpty()) {
            Log.d("CardResolver", "⚠️ No sentences match include tags, trying fallback...")
            val fallbackResult = trySelectCard(index, null, null, isFallback = true)
            return when (fallbackResult) {
                is CardSelectionResult.Success -> {
                    Log.d("CardResolver", "✅ Fallback: Found card without tag filters: ${fallbackResult.card.id}")
                    CardSelectionResult.FallbackSuccess(fallbackResult.card)
                }
                else -> {
                    Log.d("CardResolver", "❌ Fallback: No cards available at all")
                    CardSelectionResult.NoCardsAvailable
                }
            }
        }

        // Try primary selection with tag filters
        val primaryResult = trySelectCard(index, includedSentenceIds, excludedSentenceIds, isFallback = false)

        return when (primaryResult) {
            is CardSelectionResult.Success -> {
                Log.d("CardResolver", "✅ Found card with filters: ${primaryResult.card.id}")
                CardSelectionResult.Success(primaryResult.card)
            }
            else -> {
                // If no cards with filters, try fallback without any filters
                Log.d("CardResolver", "⚠️ No cards available with current tags, trying fallback...")
                val fallbackResult = trySelectCard(index, null, null, isFallback = true)
                when (fallbackResult) {
                    is CardSelectionResult.Success -> {
                        Log.d("CardResolver", "✅ Fallback: Found card without tag filters: ${fallbackResult.card.id}")
                        CardSelectionResult.FallbackSuccess(fallbackResult.card)
                    }
                    else -> {
                        Log.d("CardResolver", "❌ Fallback: No cards available at all")
                        CardSelectionResult.NoCardsAvailable
                    }
                }
            }
        }
    }

    private suspend fun trySelectCard(
        index: Int,
        includedIds: List<Long>?,  // null = no filter, empty = no cards match
        excludedIds: List<Long>?,  // null = no filter, empty = no cards match
        isFallback: Boolean = false
    ): CardSelectionResult {
        val prefix = if (isFallback) "[FALLBACK] " else "[PRIMARY] "

        // Calculate weights based on current index
        val stageWeights = calculateStageWeights(index)

        // Filter to only available stages
        val availableWeightMap = stageWeights
            .filterKeys { it in availableStages }
            .toMutableMap()

        Log.d(
            "CardResolver",
            "${prefix}Available stages before filtering: ${availableStages.joinToString { it.name }}"
        )

        if (availableWeightMap.isEmpty() || availableWeightMap.values.sum() <= 0) {
            Log.d("CardResolver", "${prefix}No available stages with weight, resetting")
            availableStages = Stage.entries.toMutableSet()
            return trySelectCard(index, includedIds, excludedIds, isFallback)
        }

        // Normalize weights (sum to 1.0)
        val totalWeight = availableWeightMap.values.sum()
        val normalizedWeights = availableWeightMap.mapValues { it.value / totalWeight }

        // Log normalized weights
        val weightLog = normalizedWeights.entries.joinToString {
            "${it.key.name}: ${String.format("%.3f", it.value)}"
        }
        Log.d(
            "CardResolver",
            "${prefix}Normalized weights: $weightLog"
        )

        // Try stages in weighted random order
        val stagesList = normalizedWeights.entries.toMutableList()

        while (stagesList.isNotEmpty()) {
            // Select a stage based on weights
            val selectedIndex = weightedRandomSelect(stagesList)
            val (stage, weight) = stagesList.removeAt(selectedIndex)

            if (weight < 0.001) {
                Log.d(
                    "CardResolver",
                    "${prefix}Skipping ${stage.name} (weight too small: ${String.format("%.4f", weight)})"
                )
                continue
            }

            val cooldownThreshold = getCooldownThreshold(stage)

            Log.d(
                "CardResolver",
                "${prefix}Trying stage: ${stage.name} (weight: ${String.format("%.3f", weight)}, cooldown: ${formatCooldown(cooldownThreshold)})"
            )

            // Pass null for no filter, or the lists
            val card = when (stage) {
                Stage.NEW -> repository.findRandomNewCardFromIds(
                    includedIds ,
                    excludedIds ,
                    cooldownThreshold
                )
                Stage.LEARNING -> repository.findRandomLearningCardFromIds(
                    includedIds,
                    excludedIds,
                    cooldownThreshold
                )
                Stage.MATURING -> repository.findRandomMaturingCardFromIds(
                    includedIds ,
                    excludedIds ,
                    cooldownThreshold
                )
                Stage.OLD -> repository.findRandomOldCardFromIds(
                    includedIds ,
                    excludedIds ,
                    cooldownThreshold
                )
            }

            if (card != null) {
                Log.d(
                    "CardResolver",
                    "${prefix}✅ Found card: ${card.id} (${stage.name}) - reviewCount: ${card.reviewCount}, lastReviewed: ${formatDate(card.lastReviewed)}"
                )
                return CardSelectionResult.Success(card)
            } else {
                availableStages.remove(stage)
                Log.d(
                    "CardResolver",
                    "${prefix}❌ No ${stage.name} cards available, excluding from available stages. Remaining: ${availableStages.joinToString { it.name }}"
                )
            }
        }

        Log.d("CardResolver", "${prefix}❌ All stages exhausted, no cards available")
        return CardSelectionResult.NoCardsAvailable
    }


    /**
     * Select index from list using weighted random selection
     */
    private fun weightedRandomSelect(stages: List<Map.Entry<Stage, Double>>): Int {
        val totalWeight = stages.sumOf { it.value }
        if (totalWeight <= 0) return stages.lastIndex

        val random = Random.nextDouble() * totalWeight
        var cumulative = 0.0

        for (i in stages.indices) {
            cumulative += stages[i].value
            if (random <= cumulative) {
                return i
            }
        }
        return stages.lastIndex
    }

    /**
     * Calculate weights for each stage based on the current index
     * Applies cached variation factors
     */
    private fun calculateStageWeights(index: Int): Map<Stage, Double> {
        val stageWeights = getStageWeights(index)
        val modeMultipliers = getModeMultipliers()

        // Get base weights
        val baseWeights = mapOf(
            Stage.NEW to (stageWeights.n * modeMultipliers.n).toDouble(),
            Stage.LEARNING to (stageWeights.l * modeMultipliers.l).toDouble(),
            Stage.MATURING to (stageWeights.m * modeMultipliers.m).toDouble(),
            Stage.OLD to (stageWeights.o * modeMultipliers.o).toDouble()
        )

        Log.d(
            "CardResolver",
            "Base weights at index $index: NEW=${baseWeights[Stage.NEW]}, LEARNING=${baseWeights[Stage.LEARNING]}, MATURING=${baseWeights[Stage.MATURING]}, OLD=${baseWeights[Stage.OLD]}"
        )

        // Apply cached variation factors
        val variedWeights = baseWeights.mapValues { (stage, weight) ->
            val variationFactor = variationCache[stage] ?: 1.0
            (weight * variationFactor).coerceAtLeast(1.0)
        }

        Log.d(
            "CardResolver",
            "Varied weights at index $index: NEW=${variedWeights[Stage.NEW]}, LEARNING=${variedWeights[Stage.LEARNING]}, MATURING=${variedWeights[Stage.MATURING]}, OLD=${variedWeights[Stage.OLD]}"
        )

        return variedWeights
    }

    /**
     * Get StageWeights for the given index (with shift applied if beyond base)
     */
    private fun getStageWeights(index: Int): StageWeights {
        val key = index.toString()
        val baseWeights = config.weights.base

        return if (baseWeights.containsKey(key)) {
            baseWeights[key]!!
        } else {
            val lastKey = baseWeights.keys.maxOrNull() ?: "0"
            val lastEntry = baseWeights[lastKey] ?: StageWeights(50, 30, 15, 5)
            val shift = config.weights.shift
            val exponent = index - (baseWeights.size - 1)

            StageWeights(
                n = (lastEntry.n * Math.pow(shift.n, exponent.toDouble())).toInt(),
                l = (lastEntry.l * Math.pow(shift.l, exponent.toDouble())).toInt(),
                m = (lastEntry.m * Math.pow(shift.m, exponent.toDouble())).toInt(),
                o = (lastEntry.o * Math.pow(shift.o, exponent.toDouble())).toInt()
            )
        }
    }

    /**
     * Get mode multipliers from config
     */
    private fun getModeMultipliers(): ShiftMultipliers {
        return if (config.mode.active == "normal") {
            ShiftMultipliers(1.0, 1.0, 1.0, 1.0)
        } else {
            config.mode.presets[config.mode.active] ?: ShiftMultipliers(1.0, 1.0, 1.0, 1.0)
        }
    }

    /**
     * Get cooldown threshold timestamp for a stage (from cache)
     */
    private fun getCooldownThreshold(stage: Stage): Long {
        return cooldownCache[stage] ?: calculateCooldownThreshold(stage).also {
            cooldownCache[stage] = it
        }
    }

    /**
     * Calculate cooldown threshold timestamp for a stage
     */
    private fun calculateCooldownThreshold(stage: Stage): Long {
        val now = System.currentTimeMillis()
        val hoursInMillis = when (stage) {
            Stage.NEW -> 21_600_000L
//                21_600_000L // 6h fixed
            Stage.LEARNING -> {
                val randomHours = config.cooldowns.learning.min +
                        Random.nextInt(0, (config.cooldowns.learning.max - config.cooldowns.learning.min + 1))
                randomHours * 3600_000L
            }
            Stage.MATURING -> {
                val randomHours = config.cooldowns.maturing.min +
                        Random.nextInt(0, (config.cooldowns.maturing.max - config.cooldowns.maturing.min + 1))
                randomHours * 3600_000L
            }
            Stage.OLD -> {
                val randomHours = config.cooldowns.old.min +
                        Random.nextInt(0, (config.cooldowns.old.max - config.cooldowns.old.min + 1))
                randomHours * 3600_000L
            }
        }
        return now - hoursInMillis
    }

    /**
     * Format cooldown threshold for logging
     */
    private fun formatCooldown(timestamp: Long): String {
        val now = System.currentTimeMillis()
        val diffHours = (now - timestamp) / 3600_000L
        return "${diffHours}h ago"
    }

    /**
     * Format date for logging
     */
    private fun formatDate(timestamp: Long): String {
        if (timestamp == 0L) return "never"
        val diff = System.currentTimeMillis() - timestamp
        val hours = diff / 3600_000L
        return if (hours < 24) "${hours}h ago" else "${hours / 24}d ago"
    }

    /**
     * Load tags for a card
     */
//    private suspend fun loadTagsForCard(card: CardRetypeSentence): SentenceWithTags {
//        val tags = repository.getTagsForSentence(card.id)
//        return SentenceWithTags(
//            sentence = card,
//            tags = tags
//        )
//    }
}