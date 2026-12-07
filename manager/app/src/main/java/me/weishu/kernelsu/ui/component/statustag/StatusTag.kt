package me.weishu.kernelsu.ui.component.statustag

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import me.weishu.kernelsu.ui.component.oneui.OneUiBadge

@Composable
fun StatusTag(
    label: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color,
    contentColor: Color
) {
    OneUiBadge(
        text = label,
        backgroundColor = backgroundColor,
        contentColor = contentColor,
        modifier = modifier,
    )
}
