package com.example.marle.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * Палитра Palka: 72 примитива из Figma (группа simple).
 * Значения — из режима light; если в dark другой оттенок, он берётся в Theme.kt
 * через соответствующий семантический токен (см. docs/design-system/foundations/colors.md).
 */
object ColorPrimitives {
    // Gray — единственная шкала, одинаковая в light и dark
    val Gray0 = Color(0xFFFFFFFF)
    val Gray50 = Color(0xFFFAFAFA)
    val Gray100 = Color(0xFFF5F5F5)
    val Gray200 = Color(0xFFE5E5E5)
    val Gray300 = Color(0xFFCDCDCD)
    val Gray400 = Color(0xFFB3B2B2)
    val Gray500 = Color(0xFF8E8E8E)
    val Gray600 = Color(0xFF5F5E61)
    val Gray700 = Color(0xFF424146)
    val Gray800 = Color(0xFF2D2C33)
    val Gray900 = Color(0xFF1C1B20)
    val Gray999 = Color(0xFF111014)

    // Brand
    val Brand50 = Color(0xFFF8FFE0)
    val Brand100 = Color(0xFFE9FDB0)
    val Brand200 = Color(0xFFE1FC95)
    val Brand300 = Color(0xFFD9F97A)
    val Brand400 = Color(0xFFD2FA5C)
    val Brand500 = Color(0xFFC9F938)
    val Brand600 = Color(0xFF9DD006)
    val Brand700 = Color(0xFF769317)
    val Brand800 = Color(0xFF4C6204)
    val Brand900 = Color(0xFF394902)

    // Extra — расходы
    val Extra50 = Color(0xFFF2F3FF)
    val Extra100 = Color(0xFFE7E6FE)
    val Extra200 = Color(0xFFD2CEFD)
    val Extra300 = Color(0xFFB2A6FC)
    val Extra400 = Color(0xFF977BEC)
    val Extra500 = Color(0xFF6939F9)
    val Extra600 = Color(0xFF541CF9)
    val Extra700 = Color(0xFF3703D3)
    val Extra800 = Color(0xFF2A00A7)
    val Extra900 = Color(0xFF1E0177)

    // Success
    val Success50 = Color(0xFFF0FFF4)
    val Success100 = Color(0xFFD8FDEA)
    val Success200 = Color(0xFF96FBC7)
    val Success300 = Color(0xFF4BF69E)
    val Success400 = Color(0xFF20ED84)
    val Success500 = Color(0xFF0CCE6B)
    val Success600 = Color(0xFF2CAB49)
    val Success700 = Color(0xFF268928)
    val Success800 = Color(0xFF137307)
    val Success900 = Color(0xFF115504)

    // Error
    val Error50 = Color(0xFFFEF4F1)
    val Error100 = Color(0xFFFDEBE9)
    val Error200 = Color(0xFFFBD6D0)
    val Error300 = Color(0xFFFAC1B8)
    val Error400 = Color(0xFFFC9A8C)
    val Error500 = Color(0xFFEE6B57)
    val Error600 = Color(0xFFE8523B)
    val Error700 = Color(0xFFE5372B)
    val Error800 = Color(0xFFDA2017)
    val Error900 = Color(0xFFB51911)

    // Info
    val Info50 = Color(0xFFF5F7FF)
    val Info100 = Color(0xFFEEF0FC)
    val Info200 = Color(0xFFCED5F7)
    val Info300 = Color(0xFF94A3EB)
    val Info400 = Color(0xFF6971E2)
    val Info500 = Color(0xFF454FDE)
    val Info600 = Color(0xFF3742DF)
    val Info700 = Color(0xFF2626DB)
    val Info800 = Color(0xFF1D1DBD)
    val Info900 = Color(0xFF1212A1)

    // Warning
    val Warning50 = Color(0xFFFFF4DB)
    val Warning100 = Color(0xFFFFECC2)
    val Warning200 = Color(0xFFFFE09D)
    val Warning300 = Color(0xFFFFD475)
    val Warning400 = Color(0xFFFEC64A)
    val Warning500 = Color(0xFFFFB30F)
    val Warning600 = Color(0xFFFB9510)
    val Warning700 = Color(0xFFE56F00)
    val Warning800 = Color(0xFFCC5500)
    val Warning900 = Color(0xFFAE3D00)

    // Тень Figma: #393939, alpha задаётся на месте применения
    val Shadow = Color(0xFF393939)

    // Шторка: цвета вне палитры Palka, из макета bs.bottomSheet
    val SheetBody = Color(0xFFF7F7F7)
    val SheetHandle = Color(0xFFE9EBEC)
}

/**
 * Те ступени палитры, которые в режиме dark отличаются от light.
 * Семантика в тёмной теме ссылается сюда, а не на ColorPrimitives.
 */
object ColorPrimitivesDark {
    val Brand200 = Color(0xFFDBFDA5)
    val Brand500 = Color(0xFFA9F927)
    val Brand800 = Color(0xFF2E3522)
    val Brand900 = Color(0xFF282B23)

    val Extra200 = Color(0xFFCEBAFC)
    val Extra500 = Color(0xFF6B2EFA)
    val Extra800 = Color(0xFF34225D)
    val Extra900 = Color(0xFF261D3B)

    val Success200 = Color(0xFF73FCC7)
    val Success500 = Color(0xFF0CCF84)
    val Success800 = Color(0xFF2C3C35)
    val Success900 = Color(0xFF242B28)

    val Error200 = Color(0xFFFEB0A4)
    val Error500 = Color(0xFFE85B38)
    val Error800 = Color(0xFF3D2A27)
    val Error900 = Color(0xFF2E2625)

    val Info200 = Color(0xFFC4C4EC)
    val Info500 = Color(0xFF4A45DE)
    val Info800 = Color(0xFF2F3150)
    val Info900 = Color(0xFF28293B)

    val Warning200 = Color(0xFFFDD79F)
    val Warning500 = Color(0xFFFFC30F)
    val Warning800 = Color(0xFF423B1A)
    val Warning900 = Color(0xFF332F1C)
}
