package com.bharath.foodtracker.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.bharath.foodtracker.R
import com.bharath.foodtracker.ui.theme.ErrorRed
import com.bharath.foodtracker.ui.theme.ErrorSoft
import com.bharath.foodtracker.ui.theme.SurfaceElevated
import com.bharath.foodtracker.ui.theme.SurfaceHigh
import com.bharath.foodtracker.ui.theme.MacroCarbs
import com.bharath.foodtracker.ui.theme.MacroEnergy
import com.bharath.foodtracker.ui.theme.MacroFat
import com.bharath.foodtracker.ui.theme.MacroProtein
import com.bharath.foodtracker.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.roundToLong

/** Space between the status bar and a screen's header. */
val ScreenTopPadding = 24.dp

/** A circular, tonal icon button — more tappable and modern than a bare icon. */
@Composable
fun TonalIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(44.dp)
            .background(SurfaceElevated, CircleShape),
    ) {
        Icon(icon, contentDescription = contentDescription, tint = MaterialTheme.colorScheme.onBackground)
    }
}

/** The app's mark, in a tonal circular badge — used for in-app branding (e.g. the home top bar). */
@Composable
fun AppLogo(modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 44.dp) {
    Box(
        modifier = modifier
            .size(size)
            .background(SurfaceElevated, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_logo),
            contentDescription = "Food Tracker",
            modifier = Modifier.size(size * 0.62f),
        )
    }
}

/** A small uppercase "eyebrow" label used above a section's content. */
@Composable
fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.titleSmall,
        color = TextSecondary,
    )
}

/** Text for a [StatusBanner]. Not a data class, so repeating a message counts as a new one. */
class StatusMessage(val text: String, val isError: Boolean)

private const val SUCCESS_BANNER_MILLIS = 4_000L

/** A dismissible status banner: red for errors, green for successes, which hide themselves. */
@Composable
fun StatusBanner(message: StatusMessage?, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(message) {
        if (message != null && !message.isError) {
            delay(SUCCESS_BANNER_MILLIS)
            currentOnDismiss()
        }
    }
    // Keeps the text and color in place while the banner animates out.
    var lastMessage by remember { mutableStateOf(message) }
    if (message != null) lastMessage = message
    val isError = lastMessage?.isError == true

    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier,
    ) {
        val accent = if (isError) ErrorRed else MaterialTheme.colorScheme.primary
        val bg = if (isError) ErrorSoft else com.bharath.foodtracker.ui.theme.AccentSoft
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(bg, RoundedCornerShape(16.dp))
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(accent, CircleShape),
                )
                Text(
                    text = lastMessage?.text.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                )
                TextButton(onClick = onDismiss) {
                    Text("Dismiss", color = accent)
                }
            }
        }
    }
}

/** Centered loading spinner for a screen's first data fetch. */
@Composable
fun ScreenLoadingIndicator(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 3.dp)
    }
}

/** A small colored dot used to identify a macro at a glance. */
@Composable
fun MacroDot(color: Color, modifier: Modifier = Modifier) {
    Box(modifier = modifier.size(8.dp).background(color, CircleShape))
}

/** Named macro values for one entry; missing values are left out. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MacroSummary(energyKcal: Double?, fatGrams: Double?, proteinGrams: Double?, carbsGrams: Double?) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        energyKcal?.let { MacroChip("${it.roundToLong()} kcal", MacroEnergy) }
        fatGrams?.let { MacroChip("Fat ${formatGrams(it)}", MacroFat) }
        proteinGrams?.let { MacroChip("Protein ${formatGrams(it)}", MacroProtein) }
        carbsGrams?.let { MacroChip("Carbs ${formatGrams(it)}", MacroCarbs) }
    }
}

@Composable
private fun MacroChip(text: String, dotColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        MacroDot(dotColor)
        Text(text, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}

/** One decimal at most: "18.6 g", but "45 g" rather than "45.0 g". */
private fun formatGrams(value: Double): String {
    val tenths = (value * 10).roundToLong()
    return if (tenths % 10 == 0L) "${tenths / 10} g" else "${tenths / 10.0} g"
}

@Composable
fun filledFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = SurfaceHigh,
    unfocusedContainerColor = SurfaceElevated,
    disabledContainerColor = SurfaceElevated,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = Color.Transparent,
    unfocusedPlaceholderColor = TextSecondary,
    focusedPlaceholderColor = TextSecondary,
    cursorColor = MaterialTheme.colorScheme.primary,
)
