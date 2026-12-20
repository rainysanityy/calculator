@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.rainysanityy.rechner.ui

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import io.github.rainysanityy.rechner.Settings
import io.github.rainysanityy.rechner.engine.CalcEngine
import io.github.rainysanityy.rechner.engine.CalcException
import io.github.rainysanityy.rechner.engine.DisplayFormat
import java.text.DecimalFormatSymbols
import kotlin.math.roundToInt

private const val HISTORY_LIMIT = 20
private const val HISTORY_SEPARATOR = '\u0001'

private const val KEY_CLEAR = "AC"
private const val KEY_PARENS = "( )"
private const val KEY_BACKSPACE = "\u232B" // ⌫
private const val KEY_EQUALS = "="
private const val KEY_DECIMAL = "."
private const val KEY_SQUARE = "x\u00B2" // x²
private const val KEY_MORE = "fx"
private const val KEY_ANGLE = "angle"
private const val KEY_OPEN = "("
private const val KEY_CLOSE = ")"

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
    KeySpec(KEY_SQUARE, Tone.Action, R.string.key_square),
    KeySpec("^", Tone.Action, R.string.key_power),
    KeySpec("!", Tone.Action, R.string.key_factorial),
    KeySpec(KEY_MORE, Tone.Operator, R.string.key_more),
)

private val scientificKeys: List<List<KeySpec>> = listOf(
    listOf(
        KeySpec("sin", Tone.Action, R.string.key_sin),
        KeySpec("cos", Tone.Action, R.string.key_cos),
        KeySpec("tan", Tone.Action, R.string.key_tan),
        KeySpec("ln", Tone.Action, R.string.key_ln),
        KeySpec("log", Tone.Action, R.string.key_log),
    ),
    listOf(
        KeySpec(CalcInput.PI.toString(), Tone.Action, R.string.key_pi),
        KeySpec(CalcInput.EULER.toString(), Tone.Action, R.string.key_euler),
        KeySpec(KEY_OPEN, Tone.Action, R.string.key_open_paren),
        KeySpec(KEY_CLOSE, Tone.Action, R.string.key_close_paren),
        KeySpec(KEY_ANGLE, Tone.Operator, R.string.key_angle),
    ),
)

@Composable
fun CalculatorScreen(
    settings: Settings,
    clearSignal: Int,
    onSettingsChange: (Settings) -> Unit,
    onOpenSettings: () -> Unit,
) {
    // Ausdruck und Verlauf leben nur im Arbeitsspeicher und werden nie auf den Datenträger
    // geschrieben – nach dem Beenden der App ist alles weg.
    var expression by rememberSaveable { mutableStateOf("") }
    var justEvaluated by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf<CalcException.Kind?>(null) }
    val history: SnapshotStateList<String> = rememberSaveable(
        saver = listSaver<SnapshotStateList<String>, String>(
            save = { it.toList() },
            restore = { it.toMutableStateList() },
        ),
    ) { mutableStateListOf<String>() }

    var scientific by rememberSaveable { mutableStateOf(false) }
    var handledClearSignal by rememberSaveable { mutableIntStateOf(clearSignal) }

    val symbols = remember { DecimalFormatSymbols.getInstance() }
    val decimalSeparator = symbols.decimalSeparator
    val groupingSeparator = symbols.groupingSeparator
    val context = LocalContext.current

    fun display(text: String): String =
        DisplayFormat.localize(text, decimalSeparator, groupingSeparator, settings.grouping)

    // "Beim Verlassen löschen": Die Activity meldet, dass die App im Hintergrund war.
    LaunchedEffect(clearSignal) {
        if (handledClearSignal != clearSignal) {
            expression = ""
            justEvaluated = false
            error = null
            history.clear()
            handledClearSignal = clearSignal
        }
    }
    LaunchedEffect(settings.keepHistory) {
        if (!settings.keepHistory) history.clear()
    }

    val preview: String? = remember(expression, justEvaluated, settings.degrees) {
        if (justEvaluated || expression.none { !it.isDigit() && it != '.' && it != 'E' }) {
            null
        } else {
            try {
                CalcEngine.format(CalcEngine.evaluate(expression, settings.degrees))
                    .replace('-', CalcInput.MINUS)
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
                expression = if (justEvaluated) "" else CalcInput.backspace(expression)
                justEvaluated = false
            }

            KEY_EQUALS -> {
                if (expression.isNotEmpty()) {
                    try {
                        val result = CalcEngine.format(CalcEngine.evaluate(expression, settings.degrees))
                            .replace('-', CalcInput.MINUS)
                        if (result != expression && settings.keepHistory) {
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

            KEY_MORE -> scientific = !scientific

            KEY_ANGLE -> onSettingsChange(settings.copy(degrees = !settings.degrees))

            else -> {
                val isFunction = id in CalcInput.FUNCTIONS
                val first = id[0]
                val startsNew = isFunction || id == KEY_PARENS || id == KEY_OPEN || id == KEY_DECIMAL ||
                    first == CalcInput.SQRT || first == CalcInput.PI || first == CalcInput.EULER ||
                    first.isDigit()
                val base = if (justEvaluated && startsNew) "" else expression
                expression = when {
                    isFunction -> CalcInput.appendFunction(base, id)
                    id == KEY_SQUARE -> {
                        val withPower = CalcInput.append(base, '^')
                        if (withPower != base && withPower.endsWith('^')) withPower + "2" else base
                    }
                    id == KEY_PARENS -> CalcInput.append(base, CalcInput.smartParen(base))
                    else -> CalcInput.append(base, first)
                }
                justEvaluated = false
            }
        }
    }

    fun labelFor(spec: KeySpec): String = when (spec.id) {
        KEY_DECIMAL -> decimalSeparator.toString()
        KEY_ANGLE -> if (settings.degrees) "DEG" else "RAD"
        else -> spec.id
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
            FilledTonalIconButton(onClick = onOpenSettings) {
                Icon(
                    painter = painterResource(R.drawable.ic_tune),
                    contentDescription = stringResource(R.string.settings),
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
                            text = display(parts[0]) + " = " + display(parts[1]),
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
                text = display(expression),
                emphasized = justEvaluated,
                onLongPress = {
                    if (expression.isNotEmpty()) {
                        // Ohne Tausenderpunkte kopieren, damit der Wert überall wieder einfügbar ist.
                        copySensitive(
                            context,
                            DisplayFormat.localize(expression, decimalSeparator, groupingSeparator, false),
                        )
                    }
                },
            )

            val currentError = error
            Text(
                text = when {
                    currentError != null -> stringResource(errorText(currentError))
                    preview != null -> "= " + display(preview)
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

        // Zusatztasten; die wissenschaftlichen Reihen klappen über "fx" auf
        AnimatedVisibility(visible = scientific) {
            Column {
                scientificKeys.forEach { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { spec ->
                            CalcButton(
                                spec = spec,
                                label = labelFor(spec),
                                compact = true,
                                haptics = settings.haptics,
                                onClick = { press(spec.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            extraKeys.forEach { spec ->
                CalcButton(
                    spec = spec,
                    label = labelFor(spec),
                    compact = true,
                    haptics = settings.haptics,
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
                            label = labelFor(spec),
                            compact = false,
                            haptics = settings.haptics,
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
    haptics: Boolean,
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
            if (haptics) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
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
                    MaterialTheme.typography.titleMedium
                } else {
                    MaterialTheme.typography.headlineMedium
                },
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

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
