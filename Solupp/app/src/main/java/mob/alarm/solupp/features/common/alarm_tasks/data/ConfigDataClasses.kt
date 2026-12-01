package mob.alarm.solupp.features.common.alarm_tasks.data

import android.util.Log
import kotlinx.serialization.Serializable

// ============ SHARED TYPES ============

@Serializable
data class MinMax(
    val min: Int,
    val max: Int
)

@Serializable
data class ShiftMultipliers(
    val n: Double = 0.7,    // new
    val l: Double = 0.8,    // learning
    val m: Double = 1.15,   // maturing
    val o: Double = 1.2     // old
)

// ============ LIGHT LOCK CONFIG (id=0) ============

@Serializable
data class LightLockConfig(
    val lux: Int = 100,
    val time: Int = 2,
    val lock: Boolean = false // lock other tasks
)

// ============ MATH CONFIG (id=1) ============

@Serializable
data class MathConfig(

    val count: MinMax = MinMax(0, 3),

    val difficulty: MinMax = MinMax(2, 4), // min 1 , max 5
    val types: List<ProblemType> = listOf(
        ProblemType("add", 0.2),
        ProblemType("mul", 0.1),
        ProblemType("pct", 0.2),
        ProblemType("eq", 0.2)
    ),

) {
    @Serializable
    data class ProblemType(
        val id: String,
        val weight: Double
    )
}

// ============ CARD RETYPE CONFIG (id=2) ============

@Serializable
data class CardRetypeConfig(
    val cards: MinMax = MinMax(1,3),
    val chars: MinMax = MinMax(50, 120),
    val tags: Tags = Tags(),
    val weights: Weights = Weights(),
    val variation: Double = 0.15,
    val cooldowns: Cooldowns = Cooldowns(),
    val mode: Mode = Mode()
) {

    fun getChangeKey(): String {

        return "${tags.include}${tags.exclude}${mode.active}"
    }

    @Serializable
    data class Tags(
        val include: Set<Long> = setOf(0L),
        val exclude: Set<Long> = emptySet()
    )

    @Serializable
    data class Weights(
        val base: Map<String, StageWeights> = mapOf(
            "0" to StageWeights(60, 20, 15, 5),
            "1" to StageWeights(40, 38, 15, 7),
            "2" to StageWeights(25, 35, 28, 12),
            "3" to StageWeights(15, 25, 38, 22),
            "4" to StageWeights(8, 18, 42, 32),
            "5" to StageWeights(5, 15, 45, 35)
        ),
        val shift: ShiftMultipliers = ShiftMultipliers()
    ) {
        @Serializable
        data class StageWeights(
            val n: Int,    // new
            val l: Int,    // learning
            val m: Int,    // maturing
            val o: Int     // old
        )
    }

    @Serializable
    data class Cooldowns(
        val learning: MinMax = MinMax(12, 12),
        val maturing: MinMax = MinMax(18, 36),
        val old: MinMax = MinMax(26, 60)
    )

    @Serializable
    data class Mode(
        val active: String = "normal",
        val presets: Map<String, ShiftMultipliers> = mapOf(
            "new" to ShiftMultipliers(1.3, 1.15, 0.85, 0.7),
            "recent" to ShiftMultipliers(0.2, 1.4, 1.3, 0.4),
            "held" to ShiftMultipliers(0.1, 0.5, 1.3, 1.5)
        )
    )
}

// ============ OPEN APP CONFIG (id=3) ============

@Serializable
data class OpenAppConfig(
    val appPackages: List<String> = listOf("com.google.android.gm"),
    val closeAppIfAllTasksComplete: Boolean = false
)