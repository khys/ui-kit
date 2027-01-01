package io.github.khys.uikit

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlatChipTest {
    // 高さ固定の前提: フォント1.3倍でも固定行高がチップ／タブの高さに収まる。
    // ここが崩れると文字が上下に切れるため、定数を変えたら必ず止まる。
    @Test fun chipHeightFitsLabelAtFontScale13() {
        assertTrue(FlatChipHeight.value >= FlatChipLineHeight.value * 1.3f + 8f)
        assertTrue(FlatChipLineHeight.value > FlatChipFontSize.value)
    }

    @Test fun tabHeightFitsLabelAtFontScale13() {
        assertTrue(FlatTabHeight.value >= FlatTabLineHeight.value * 1.3f + 8f)
        assertTrue(FlatTabLineHeight.value > FlatTabFontSize.value)
    }

    @Test fun onAccentPicksReadableSide() {
        assertEquals(Color.White, flatOnAccent(Color(0xFF232F3E))) // 紺
        assertEquals(Color.White, flatOnAccent(Color(0xFF00796B))) // 濃いティール
        assertEquals(Color.Black, flatOnAccent(Color(0xFFFFC107))) // 明るい黄
        assertEquals(Color.Black, flatOnAccent(Color.White))
        // 青 #1565C0: 明テーマは白、暗テーマ（白へ35%寄せた #679BD6）は黒。
        assertEquals(Color.White, flatOnAccent(Color(0xFF1565C0)))
        assertEquals(Color.Black, flatOnAccent(Color(0xFF679BD6)))
    }
}
