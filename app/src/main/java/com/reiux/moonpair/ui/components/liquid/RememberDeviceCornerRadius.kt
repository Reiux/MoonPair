package com.reiux.moonpair.ui.components.liquid

import android.os.Build
import android.view.RoundedCorner
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Dynamically calculates the device's physical display corner radius for 1:1 MIUIX NavDisplayEffects.
 * Matches BakaSU's `rememberDeviceCornerRadius`.
 */
@Composable
fun rememberDeviceCornerRadius(defaultRadius: Dp = 0.dp): Dp {
    val view = LocalView.current
    val density = LocalDensity.current

    fun readCornerRadius(): Dp {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val insets = view.rootWindowInsets
            if (insets != null) {
                val corner = insets.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)
                    ?: insets.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)
                    ?: insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)
                    ?: insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)
                if (corner != null) {
                    return with(density) { corner.radius.toDp() }
                }
            }
        }
        return defaultRadius
    }

    var radius by remember(view, density, defaultRadius) {
        mutableStateOf(readCornerRadius())
    }

    DisposableEffect(view, density, defaultRadius) {
        fun refresh() {
            val updated = readCornerRadius()
            if (updated != radius) {
                radius = updated
            }
        }
        refresh()
        val attachListener = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                refresh()
            }

            override fun onViewDetachedFromWindow(v: View) = Unit
        }
        val layoutListener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            refresh()
        }
        view.addOnAttachStateChangeListener(attachListener)
        view.addOnLayoutChangeListener(layoutListener)
        onDispose {
            view.removeOnAttachStateChangeListener(attachListener)
            view.removeOnLayoutChangeListener(layoutListener)
        }
    }

    return radius
}
