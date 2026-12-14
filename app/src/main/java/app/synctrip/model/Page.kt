/*
 Pages in the bottom menu bar, in bar order, and which ones have a screen yet.
 */
package app.synctrip.model

enum class Page(val label: String, val isAvailable: Boolean) {
    TRIPS("Trips", true),
    PLAN("Plan", true),
    MAP("Map", false),
    VOTES("Votes", true),
    SETTINGS("Settings", false);

    // Switch to a page; inactive pages leave the current page unchanged
    fun select(newPage: Page): Page = if (newPage.isAvailable) newPage else this

    companion object {
        // Page shown when the app opens (Figma flow starts at 01 Trips)
        val start = TRIPS
    }
}
