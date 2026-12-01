package mob.alarm.solupp.features.common.alarm_tasks.math

import mob.alarm.solupp.features.common.alarm_tasks.MathExecutionUiState
import mob.alarm.solupp.features.common.alarm_tasks.data.MathConfig
import kotlin.random.Random

class MathExecutionManager(
    private val config: MathConfig,
    private var totalProblems: Int
) {
    private val random = Random(System.currentTimeMillis())
    private val generator = MathProblemGenerator()
    private var completed = 0
    private var currentProblem: MathProblem? = null
    private var usedTypes = mutableListOf<String>()

    init {
        start()
    }

    private fun start() {
        completed = 0
        usedTypes.clear()
        currentProblem = null
        generateNext()
    }

    fun generateNext() {
        if (completed >= totalProblems) {
            currentProblem = null
            return
        }

        var problem = generator.generateProblem(config, config.types)
        var attempts = 0

        while (usedTypes.size >= 2 && usedTypes.last() == problem.type && attempts < 5) {
            problem = generator.generateProblem(config, config.types)
            attempts++
        }

        usedTypes.add(problem.type)
        if (usedTypes.size > 5) usedTypes.removeAt(0)
        currentProblem = problem

        android.util.Log.d("MathGenerator", "Generated: ${problem.text} | Type: ${problem.type} | Difficulty: ${problem.difficulty} | Answer: ${problem.answer}")
    }

    fun submitAnswer(userAnswer: Float): Boolean {
        val isCorrect = checkAnswer(userAnswer)
        if (isCorrect) {
            completed++
            if (completed >= totalProblems) {
                currentProblem = null
            } else {
                generateNext()
            }
        }
        return isCorrect
    }

    fun checkAnswer(userAnswer: Float): Boolean {
        return currentProblem?.let {
            kotlin.math.abs(it.answer - userAnswer) < 0.001f
        } ?: false
    }

    fun skipProblem() {
        if (currentProblem == null) return
        completed++
        if (completed >= totalProblems) {
            currentProblem = null
        } else {
            generateNext()
        }
    }

    fun rerollProblem() {
        if (currentProblem == null) return
        generateNext()
    }

    fun getCurrentProblem(): MathProblem? = currentProblem
    fun getProgress(): Pair<Int, Int> = completed to totalProblems
    fun isComplete(): Boolean = currentProblem == null && completed >= totalProblems
    fun isStarted(): Boolean = totalProblems > 0
    fun hasCurrentProblem(): Boolean = currentProblem != null
    fun getTotalProblems(): Int = totalProblems
    fun getCompletedProblems(): Int = completed

    fun dispose() {
        android.util.Log.d("MathExecutionManager", "Disposing manager")
        totalProblems = 0
        completed = 0
        currentProblem = null
        usedTypes.clear()
    }
}

data class ProblemConfig(
    val difficulty: DifficultyRange,
    val types: List<ProblemType>,
    val count: CountRange
)

data class DifficultyRange(val min: Int, val max: Int)
data class CountRange(val min: Int, val max: Int)
data class ProblemType(val id: String, val weight: Double)

class MathProblemGenerator {
    val random = Random(System.currentTimeMillis())
    private val s = '\u2009'  // Thin space

    fun generateProblem(config: MathConfig, problemTypes: List<MathConfig.ProblemType>): MathProblem {
        val difficulty = random.nextInt(config.difficulty.min, config.difficulty.max + 1)

        val addWeight = problemTypes.find { it.id == "add" }?.weight ?: 0.0
        val mulWeight = problemTypes.find { it.id == "mul" }?.weight ?: 0.0

        val selectionTypes = if (addWeight > 0.0 && mulWeight > 0.0) {
            val combinedWeight = (addWeight + mulWeight) / 1.5
            problemTypes + MathConfig.ProblemType("combined", combinedWeight)
        } else {
            problemTypes
        }

        val selectedType = weightedRandom(selectionTypes)

        val problem = when (selectedType.id) {
            "combined" -> generateCombined(difficulty)
            "add" -> generateAddition(difficulty)
            "mul" -> generateMultiplication(difficulty)
            "pct" -> generatePercentage(difficulty)
            "eq" -> generateEquation(difficulty)
            else -> generateAddition(difficulty)
        }

        android.util.Log.d("MathGenerator", "Generated: ${problem.text} | Type: ${problem.type} | Difficulty: ${problem.difficulty}")

        return problem
    }

    // --- ADDITION/SUBTRACTION (FIXED - max 3 numbers, diverse operations, SHUFFLED) ---
// --- ADDITION/SUBTRACTION (FIXED - max 3 numbers normally, occasional 4 numbers with smaller values) ---
    // --- ADDITION/SUBTRACTION (FIXED - max 3 numbers normally, occasional 4 numbers with smaller values) ---
// --- ADDITION/SUBTRACTION (FIXED - max 3 numbers normally, occasional 4 numbers with smaller values) ---
// --- ADDITION/SUBTRACTION (FIXED - proper evaluation with shuffled numbers) ---
    private fun generateAddition(difficulty: Int): MathProblem {
        val maxNum = when (difficulty) {
            1 -> 89
            2 -> 599
            3 -> 999
            4 -> 6999
            5 -> 15999
            else -> 50
        }

        val minNum = when (difficulty) {
            1 -> 5
            2 -> 10
            3 -> 20
            4 -> 50
            5 -> 100
            else -> 5
        }

        return when (difficulty) {
            1 -> {
                val num1 = random.nextInt(minNum, maxNum)
                val num2 = random.nextInt(minNum, maxNum)
                val numbers = listOf(num1, num2).shuffled()
                if (random.nextBoolean()) {
                    MathProblem(
                        text = "${numbers[0]}${s}+${s}${numbers[1]}",
                        answer = (numbers[0] + numbers[1]).toFloat(), // Use shuffled order
                        type = "add",
                        difficulty = difficulty,
                        operation = "+"
                    )
                } else {
                    // For subtraction, ensure the result is positive
                    val n1 = random.nextInt(minNum + 10, maxNum + 20)
                    val n2 = random.nextInt(5, n1)
                    val shuffled = listOf(n1, n2).shuffled()
                    // Calculate answer based on shuffled order
                    val answer = if (shuffled[0] > shuffled[1]) {
                        shuffled[0] - shuffled[1]
                    } else {
                        shuffled[1] - shuffled[0]
                    }
                    MathProblem(
                        text = "${shuffled[0]}${s}-${s}${shuffled[1]}",
                        answer = answer.toFloat(),
                        type = "add",
                        difficulty = difficulty,
                        operation = "-"
                    )
                }
            }
            2 -> {
                val num1 = random.nextInt(minNum, maxNum)
                val num2 = random.nextInt(minNum / 2, maxNum / 2)
                val num3 = random.nextInt(minNum / 3, maxNum / 3)
                val numbers = listOf(num1, num2, num3).shuffled()
                val ops = listOf("++", "+-", "-+", "--").random()

                // Calculate answer based on shuffled numbers and operations
                val answer = when (ops) {
                    "++" -> numbers[0] + numbers[1] + numbers[2]
                    "+-" -> numbers[0] + numbers[1] - numbers[2]
                    "-+" -> numbers[0] - numbers[1] + numbers[2]
                    else -> numbers[0] - numbers[1] - numbers[2]
                }

                val text = when (ops) {
                    "++" -> "${numbers[0]}${s}+${s}${numbers[1]}${s}+${s}${numbers[2]}"
                    "+-" -> "${numbers[0]}${s}+${s}${numbers[1]}${s}-${s}${numbers[2]}"
                    "-+" -> "${numbers[0]}${s}-${s}${numbers[1]}${s}+${s}${numbers[2]}"
                    else -> "${numbers[0]}${s}-${s}${numbers[1]}${s}-${s}${numbers[2]}"
                }

                MathProblem(
                    text = text,
                    answer = answer.toFloat(),
                    type = "add",
                    difficulty = difficulty,
                    operation = ops
                )
            }
            3 -> {
                val num1 = random.nextInt(minNum, maxNum)
                val num2 = random.nextInt(minNum / 2, maxNum / 2)
                val num3 = random.nextInt(minNum / 3, maxNum / 3)
                val numbers = listOf(num1, num2, num3).shuffled()
                val ops = listOf("++", "+-", "-+", "--").random()

                val answer = when (ops) {
                    "++" -> numbers[0] + numbers[1] + numbers[2]
                    "+-" -> numbers[0] + numbers[1] - numbers[2]
                    "-+" -> numbers[0] - numbers[1] + numbers[2]
                    else -> numbers[0] - numbers[1] - numbers[2]
                }

                val text = when (ops) {
                    "++" -> "${numbers[0]}${s}+${s}${numbers[1]}${s}+${s}${numbers[2]}"
                    "+-" -> "${numbers[0]}${s}+${s}${numbers[1]}${s}-${s}${numbers[2]}"
                    "-+" -> "${numbers[0]}${s}-${s}${numbers[1]}${s}+${s}${numbers[2]}"
                    else -> "${numbers[0]}${s}-${s}${numbers[1]}${s}-${s}${numbers[2]}"
                }

                MathProblem(
                    text = text,
                    answer = answer.toFloat(),
                    type = "add",
                    difficulty = difficulty,
                    operation = ops
                )
            }
            4 -> {
                val useFourNumbers = random.nextInt(100) < 20

                if (useFourNumbers) {
                    val hasSmallNumber = random.nextInt(100) < 30
                    val hasTinyNumber = random.nextInt(100) < 10

                    val num1 = when {
                        hasTinyNumber -> random.nextInt(1, 10)
                        hasSmallNumber -> random.nextInt(10, 100)
                        else -> random.nextInt(50, 300)
                    }
                    val num2 = random.nextInt(50, 300)
                    val num3 = random.nextInt(50, 300)
                    val num4 = random.nextInt(50, 300)

                    val numbers = listOf(num1, num2, num3, num4).shuffled()
                    val ops = listOf("+++", "++-", "+-+", "+--", "-++", "-+-", "--+", "---").random()

                    val answer = when (ops) {
                        "+++" -> numbers[0] + numbers[1] + numbers[2] + numbers[3]
                        "++-" -> numbers[0] + numbers[1] + numbers[2] - numbers[3]
                        "+-+" -> numbers[0] + numbers[1] - numbers[2] + numbers[3]
                        "+--" -> numbers[0] + numbers[1] - numbers[2] - numbers[3]
                        "-++" -> numbers[0] - numbers[1] + numbers[2] + numbers[3]
                        "-+-" -> numbers[0] - numbers[1] + numbers[2] - numbers[3]
                        "--+" -> numbers[0] - numbers[1] - numbers[2] + numbers[3]
                        else -> numbers[0] - numbers[1] - numbers[2] - numbers[3]
                    }

                    val text = when (ops) {
                        "+++" -> "${numbers[0]}${s}+${s}${numbers[1]}${s}+${s}${numbers[2]}${s}+${s}${numbers[3]}"
                        "++-" -> "${numbers[0]}${s}+${s}${numbers[1]}${s}+${s}${numbers[2]}${s}-${s}${numbers[3]}"
                        "+-+" -> "${numbers[0]}${s}+${s}${numbers[1]}${s}-${s}${numbers[2]}${s}+${s}${numbers[3]}"
                        "+--" -> "${numbers[0]}${s}+${s}${numbers[1]}${s}-${s}${numbers[2]}${s}-${s}${numbers[3]}"
                        "-++" -> "${numbers[0]}${s}-${s}${numbers[1]}${s}+${s}${numbers[2]}${s}+${s}${numbers[3]}"
                        "-+-" -> "${numbers[0]}${s}-${s}${numbers[1]}${s}+${s}${numbers[2]}${s}-${s}${numbers[3]}"
                        "--+" -> "${numbers[0]}${s}-${s}${numbers[1]}${s}-${s}${numbers[2]}${s}+${s}${numbers[3]}"
                        else -> "${numbers[0]}${s}-${s}${numbers[1]}${s}-${s}${numbers[2]}${s}-${s}${numbers[3]}"
                    }

                    MathProblem(
                        text = text,
                        answer = answer.toFloat(),
                        type = "add",
                        difficulty = difficulty,
                        operation = ops
                    )
                } else {
                    val num1 = random.nextInt(500, maxNum)
                    val num2 = random.nextInt(100, 500)
                    val num3 = random.nextInt(minNum, 100)
                    val numbers = listOf(num1, num2, num3).shuffled()
                    val ops = listOf("++", "+-", "-+", "--").random()

                    val answer = when (ops) {
                        "++" -> numbers[0] + numbers[1] + numbers[2]
                        "+-" -> numbers[0] + numbers[1] - numbers[2]
                        "-+" -> numbers[0] - numbers[1] + numbers[2]
                        else -> numbers[0] - numbers[1] - numbers[2]
                    }

                    val text = when (ops) {
                        "++" -> "${numbers[0]}${s}+${s}${numbers[1]}${s}+${s}${numbers[2]}"
                        "+-" -> "${numbers[0]}${s}+${s}${numbers[1]}${s}-${s}${numbers[2]}"
                        "-+" -> "${numbers[0]}${s}-${s}${numbers[1]}${s}+${s}${numbers[2]}"
                        else -> "${numbers[0]}${s}-${s}${numbers[1]}${s}-${s}${numbers[2]}"
                    }

                    MathProblem(
                        text = text,
                        answer = answer.toFloat(),
                        type = "add",
                        difficulty = difficulty,
                        operation = ops
                    )
                }
            }
            5 -> {
                val useFourNumbers = random.nextInt(100) < 20

                if (useFourNumbers) {
                    val hasSmallNumber = random.nextInt(100) < 30

                    val num1 = if (hasSmallNumber) {
                        random.nextInt(10, 100)
                    } else {
                        random.nextInt(100, 500)
                    }
                    val num2 = random.nextInt(100, 500)
                    val num3 = random.nextInt(100, 500)
                    val num4 = random.nextInt(100, 500)

                    val numbers = listOf(num1, num2, num3, num4).shuffled()
                    val ops = listOf("+++", "++-", "+-+", "+--", "-++", "-+-", "--+", "---").random()

                    val answer = when (ops) {
                        "+++" -> numbers[0] + numbers[1] + numbers[2] + numbers[3]
                        "++-" -> numbers[0] + numbers[1] + numbers[2] - numbers[3]
                        "+-+" -> numbers[0] + numbers[1] - numbers[2] + numbers[3]
                        "+--" -> numbers[0] + numbers[1] - numbers[2] - numbers[3]
                        "-++" -> numbers[0] - numbers[1] + numbers[2] + numbers[3]
                        "-+-" -> numbers[0] - numbers[1] + numbers[2] - numbers[3]
                        "--+" -> numbers[0] - numbers[1] - numbers[2] + numbers[3]
                        else -> numbers[0] - numbers[1] - numbers[2] - numbers[3]
                    }

                    val text = when (ops) {
                        "+++" -> "${numbers[0]}${s}+${s}${numbers[1]}${s}+${s}${numbers[2]}${s}+${s}${numbers[3]}"
                        "++-" -> "${numbers[0]}${s}+${s}${numbers[1]}${s}+${s}${numbers[2]}${s}-${s}${numbers[3]}"
                        "+-+" -> "${numbers[0]}${s}+${s}${numbers[1]}${s}-${s}${numbers[2]}${s}+${s}${numbers[3]}"
                        "+--" -> "${numbers[0]}${s}+${s}${numbers[1]}${s}-${s}${numbers[2]}${s}-${s}${numbers[3]}"
                        "-++" -> "${numbers[0]}${s}-${s}${numbers[1]}${s}+${s}${numbers[2]}${s}+${s}${numbers[3]}"
                        "-+-" -> "${numbers[0]}${s}-${s}${numbers[1]}${s}+${s}${numbers[2]}${s}-${s}${numbers[3]}"
                        "--+" -> "${numbers[0]}${s}-${s}${numbers[1]}${s}-${s}${numbers[2]}${s}+${s}${numbers[3]}"
                        else -> "${numbers[0]}${s}-${s}${numbers[1]}${s}-${s}${numbers[2]}${s}-${s}${numbers[3]}"
                    }

                    MathProblem(
                        text = text,
                        answer = answer.toFloat(),
                        type = "add",
                        difficulty = difficulty,
                        operation = ops
                    )
                } else {
                    val num1 = random.nextInt(1000, maxNum)
                    val num2 = random.nextInt(200, 1000)
                    val num3 = random.nextInt(minNum, 200)
                    val numbers = listOf(num1, num2, num3).shuffled()
                    val ops = listOf("++", "+-", "-+", "--").random()

                    val answer = when (ops) {
                        "++" -> numbers[0] + numbers[1] + numbers[2]
                        "+-" -> numbers[0] + numbers[1] - numbers[2]
                        "-+" -> numbers[0] - numbers[1] + numbers[2]
                        else -> numbers[0] - numbers[1] - numbers[2]
                    }

                    val text = when (ops) {
                        "++" -> "${numbers[0]}${s}+${s}${numbers[1]}${s}+${s}${numbers[2]}"
                        "+-" -> "${numbers[0]}${s}+${s}${numbers[1]}${s}-${s}${numbers[2]}"
                        "-+" -> "${numbers[0]}${s}-${s}${numbers[1]}${s}+${s}${numbers[2]}"
                        else -> "${numbers[0]}${s}-${s}${numbers[1]}${s}-${s}${numbers[2]}"
                    }

                    MathProblem(
                        text = text,
                        answer = answer.toFloat(),
                        type = "add",
                        difficulty = difficulty,
                        operation = ops
                    )
                }
            }
            else -> generateAddition(1)
        }
    }


    private fun generateMultiplication(difficulty: Int): MathProblem {
        val ranges = when (difficulty) {
            1 -> Triple(4, 10, false)   // 4-10 × 4-10 (16-100)
            2 -> Triple(5, 12, false)   // 5-12 × 5-12 (25-144)
            3 -> Triple(8, 15, false)   // 8-15 × 8-15 (64-225)
            4 -> Triple(10, 28, true)   // 10-18 × 10-18 × 2-5 (200-1620)
            5 -> Triple(12, 65, true)   // 12-22 × 12-22 × 2-5 (288-2420)
            else -> Triple(4, 10, false)
        }

        val (min, max, useThree) = ranges

        val num1 = random.nextInt(min, max)
        val num2 = random.nextInt(min, max)
        val numbers = listOf(num1, num2).shuffled()

        return if (useThree) {
            val num3 = random.nextInt(2, 6)
            val shuffled = listOf(num1, num2, num3).shuffled()
            MathProblem(
                text = "${shuffled[0]}${s}×${s}${shuffled[1]}${s}×${s}${shuffled[2]}",
                answer = (num1 * num2 * num3).toFloat(),
                type = "mul",
                difficulty = difficulty,
                operation = "××"
            )
        } else {
            MathProblem(
                text = "${numbers[0]}${s}×${s}${numbers[1]}",
                answer = (num1 * num2).toFloat(),
                type = "mul",
                difficulty = difficulty,
                operation = "×"
            )
        }
    }

    // --- PERCENTAGE (FIXED - SHUFFLED where applicable) ---
    private fun generatePercentage(difficulty: Int): MathProblem {
        return when (difficulty) {
            1 -> {
                val percent = listOf(20, 25, 50).random()
                val number = random.nextInt(10, 51) * 2
                // Shuffle the display order? For percentages it doesn't make sense to shuffle
                MathProblem(
                    text = "${percent}%${s}of${s}${number}",
                    answer = (number * percent / 100).toFloat(),
                    type = "pct",
                    difficulty = difficulty,
                    operation = "%"
                )
            }
            2 -> {
                val percent = listOf(15, 20, 25, 30, 40, 50).random()
                val number = random.nextInt(20, 101) * 2
                MathProblem(
                    text = "${percent}%${s}of${s}${number}",
                    answer = (number * percent / 100).toFloat(),
                    type = "pct",
                    difficulty = difficulty,
                    operation = "%"
                )
            }
            3 -> {
                val percent = listOf( 20, 25, 30, 40, 50).random()
                val answer = random.nextInt(20, 101) * 2
                val number = (answer * 100 / percent)
                if ((number % 1).toDouble() == 0.0 && number > 0) {
                    MathProblem(
                        text = "${answer.toInt()}${s}is${s}${percent}%${s}of${s}what",
                        answer = number.toFloat(),
                        type = "pct",
                        difficulty = difficulty,
                        operation = "%_reverse"
                    )
                } else {
                    generatePercentage(3)
                }
            }
            4 -> {
                val original = random.nextInt(50, 151) * 2
                val percent = listOf(10, 15, 20, 25, 30).random()
                val isDiscount = random.nextBoolean()
                val result = if (isDiscount) {
                    original * (100 - percent) / 100
                } else {
                    original * (100 + percent) / 100
                }
                MathProblem(
                    text = if (isDiscount) "${original}${s}-${s}${percent}%" else "${original}${s}+${s}${percent}%",
                    answer = result.toFloat(),
                    type = "pct",
                    difficulty = difficulty,
                    operation = if (isDiscount) "%_discount" else "%_increase"
                )
            }
            5 -> {
                val original = random.nextInt(100, 201) * 2
                val pct1 = listOf(10, 15, 20).random()
                val pct2 = listOf(5, 10, 15).random()
                val result = original * (100 + pct1) / 100 * (100 + pct2) / 100
                MathProblem(
                    text = "${original}${s}+${s}${pct1}%${s}then${s}+${s}${pct2}%",
                    answer = result.toFloat(),
                    type = "pct",
                    difficulty = difficulty,
                    operation = "%_compound"
                )
            }
            else -> generatePercentage(1)
        }
    }

    // --- EQUATIONS (FIXED - Harder difficulty 4 & 5) ---
// --- EQUATIONS (COMPLETELY REWRITTEN - ALL LEVELS HARDER) ---
    private fun generateEquation(difficulty: Int): MathProblem {
        return when (difficulty) {
            1 -> {
                // ax + b = c  (solution 3-12) - HARDER
                // Example: 4x + 7 = 31 → x = 6
                var attempts = 0
                while (attempts < 30) {
                    val solution = random.nextInt(3, 12)
                    val a = random.nextInt(3, 6)
                    val b = random.nextInt(3, 15)
                    val c = a * solution + b
                    if (c > 0 && c < 60) {
                        return MathProblem(
                            text = "${a}x${s}+${s}${b}${s}=${s}${c}",
                            answer = solution.toFloat(),
                            type = "eq",
                            difficulty = difficulty,
                            operation = "equation"
                        )
                    }
                    attempts++
                }
                generateEquation(1)
            }
            2 -> {
                // ax - b = c  (solution 4-15) - HARDER
                // Example: 5x - 9 = 31 → x = 8
                var attempts = 0
                while (attempts < 30) {
                    val solution = random.nextInt(4, 15)
                    val a = random.nextInt(3, 6)
                    val b = random.nextInt(3, 20)
                    val c = a * solution - b
                    if (c > 0 && c < 70) {
                        return MathProblem(
                            text = "${a}x${s}-${s}${b}${s}=${s}${c}",
                            answer = solution.toFloat(),
                            type = "eq",
                            difficulty = difficulty,
                            operation = "equation"
                        )
                    }
                    attempts++
                }
                generateEquation(2)
            }
            3 -> {
                // ax + b = cx + d  (solution 3-15) - HARDER
                // Example: 6x + 9 = 4x + 29 → x = 10
                var attempts = 0
                while (attempts < 30) {
                    val solution = random.nextInt(3, 15)
                    val a = random.nextInt(4, 8)
                    val c = random.nextInt(1, a - 1)
                    val b = random.nextInt(3, 20)
                    val d = (a - c) * solution + b
                    if (d > 0 && d < 70 && a != c) {
                        return MathProblem(
                            text = "${a}x${s}+${s}${b}${s}=${s}${c}x${s}+${s}${d}",
                            answer = solution.toFloat(),
                            type = "eq",
                            difficulty = difficulty,
                            operation = "equation"
                        )
                    }
                    attempts++
                }
                generateEquation(3)
            }
            4 -> {
                // a(bx + c) = dx + e  (solution 4-18) - HARDER
                // Example: 4(5x + 6) = 14x + 84 → x = 6
                var attempts = 0
                while (attempts < 50) {
                    val solution = random.nextInt(4, 18)
                    val a = random.nextInt(2, 6)
                    val b = random.nextInt(3, 6)
                    val c = random.nextInt(2, 12)

                    val leftCoeff = a * b
                    val rightCoeff = random.nextInt(2, leftCoeff - 1)

                    val e = (leftCoeff - rightCoeff) * solution + a * c

                    if (e > 0 && e < 120 && leftCoeff > rightCoeff) {
                        return MathProblem(
                            text = "${a}(${b}x${s}+${s}${c})${s}=${s}${rightCoeff}x${s}+${s}${e}",
                            answer = solution.toFloat(),
                            type = "eq",
                            difficulty = difficulty,
                            operation = "equation"
                        )
                    }
                    attempts++
                }
                generateEquation(4)
            }
            5 -> {
                // Mixed: Either (ax + b)/c = d OR a(bx + c) = dx + e with larger numbers
                // Both are HARDER
                val useFraction = random.nextBoolean()

                if (useFraction) {
                    // (ax + b)/c = d  (solution 5-20) - HARDER
                    // Example: (6x + 17)/5 = 11 → x = 6
                    var attempts = 0
                    while (attempts < 50) {
                        val a = random.nextInt(4, 10)
                        val b = random.nextInt(5, 45)
                        val c = random.nextInt(2, 7)
                        val d = random.nextInt(4, 15)

                        val solution = (d * c - b).toDouble() / a

                        val rounded = (solution * 10).toInt() / 10.0
                        val diff = kotlin.math.abs(solution - rounded)

                        if (diff < 0.001 && solution > 0) {
                            return MathProblem(
                                text = "(${a}x${s}+${s}${b})/${c}${s}=${s}${d}",
                                answer = solution.toFloat(),
                                type = "eq",
                                difficulty = difficulty,
                                operation = "equation"
                            )
                        }
                        attempts++
                    }
                    generateEquation(5)
                } else {
                    // a(bx + c) = dx + e  (solution 6-22) - HARDER
                    // Example: 5(6x + 8) = 18x + 172 → x = 8
                    var attempts = 0
                    while (attempts < 50) {
                        val solution = random.nextInt(6, 22)
                        val a = random.nextInt(2, 7)
                        val b = random.nextInt(3, 8)
                        val c = random.nextInt(2, 15)

                        val leftCoeff = a * b
                        val rightCoeff = random.nextInt(2, leftCoeff - 1)

                        val e = (leftCoeff - rightCoeff) * solution + a * c

                        if (e > 0 && e < 200 && leftCoeff > rightCoeff) {
                            return MathProblem(
                                text = "${a}(${b}x${s}+${s}${c})${s}=${s}${rightCoeff}x${s}+${s}${e}",
                                answer = solution.toFloat(),
                                type = "eq",
                                difficulty = difficulty,
                                operation = "equation"
                            )
                        }
                        attempts++
                    }
                    generateEquation(5)
                }
            }
            else -> generateEquation(1)
        }
    }
    // --- COMBINED (HARDEST - difficulty 4-5, SHUFFLED) ---
    private fun generateCombined(difficulty: Int): MathProblem {
        return when (difficulty) {
            1 -> {
                // 3 numbers: small everything, NO division yet
                val pattern = random.nextInt(3)
                when (pattern) {
                    0 -> {
                        val a = random.nextInt(2, 8)
                        val b = random.nextInt(2, 8)
                        val c = random.nextInt(2, 12)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}+${s}${c}",
                            answer = (a * b + c).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×+"
                        )
                    }
                    1 -> {
                        val a = random.nextInt(2, 8)
                        val b = random.nextInt(2, 8)
                        val c = random.nextInt(2, 12)
                        val result = a * b - c
                        if (result <= 0) return generateCombined(1)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}-${s}${c}",
                            answer = result.toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×-"
                        )
                    }
                    2 -> {
                        val a = random.nextInt(2, 8)
                        val b = random.nextInt(2, 8)
                        val c = random.nextInt(2, 8)
                        MathProblem(
                            text = "${a}${s}+${s}${b}${s}×${s}${c}",
                            answer = (a + b * c).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "+×"
                        )
                    }
                    else -> generateCombined(1)
                }
            }
            2 -> {
                // Division starts here! 50% chance of division
                val pattern = random.nextInt(6)
                when (pattern) {
                    0 -> {
                        // a × b ÷ c
                        var attempts = 0
                        while (attempts < 15) {
                            val a = random.nextInt(3, 15)
                            val b = random.nextInt(3, 15)
                            val c = random.nextInt(2, 10)
                            val product = a * b
                            if (product % c == 0) {
                                val numbers = listOf(a, b).shuffled()
                                return MathProblem(
                                    text = "${numbers[0]}${s}×${s}${numbers[1]}${s}÷${s}${c}",
                                    answer = (product / c).toFloat(),
                                    type = "combined",
                                    difficulty = difficulty,
                                    operation = "×÷"
                                )
                            }
                            attempts++
                        }
                        // Fallback
                        val a = random.nextInt(3, 12)
                        val b = random.nextInt(3, 12)
                        val c = random.nextInt(5, 25)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}+${s}${c}",
                            answer = (a * b + c).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×+"
                        )
                    }
                    1 -> {
                        // a ÷ b + c  (division!)
                        var attempts = 0
                        while (attempts < 15) {
                            val a = random.nextInt(10, 60)
                            val b = random.nextInt(2, 10)
                            if (a % b == 0) {
                                val c = random.nextInt(3, 15)
                                return MathProblem(
                                    text = "${a}${s}÷${s}${b}${s}+${s}${c}",
                                    answer = (a / b + c).toFloat(),
                                    type = "combined",
                                    difficulty = difficulty,
                                    operation = "÷+"
                                )
                            }
                            attempts++
                        }
                        // Fallback
                        val a = random.nextInt(3, 12)
                        val b = random.nextInt(3, 12)
                        val c = random.nextInt(5, 25)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}+${s}${c}",
                            answer = (a * b + c).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×+"
                        )
                    }
                    2 -> {
                        // a ÷ b - c  (must be positive)
                        var attempts = 0
                        while (attempts < 15) {
                            val a = random.nextInt(15, 80)
                            val b = random.nextInt(2, 10)
                            val quotient = a / b
                            if (a % b == 0 && quotient > 5) {
                                val c = random.nextInt(3, quotient)
                                return MathProblem(
                                    text = "${a}${s}÷${s}${b}${s}-${s}${c}",
                                    answer = (quotient - c).toFloat(),
                                    type = "combined",
                                    difficulty = difficulty,
                                    operation = "÷-"
                                )
                            }
                            attempts++
                        }
                        // Fallback
                        val a = random.nextInt(3, 12)
                        val b = random.nextInt(3, 12)
                        val c = random.nextInt(5, 25)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}+${s}${c}",
                            answer = (a * b + c).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×+"
                        )
                    }
                    3 -> {
                        val a = random.nextInt(3, 12)
                        val b = random.nextInt(3, 12)
                        val c = random.nextInt(3, 10)
                        MathProblem(
                            text = "(${a}${s}+${s}${b})${s}×${s}${c}",
                            answer = ((a + b) * c).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "(+)×"
                        )
                    }
                    4 -> {
                        val a = random.nextInt(6, 15)
                        val b = random.nextInt(2, a - 2)
                        val c = random.nextInt(3, 10)
                        MathProblem(
                            text = "(${a}${s}-${s}${b})${s}×${s}${c}",
                            answer = ((a - b) * c).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "(-)×"
                        )
                    }
                    5 -> {
                        val a = random.nextInt(3, 12)
                        val b = random.nextInt(3, 12)
                        val c = random.nextInt(3, 12)
                        val d = random.nextInt(3, 12)
                        val numbers1 = listOf(a, b).shuffled()
                        val numbers2 = listOf(c, d).shuffled()
                        MathProblem(
                            text = "${numbers1[0]}${s}×${s}${numbers1[1]}${s}+${s}${numbers2[0]}${s}×${s}${numbers2[1]}",
                            answer = (a * b + c * d).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×+×"
                        )
                    }
                    else -> generateCombined(2)
                }
            }
            3 -> {
                // 40% division, 60% multiplication
                val pattern = random.nextInt(10)
                when (pattern) {
                    0, 1 -> {
                        // < 50 × < 10 + big add
                        val a = random.nextInt(5, 50)
                        val b = random.nextInt(3, 10)
                        val c = random.nextInt(10, 50)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}+${s}${c}",
                            answer = (a * b + c).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×+"
                        )
                    }
                    2, 3 -> {
                        // a × b ÷ c + d  (division!)
                        var attempts = 0
                        while (attempts < 15) {
                            val a = random.nextInt(5, 50)
                            val b = random.nextInt(3, 10)
                            val c = random.nextInt(2, 10)
                            val product = a * b
                            if (product % c == 0) {
                                val d = random.nextInt(10, 50)
                                val numbers = listOf(a, b).shuffled()
                                return MathProblem(
                                    text = "${numbers[0]}${s}×${s}${numbers[1]}${s}÷${s}${c}${s}+${s}${d}",
                                    answer = (product / c + d).toFloat(),
                                    type = "combined",
                                    difficulty = difficulty,
                                    operation = "×÷+"
                                )
                            }
                            attempts++
                        }
                        // Fallback
                        val a = random.nextInt(5, 50)
                        val b = random.nextInt(3, 10)
                        val c = random.nextInt(10, 50)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}+${s}${c}",
                            answer = (a * b + c).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×+"
                        )
                    }
                    4, 5 -> {
                        // a ÷ b + c + d  (division!)
                        var attempts = 0
                        while (attempts < 15) {
                            val a = random.nextInt(20, 150)
                            val b = random.nextInt(2, 10)
                            if (a % b == 0) {
                                val c = random.nextInt(10, 40)
                                val d = random.nextInt(10, 40)
                                return MathProblem(
                                    text = "${a}${s}÷${s}${b}${s}+${s}${c}${s}+${s}${d}",
                                    answer = (a / b + c + d).toFloat(),
                                    type = "combined",
                                    difficulty = difficulty,
                                    operation = "÷++"
                                )
                            }
                            attempts++
                        }
                        // Fallback
                        val a = random.nextInt(5, 50)
                        val b = random.nextInt(3, 10)
                        val c = random.nextInt(10, 50)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}+${s}${c}",
                            answer = (a * b + c).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×+"
                        )
                    }
                    6, 7 -> {
                        // a × b ÷ c - d + e  (division!)
                        var attempts = 0
                        while (attempts < 15) {
                            val a = random.nextInt(5, 50)
                            val b = random.nextInt(3, 10)
                            val c = random.nextInt(2, 10)
                            val product = a * b
                            if (product % c == 0) {
                                val quotient = product / c
                                if (quotient > 10) {
                                    val d = random.nextInt(5, quotient - 5)
                                    val e = random.nextInt(5, 20)
                                    val numbers = listOf(a, b).shuffled()
                                    return MathProblem(
                                        text = "${numbers[0]}${s}×${s}${numbers[1]}${s}÷${s}${c}${s}-${s}${d}${s}+${s}${e}",
                                        answer = (quotient - d + e).toFloat(),
                                        type = "combined",
                                        difficulty = difficulty,
                                        operation = "×÷-+"
                                    )
                                }
                            }
                            attempts++
                        }
                        // Fallback
                        val a = random.nextInt(5, 50)
                        val b = random.nextInt(3, 10)
                        val c = random.nextInt(10, 50)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}+${s}${c}",
                            answer = (a * b + c).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×+"
                        )
                    }
                    8 -> {
                        // (a + b) × c
                        val a = random.nextInt(5, 30)
                        val b = random.nextInt(5, 30)
                        val c = random.nextInt(3, 10)
                        MathProblem(
                            text = "(${a}${s}+${s}${b})${s}×${s}${c}",
                            answer = ((a + b) * c).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "(+)×"
                        )
                    }
                    9 -> {
                        // a × b + c × d (small multiplications)
                        val a = random.nextInt(3, 15)
                        val b = random.nextInt(3, 15)
                        val c = random.nextInt(3, 15)
                        val d = random.nextInt(3, 15)
                        val numbers1 = listOf(a, b).shuffled()
                        val numbers2 = listOf(c, d).shuffled()
                        MathProblem(
                            text = "${numbers1[0]}${s}×${s}${numbers1[1]}${s}+${s}${numbers2[0]}${s}×${s}${numbers2[1]}",
                            answer = (a * b + c * d).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×+×"
                        )
                    }
                    else -> generateCombined(3)
                }
            }
            4 -> {
                // 🔥 50% DIVISION, 50% multiplication - MORE DIVERSE ADD/SUB
                val useTwoMultiplications = random.nextInt(100) < 20
                val pattern = random.nextInt(10)  // 0-9 (10 patterns)

                when {
                    useTwoMultiplications -> {
                        // < 99 × < 10 + < 99 × < 10 + big add
                        val a = random.nextInt(10, 80)
                        val b = random.nextInt(3, 10)
                        val c = random.nextInt(10, 80)
                        val d = random.nextInt(3, 10)
                        val e = random.nextInt(20, 150)
                        val numbers1 = listOf(a, b).shuffled()
                        val numbers2 = listOf(c, d).shuffled()
                        MathProblem(
                            text = "${numbers1[0]}${s}×${s}${numbers1[1]}${s}+${s}${numbers2[0]}${s}×${s}${numbers2[1]}${s}+${s}${e}",
                            answer = (a * b + c * d + e).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×+×+"
                        )
                    }
                    // 🔥 DIVISION PATTERNS (0-3 = 40%)
                    pattern in 0..1 -> {
                        // a × b ÷ c + big d  (division!)
                        var attempts = 0
                        while (attempts < 20) {
                            val a = random.nextInt(20, 200)
                            val b = random.nextInt(4, 12)
                            val c = random.nextInt(2, 10)
                            val product = a * b
                            if (product % c == 0) {
                                val d = random.nextInt(50, 350)
                                val numbers = listOf(a, b).shuffled()
                                return MathProblem(
                                    text = "${numbers[0]}${s}×${s}${numbers[1]}${s}÷${s}${c}${s}+${s}${d}",
                                    answer = (product / c + d).toFloat(),
                                    type = "combined",
                                    difficulty = difficulty,
                                    operation = "×÷+"
                                )
                            }
                            attempts++
                        }
                        // Fallback
                        val a = random.nextInt(20, 200)
                        val b = random.nextInt(4, 12)
                        val c = random.nextInt(50, 300)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}+${s}${c}",
                            answer = (a * b + c).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×+"
                        )
                    }
                    pattern in 2..3 -> {
                        // a ÷ b + c + d  (division!)
                        var attempts = 0
                        while (attempts < 15) {
                            val a = random.nextInt(40, 350)
                            val b = random.nextInt(2, 10)
                            if (a % b == 0) {
                                val c = random.nextInt(30, 150)
                                val d = random.nextInt(30, 150)
                                return MathProblem(
                                    text = "${a}${s}÷${s}${b}${s}+${s}${c}${s}+${s}${d}",
                                    answer = (a / b + c + d).toFloat(),
                                    type = "combined",
                                    difficulty = difficulty,
                                    operation = "÷++"
                                )
                            }
                            attempts++
                        }
                        // Fallback
                        val a = random.nextInt(20, 200)
                        val b = random.nextInt(4, 12)
                        val c = random.nextInt(50, 300)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}+${s}${c}",
                            answer = (a * b + c).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×+"
                        )
                    }
                    // 🔥 MULTIPLICATION PATTERNS WITH DIVERSE ADD/SUB (4-9 = 60%)
                    pattern == 4 -> {
                        // < 399 × < 12 + big add
                        val a = random.nextInt(20, 200)
                        val b = random.nextInt(4, 12)
                        val c = random.nextInt(50, 350)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}+${s}${c}",
                            answer = (a * b + c).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×+"
                        )
                    }
                    pattern == 5 -> {
                        // (a + b) × c + big d
                        val a = random.nextInt(10, 60)
                        val b = random.nextInt(10, 60)
                        val c = random.nextInt(4, 12)
                        val d = random.nextInt(50, 350)
                        MathProblem(
                            text = "(${a}${s}+${s}${b})${s}×${s}${c}${s}+${s}${d}",
                            answer = ((a + b) * c + d).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "(+)×+"
                        )
                    }
                    pattern == 6 -> {
                        // < 399 × < 12 + big add + big add
                        val a = random.nextInt(20, 200)
                        val b = random.nextInt(4, 12)
                        val c = random.nextInt(50, 350)
                        val d = random.nextInt(50, 350)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}+${s}${c}${s}+${s}${d}",
                            answer = (a * b + c + d).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×++"
                        )
                    }
                    pattern == 7 -> {
                        // < 399 × < 12 + big add - big sub  (NEW!)
                        val a = random.nextInt(20, 200)
                        val b = random.nextInt(4, 12)
                        val c = random.nextInt(50, 350)
                        val d = random.nextInt(10, 350)
                        val result = a * b + c - d
                        if (result <= 0) return generateCombined(4)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}+${s}${c}${s}-${s}${d}",
                            answer = result.toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×+-"
                        )
                    }
                    pattern == 8 -> {
                        // < 399 × < 12 - big sub + big add  (NEW!)
                        val a = random.nextInt(20, 200)
                        val b = random.nextInt(4, 12)
                        val c = random.nextInt(50, 350)
                        val d = random.nextInt(50, 350)
                        val result = a * b - c + d
                        if (result <= 0) return generateCombined(4)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}-${s}${c}${s}+${s}${d}",
                            answer = result.toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×-+"
                        )
                    }
                    else -> {
                        // < 399 × < 12 - big sub - big sub  (NEW!)
                        val a = random.nextInt(20, 200)
                        val b = random.nextInt(4, 12)
                        val c = random.nextInt(50, 350)
                        val d = random.nextInt(10, 350)
                        val result = a * b - c - d
                        if (result <= 0) return generateCombined(4)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}-${s}${c}${s}-${s}${d}",
                            answer = result.toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×--"
                        )
                    }
                }
            }
            5 -> {
                // 🔥 50% DIVISION, 50% multiplication - MORE DIVERSE ADD/SUB
                val useTwoMultiplications = random.nextInt(100) < 15
                val pattern = random.nextInt(11)  // 0-10 (11 patterns)

                when {
                    useTwoMultiplications -> {
                        // < 99 × < 10 + < 99 × < 10 + BIG add
                        val a = random.nextInt(10, 90)
                        val b = random.nextInt(3, 10)
                        val c = random.nextInt(10, 90)
                        val d = random.nextInt(3, 10)
                        val e = random.nextInt(100, 500)
                        val numbers1 = listOf(a, b).shuffled()
                        val numbers2 = listOf(c, d).shuffled()
                        MathProblem(
                            text = "${numbers1[0]}${s}×${s}${numbers1[1]}${s}+${s}${numbers2[0]}${s}×${s}${numbers2[1]}${s}+${s}${e}",
                            answer = (a * b + c * d + e).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×+×+"
                        )
                    }
                    // 🔥 DIVISION PATTERNS (0-4 = 45%)
                    pattern in 0..1 -> {
                        // a × b ÷ c + BIG d + BIG e  (division!)
                        var attempts = 0
                        while (attempts < 25) {
                            val a = random.nextInt(30, 350)
                            val b = random.nextInt(4, 12)
                            val c = random.nextInt(2, 10)
                            val product = a * b
                            if (product % c == 0) {
                                val d = random.nextInt(100, 450)
                                val e = random.nextInt(100, 450)
                                val numbers = listOf(a, b).shuffled()
                                return MathProblem(
                                    text = "${numbers[0]}${s}×${s}${numbers[1]}${s}÷${s}${c}${s}+${s}${d}${s}+${s}${e}",
                                    answer = (product / c + d + e).toFloat(),
                                    type = "combined",
                                    difficulty = difficulty,
                                    operation = "×÷++"
                                )
                            }
                            attempts++
                        }
                        // Fallback
                        val a = random.nextInt(30, 300)
                        val b = random.nextInt(4, 12)
                        val c = random.nextInt(100, 400)
                        val d = random.nextInt(100, 400)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}+${s}${c}${s}+${s}${d}",
                            answer = (a * b + c + d).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×++"
                        )
                    }
                    pattern in 2..3 -> {
                        // a ÷ b + c + d + e  (division with BIG adds!)
                        var attempts = 0
                        while (attempts < 15) {
                            val a = random.nextInt(60, 600)
                            val b = random.nextInt(2, 10)
                            if (a % b == 0) {
                                val c = random.nextInt(100, 450)
                                val d = random.nextInt(100, 450)
                                val e = random.nextInt(100, 450)
                                return MathProblem(
                                    text = "${a}${s}÷${s}${b}${s}+${s}${c}${s}+${s}${d}${s}+${s}${e}",
                                    answer = (a / b + c + d + e).toFloat(),
                                    type = "combined",
                                    difficulty = difficulty,
                                    operation = "÷+++"
                                )
                            }
                            attempts++
                        }
                        // Fallback
                        val a = random.nextInt(30, 300)
                        val b = random.nextInt(4, 12)
                        val c = random.nextInt(100, 400)
                        val d = random.nextInt(100, 400)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}+${s}${c}${s}+${s}${d}",
                            answer = (a * b + c + d).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×++"
                        )
                    }
                    pattern == 4 -> {
                        // a × b ÷ c - BIG d + BIG e  (division with subtraction!)
                        var attempts = 0
                        while (attempts < 25) {
                            val a = random.nextInt(30, 350)
                            val b = random.nextInt(4, 12)
                            val c = random.nextInt(2, 10)
                            val product = a * b
                            if (product % c == 0) {
                                val quotient = product / c
                                if (quotient > 100) {
                                    val d = random.nextInt(50, quotient - 50)
                                    val e = random.nextInt(100, 450)
                                    val numbers = listOf(a, b).shuffled()
                                    return MathProblem(
                                        text = "${numbers[0]}${s}×${s}${numbers[1]}${s}÷${s}${c}${s}-${s}${d}${s}+${s}${e}",
                                        answer = (quotient - d + e).toFloat(),
                                        type = "combined",
                                        difficulty = difficulty,
                                        operation = "×÷-+"
                                    )
                                }
                            }
                            attempts++
                        }
                        // Fallback
                        val a = random.nextInt(30, 300)
                        val b = random.nextInt(4, 12)
                        val c = random.nextInt(100, 400)
                        val d = random.nextInt(100, 400)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}+${s}${c}${s}+${s}${d}",
                            answer = (a * b + c + d).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×++"
                        )
                    }
                    // 🔥 MULTIPLICATION PATTERNS WITH DIVERSE ADD/SUB (5-10 = 55%)
                    pattern in 5..6 -> {
                        // < 399 × < 12 + BIG add + BIG add
                        val a = random.nextInt(30, 350)
                        val b = random.nextInt(4, 12)
                        val c = random.nextInt(100, 450)
                        val d = random.nextInt(100, 450)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}+${s}${c}${s}+${s}${d}",
                            answer = (a * b + c + d).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×++"
                        )
                    }
                    pattern == 7 -> {
                        // (a + b) × c + BIG d + BIG e
                        val a = random.nextInt(15, 80)
                        val b = random.nextInt(15, 80)
                        val c = random.nextInt(4, 12)
                        val d = random.nextInt(100, 450)
                        val e = random.nextInt(100, 450)
                        MathProblem(
                            text = "(${a}${s}+${s}${b})${s}×${s}${c}${s}+${s}${d}${s}+${s}${e}",
                            answer = ((a + b) * c + d + e).toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "(+)×++"
                        )
                    }
                    pattern == 8 -> {
                        // < 399 × < 12 - BIG sub + BIG add  (NEW!)
                        val a = random.nextInt(30, 350)
                        val b = random.nextInt(4, 12)
                        val c = random.nextInt(100, 450)
                        val d = random.nextInt(100, 550)
                        val result = a * b - c + d
                        if (result <= 0) return generateCombined(5)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}-${s}${c}${s}+${s}${d}",
                            answer = result.toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×-+"
                        )
                    }
                    pattern == 9 -> {
                        // < 399 × < 12 + BIG add - BIG sub  (NEW!)
                        val a = random.nextInt(30, 350)
                        val b = random.nextInt(4, 12)
                        val c = random.nextInt(100, 450)
                        val d = random.nextInt(100, 450)
                        val result = a * b + c - d
                        if (result <= 0) return generateCombined(5)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}+${s}${c}${s}-${s}${d}",
                            answer = result.toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×+-"
                        )
                    }
                    else -> {
                        // < 399 × < 12 - BIG sub - BIG sub  (NEW!)
                        val a = random.nextInt(30, 350)
                        val b = random.nextInt(4, 12)
                        val c = random.nextInt(100, 450)
                        val d = random.nextInt(100, 450)
                        val result = a * b - c - d
                        if (result <= 0) return generateCombined(5)
                        val numbers = listOf(a, b).shuffled()
                        MathProblem(
                            text = "${numbers[0]}${s}×${s}${numbers[1]}${s}-${s}${c}${s}-${s}${d}",
                            answer = result.toFloat(),
                            type = "combined",
                            difficulty = difficulty,
                            operation = "×--"
                        )
                    }
                }
            }
            else -> generateCombined(1)
        }
    }






    // --- UTILITY FUNCTIONS ---
    private fun weightedRandom(types: List<MathConfig.ProblemType>): MathConfig.ProblemType {
        val validTypes = types.filter { it.weight > 0.0 }
        val totalWeight = validTypes.sumOf { it.weight }
        var randomValue = random.nextDouble() * totalWeight

        for (type in validTypes) {
            randomValue -= type.weight
            if (randomValue <= 0.0) {
                return type
            }
        }
        return validTypes.last()
    }
}

data class MathProblem(
    val text: String,
    val answer: Float,
    val type: String,
    val difficulty: Int,
    val operation: String = ""
)

// --- UI STATE MANAGEMENT ---

fun MathExecutionManager.getCurrentProblemOrThrow(): MathProblem {
    return getCurrentProblem() ?: throw IllegalStateException("No current problem available")
}

fun MathExecutionManager.getProgressString(): String {
    val (completed, total) = getProgress()
    return if (total > 0) "$completed/$total" else "Not started"
}

fun MathExecutionManager.getProgressPercentage(): Float {
    val (completed, total) = getProgress()
    return if (total > 0) (completed.toFloat() / total) * 100 else 0f
}

fun MathExecutionManager.isReadyForInteraction(): Boolean {
    return isStarted() && hasCurrentProblem()
}