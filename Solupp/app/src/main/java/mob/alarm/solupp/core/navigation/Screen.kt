package mob.alarm.solupp.core.navigation

import mob.alarm.solupp.features.common.data.Alarm

sealed class Screen(val route: String) {
    object Main : Screen("main")
    object SettingsHub : Screen("settings_hub")
    object AppearanceSettings : Screen("appearance_settings")
    object EditAlarmDefaults : Screen("edit_alarm_defaults") // ✅ Renamed
    object PermissionsSettings : Screen("permissions_settings")
    object AboutSettings : Screen("about_settings")
    object CardVault : Screen("card_vault")

    // ✅ Simple - just pass alarmId as Long, use -1 for new
    object EditAlarm : Screen("edit_alarm/{alarmId}") {
        fun passAlarmId(alarmId: Long?): String {
            return "edit_alarm/$alarmId"
        }
    }

    object AlarmRinging : Screen("alarm_ringing/{alarmId}/{fadeIn}/{volumePT}/{vibro}/{snoozeCount}/{sound}/{tasks}") {
        fun passAlarm(
            alarm: Alarm,
            sound: String
        ): String {
            return "alarm_ringing/" +
                    "${alarm.id}/" +
                    "${alarm.fadeIn}/" +
                    "${alarm.volumePT}/" +
                    "${alarm.vibro}/" +
                    "${alarm.snoozeCount != 0}/" +
                    "${sound}/" +
                    "${alarm.tasks}"
        }
    }
}

// Navigation Map (visual reference)
/*
MAIN SCREEN
├── Settings Hub (Back button)
│   ├── Appearance Settings (Back button)
│   ├── Edit Alarm Defaults (Back button) ──► Navigates to CardVault
│   ├── Permissions Settings (Back button)
│   ├── About Settings (Back button)
│   └── Card Vault (Back button) ──► Settings Hub
├── Edit Alarm (Back button)
│   └── Card Vault (Back button) ──► Settings Hub
└── Alarm Ringing (NO BACK)
*/