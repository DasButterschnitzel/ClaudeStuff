@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package dev.tmp.handback.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selectableGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tmp.handback.R
import dev.tmp.handback.domain.model.Item
import dev.tmp.handback.domain.model.ItemKind
import dev.tmp.handback.ui.theme.Brand
import dev.tmp.handback.ui.theme.LocalDimens
import dev.tmp.handback.ui.theme.LocalStatus

/**
 * Text colour on a status fill: ink on light fills (the yellow marker, and the lighter done/missing tones of the dark
 * theme), white on dark fills. Found by the contrast check: white on the dark theme's missing tone was 2.1:1.
 */
fun onStatus(fill: Color): Color = if (fill.luminance() > 0.3f) Brand.Ink else Color.White

/** The item number as a small marker, matching the photo markers. */
@Composable
fun NumberBadge(item: Item, modifier: Modifier = Modifier) {
    val st = LocalStatus.current
    val state = item.counts.pinState()
    val bg = when (state) { PinState.OPEN -> st.marker; PinState.DONE -> st.done; PinState.BLOCKED -> st.missing }
    val fg = onStatus(bg)
    Box(
        modifier.sizeIn(minWidth = 36.dp, minHeight = 36.dp).background(bg, if (state == PinState.BLOCKED) RoundedCornerShape(6.dp) else CircleShape)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(if (item.kind == ItemKind.TASK && state == PinState.DONE) "✓" else item.number.toString(), color = fg,
            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

/** The prominent unresolved number ("4 left"). */
@Composable
fun BigLeft(left: Int, modifier: Modifier = Modifier, caption: String? = null) {
    val text = if (left == 0) stringResource(R.string.restore_all_back) else pluralStringResource(R.plurals.left_count, left, left)
    Column(modifier.semantics(mergeDescendants = true) { heading() }) {
        if (left > 0) {
            // The big number uses the same digits as the sentence it was cut from (Latin, Arabic-Indic, Bengali...).
            val (number, rest) = splitCount(text, left, LocalConfiguration.current.locales[0])
            Row(verticalAlignment = Alignment.Bottom) {
                Text(number, style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = text })
                Spacer(Modifier.width(10.dp))
                Text(rest, style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(bottom = 8.dp).clearAndSetSemantics { })
            }
            caption?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            Text(text, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = modifier.padding(top = 20.dp, bottom = 8.dp).semantics { heading() })
}

/** Quantity input with large – / + buttons and a numeric field; never accepts zero or negatives. */
@Composable
fun QuantityField(value: Int, onChange: (Int) -> Unit, label: String, min: Int = 1, max: Int = 9999, modifier: Modifier = Modifier) {
    val dimens = LocalDimens.current
    var text by rememberSaveable(value) { mutableStateOf(value.toString()) }
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(onClick = { if (value > min) onChange(value - 1) }, enabled = value > min, modifier = Modifier.size(dimens.touch)) {
                Text("−", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { contentDescription = "" })
            }
            OutlinedTextField(
                value = text,
                onValueChange = { s ->
                    val digits = s.filter { it.isDigit() }.take(4)
                    text = digits
                    digits.toIntOrNull()?.let { if (it in min..max) onChange(it) }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = MaterialTheme.typography.titleLarge.copy(textAlign = TextAlign.Center),
                modifier = Modifier.width(110.dp).padding(horizontal = 10.dp).semantics { contentDescription = label },
            )
            FilledTonalIconButton(onClick = { if (value < max) onChange(value + 1) }, enabled = value < max, modifier = Modifier.size(dimens.touch)) {
                Text("+", style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}

@Composable
fun ConfirmDialog(title: String, body: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit, destructive: Boolean = false) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            TextButton(onClick = { onConfirm(); onDismiss() }) {
                Text(confirm, color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
fun TextDialog(
    title: String, label: String, initial: String = "", hint: String = "", confirm: String = stringResource(R.string.action_save),
    allowBlank: Boolean = false, extra: (@Composable () -> Unit)? = null, onConfirm: (String) -> Unit, onDismiss: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(text, { text = it.take(200) }, label = { Text(label) }, placeholder = { if (hint.isNotEmpty()) Text(hint) },
                    modifier = Modifier.fillMaxWidth())
                extra?.invoke()
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text.trim()); onDismiss() }, enabled = allowBlank || text.isNotBlank()) { Text(confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
fun CheckRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked, onChange)
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun Banner(text: String, modifier: Modifier = Modifier, warn: Boolean = false) {
    Surface(
        color = if (warn) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.medium, modifier = modifier.fillMaxWidth(),
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp),
            color = if (warn) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

/** Card-like panel with the warm off-white style. */
@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = modifier.fillMaxWidth()) {
        Box(Modifier.padding(16.dp)) { content() }
    }
}

/**
 * Small original line illustrations for help and empty states, drawn in code (no bitmap assets):
 * 0 photo with markers, 1 box with arrow, 2 tray with tokens, 3 split before/after, 4 checklist page, 5 template card.
 */
@Composable
fun Illustration(kind: Int, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    val marker = Brand.Marker
    val soft = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier.widthIn(max = 220.dp).height(110.dp).fillMaxWidth().semantics { contentDescription = "" }) {
        val w = size.width; val h = size.height
        val s = Stroke(width = 3.dp.toPx())
        fun frame() = drawRoundRect(ink, Offset(w * 0.08f, h * 0.08f), Size(w * 0.84f, h * 0.84f), androidx.compose.ui.geometry.CornerRadius(14f), style = s)
        when (kind) {
            0 -> {
                frame()
                drawLine(soft, Offset(w * 0.08f, h * 0.7f), Offset(w * 0.92f, h * 0.7f), 3.dp.toPx())
                listOf(0.3f to 0.55f, 0.5f to 0.5f, 0.72f to 0.58f).forEachIndexed { i, (x, y) ->
                    drawCircle(ink, 13.dp.toPx(), Offset(w * x, h * y)); drawCircle(marker, 11.dp.toPx(), Offset(w * x, h * y))
                }
            }
            1 -> {
                drawRect(ink, Offset(w * 0.55f, h * 0.35f), Size(w * 0.32f, h * 0.5f), style = s)
                drawLine(ink, Offset(w * 0.55f, h * 0.5f), Offset(w * 0.87f, h * 0.5f), 3.dp.toPx())
                drawCircle(marker, 14.dp.toPx(), Offset(w * 0.22f, h * 0.5f))
                val p = Path().apply { moveTo(w * 0.32f, h * 0.5f); lineTo(w * 0.48f, h * 0.5f); moveTo(w * 0.44f, h * 0.42f); lineTo(w * 0.48f, h * 0.5f); lineTo(w * 0.44f, h * 0.58f) }
                drawPath(p, ink, style = s)
            }
            2 -> {
                drawRoundRect(soft, Offset(w * 0.1f, h * 0.62f), Size(w * 0.8f, h * 0.22f), androidx.compose.ui.geometry.CornerRadius(12f))
                for (i in 0 until 3) for (j in 0..i) drawCircle(marker, 10.dp.toPx(), Offset(w * (0.25f + i * 0.25f), h * (0.55f - j * 0.16f)))
                drawCircle(Brand.Done, 10.dp.toPx(), Offset(w * 0.8f, h * 0.72f))
            }
            3 -> {
                drawRect(ink, Offset(w * 0.08f, h * 0.15f), Size(w * 0.84f, h * 0.7f), style = s)
                drawRect(soft, Offset(w * 0.5f, h * 0.15f), Size(w * 0.42f, h * 0.7f))
                drawLine(marker, Offset(w * 0.5f, h * 0.08f), Offset(w * 0.5f, h * 0.92f), 5.dp.toPx())
            }
            4 -> {
                drawRect(ink, Offset(w * 0.3f, h * 0.06f), Size(w * 0.4f, h * 0.88f), style = s)
                for (i in 0 until 4) {
                    val y = h * (0.22f + i * 0.18f)
                    drawRect(ink, Offset(w * 0.36f, y - 6.dp.toPx()), Size(12.dp.toPx(), 12.dp.toPx()), style = Stroke(2.dp.toPx()))
                    drawLine(soft, Offset(w * 0.36f + 18.dp.toPx(), y), Offset(w * 0.64f, y), 3.dp.toPx())
                }
            }
            else -> {
                drawRoundRect(ink, Offset(w * 0.2f, h * 0.12f), Size(w * 0.6f, h * 0.76f), androidx.compose.ui.geometry.CornerRadius(14f), style = s)
                drawCircle(marker, 12.dp.toPx(), Offset(w * 0.38f, h * 0.4f)); drawCircle(marker, 12.dp.toPx(), Offset(w * 0.62f, h * 0.4f))
                drawLine(soft, Offset(w * 0.3f, h * 0.7f), Offset(w * 0.7f, h * 0.7f), 4.dp.toPx())
            }
        }
    }
}

@Composable
fun Gap(h: Int = 12) = Spacer(Modifier.height(h.dp))

@Composable
fun RowGap(w: Int = 12) = Spacer(Modifier.width(w.dp))

@Composable
fun VArrange(content: @Composable () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }

/**
 * Navigation label. Tries, at each size from the theme size down to 9 sp: one line; then two lines broken only
 * between words (any break is fine in scripts written without spaces). Only a label that fits neither way at the
 * minimum size ends in an ellipsis. The sp sizes follow the user's font scale, and TalkBack reads the full text.
 */
@Composable
fun NavLabel(text: String) {
    val style = androidx.compose.material3.LocalTextStyle.current
    androidx.compose.foundation.layout.BoxWithConstraints {
        val measurer = androidx.compose.ui.text.rememberTextMeasurer()
        val max = constraints.maxWidth
        val bounded = constraints.hasBoundedWidth
        val fit = remember(text, style, max) {
            fitLabel(text, style, bounded, max.toFloat()) { st, lines ->
                measurer.measure(text, st, maxLines = lines, softWrap = lines > 1, constraints = androidx.compose.ui.unit.Constraints(maxWidth = max))
            }
        }
        Text(
            text, style = fit.style, maxLines = fit.lines, softWrap = fit.lines > 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

/** Result of [fitLabel]: the style to draw with and how many lines it may take. */
data class LabelFit(val style: androidx.compose.ui.text.TextStyle, val lines: Int, val fits: Boolean)

private val NO_SPACE_SCRIPTS = setOf(
    Character.UnicodeScript.HAN, Character.UnicodeScript.HIRAGANA, Character.UnicodeScript.KATAKANA, Character.UnicodeScript.THAI,
    Character.UnicodeScript.LAO, Character.UnicodeScript.KHMER, Character.UnicodeScript.MYANMAR, Character.UnicodeScript.TIBETAN,
)

/** True when every line of [r] except the last ends at a space, a hyphen or a slash (or the script needs no spaces). */
fun breaksBetweenWords(text: String, r: androidx.compose.ui.text.TextLayoutResult): Boolean {
    if (text.any { it.isLetter() && Character.UnicodeScript.of(it.code) in NO_SPACE_SCRIPTS }) return true
    return (0 until r.lineCount - 1).all { i ->
        val end = r.getLineEnd(i)
        end > 0 && (text[end - 1].isWhitespace() || text[end - 1] == '-' || text[end - 1] == '/' || (end < text.length && text[end].isWhitespace()))
    }
}

/** True when no line of [r] is wider than [maxPx] and no text was cut by maxLines. */
fun linesFit(r: androidx.compose.ui.text.TextLayoutResult, maxPx: Float): Boolean =
    !r.didOverflowHeight && (0 until r.lineCount).all { r.getLineRight(it) - r.getLineLeft(it) <= maxPx + 0.5f }

fun fitLabel(
    text: String, base: androidx.compose.ui.text.TextStyle, bounded: Boolean, maxPx: Float, minSp: Float = 9f,
    measure: (androidx.compose.ui.text.TextStyle, Int) -> androidx.compose.ui.text.TextLayoutResult,
): LabelFit {
    if (!bounded) return LabelFit(base, 1, true)
    var size = base.fontSize.value
    while (true) {
        val st = if (size < base.fontSize.value) base.copy(fontSize = size.sp, lineHeight = (size * 1.3f).sp) else base
        if (linesFit(measure(st, 1), maxPx)) return LabelFit(st, 1, true)
        val two = measure(st, 2)
        if (linesFit(two, maxPx) && breaksBetweenWords(text, two)) return LabelFit(st, 2, true)
        if (size - 0.5f < minSp) return LabelFit(st, 1, false) // never break inside a word: one line with an ellipsis
        size -= 0.5f
    }
}

/** One option of [ChoiceRow]. */
data class Choice(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector? = null, val enabled: Boolean = true)

/**
 * Single choice between a few options. A segmented row normally; at large font scales the options become
 * chips that wrap onto further lines, so no label is ever broken inside a word.
 */
@Composable
fun ChoiceRow(choices: List<Choice>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, fill: Boolean = false) {
    val large = androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.3f
    androidx.compose.foundation.layout.BoxWithConstraints(modifier) {
        val measurer = androidx.compose.ui.text.rememberTextMeasurer()
        val style = MaterialTheme.typography.labelLarge
        val density = androidx.compose.ui.platform.LocalDensity.current
        val bounded = constraints.hasBoundedWidth
        val maxPx = constraints.maxWidth
        // A segment holds its label beside a check/icon (18 dp + 8 dp gap) inside 12 dp padding on each side.
        val segmentsFit = remember(choices, style, maxPx, bounded) {
            !bounded || choices.all { c ->
                val avail = with(density) { (maxPx / choices.size).toFloat() - 50.dp.toPx() }
                avail > 0 && measurer.measure(c.label, style, maxLines = 2, constraints = androidx.compose.ui.unit.Constraints(maxWidth = avail.toInt().coerceAtLeast(1)))
                    .let { r -> linesFit(r, avail) && breaksBetweenWords(c.label, r) }
            }
        }
        ChoiceRowContent(choices, selected, onSelect, chips = large || !segmentsFit, fill = fill)
    }
}

@Composable
private fun ChoiceRowContent(choices: List<Choice>, selected: Int, onSelect: (Int) -> Unit, chips: Boolean, fill: Boolean) {
    val modifier = Modifier
    if (chips) {
        androidx.compose.foundation.layout.FlowRow(
            modifier.semantics { selectableGroup() },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            choices.forEachIndexed { i, c ->
                androidx.compose.material3.FilterChip(
                    selected = i == selected,
                    onClick = { onSelect(i) },
                    enabled = c.enabled,
                    label = { Text(c.label) },
                    leadingIcon = c.icon?.let { ic -> { androidx.compose.material3.Icon(ic, null) } },
                    modifier = Modifier.semantics { role = androidx.compose.ui.semantics.Role.RadioButton },
                )
            }
        }
    } else {
        androidx.compose.material3.SingleChoiceSegmentedButtonRow(if (fill) modifier.fillMaxWidth() else modifier) {
            choices.forEachIndexed { i, c ->
                SegmentedButton(
                    selected = i == selected,
                    onClick = { onSelect(i) },
                    shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(i, choices.size),
                    enabled = c.enabled,
                    icon = { if (c.icon != null) androidx.compose.material3.Icon(c.icon, null) else androidx.compose.material3.SegmentedButtonDefaults.Icon(i == selected) },
                ) { Text(c.label) }
            }
        }
    }
}
