/*
 SyncTrip design tokens
 Colors and text sizes from the Figma "Final Design" page (--st-* variables),
 so every screen uses the same palette.
 */
package app.synctrip.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object St {
    // Backgrounds
    val ground = Color(0xFFF3F4EF)      // --st-bg-ground (page background)
    val surface = Color.White           // --st-bg-surface (cards)
    val tint = Color(0xFFE3EADC)        // --st-bg-tint (light green)
    val segment = Color(0xFFE7E9E3)     // --st-bg-segment (grey chip / bar track)

    // Text
    val ink = Color(0xFF1A1F26)         // --st-text-ink
    val muted = Color(0xFF5B6258)       // --st-text-muted
    val onAccent = Color.White          // --st-text-on-accent

    // Accents
    val forest = Color(0xFF2B3E2D)      // --st-accent-forest (primary)
    val forkViolet = Color(0xFF5B4B8A)  // --st-fork-violet
    val amberTint = Color(0xFFFBF3E3)   // --st-alert-amber-tint
    val amberText = Color(0xFF8A5A12)   // --st-alert-amber-text
    val amberLine = Color(0xFFD49A3A)   // --st-alert-amber-line (pending borders)
    val line = Color(0xFFE3E5DF)        // --st-line-hair
    val sage = Color(0xFF8FA382)        // --st-accent-sage (free slot border)
    val unread = Color(0xFFD99A2B)      // unread chat dot
    val danger = Color(0xFFB3261E)      // --st-status-danger
    val passed = Color(0xFF3F8A4A)

    // Avatar fills
    val avatarGreen = Color(0xFFDDEAD6)
    val avatarSand = Color(0xFFF6E8CC)
    val avatarLilac = Color(0xFFE8E0F6)
    val avatarPink = Color(0xFFF6DBDB)
    val avatarBlue = Color(0xFFD9E5F6)

    // Card shadow (rgba(26,31,26,0.05), drawn a little stronger for Android's shadow model)
    val shadow = Color(0x1F1A1F1A)
}

private val colors = lightColorScheme(
    primary = St.forest,
    onPrimary = St.onAccent,
    primaryContainer = St.tint,
    onPrimaryContainer = St.forest,
    secondary = St.forest,
    background = St.ground,
    onBackground = St.ink,
    surface = St.surface,
    onSurface = St.ink,
    surfaceVariant = St.segment,
    onSurfaceVariant = St.muted,
    surfaceContainerLow = St.ground,
    surfaceContainer = St.ground,
    surfaceContainerHigh = St.surface,
    surfaceContainerHighest = St.surface,
    outline = St.line,
    error = St.danger,
)

@Composable
fun SyncTripTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, content = content)
}
