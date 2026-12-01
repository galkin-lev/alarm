//// app/src/main/java/.../baselineprofile/BaselineProfileGenerator.kt
//package mob.alarm.solupp.core.utils
//
//import androidx.benchmark.macro.junit4.BaselineProfileRule
//import androidx.test.ext.junit.runners.AndroidJUnit4
//import androidx.test.filters.LargeTest
//import org.junit.Rule
//import org.junit.Test
//import org.junit.runner.RunWith
//
//@RunWith(AndroidJUnit4::class)
//@LargeTest
//class BaselineProfileGenerator {
//
//    @get:Rule
//    val baselineProfileRule = BaselineProfileRule()
//
//    @Test
//    fun generateBaselineProfile() {
//        baselineProfileRule.collect(
//            packageName = "mob.alarm.solupp",
//            profileBlock = {
//                // This tells the system what to profile
//                startActivityAndWait()
//
//                // Navigate to your time picker and trigger the animation
//                device.findObject(By.text("Your trigger")).click()
//
//                // Scroll the time picker a few times
//                repeat(3) {
//                    device.swipe(
//                        startX = centerX,
//                        startY = centerY,
//                        endX = centerX,
//                        endY = centerY - 200,
//                        steps = 100
//                    )
//                }
//
//                // Wait for animations to complete
//                device.waitForIdle()
//            }
//        )
//    }
//}