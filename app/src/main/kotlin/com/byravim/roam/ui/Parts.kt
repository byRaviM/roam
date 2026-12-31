package com.byravim.roam.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val MaxWidth = 600.dp

@Composable
fun Flag(flag: String, size: TextUnit, modifier: Modifier = Modifier) =
    Text(flag, modifier.clearAndSetSemantics { }, fontSize = size, lineHeight = size * 1.2f, color = Color.Black)

/** An uncollected flag, printed faintly in grey. */
fun Modifier.ghosted() = drawWithContent {
    val grey = Paint().apply {
        colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        alpha = .38f
    }
    drawIntoCanvas { canvas ->
        canvas.saveLayer(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height), grey)
        drawContent()
        canvas.restore()
    }
}

@Composable
fun SolidButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) =
    Pill(text, onClick, modifier, icon, enabled, if (enabled) Pass.Ink else Pass.Empty, Color.White, null)

@Composable
fun LineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, color: Color = Pass.Ink) =
    Pill(text, onClick, modifier, icon, true, Color.White, color, color)

@Composable
private fun Pill(
    text: String, onClick: () -> Unit, modifier: Modifier, icon: ImageVector?, enabled: Boolean, fill: Color, ink: Color, edge: Color?,
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(fill)
            .then(if (edge != null) Modifier.border(1.5.dp, edge, shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, null, tint = ink)
        Text(text, style = Strong, color = ink, textAlign = TextAlign.Center)
    }
}

@Composable
fun TextLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Pass.Ink) {
    Box(
        modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 4.dp),
        contentAlignment = Alignment.CenterStart,
    ) { Text(text, style = Small.copy(fontWeight = FontWeight.SemiBold, color = color, textDecoration = TextDecoration.Underline)) }
}

@Composable
fun RoundButton(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, bare: Boolean = false) {
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .then(if (bare) Modifier else Modifier.background(Color.White).border(1.5.dp, Pass.Ink, CircleShape))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Pass.Ink) }
}

/** A heading with its count at the far end. */
@Composable
fun HeadingRow(title: String, modifier: Modifier = Modifier, end: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f).semantics { heading() }, style = Heading)
        end()
    }
}

@Composable
fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, focus: FocusRequester? = null) {
    val manager = LocalFocusManager.current
    val shape = RoundedCornerShape(12.dp)
    BasicTextField(
        value, onChange,
        modifier
            .fillMaxWidth()
            .then(if (focus != null) Modifier.focusRequester(focus) else Modifier)
            .semantics { contentDescription = "Search countries" },
        singleLine = true,
        textStyle = Body,
        cursorBrush = SolidColor(Pass.Red),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { manager.clearFocus() }),
        decorationBox = { field ->
            Row(
                Modifier.heightIn(min = 48.dp).background(Color.White, shape).border(1.5.dp, Pass.Ink, shape).padding(start = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Search, null, tint = Pass.Ink)
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text("Search countries", style = Body, color = Pass.Soft)
                    field()
                }
                if (value.isNotEmpty()) RoundButton(Icons.Close, "Clear search", { onChange("") }, bare = true)
                else Box(Modifier.size(14.dp))
            }
        },
    )
}

/** The dashed ring that a plan carries until it is stamped. */
@Composable
fun CountdownRing(big: String, small: String, ink: Color, modifier: Modifier = Modifier) {
    EmptyStamp(StampShape.Round, ink, modifier.rotate(-6f)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val size = when (big.length) { in 0..2 -> 40; 3 -> 34; 4 -> 28; 5 -> 24; else -> 17 }
            Text(big, style = Title.copy(fontSize = size.sp, lineHeight = size.sp, color = ink))
            if (small.isNotEmpty()) {
                Text(
                    small, Modifier.widthIn(max = 72.dp),
                    style = Small.copy(fontSize = 14.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, color = ink),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun CountryRow(flag: String, name: String, detail: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Button, onClick = onClick).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Flag(flag, 30.sp)
        Column(Modifier.weight(1f)) {
            Text(name, style = Strong, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (detail.isNotEmpty()) Text(detail, style = Small)
        }
    }
}
