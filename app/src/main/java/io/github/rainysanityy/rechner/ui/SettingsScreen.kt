package io.github.rainysanityy.rechner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.rainysanityy.rechner.R
import io.github.rainysanityy.rechner.Settings
import io.github.rainysanityy.rechner.ThemeMode

@Composable
fun SettingsScreen(
    settings: Settings,
    onSettingsChange: (Settings) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val versionName = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.back),
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.settings),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        SectionTitle(stringResource(R.string.section_appearance))
        SettingsCard {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text(
                    text = stringResource(R.string.theme),
                    style = MaterialTheme.typography.titleMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeChip(settings, ThemeMode.SYSTEM, R.string.theme_system, onSettingsChange)
                    ThemeChip(settings, ThemeMode.LIGHT, R.string.theme_light, onSettingsChange)
                    ThemeChip(settings, ThemeMode.DARK, R.string.theme_dark, onSettingsChange)
                }
            }
            SwitchRow(
                title = stringResource(R.string.dynamic_color),
                summary = stringResource(R.string.dynamic_color_summary),
                checked = settings.dynamicColor,
                onCheckedChange = { onSettingsChange(settings.copy(dynamicColor = it)) },
            )
            SwitchRow(
                title = stringResource(R.string.grouping),
                summary = stringResource(R.string.grouping_summary),
                checked = settings.grouping,
                onCheckedChange = { onSettingsChange(settings.copy(grouping = it)) },
            )
        }

        SectionTitle(stringResource(R.string.section_input))
        SettingsCard {
            SwitchRow(
                title = stringResource(R.string.degrees),
                summary = stringResource(R.string.degrees_summary),
                checked = settings.degrees,
                onCheckedChange = { onSettingsChange(settings.copy(degrees = it)) },
            )
            SwitchRow(
                title = stringResource(R.string.haptics),
                summary = stringResource(R.string.haptics_summary),
                checked = settings.haptics,
                onCheckedChange = { onSettingsChange(settings.copy(haptics = it)) },
            )
        }

        SectionTitle(stringResource(R.string.section_privacy))
        SettingsCard {
            SwitchRow(
                title = stringResource(R.string.screen_protection),
                summary = stringResource(R.string.screen_protection_summary),
                checked = settings.screenProtection,
                onCheckedChange = { onSettingsChange(settings.copy(screenProtection = it)) },
            )
            SwitchRow(
                title = stringResource(R.string.keep_history),
                summary = stringResource(R.string.keep_history_summary),
                checked = settings.keepHistory,
                onCheckedChange = { onSettingsChange(settings.copy(keepHistory = it)) },
            )
            SwitchRow(
                title = stringResource(R.string.clear_on_leave),
                summary = stringResource(R.string.clear_on_leave_summary),
                checked = settings.clearOnLeave,
                onCheckedChange = { onSettingsChange(settings.copy(clearOnLeave = it)) },
            )
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.privacy_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.version, versionName),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 24.dp, bottom = 8.dp),
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column { content() }
    }
}

@Composable
private fun ThemeChip(
    settings: Settings,
    mode: ThemeMode,
    labelRes: Int,
    onSettingsChange: (Settings) -> Unit,
) {
    FilterChip(
        selected = settings.themeMode == mode,
        onClick = { onSettingsChange(settings.copy(themeMode = mode)) },
        label = { Text(stringResource(labelRes)) },
    )
}

@Composable
private fun SwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(16.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}
