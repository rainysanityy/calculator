@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.rainysanityy.rechner.ui

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.rainysanityy.rechner.CalcInput
import io.github.rainysanityy.rechner.R
import io.github.rainysanityy.rechner.engine.CalcEngine
import io.github.rainysanityy.rechner.engine.CalcException
import java.text.DecimalFormatSymbols
import kotlin.math.roundToInt

private const val HISTORY_LIMIT = 20
private const val HISTORY_SEPARATOR = '\u0001'

private const val KEY_CLEAR = "AC"
private const val KEY_PARENS = "( )"
private const val KEY_BACKSPACE = "\u232B" // ⌫
private const val KEY_EQUALS = "="
private const val KEY_DECIMAL = "."

private enum class Tone { Digit, Operator, Action, Equals, Clear }

private class KeySpec(val id: String, val tone: Tone, val descriptionRes: Int? = null)

private val keypad: List<List<KeySpec>> = listOf(
    listOf(
        KeySpec(KEY_CLEAR, Tone.Clear, R.string.key_clear),
        KeySpec(KEY_PARENS, Tone.Action, R.string.key_parens),
        KeySpec("%", Tone.Action, R.string.key_percent),
        KeySpec(CalcInput.DIVIDE.toString(), Tone.Operator, R.string.key_divide),
    ),
    listOf(
        KeySpec("7", Tone.Digit), KeySpec("8", Tone.Digit), KeySpec("9", Tone.Digit),
        KeySpec(CalcInput.TIMES.toString(), Tone.Operator, R.string.key_multiply),
    ),
    listOf(
        KeySpec("4", Tone.Digit), KeySpec("5", Tone.Digit), KeySpec("6", Tone.Digit),
        KeySpec(CalcInput.MINUS.toString(), Tone.Operator, R.string.key_minus),
    ),
    listOf(
        KeySpec("1", Tone.Digit), KeySpec("2", Tone.Digit), KeySpec("3", Tone.Digit),
        KeySpec("+", Tone.Operator, R.string.key_plus),
    ),
    listOf(
        KeySpec("0", Tone.Digit),
        KeySpec(KEY_DECIMAL, Tone.Digit, R.string.key_decimal),
        KeySpec(KEY_BACKSPACE, Tone.Action, R.string.key_backspace),
        KeySpec(KEY_EQUALS, Tone.Equals, R.string.key_equals),
    ),
)

private val extraKeys: List<KeySpec> = listOf(
    KeySpec(CalcInput.SQRT.toString(), Tone.Action, R.string.key_sqrt),
    KeySpec("^", Tone.Action, R.string.key_power),
)

@Composable
fun CalculatorScreen(
    screenProtection: Boolean,
    onScreenProtectionChange: (Boolean) -> Unit,
) {
    // Der gesamte Zustand lebt nur im Arbeitsspeicher. Es gibt keine Datei, keine Datenbank,
    // keine SharedPreferences – nach dem Beenden der App ist alles weg.
    var expression by rememberSaveable { mutableStateOf("") }
    var justEvaluated by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf<CalcException.Kind?>(null) }
    val history: SnapshotStateList<String> = rememberSaveable(
        saver = listSaver<SnapshotStateList<String>, String>(
            save = { it.toList() },
            restore = { it.toMutableStateList() },
        ),
    ) { mutableStateListOf<String>() }

    val decimalSeparator = remember { DecimalFormatSymbols.getInstance().decimalSeparator }
    val context = LocalContext.current

    val preview: String? = remember(expression, justEvaluated) {
        if (justEvaluated || expression.none { !it.isDigit() && it != '.' }) {
            null
        } else {
            try {
                CalcEngine.format(CalcEngine.evaluate(expression)).replace('-', CalcInput.MINUS)
            } catch (e: CalcException) {
                null
            }
        }
    }

    fun press(id: String) {
        error = null
        when (id) {
            KEY_CLEAR -> {
                expression = ""
                justEvaluated = false
            }

            KEY_BACKSPACE -> {
                expression = if (justEvaluated) "" else expression.dropLast(1)
                justEvaluated = false
            }

            KEY_EQUALS -> {
                if (expression.isNotEmpty()) {
                    try {
                        val result = CalcEngine.format(CalcEngine.evaluate(expression))
                            .replace('-', CalcInput.MINUS)
                        if (result != expression) {
                            history.add(expression + HISTORY_SEPARATOR + result)
                            while (history.size > HISTORY_LIMIT) history.removeAt(0)
                        }
                        expression = result
                        justEvaluated = true
                    } catch (e: CalcException) {
                        error = e.kind()
                    }
                }
            }

            else -> {
                val startsNew = id == KEY_PARENS || id == KEY_DECIMAL ||
                    id[0] == CalcInput.SQRT || id[0].isDigit()
                val base = if (justEvaluated && startsNew) "" else expression
                val key = if (id == KEY_PARENS) CalcInput.smartParen(base) else id[0]
                expression = CalcInput.append(base, key)
                justEvaluated = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        // Kopfzeile
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 8.dp),
            )
            Spacer(Modifier.weight(1f))
            if (history.isNotEmpty()) {
                TextButton(onClick = { history.clear() }) {
                    Text(stringResource(R.string.clear_history))
                }
            }
            val protectionLabel =
                stringResource(if (screenProtection) R.string.privacy_on else R.string.privacy_off)
            FilledTonalIconToggleButton(
                checked = screenProtection,
                onCheckedChange = onScreenProtectionChange,
            ) {
                Icon(
                    painter = painterResource(
                        if (screenProtection) R.drawable.ic_lock else R.drawable.ic_lock_open,
                    ),
                    contentDescription = protectionLabel,
                )
            }
        }

        // Anzeige: Verlauf, aktueller Ausdruck, Vorschau/Fehler
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.End,
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                reverseLayout = true,
                horizontalAlignment = Alignment.End,
            ) {
                items(history.asReversed()) { entry ->
                    val parts = entry.split(HISTORY_SEPARATOR)
                    if (parts.size == 2) {
                        Text(
                            text = localize(parts[0], decimalSeparator) + " = " +
                                localize(parts[1], decimalSeparator),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier
                                .clickable {
                                    expression = parts[1]
                                    justEvaluated = true
                                    error = null
                                }
                                .padding(vertical = 6.dp),
                        )
                    }
                }
            }

            ExpressionDisplay(
                text = localize(expression, decimalSeparator),
                emphasized = justEvaluated,
                onLongPress = { if (expression.isNotEmpty()) copySensitive(context, localize(expression, decimalSeparator)) },
            )

            val currentError = error
            Text(
                text = when {
                    currentError != null -> stringResource(errorText(currentError))
                    preview != null -> "= " + localize(preview, decimalSeparator)
                    else -> ""
                },
                style = MaterialTheme.typography.headlineSmall,
                color = if (currentError != null) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
            )
        }

        // Zusatztasten
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            extraKeys.forEach { spec ->
                CalcButton(
                    spec = spec,
                    label = spec.id,
                    compact = true,
                    onClick = { press(spec.id) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        // Haupttastenfeld
        Column(
            modifier = Modifier
                .weight(1.7f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            keypad.forEach { row ->
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { spec ->
                        CalcButton(
                            spec = spec,
                            label = if (spec.id == KEY_DECIMAL) decimalSeparator.toString() else spec.id,
                            compact = false,
                            onClick = { press(spec.id) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressionDisplay(text: String, emphasized: Boolean, onLongPress: () -> Unit) {
    val scrollState = rememberScrollState()
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    LaunchedEffect(text) { scrollState.scrollTo(scrollState.maxValue) }

    val targetSize = when {
        text.length <= 8 -> 72f
        text.length <= 12 -> 56f
        text.length <= 18 -> 42f
        else -> 34f
    }
    val fontSize by animateFloatAsState(
        targetValue = targetSize,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "fontSize",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) { detectTapGestures(onLongPress = { currentOnLongPress() }) },
        contentAlignment = Alignment.CenterEnd,
    ) {
        Row(modifier = Modifier.horizontalScroll(scrollState)) {
            Text(
                text = text.ifEmpty { "0" },
                style = MaterialTheme.typography.displayLarge,
                fontSize = fontSize.sp,
                lineHeight = (fontSize * 1.15f).sp,
                fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal,
                color = if (text.isEmpty()) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/**
 * Taste im Expressive-Stil: ruht als Pille/Kreis und "morpht" beim Drücken federnd
 * zu einem abgerundeten Quadrat.
 */
@Composable
private fun CalcButton(
    spec: KeySpec,
    label: String,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val cornerPercent by animateFloatAsState(
        targetValue = if (pressed) 22f else 50f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "corner",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "scale",
    )

    val colors = MaterialTheme.colorScheme
    val (container: Color, content: Color) = when (spec.tone) {
        Tone.Digit -> colors.surfaceContainerHighest to colors.onSurface
        Tone.Operator -> colors.tertiaryContainer to colors.onTertiaryContainer
        Tone.Action -> colors.secondaryContainer to colors.onSecondaryContainer
        Tone.Equals -> colors.primary to colors.onPrimary
        Tone.Clear -> colors.errorContainer to colors.onErrorContainer
    }

    val description: String? = spec.descriptionRes?.let { stringResource(it) }

    Surface(
        onClick = {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            onClick()
        },
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics { if (description != null) contentDescription = description },
        shape = RoundedCornerShape(percent = cornerPercent.roundToInt().coerceIn(0, 50)),
        color = container,
        contentColor = content,
        interactionSource = interactionSource,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = if (compact) {
                    MaterialTheme.typography.titleLarge
                } else {
                    MaterialTheme.typography.headlineMedium
                },
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

private fun localize(text: String, decimalSeparator: Char): String =
    if (decimalSeparator == '.') text else text.replace('.', decimalSeparator)

private fun errorText(kind: CalcException.Kind): Int = when (kind) {
    CalcException.Kind.SYNTAX -> R.string.err_syntax
    CalcException.Kind.DIV_BY_ZERO -> R.string.err_div_zero
    CalcException.Kind.DOMAIN -> R.string.err_domain
    CalcException.Kind.OVERFLOW -> R.string.err_overflow
    CalcException.Kind.TOO_LONG -> R.string.err_too_long
}

/**
 * Kopiert in die Zwischenablage und markiert den Inhalt als sensibel, damit ihn die
 * System-Vorschau und Tastatur-Apps nicht im Klartext anzeigen.
 */
private fun copySensitive(context: Context, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    val clip = ClipData.newPlainText("", text)
    clip.description.extras = PersistableBundle().apply {
        putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
    }
    clipboard.setPrimaryClip(clip)
}
