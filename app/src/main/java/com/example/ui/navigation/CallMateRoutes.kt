package com.example.ui.navigation

object CallMateRoutes {
    const val ROUTE_SPLASH = "splash"
    const val ROUTE_HOME = "home"
    const val ROUTE_HISTORY = "history"
    const val ROUTE_ADD_REMINDER = "add_reminder"
    const val ROUTE_EDIT_REMINDER = "edit_reminder/{reminderId}"
    const val ROUTE_SETTINGS = "settings"

    fun editReminderRoute(reminderId: Long): String = "edit_reminder/$reminderId"
}
