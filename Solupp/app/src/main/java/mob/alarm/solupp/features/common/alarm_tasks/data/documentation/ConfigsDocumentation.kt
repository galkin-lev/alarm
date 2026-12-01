



// ConfigsDocumentation.kt - FIXED version

package mob.alarm.solupp.features.common.alarm_tasks.data.documentation

import android.util.Log
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import mob.alarm.solupp.features.common.alarm_tasks.data.TaskId
import kotlin.collections.iterator

object ConfigsDocumentation {

    fun getDocumentation(taskId: TaskId): String {
        return when (taskId) {
            TaskId.CARD_RETYPE -> cardRetypeDoc
            TaskId.MATH -> mathDoc
            else -> throw IllegalArgumentException("Documentation not available for task: $taskId")
        }
    }

    fun validateConfig(taskId: TaskId, jsonString: String): Pair<String, String?> {
        return try {
            val parsed = Json.parseToJsonElement(jsonString).jsonObject

            val validationError = when (taskId) {
                TaskId.CARD_RETYPE -> validateCardRetype(parsed)
                TaskId.MATH -> validateMath(parsed)
                else -> null
            }

            if (validationError != null) {
                return jsonString to validationError
            }

            jsonString to null
        } catch (e: Exception) {
            jsonString to "Invalid JSON structure: ${e.message}"
        }
    }

    // ✅ Updated documentation - no mention of tags (user doesn't see them)
    private val cardRetypeDoc = """
      
      
cards: The number of cards required for completing the task - random in range from min to max

chars: Character threshold required for saving review. Random target selected per card

weights: Base probability distribution per review count. Base is the ordinal number of the card reviewed. Add entries beyond 5 to extend the base table before shift applies
    n: new = 0 reviews
    l: learning = 1-2 reviews
    m: maturing = 3-4 reviews
    o: old = 5+ reviews

weights_shift: Per-review multiplicative decay/growth after last base entry. Applied cumulatively: w(R+n) = w(R) * shift^n where n = reviews beyond max base. Values <1 decrease, >1 increase

variation: Daily noise factor. Multiplicative ±variation applied to all weights at session start. Range: [-variation, +variation]

cooldowns: Minimum hours before card can be shown again. Random value selected uniformly between min and max each check

mode: Multiplicative modifiers applied to all weights when mode is active. Applied after variation, before selection.
( Available modes: new, normal, recent, held | normal=no mode applied )
        
Weights are relative, not normalized. Set weight to 0.0 to disable a type. Set equal min max for specific value
   """.trimIndent()

    private val mathDoc = """
      
      
difficulty: Problem difficulty level - random in range from min to max 1 to 5

types: 
  add - Addition/subtraction
  mul - Multiplication with/divisions
  pct - Percentages, increases, compound
  eq - Linear equations
  
count: Number of problems per session. Random in range from min to max

When both add and mul types have weight > 0.0, there is a chance problems combine both operations

Weights are relative, not normalized. Set weight to 0.0 to disable a type. Set equal min max for specific value
   """.trimIndent()

    // ✅ Updated validation - removed tags from required fields
    private fun validateCardRetype(json: JsonObject): String? {
        // ✅ "tags" is NOT required - it's managed separately
        val required = setOf("cards", "chars", "weights", "variation", "cooldowns", "mode")
        val missing = required.filter { !json.containsKey(it) }
        if (missing.isNotEmpty()) {
            return "Missing required fields: ${missing.joinToString(", ")}"
        }

        val cards = json["cards"]?.jsonObject
        if (cards != null) {
            val min = cards["min"]?.jsonPrimitive?.content?.toIntOrNull()
            val max = cards["max"]?.jsonPrimitive?.content?.toIntOrNull()
            if (min == null || max == null) {
                return "cards: min and max must be integers"
            }
            if (min < 0 || max < 1 || min > max) {
                return "cards: min must be >= 0, max >= min"
            }
        }

        val chars = json["chars"]?.jsonObject
        if (chars != null) {
            val min = chars["min"]?.jsonPrimitive?.content?.toIntOrNull()
            val max = chars["max"]?.jsonPrimitive?.content?.toIntOrNull()
            if (min == null || max == null) {
                return "chars: min and max must be integers"
            }
            if (min < 1 || max < 1 || min > max) {
                return "chars: min must be >= 1, max >= min"
            }
        }

        val weights = json["weights"]?.jsonObject
        if (weights != null) {
            val base = weights["base"]?.jsonObject
            if (base != null) {
                for ((key, value) in base) {
                    val num = key.toIntOrNull()
                    if (num == null || num < 0) {
                        return "weights.base: key '$key' must be a non-negative integer (0, 1, 2...)"
                    }
                    val stage = value.jsonObject
                    val n = stage["n"]?.jsonPrimitive?.content?.toIntOrNull()
                    val l = stage["l"]?.jsonPrimitive?.content?.toIntOrNull()
                    val m = stage["m"]?.jsonPrimitive?.content?.toIntOrNull()
                    val o = stage["o"]?.jsonPrimitive?.content?.toIntOrNull()
                    if (n == null || l == null || m == null || o == null) {
                        return "weights.base['$key']: all fields (n, l, m, o) must be integers"
                    }
                    if (n < 0 || l < 0 || m < 0 || o < 0) {
                        return "weights.base['$key']: all weights must be >= 0"
                    }
                }
            }

            val shift = weights["shift"]?.jsonObject
            if (shift != null) {
                val n = shift["n"]?.jsonPrimitive?.content?.toDoubleOrNull()
                val l = shift["l"]?.jsonPrimitive?.content?.toDoubleOrNull()
                val m = shift["m"]?.jsonPrimitive?.content?.toDoubleOrNull()
                val o = shift["o"]?.jsonPrimitive?.content?.toDoubleOrNull()
                if (n == null || l == null || m == null || o == null) {
                    return "weights.shift: all fields (n, l, m, o) must be numbers"
                }
                if (n < 0 || l < 0 || m < 0 || o < 0) {
                    return "weights.shift: all multipliers must be >= 0"
                }
            }
        }

        val variation = json["variation"]?.jsonPrimitive?.content?.toDoubleOrNull()
        if (variation != null && (variation < 0 || variation > 1)) {
            return "variation: must be between 0 and 1"
        }

        val cooldowns = json["cooldowns"]?.jsonObject
        if (cooldowns != null) {
            for (stage in listOf("learning", "maturing", "old")) {
                val cd = cooldowns[stage]?.jsonObject
                if (cd != null) {
                    val min = cd["min"]?.jsonPrimitive?.content?.toIntOrNull()
                    val max = cd["max"]?.jsonPrimitive?.content?.toIntOrNull()
                    if (min == null || max == null) {
                        return "cooldowns.$stage: min and max must be integers"
                    }
                    if (min < 0 || max < 0 || min > max) {
                        return "cooldowns.$stage: min must be >= 0, max >= min"
                    }
                }
            }
        }

        val mode = json["mode"]?.jsonObject
        if (mode != null) {
            val active = mode["active"]?.jsonPrimitive?.content
            if (active == null) {
                return "mode.active: must be a string"
            }
            val presets = mode["presets"]?.jsonObject
            if (presets != null) {
                for ((key, value) in presets) {
                    val preset = value.jsonObject
                    val n = preset["n"]?.jsonPrimitive?.content?.toDoubleOrNull()
                    val l = preset["l"]?.jsonPrimitive?.content?.toDoubleOrNull()
                    val m = preset["m"]?.jsonPrimitive?.content?.toDoubleOrNull()
                    val o = preset["o"]?.jsonPrimitive?.content?.toDoubleOrNull()
                    if (n == null || l == null || m == null || o == null) {
                        return "mode.presets['$key']: all fields (n, l, m, o) must be numbers"
                    }
                    if (n < 0 || l < 0 || m < 0 || o < 0) {
                        return "mode.presets['$key']: all multipliers must be >= 0"
                    }
                }
            }
        }

        return null
    }

    private fun validateMath(json: JsonObject): String? {
        val required = setOf("difficulty", "types", "count")
        val missing = required.filter { !json.containsKey(it) }
        if (missing.isNotEmpty()) {
            return "Missing required fields: ${missing.joinToString(", ")}"
        }

        val difficulty = json["difficulty"]?.jsonObject
        if (difficulty != null) {
            val min = difficulty["min"]?.jsonPrimitive?.content?.toIntOrNull()
            val max = difficulty["max"]?.jsonPrimitive?.content?.toIntOrNull()
            if (min == null || max == null) {
                return "difficulty: min and max must be integers"
            }
            if (min < 1 || max > 5 || min > max) {
                return "difficulty: min must be >= 1, max <= 5, max >= min"
            }
        }

        val types = json["types"]?.jsonArray
        if (types != null) {
            val validIds = setOf("add", "mul", "pct", "eq")
            for ((index, element) in types.withIndex()) {
                val typeObj = element.jsonObject
                val id = typeObj["id"]?.jsonPrimitive?.content
                if (id == null) {
                    return "types[$index]: missing 'id' field"
                }
                if (id !in validIds) {
                    return "types[$index]: invalid id '$id'. Valid types: ${validIds.joinToString(", ")}"
                }
                val weight = typeObj["weight"]?.jsonPrimitive?.content?.toDoubleOrNull()
                if (weight == null) {
                    return "types[$index]: missing or invalid 'weight' (must be a number)"
                }
                if (weight < 0) {
                    return "types[$index]: weight cannot be negative"
                }
            }
        }

        val count = json["count"]?.jsonObject
        if (count != null) {
            val min = count["min"]?.jsonPrimitive?.content?.toIntOrNull()
            val max = count["max"]?.jsonPrimitive?.content?.toIntOrNull()
            if (min == null || max == null) {
                return "count: min and max must be integers"
            }
            if (min < 0 || max < 0 || min > max) {
                return "count: min must be >= 0, max >= min"
            }
        }

        return null
    }

    // ✅ Remove tags from JSON - user shouldn't see them
// ConfigsDocumentation.kt - FIXED removeTagsFromCardRetypeConfig

    fun removeTagsFromCardRetypeConfig(configJson: String): String {
        return try {
            val parsed = Json.parseToJsonElement(configJson).jsonObject

            // ✅ Remove the "tags" field completely
            val filtered = parsed.filterKeys { it != "tags" }
            val result = JsonObject(filtered)

            // Pretty print for the editor
            Json {
                prettyPrint = true
                encodeDefaults = true
                ignoreUnknownKeys = true
            }.encodeToString(result)
        } catch (e: Exception) {
            Log.e("ConfigsDoc", "Failed to remove tags", e)
            configJson
        }
    }
    // ✅ Add tags back to JSON before saving - matches the CardRetypeConfig.Tags structure
// In ConfigsDocumentation.kt - FIXED addTagsToCardRetypeConfig

    fun addTagsToCardRetypeConfig(configJson: String, includeTags: Set<Long>, excludeTags: Set<Long>): String {
        return try {
            val parsed = Json.parseToJsonElement(configJson).jsonObject
            val mutableMap = parsed.toMutableMap()

            // ✅ Build the tags object
            val includeArray = buildJsonArray {
                includeTags.forEach { add(it) }
            }
            val excludeArray = buildJsonArray {
                excludeTags.forEach { add(it) }
            }

            val tagsObject = buildJsonObject {
                put("include", includeArray)
                put("exclude", excludeArray)
            }

            // ✅ Add/update the tags field, keep all other fields
            mutableMap["tags"] = tagsObject
            val result = JsonObject(mutableMap)

            // Use compact JSON for saving
            Json {
                encodeDefaults = true
                ignoreUnknownKeys = true
                prettyPrint = false
            }.encodeToString(result)
        } catch (e: Exception) {
            Log.e("ConfigsDoc", "Failed to add tags", e)
            configJson
        }
    }}

















//package mob.alarm.solupp.features.common.edit_alarm.presentation.taskManagement.documentation
//
//import kotlinx.serialization.encodeToString
//import kotlinx.serialization.json.Json
//import kotlinx.serialization.json.JsonObject
//import kotlinx.serialization.json.buildJsonObject
//import kotlinx.serialization.json.jsonArray
//import kotlinx.serialization.json.jsonObject
//import kotlinx.serialization.json.jsonPrimitive
//import mob.alarm.solupp.features.common.alarm_tasks.data.TaskId
//
//
//object ConfigsDocumentation {
//
//    fun getDocumentation(taskId: TaskId): String {
//        return when (taskId) {
//            TaskId.CARD_RETYPE -> cardRetypeDoc
//            TaskId.MATH -> mathDoc
//            else -> throw IllegalArgumentException("Documentation not available for task: $taskId")
//        }
//    }
//
//    fun validateConfig(taskId: TaskId, jsonString: String): Pair<String, String?> {
//        return try {
//            val parsed = Json.parseToJsonElement(jsonString).jsonObject
//
//            val validationError = when (taskId) {
//                TaskId.CARD_RETYPE -> validateCardRetype(parsed)
//                TaskId.MATH -> validateMath(parsed)
//                else -> null
//            }
//
//            if (validationError != null) {
//                return jsonString to validationError
//            }
//
//            jsonString to null
//        } catch (e: Exception) {
//            jsonString to "Invalid JSON structure: ${e.message}"
//        }
//    }
//
//
//    private val cardRetypeDoc = """
//
//
//cards: The number of cards required for completing the task  - random in range from min to max
//
//chars: Character threshold per review. Random target selected per card
//
//tags: Tag filtering - included and excluded tag ids. id 0 - card retype. (can be edited with tag filter dialog)
//
//weights: Base probability distribution per review count. Key is the ordinal number of the card reviewed (1st, 2nd, 3rd...). Add entries beyond 5 to extend the base table before shift applies
//    (n=new, l=learning, m=maturing, o=old)
//
//weights_shift: Per-review multiplicative decay/growth after last base entry. Applied cumulatively: w(R+n) = w(R) * shift^n where n = reviews beyond max key. Keys: new, learning, maturing, old. Values <1 decrease, >1 increase
//
//variation: Daily noise factor. Multiplicative ±variation applied to all weights at session start. Range: [-variation, +variation]
//
//cooldowns: Minimum hours before card can be shown again. Random value selected uniformly between min and max each check
//
//mode: Multiplicative modifiers applied to all weights when mode is active. Applied after variation, before selection. Keys: new, learning, maturing, old
//
//Weights are relative, not normalized. Set weight to 0.0 to disable a type.
//Set equal min max for specific value.
//   """.trimIndent()
//
//    private val mathDoc = """
//
//
//difficulty: Problem difficulty level - random in range from min to max  1 to 5
//
//types:
//  add - Addition/subtraction with 2-4 digit numbers, 1-3 operations
//  mul - Multiplication with 2-4 factors, ranges expand with difficulty
//  pct - Percentages, discounts, increases, compound
//  eq - Linear equations with integer solutions only
//
//count: Number of problems per session. Random in range from min to max
//
//When both add and mul types have weight > 0.0, there is a chance problems combine both operations.
//
//Weights are relative, not normalized. Set weight to 0.0 to disable a type.
//Set equal min max for specific value.
//   """.trimIndent()
//
//
//    // ... rest of validation functions unchanged ...
//}
//    private fun validateCardRetype(json: JsonObject): String? {
//        val required = setOf("cards", "chars", "tags", "weights", "variation", "cooldowns", "mode")
//        val missing = required.filter { !json.containsKey(it) }
//        if (missing.isNotEmpty()) {
//            return "Missing required fields: ${missing.joinToString(", ")}"
//        }
//
//        val cards = json["cards"]?.jsonObject
//        if (cards != null) {
//            val min = cards["min"]?.jsonPrimitive?.content?.toIntOrNull()
//            val max = cards["max"]?.jsonPrimitive?.content?.toIntOrNull()
//            if (min == null || max == null) {
//                return "cards: min and max must be integers"
//            }
//            if (min < 1 || max < 1 || min > max) {
//                return "cards: min must be >= 1, max >= min"
//            }
//        }
//
//        val chars = json["chars"]?.jsonObject
//        if (chars != null) {
//            val min = chars["min"]?.jsonPrimitive?.content?.toIntOrNull()
//            val max = chars["max"]?.jsonPrimitive?.content?.toIntOrNull()
//            if (min == null || max == null) {
//                return "chars: min and max must be integers"
//            }
//            if (min < 1 || max < 1 || min > max) {
//                return "chars: min must be >= 1, max >= min"
//            }
//        }
//
//        val weights = json["weights"]?.jsonObject
//        if (weights != null) {
//            val base = weights["base"]?.jsonObject
//            if (base != null) {
//                for ((key, value) in base) {
//                    val num = key.toIntOrNull()
//                    if (num == null || num < 0) {
//                        return "weights.base: key '$key' must be a non-negative integer (0, 1, 2...)"
//                    }
//                    val stage = value.jsonObject
//                    val n = stage["n"]?.jsonPrimitive?.content?.toIntOrNull()
//                    val l = stage["l"]?.jsonPrimitive?.content?.toIntOrNull()
//                    val m = stage["m"]?.jsonPrimitive?.content?.toIntOrNull()
//                    val o = stage["o"]?.jsonPrimitive?.content?.toIntOrNull()
//                    if (n == null || l == null || m == null || o == null) {
//                        return "weights.base['$key']: all fields (n, l, m, o) must be integers"
//                    }
//                    if (n < 0 || l < 0 || m < 0 || o < 0) {
//                        return "weights.base['$key']: all weights must be >= 0"
//                    }
//                }
//            }
//
//            val shift = weights["shift"]?.jsonObject
//            if (shift != null) {
//                val n = shift["n"]?.jsonPrimitive?.content?.toDoubleOrNull()
//                val l = shift["l"]?.jsonPrimitive?.content?.toDoubleOrNull()
//                val m = shift["m"]?.jsonPrimitive?.content?.toDoubleOrNull()
//                val o = shift["o"]?.jsonPrimitive?.content?.toDoubleOrNull()
//                if (n == null || l == null || m == null || o == null) {
//                    return "weights.shift: all fields (n, l, m, o) must be numbers"
//                }
//                if (n < 0 || l < 0 || m < 0 || o < 0) {
//                    return "weights.shift: all multipliers must be >= 0"
//                }
//            }
//        }
//
//        val variation = json["variation"]?.jsonPrimitive?.content?.toDoubleOrNull()
//        if (variation != null && (variation < 0 || variation > 1)) {
//            return "variation: must be between 0 and 1"
//        }
//
//        val cooldowns = json["cooldowns"]?.jsonObject
//        if (cooldowns != null) {
//            for (stage in listOf("learning", "maturing", "old")) {
//                val cd = cooldowns[stage]?.jsonObject
//                if (cd != null) {
//                    val min = cd["min"]?.jsonPrimitive?.content?.toIntOrNull()
//                    val max = cd["max"]?.jsonPrimitive?.content?.toIntOrNull()
//                    if (min == null || max == null) {
//                        return "cooldowns.$stage: min and max must be integers"
//                    }
//                    if (min < 0 || max < 0 || min > max) {
//                        return "cooldowns.$stage: min must be >= 0, max >= min"
//                    }
//                }
//            }
//        }
//
//        val mode = json["mode"]?.jsonObject
//        if (mode != null) {
//            val active = mode["active"]?.jsonPrimitive?.content
//            if (active == null) {
//                return "mode.active: must be a string"
//            }
//            val presets = mode["presets"]?.jsonObject
//            if (presets != null) {
//                for ((key, value) in presets) {
//                    val preset = value.jsonObject
//                    val n = preset["n"]?.jsonPrimitive?.content?.toDoubleOrNull()
//                    val l = preset["l"]?.jsonPrimitive?.content?.toDoubleOrNull()
//                    val m = preset["m"]?.jsonPrimitive?.content?.toDoubleOrNull()
//                    val o = preset["o"]?.jsonPrimitive?.content?.toDoubleOrNull()
//                    if (n == null || l == null || m == null || o == null) {
//                        return "mode.presets['$key']: all fields (n, l, m, o) must be numbers"
//                    }
//                    if (n < 0 || l < 0 || m < 0 || o < 0) {
//                        return "mode.presets['$key']: all multipliers must be >= 0"
//                    }
//                }
//            }
//        }
//
//        return null
//    }
//
//    private fun validateMath(json: JsonObject): String? {
//        val required = setOf("difficulty", "types", "count")
//        val missing = required.filter { !json.containsKey(it) }
//        if (missing.isNotEmpty()) {
//            return "Missing required fields: ${missing.joinToString(", ")}"
//        }
//
//        val difficulty = json["difficulty"]?.jsonObject
//        if (difficulty != null) {
//            val min = difficulty["min"]?.jsonPrimitive?.content?.toIntOrNull()
//            val max = difficulty["max"]?.jsonPrimitive?.content?.toIntOrNull()
//            if (min == null || max == null) {
//                return "difficulty: min and max must be integers"
//            }
//            if (min < 1 || max > 5 || min > max) {
//                return "difficulty: min must be >= 1, max <= 5, max >= min"
//            }
//        }
//
//        val types = json["types"]?.jsonArray
//        if (types != null) {
//            val validIds = setOf("add", "mul", "pct", "eq")
//            for ((index, element) in types.withIndex()) {
//                val typeObj = element.jsonObject
//                val id = typeObj["id"]?.jsonPrimitive?.content
//                if (id == null) {
//                    return "types[$index]: missing 'id' field"
//                }
//                if (id !in validIds) {
//                    return "types[$index]: invalid id '$id'. Valid types: ${validIds.joinToString(", ")}"
//                }
//                val weight = typeObj["weight"]?.jsonPrimitive?.content?.toDoubleOrNull()
//                if (weight == null) {
//                    return "types[$index]: missing or invalid 'weight' (must be a number)"
//                }
//                if (weight < 0) {
//                    return "types[$index]: weight cannot be negative"
//                }
//            }
//        }
//
//        val count = json["count"]?.jsonObject
//        if (count != null) {
//            val min = count["min"]?.jsonPrimitive?.content?.toIntOrNull()
//            val max = count["max"]?.jsonPrimitive?.content?.toIntOrNull()
//            if (min == null || max == null) {
//                return "count: min and max must be integers"
//            }
//            if (min < 0 || max < 0 || min > max) {
//                return "count: min must be >= 0, max >= min"
//            }
//        }
//
//        return null
//
//}