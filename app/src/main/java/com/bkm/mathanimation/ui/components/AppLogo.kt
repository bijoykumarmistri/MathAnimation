package com.bkm.mathanimation.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bkm.mathanimation.R
import com.bkm.mathanimation.ui.theme.AccentPrimary
import com.bkm.mathanimation.ui.theme.CanvasBackdrop
import com.bkm.mathanimation.ui.theme.MathAnimationTheme
import com.bkm.mathanimation.ui.theme.PanelSurface
import com.bkm.mathanimation.ui.theme.TextSecondary

/**
 * In-app brand mark rendered directly from the adaptive launcher drawables
 * (scaled to the standard 72/108 adaptive-icon viewport crop so the emblem
 * matches the launcher icon cleanly).
 */
@Composable
fun AppLogo(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    shape: Shape = RoundedCornerShape(size * 0.26f),
    showBorder: Boolean = true
) {
    val viewportSize = size * 1.48f
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .then(
                if (showBorder) {
                    Modifier.border(
                        width = 0.75.dp,
                        color = AccentPrimary.copy(alpha = 0.42f),
                        shape = shape
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        // Adaptive icons use 108dp canvas with inner 72dp visible area (1.5x zoom)
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_background),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.requiredSize(viewportSize)
        )
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = "Math Animation Studio Logo",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.requiredSize(viewportSize)
        )
    }
}

@Preview(
    name = "App Logo Sizes",
    showBackground = true,
    backgroundColor = 0xFF09090D,
    widthDp = 420,
    heightDp = 180
)
@Composable
private fun AppLogoSizesPreview() {
    MathAnimationTheme {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(CanvasBackdrop)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(24.dp, 36.dp, 48.dp, 72.dp, 96.dp).forEach { logoSize ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppLogo(size = logoSize)
                    Text(
                        text = "${logoSize.value.toInt()}dp",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Preview(
    name = "Adaptive Launcher Masks",
    showBackground = true,
    backgroundColor = 0xFF181820,
    widthDp = 460,
    heightDp = 180
)
@Composable
private fun LauncherIconMasksPreview() {
    MathAnimationTheme {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(PanelSurface)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppLogo(size = 84.dp, shape = CircleShape, showBorder = false)
                Text("Circle", color = TextSecondary, fontSize = 10.sp)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppLogo(size = 84.dp, shape = RoundedCornerShape(22.dp), showBorder = false)
                Text("Squircle", color = TextSecondary, fontSize = 10.sp)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppLogo(size = 84.dp, shape = RoundedCornerShape(14.dp), showBorder = false)
                Text("Rounded", color = TextSecondary, fontSize = 10.sp)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1B2B34)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_monochrome),
                        contentDescription = "Monochrome Icon",
                        colorFilter = ColorFilter.tint(Color(0xFF9BE3F5)),
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.requiredSize(84.dp * 1.48f)
                    )
                }
                Text("Themed", color = TextSecondary, fontSize = 10.sp)
            }
        }
    }
}
