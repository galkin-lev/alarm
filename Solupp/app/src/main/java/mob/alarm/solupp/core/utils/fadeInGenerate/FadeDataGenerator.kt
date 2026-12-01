// File: FadeDataGenerator.kt

package mob.alarm.solupp.core.utils.fadeInGenerate

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.pow

object FadeDataGenerator {
    private const val FADE_DURATION_MS = 15_000L
    private const val UPDATE_INTERVAL_MS = 50L
    private const val TOTAL_STEPS = (FADE_DURATION_MS / UPDATE_INTERVAL_MS).toInt() // 300 steps

    // Phase 1: Linear warmup
    private const val LINEAR_PHASE_DURATION_MS = 2_000L
    private const val LINEAR_PHASE_STEPS = (LINEAR_PHASE_DURATION_MS / UPDATE_INTERVAL_MS).toInt() // 40 steps
    private const val START_VOLUME = 0.1f   // 10% of target
    private const val LINEAR_END_VOLUME = 0.3f  // 30% of target (after 2 seconds)

    // Phase 2: Logarithmic curve
    private const val CURVE_PHASE_DURATION_MS = FADE_DURATION_MS - LINEAR_PHASE_DURATION_MS // 13_000ms
    private const val CURVE_PHASE_STEPS = TOTAL_STEPS - LINEAR_PHASE_STEPS // 260 steps
    private const val CURVE_START_VOLUME = LINEAR_END_VOLUME // 0.3 (where linear phase ended)
    private const val CURVE_EXPONENT = 2.0f  // Logarithmic exponent for natural perception

    /**
     * Generate fade curve with:
     * - Phase 1 (0-2s): Linear rise from 0.1 to 0.3
     * - Phase 2 (2-15s): Logarithmic curve from 0.3 to 1.0
     */
    fun generateFadeMultipliers(): FloatArray {
        val multipliers = FloatArray(TOTAL_STEPS)

        // Phase 1: Linear warmup (0-2 seconds, 40 steps)
        for (i in 0 until LINEAR_PHASE_STEPS) {
            val progress = i.toFloat() / (LINEAR_PHASE_STEPS - 1)  // 0.0 to 1.0
            multipliers[i] = START_VOLUME + (LINEAR_END_VOLUME - START_VOLUME) * progress
        }

        // Phase 2: Logarithmic curve (2-15 seconds, 260 steps)
        for (i in LINEAR_PHASE_STEPS until TOTAL_STEPS) {
            val localIndex = i - LINEAR_PHASE_STEPS
            val progress = localIndex.toFloat() / (CURVE_PHASE_STEPS - 1)  // 0.0 to 1.0

            // Apply logarithmic curve for human hearing perception
            val curveProgress = progress.pow(CURVE_EXPONENT)

            // Map from [CURVE_START_VOLUME, 1.0]
            multipliers[i] = CURVE_START_VOLUME + (1.0f - CURVE_START_VOLUME) * curveProgress
        }

        return multipliers
    }

    fun saveToFile(multipliers: FloatArray, outputFile: File) {
        val buffer = ByteBuffer.allocate(4 + multipliers.size * 4)
            .order(ByteOrder.LITTLE_ENDIAN)

        buffer.putInt(multipliers.size)
        multipliers.forEach { buffer.putFloat(it) }

        outputFile.writeBytes(buffer.array())
        println("✅ Saved ${multipliers.size} fade multipliers to ${outputFile.name}")
    }

    fun loadFromFile(file: File): FloatArray {
        val bytes = file.readBytes()
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)

        val size = buffer.int
        val multipliers = FloatArray(size) { buffer.float }

        return multipliers
    }

    fun printCurveAnalysis(multipliers: FloatArray) {
        println("\n📊 Fade Curve Analysis: Linear Warmup + Logarithmic")
        println("=" .repeat(65))
        println("   Total steps: ${multipliers.size}")
        println("   Total duration: ${FADE_DURATION_MS / 1000}s")
        println("   Update interval: ${UPDATE_INTERVAL_MS}ms")

        println("\n   📈 Phase 1: Linear Warmup")
        println("   " + "-".repeat(45))
        println("   Duration: ${LINEAR_PHASE_DURATION_MS / 1000}s")
        println("   Steps: $LINEAR_PHASE_STEPS")
        println("   Range: ${"%.3f".format(START_VOLUME)} → ${"%.3f".format(LINEAR_END_VOLUME)}")
        println("   Type: Linear")

        println("\n   📈 Phase 2: Logarithmic Curve")
        println("   " + "-".repeat(45))
        println("   Duration: ${CURVE_PHASE_DURATION_MS / 1000}s")
        println("   Steps: $CURVE_PHASE_STEPS")
        println("   Range: ${"%.3f".format(CURVE_START_VOLUME)} → 1.000")
        println("   Exponent: $CURVE_EXPONENT")

        println("\n   🎯 Volume progression:")
        println("   " + "-".repeat(60))
        println("   Time    | Step | Phase | Volume  | % Target | Δ Change")
        println("   " + "-".repeat(60))

        val markers = listOf(
            0, 5, 10, 15, 20, 25, 30, 35, 39,  // Phase 1 (every 0.25s)
            40, 50, 60, 80, 100, 130, 160, 200, 240, 280, 299  // Phase 2
        )

        var lastVolume = multipliers.first()

        for (step in markers) {
            val seconds = step * UPDATE_INTERVAL_MS / 1000f
            val multiplier = multipliers[step]
            val percentOfTarget = multiplier * 100
            val change = multiplier - lastVolume
            val phase = if (step < LINEAR_PHASE_STEPS) "LIN" else "LOG"

            println("   ${"%5.1f".format(seconds)}s | ${"%4d".format(step)} | $phase  | ${"%.4f".format(multiplier)} | ${"%6.1f".format(percentOfTarget)}% | ${"%+.4f".format(change)}")

            lastVolume = multiplier
        }

        println("\n   🔑 Key milestones:")
        println("   - ${"%.1f".format(0f)}s: ${"%.1f".format(START_VOLUME * 100)}% - Start (linear phase)")

        // End of linear phase
        val linearEndTime = (LINEAR_PHASE_STEPS - 1) * UPDATE_INTERVAL_MS / 1000f
        println("   - ${"%.1f".format(linearEndTime)}s: ${"%.1f".format(LINEAR_END_VOLUME * 100)}% - End linear, start logarithmic")

        // 50% mark
        val halfwayStep = multipliers.indexOfFirst { it >= 0.50f }
        if (halfwayStep >= 0) {
            val halfwayTime = halfwayStep * UPDATE_INTERVAL_MS / 1000f
            println("   - ${"%.1f".format(halfwayTime)}s: 50% - Halfway to target")
        }

        // 75% mark
        val threeQuarterStep = multipliers.indexOfFirst { it >= 0.75f }
        if (threeQuarterStep >= 0) {
            val threeQuarterTime = threeQuarterStep * UPDATE_INTERVAL_MS / 1000f
            println("   - ${"%.1f".format(threeQuarterTime)}s: 75% - Three-quarters")
        }

        println("   - ${"%.1f".format(FADE_DURATION_MS / 1000f)}s: 100% - Full target volume")
    }

    @JvmStatic
    fun main(args: Array<String>) {
        println("🎵 Generating Fade Multipliers")
        println("   2s Linear Warmup (0.1→0.3) + 13s Logarithmic (0.3→1.0)")
        println("=" .repeat(65))

        val multipliers = generateFadeMultipliers()
        printCurveAnalysis(multipliers)

        // Save to assets directory
        val assetsDir = File("app/src/main/assets/fade_data")
        if (!assetsDir.exists()) {
            assetsDir.mkdirs()
            println("\n📁 Created: ${assetsDir.absolutePath}")
        }

        val outputFile = File(assetsDir, "fade_multipliers.bin")
        saveToFile(multipliers, outputFile)

        println("\n✅ Done! File saved to: ${outputFile.absolutePath}")
        println("\n📈 Expected experience:")
        println("   0.0-2.0s: Gentle linear rise (10%→30%) - barely noticeable increase")
        println("   2.0-5.0s: Logarithmic curve starts (30%→40%) - becoming more present")
        println("   5.0-10.0s: Accelerating (40%→70%) - noticeably getting louder")
        println("   10.0-15.0s: Approaching full volume (70%→100%) - final approach")
    }
}


//    private val fadeMultipliers: FloatArray by lazy {
//
//        val context = audioPlayer.getContext()
//        // Load from assets once
//        try {
//            val file = File(context.filesDir, "fade_data/fade_multipliers.bin")
//            if (file.exists()) {
//                FadeDataGenerator.loadFromFile(file)
//            } else {
//                // Generate and save on first run
//                val multipliers = FadeDataGenerator.generateFadeMultipliers()
//                FadeDataGenerator.saveToFile(multipliers, file)
//                multipliers
//            }
//        } catch (e: Exception) {
//            Log.e("AlarmVM", "Failed to load fade data", e)
//            FadeDataGenerator.generateFadeMultipliers()
//        }
//    }

//  ./gradlew :app:generateFadeData

/**
 * tasks.register<JavaExec>("generateFadeData") {
 *     group = "generation"
 *     description = "Generate fade data files"
 *
 *     // Fix: Use the compiled classes directory and the debug runtime classpath.
 *     // This avoids the notation error and ensures the generator class is found.
 *     val kotlinClasses = layout.buildDirectory.dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes")
 *     classpath = files(kotlinClasses, configurations.findByName("debugRuntimeClasspath") ?: files())
 *
 *     mainClass.set("mob.alarm.solupp.core.utils.fadeInGenerate.FadeDataGenerator")
 *     workingDir = rootProject.projectDir
 *
 *     // Ensure the task runs after compilation so the mainClass is available.
 *     dependsOn("compileDebugKotlin")
 * }
 * **/