package io.github.khys.uikit

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 影なしフラットな共通UI。
 *
 * 土台（背景・カード・文字・枠・影なし・insets）は共通にし、
 * 主ボタン・選択状態・タイトル横の印だけアプリ色（accent）を使う。
 * 明暗は役割別パレットで差し替える。dynamic color は使わない。
 */
enum class FlatThemeMode { System, Light, Dark }

data class FlatPalette(
    val background: Color,
    val surface: Color,
    val secondaryFill: Color,
    val text: Color,
    val muted: Color,
    val border: Color,
    val secondaryButtonText: Color,
    val error: Color,
    val warning: Color,
    val onWarning: Color,
    val progressTrack: Color,
    val dark: Boolean,
)

object FlatPalettes {
    val Light = FlatPalette(
        background = Color(0xFFF7F8FA),
        surface = Color.White,
        secondaryFill = Color(0xFFF2F4F6),
        text = Color(0xFF212529),
        muted = Color(0xFF757575),
        border = Color(0xFFDCE0E4),
        secondaryButtonText = Color(0xFF232F3E),
        error = Color(0xFFC62828),
        warning = Color(0xFFFF8F00),
        onWarning = Color.White,
        progressTrack = Color(0xFFE0E6E8),
        dark = false,
    )
    val Dark = FlatPalette(
        background = Color(0xFF121417),
        surface = Color(0xFF1C1F24),
        secondaryFill = Color(0xFF262B32),
        text = Color(0xFFF2F4F6),
        muted = Color(0xFFADB5BD),
        border = Color(0xFF3A414A),
        secondaryButtonText = Color(0xFFDCE3EA),
        error = Color(0xFFFF8A80),
        warning = Color(0xFFB26A00),
        onWarning = Color.White,
        progressTrack = Color(0xFF343B44),
        dark = true,
    )
    /** 書類棚のような暖色の土台を保つための明パレット。 */
    val CreamLight = Light.copy(
        background = Color(0xFFF7F3EC),
        secondaryFill = Color(0xFFF2EEE4),
        text = Color(0xFF26221C),
        muted = Color(0xFF6E675C),
        border = Color(0xFFDCD6C9),
        progressTrack = Color(0xFFE8E2D4),
    )
}

object FlatColors {
    val Navy = Color(0xFF232F3E)
}

private val LocalFlatPalette = staticCompositionLocalOf { FlatPalettes.Light }
private val LocalFlatAccent = staticCompositionLocalOf { FlatColors.Navy }

@Composable fun flatPalette(): FlatPalette = LocalFlatPalette.current
@Composable fun flatAccent(): Color = LocalFlatAccent.current

private fun flatColorScheme(accent: Color, p: FlatPalette) =
    if (p.dark) darkColorScheme(
        primary = accent, onPrimary = flatOnAccent(accent),
        primaryContainer = p.secondaryFill, onPrimaryContainer = accent,
        secondary = accent, onSecondary = flatOnAccent(accent),
        secondaryContainer = p.secondaryFill, onSecondaryContainer = accent,
        background = p.background, onBackground = p.text,
        surface = p.surface, onSurface = p.text,
        surfaceVariant = p.secondaryFill, onSurfaceVariant = p.muted,
        surfaceContainerLowest = p.surface, surfaceContainerLow = p.surface,
        surfaceContainer = p.surface, surfaceContainerHigh = p.surface,
        surfaceContainerHighest = p.secondaryFill,
        outline = p.border, outlineVariant = p.border, error = p.error,
    ) else lightColorScheme(
        primary = accent, onPrimary = flatOnAccent(accent),
        primaryContainer = p.secondaryFill, onPrimaryContainer = accent,
        secondary = accent, onSecondary = flatOnAccent(accent),
        secondaryContainer = p.secondaryFill, onSecondaryContainer = accent,
        background = p.background, onBackground = p.text,
        surface = p.surface, onSurface = p.text,
        surfaceVariant = p.secondaryFill, onSurfaceVariant = p.muted,
        surfaceContainerLowest = p.surface, surfaceContainerLow = p.surface,
        surfaceContainer = p.surface, surfaceContainerHigh = p.surface,
        surfaceContainerHighest = p.secondaryFill,
        outline = p.border, outlineVariant = p.border, error = p.error,
    )

private val FlatTypography = Typography(
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.sp),
)

/**
 * @param accent アプリ色。省略時は紺。
 * @param accentDark 暗テーマ用のアプリ色。省略時は accent を白へ寄せて沈みを防ぐ。
 * @param mode 明暗の選び方。選択の保存はアプリ側で行い、ここへ渡す。
 */
@Composable
fun FlatTheme(
    accent: Color = FlatColors.Navy,
    accentDark: Color? = null,
    mode: FlatThemeMode = FlatThemeMode.System,
    lightPalette: FlatPalette = FlatPalettes.Light,
    darkPalette: FlatPalette = FlatPalettes.Dark,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        FlatThemeMode.System -> isSystemInDarkTheme()
        FlatThemeMode.Light -> false
        FlatThemeMode.Dark -> true
    }
    val palette = if (dark) darkPalette else lightPalette
    val effectiveAccent = if (dark) (accentDark ?: lerp(accent, Color.White, 0.35f)) else accent
    // ステータスバー/ナビゲーションバーも明暗に合わせる（styles.xml の
    // 明色固定のままだと暗テーマで上下だけ白く浮く）。
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window
            if (window != null) {
                window.statusBarColor = palette.surface.toArgb()
                window.navigationBarColor = palette.background.toArgb()
                var flags = window.decorView.systemUiVisibility
                flags = if (dark) {
                    flags and android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()
                } else {
                    flags or android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                }
                if (android.os.Build.VERSION.SDK_INT >= 26) {
                    flags = if (dark) {
                        flags and android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR.inv()
                    } else {
                        flags or android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
                    }
                }
                window.decorView.systemUiVisibility = flags
            }
        }
    }
    CompositionLocalProvider(
        LocalFlatPalette provides palette,
        LocalFlatAccent provides effectiveAccent,
    ) {
        MaterialTheme(
            colorScheme = flatColorScheme(effectiveAccent, palette),
            typography = FlatTypography,
            content = content,
        )
    }
}

val FlatCardShape = RoundedCornerShape(11.dp)
val FlatButtonShape = RoundedCornerShape(9.dp)

@Composable
fun FlatScreen(
    scrollable: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = flatPalette()
    var modifier = Modifier.fillMaxSize().background(p.background).safeDrawingPadding()
    if (scrollable) modifier = modifier.verticalScroll(rememberScrollState())
    Column(modifier = modifier.padding(contentPadding), content = content)
}

@Composable
fun FlatCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = flatPalette()
    val colors = CardDefaults.cardColors(containerColor = p.surface)
    val border = BorderStroke(1.dp, p.border)
    val elevation = CardDefaults.cardElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp)
    val inner: @Composable ColumnScope.() -> Unit = {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), content = content)
    }
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = FlatCardShape,
            colors = colors, border = border, elevation = elevation, content = inner)
    } else {
        Card(modifier = modifier.fillMaxWidth(), shape = FlatCardShape,
            colors = colors, border = border, elevation = elevation, content = inner)
    }
}

@Composable
fun FlatButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val p = flatPalette()
    val accent = flatAccent()
    Button(
        onClick = onClick, enabled = enabled,
        modifier = modifier.fillMaxWidth().padding(vertical = 6.dp).heightIn(min = 48.dp),
        shape = FlatButtonShape,
        colors = ButtonDefaults.buttonColors(
            // 暗テーマでは accent が白へ寄って明るくなるため、文字色は
            // 白固定にせずコントラストの高い方を選ぶ（チップと同じ）。
            containerColor = accent, contentColor = flatOnAccent(accent),
            disabledContainerColor = p.secondaryFill, disabledContentColor = p.muted,
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
    ) { Text(label, fontSize = 15.sp, textAlign = TextAlign.Center) }
}

@Composable
fun FlatOutlinedButton(
    label: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    fillWidth: Boolean = true, enabled: Boolean = true, danger: Boolean = false,
) {
    val p = flatPalette()
    OutlinedButton(
        onClick = onClick, enabled = enabled,
        modifier = modifier.then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .padding(vertical = 6.dp).heightIn(min = 48.dp),
        shape = FlatButtonShape,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = p.secondaryFill,
            contentColor = if (danger) p.error else p.secondaryButtonText,
            disabledContainerColor = p.secondaryFill, disabledContentColor = p.muted,
        ),
        border = BorderStroke(1.dp, p.border),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
    ) { Text(label, fontSize = 15.sp, textAlign = TextAlign.Center) }
}

@Composable fun SectionTitle(text: String) =
    Text(text, style = MaterialTheme.typography.titleMedium, color = flatPalette().text)

@Composable fun NoteText(text: String, modifier: Modifier = Modifier) =
    Text(text, style = MaterialTheme.typography.bodySmall, color = flatPalette().muted,
        lineHeight = 17.sp, modifier = modifier)

@Composable fun BodyText(text: String, modifier: Modifier = Modifier) =
    Text(text, style = MaterialTheme.typography.bodyMedium, color = flatPalette().text,
        lineHeight = 20.sp, modifier = modifier)

@Composable fun MutedText(text: String, modifier: Modifier = Modifier) =
    Text(text, fontSize = 13.sp, color = flatPalette().muted, lineHeight = 18.sp, modifier = modifier)

@Composable fun VerticalSpace(heightDp: Int) = Spacer(Modifier.height(heightDp.dp))

/** チップの高さ。文字（日本語／英語）でフォントの行高が変わっても
 * 高さが揃うよう、内容ではなくこの値で固定する。 */
val FlatChipHeight: Dp = 36.dp
val FlatChipFontSize: TextUnit = 13.sp
val FlatChipLineHeight: TextUnit = 18.sp

/** 下部タブの高さ。チップと同じく内容によらず固定する。 */
val FlatTabHeight: Dp = 56.dp
val FlatTabFontSize: TextUnit = 12.sp
val FlatTabLineHeight: TextUnit = 16.sp

/** 1行ラベル用。行高を固定し、フォント由来の上下余白を切り取ることで、
 * 日本語と英語で文字の高さが違っても描画位置と高さが揃う。 */
private fun flatLabelStyle(
    fontSize: TextUnit, lineHeight: TextUnit, fontWeight: FontWeight = FontWeight.Normal,
) = TextStyle(
    fontSize = fontSize,
    lineHeight = lineHeight,
    fontWeight = fontWeight,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both,
    ),
)

/** accent の上に置く文字色。明暗で accent の明るさが変わるため、
 * 白と黒のうちコントラストが高い方を選ぶ。 */
internal fun flatOnAccent(accent: Color): Color {
    fun channel(v: Float): Double {
        val d = v.toDouble()
        return if (d <= 0.03928) d / 12.92 else Math.pow((d + 0.055) / 1.055, 2.4)
    }
    val luminance = 0.2126 * channel(accent.red) +
        0.7152 * channel(accent.green) + 0.0722 * channel(accent.blue)
    val contrastWhite = 1.05 / (luminance + 0.05)
    val contrastBlack = (luminance + 0.05) / 0.05
    return if (contrastWhite >= contrastBlack) Color.White else Color.Black
}

/**
 * 選択状態を持つチップ。高さは [FlatChipHeight] で固定され、
 * ラベルが日本語でも英語でも高さは変わらない。
 * 選択時は accent で塗り、未選択時は薄枠＋白（暗テーマでは surface）。
 */
@Composable
fun FlatChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
) {
    val p = flatPalette()
    val accent = flatAccent()
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier = modifier
            .height(FlatChipHeight)
            .alpha(if (enabled) 1f else 0.35f)
            .clip(shape)
            .background(if (selected) accent else p.surface, shape)
            .border(1.dp, if (selected) accent else p.border, shape)
            .semantics { this.selected = selected }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = flatLabelStyle(
                FlatChipFontSize, FlatChipLineHeight,
                if (selected) FontWeight.Bold else FontWeight.Normal,
            ),
            color = when {
                selected -> flatOnAccent(accent)
                danger -> p.error
                else -> p.text
            },
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

/** 下部タブバーの土台。高さは [FlatTabHeight] で固定し、上辺に薄枠を引く。
 * 中身は [FlatTab] を並べる（各タブに Modifier.weight(1f) を渡す）。 */
@Composable
fun FlatTabBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val p = flatPalette()
    Column(modifier = modifier.fillMaxWidth().background(p.surface)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
        Row(
            modifier = Modifier.fillMaxWidth().height(FlatTabHeight),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * 下部タブ1つ分。ラベル（と任意のアイコン）の文字種によらず
 * 高さは [FlatTabHeight] で固定される。選択時は accent 色＋太字。
 */
@Composable
fun FlatTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
) {
    val p = flatPalette()
    val accent = flatAccent()
    Column(
        modifier = modifier
            .height(FlatTabHeight)
            .selectable(selected = selected, role = Role.Tab) { onClick() }
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (icon != null) icon()
        Text(
            label,
            style = flatLabelStyle(
                FlatTabFontSize, FlatTabLineHeight,
                if (selected) FontWeight.Bold else FontWeight.Normal,
            ),
            color = if (selected) accent else p.muted,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun FlatTextField(
    value: String, onValueChange: (String) -> Unit, hint: String,
    modifier: Modifier = Modifier, keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val p = flatPalette()
    OutlinedTextField(
        value = value, onValueChange = onValueChange,
        placeholder = { Text(hint, color = p.muted, fontSize = 15.sp) },
        singleLine = true, shape = FlatButtonShape, keyboardOptions = keyboardOptions,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = p.surface, unfocusedContainerColor = p.surface,
            focusedBorderColor = flatAccent(), unfocusedBorderColor = p.border,
            focusedTextColor = p.text, unfocusedTextColor = p.text,
            cursorColor = flatAccent(),
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun FlatCheckbox(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Checkbox(
        checked = checked, onCheckedChange = onCheckedChange,
        colors = CheckboxDefaults.colors(
            checkedColor = flatAccent(), checkmarkColor = Color.White,
            uncheckedColor = flatPalette().muted,
        ),
    )
}

@Composable
fun FlatSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val p = flatPalette()
    Switch(
        checked = checked, onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White, checkedTrackColor = flatAccent(),
            checkedBorderColor = flatAccent(),
            uncheckedThumbColor = p.muted, uncheckedTrackColor = p.secondaryFill,
            uncheckedBorderColor = p.border,
        ),
    )
}

@Composable
fun FlatSwitchRow(
    label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit,
    note: String? = null, modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            BodyText(label)
            if (note != null) NoteText(note)
        }
        FlatSwitch(checked, onCheckedChange)
    }
}

/** 明暗切り替えの共通部品。選択の保存はアプリ側。
 * 「システムに従う」は文字数が多く、3つを1行に並べると狭幅・
 * 大きいフォント（320dp・1.3倍）では物理的に収まらないため、
 * システムを全幅の1段目、明るい／暗いを2段目に置く。 */
@Composable
fun FlatThemeModeSelector(
    mode: FlatThemeMode, onModeChange: (FlatThemeMode) -> Unit, modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        ThemeModeOption(
            "システムに従う", mode == FlatThemeMode.System,
            Modifier.fillMaxWidth(),
        ) { onModeChange(FlatThemeMode.System) }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            ThemeModeOption(
                "明るい", mode == FlatThemeMode.Light, Modifier.weight(1f),
            ) { onModeChange(FlatThemeMode.Light) }
            ThemeModeOption(
                "暗い", mode == FlatThemeMode.Dark,
                Modifier.weight(1f).padding(start = 6.dp),
            ) { onModeChange(FlatThemeMode.Dark) }
        }
    }
}

@Composable
private fun ThemeModeOption(
    label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit,
) {
    val p = flatPalette()
    Box(
        modifier = modifier
            .height(48.dp)
            .background(if (selected) p.secondaryFill else p.surface, FlatCardShape)
            .border(1.dp, if (selected) flatAccent() else p.border, FlatCardShape)
            .selectable(selected = selected, role = Role.RadioButton) { onClick() }
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = flatLabelStyle(
                14.sp, 18.sp,
                if (selected) FontWeight.Bold else FontWeight.Normal,
            ), color = p.text, maxLines = 1, textAlign = TextAlign.Center)
    }
}

@Preview(name = "Flat UI light", widthDp = 360)
@Composable
private fun FlatPreviewLight() {
    FlatTheme(accent = Color(0xFF00796B), mode = FlatThemeMode.Light) { FlatPreviewBody() }
}

@Preview(name = "Flat UI dark", widthDp = 360)
@Composable
private fun FlatPreviewDark() {
    FlatTheme(accent = Color(0xFF00796B), mode = FlatThemeMode.Dark) { FlatPreviewBody() }
}

@Composable
private fun FlatPreviewBody() {
    FlatScreen {
        SectionTitle("見出し")
        VerticalSpace(8)
        FlatCard {
            BodyText("カードの中の本文です。")
            MutedText("補足の文字です。")
            FlatCheckbox(true) {}
            FlatSwitchRow("切り替え", true, {}, note = "説明文")
        }
        VerticalSpace(8)
        FlatButton("主ボタン", {})
        FlatOutlinedButton("副ボタン", {})
        FlatTextField("", {}, "入力欄")
        VerticalSpace(8)
        FlatThemeModeSelector(FlatThemeMode.System, {})
        VerticalSpace(8)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FlatChip("すべて", selected = true, onClick = {})
            FlatChip("Smart FLASH", selected = false, onClick = {})
            FlatChip("FRIDAY", selected = false, onClick = {})
        }
        VerticalSpace(6)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FlatChip("NEWSポストセブン", selected = false, onClick = {})
            FlatChip("削除", selected = false, onClick = {}, danger = true)
        }
        VerticalSpace(8)
        FlatTabBar {
            FlatTab("ホーム", selected = true, onClick = {}, modifier = Modifier.weight(1f))
            FlatTab("News", selected = false, onClick = {}, modifier = Modifier.weight(1f))
            FlatTab("設定", selected = false, onClick = {}, modifier = Modifier.weight(1f))
        }
    }
}

@Preview(name = "Chips light 320dp font 1.3", widthDp = 320, fontScale = 1.3f)
@Composable
private fun FlatChipPreviewLight() {
    FlatTheme(accent = Color(0xFF00796B), mode = FlatThemeMode.Light) { FlatPreviewBody() }
}

@Preview(name = "Chips dark 320dp font 1.3", widthDp = 320, fontScale = 1.3f)
@Composable
private fun FlatChipPreviewDark() {
    FlatTheme(accent = Color(0xFF00796B), mode = FlatThemeMode.Dark) { FlatPreviewBody() }
}
