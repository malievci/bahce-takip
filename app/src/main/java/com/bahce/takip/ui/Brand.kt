package com.bahce.takip.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * "Bahçe Takip" yazı logosu: üstte serif "Bahçe", altında aralıklı büyük harflerle "TAKİP".
 *
 * [large] açılış ekranı içindir: ortalanmış, büyük ve "TAKİP" iki yanında ince çizgilerle.
 * Küçük hali ana sayfanın üst çubuğunda kullanılır. Görsel üzerinde okunsun diye hafif gölgelidir.
 */
@Composable
fun BrandWordmark(
    modifier: Modifier = Modifier,
    large: Boolean = false,
    color: Color = Color.White
) {
    val shadow = Shadow(
        color = Color.Black.copy(alpha = if (large) 0.35f else 0.25f),
        offset = Offset(0f, if (large) 3f else 1.5f),
        blurRadius = if (large) 10f else 4f
    )
    val titleStyle = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = if (large) 54.sp else 24.sp,
        lineHeight = if (large) 58.sp else 26.sp,
        letterSpacing = if (large) (-1).sp else (-0.3).sp,
        shadow = shadow
    )
    val subStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = if (large) 15.sp else 10.sp,
        lineHeight = if (large) 18.sp else 12.sp,
        letterSpacing = if (large) 9.sp else 4.sp,
        shadow = shadow
    )

    Column(
        modifier = modifier,
        horizontalAlignment = if (large) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Text("Bahçe", style = titleStyle, color = color)
        if (large) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Rule(color)
                // Harf aralığı son harften sonra da eklenir; aynı boşluk sola da verilerek metin ortalanır.
                Text(
                    "TAKİP",
                    style = subStyle,
                    color = color.copy(alpha = 0.92f),
                    modifier = Modifier.padding(start = 9.dp)
                )
                Rule(color)
            }
        } else {
            Text("TAKİP", style = subStyle, color = color.copy(alpha = 0.9f))
        }
    }
}

@Composable
private fun Rule(color: Color) {
    Box(
        Modifier
            .width(28.dp)
            .height(1.dp)
            .background(color.copy(alpha = 0.7f))
    )
}
