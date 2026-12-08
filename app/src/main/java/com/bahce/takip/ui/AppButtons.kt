package com.bahce.takip.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Soluk arka plan üzerinde bile buton olduğu belli olan, dolgulu ve kenarlıklı düğme. */
private val ActionButtonColor = Color(0xFFBBDCD5)
private val ActionButtonTextColor = Color(0xFF10303A)
private val ActionButtonBorderColor = Color(0xFF7FB3A9)

@Composable
fun ActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = ActionButtonColor,
            contentColor = ActionButtonTextColor
        ),
        border = BorderStroke(1.dp, ActionButtonBorderColor),
        elevation = ButtonDefaults.filledTonalButtonElevation(defaultElevation = 2.dp)
    ) {
        Text(text)
    }
}
