//// ReopenReceiver.kt
//package mob.alarm.solupp.app.app_modifications
//
//import android.content.BroadcastReceiver
//import android.content.Context
//import android.content.Intent
//import android.os.Build
//import android.util.Log
//
//class ReopenReceiver : BroadcastReceiver() {
//    companion object {
//        private const val TAG = "ReopenReceiver"
//    }
//
//    override fun onReceive(context: Context, intent: Intent) {
//        Log.d(TAG, "ReopenReceiver triggered - reopening app instantly")
//
//        // Method 1: Launch MainActivity
//        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
//        launchIntent?.apply {
//            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
//            addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
//            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
//            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
//            context.startActivity(this)
//        }
//
//        // Method 2: Ensure overlay is still active
//        if (android.provider.Settings.canDrawOverlays(context)) {
//            OverlayService.startBlockingOverlay(context)
//        }
//    }
//}