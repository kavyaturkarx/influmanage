package com.example.core.navigation

object Routes {
    const val HOME = "home"
    const val CREATE = "create"
    const val PLANNER = "planner"
    const val GROWTH = "growth"
    const val PROFILE = "profile"
    const val EDIT_PROFILE = "edit_profile"
    const val SETTINGS = "settings"

    // Milestone 2 — AI Creation
    const val IDEA_STUDIO = "idea_studio"
    const val SCRIPT_STUDIO = "script_studio"
    const val SCRIPT_EDITOR = "script_editor/{scriptId}"
    const val CREATOR_BRAIN = "creator_brain"

    // Milestone 3 — Productivity
    const val TELEPROMPTER = "teleprompter"
    const val TELEPROMPTER_SCRIPT = "teleprompter/{scriptId}"

    fun scriptEditor(scriptId: String): String = "script_editor/$scriptId"
    fun teleprompterScript(scriptId: String): String = "teleprompter/$scriptId"
}
