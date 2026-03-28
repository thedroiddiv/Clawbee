package com.thedroiddiv.clawbee.ui.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Breakpoint above which the two-pane layout is used. */
const val WIDE_BREAKPOINT_DP = 840

@Composable
fun TwoPaneLayout(
    isWide: Boolean,
    primaryPaneWeight: Float = 0.55f,
    primaryPane: @Composable () -> Unit,
    secondaryPane: @Composable () -> Unit,
) {
    if (isWide) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(primaryPaneWeight).fillMaxHeight()) {
                primaryPane()
            }
            VerticalDivider()
            Box(modifier = Modifier.weight(1f - primaryPaneWeight).fillMaxHeight()) {
                secondaryPane()
            }
        }
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            primaryPane()
        }
    }
}
