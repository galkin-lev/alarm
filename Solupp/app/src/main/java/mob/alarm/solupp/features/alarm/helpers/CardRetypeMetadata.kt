//package mob.alarm.solupp.features.alarm.helpers
//
//import org.json.JSONObject
//
//// Helper class for metadata operations
//object CardRetypeMetadata {
//
//    // Create metadata JSON with timestamp and review count
//    fun createMetadata(): String {
//        val json = JSONObject()
//        json.put("createdAt", System.currentTimeMillis())
//        json.put("reviewsCount", 0)
//        return json.toString()
//    }
//
//    // Get created timestamp
//    fun getCreatedAt(metadataJson: String): Long {
//        return try {
//            JSONObject(metadataJson).optLong("createdAt", System.currentTimeMillis())
//        } catch (e: Exception) {
//            System.currentTimeMillis()
//        }
//    }
//
//    // Get review count
//    fun getReviewCount(metadataJson: String): Int {
//        return try {
//            JSONObject(metadataJson).optInt("reviewsCount", 0)
//        } catch (e: Exception) {
//            0
//        }
//    }
//
//    // Set review count (returns updated JSON)
//    fun setReviewCount(metadataJson: String, count: Int): String {
//        return try {
//            val json = JSONObject(metadataJson)
//            json.put("reviewsCount", count)
//            json.toString()
//        } catch (e: Exception) {
//            metadataJson
//        }
//    }
//
//    // Increment review count (returns Pair<newJson, newCount>)
//    fun incrementReviewCount(metadataJson: String): Pair<String, Int> {
//        val current = getReviewCount(metadataJson)
//        val newCount = current + 1
//        return Pair(setReviewCount(metadataJson, newCount), newCount)
//    }
//}