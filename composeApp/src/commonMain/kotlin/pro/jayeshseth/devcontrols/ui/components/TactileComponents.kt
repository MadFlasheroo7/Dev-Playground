package pro.jayeshseth.devcontrols.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Spring-animated tactile press feedback for interactive cards, chips, and rows.
 */
fun Modifier.tactilePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.985f,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tactilePressScale"
    )
    val translateY by animateFloatAsState(
        targetValue = if (isPressed) 1.5f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tactilePressY"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        translationY = translateY
    }
}

/**
 * Raised machined-bevel surface with subtle vertical gradient, 1.dp top specular edge,
 * bottom rim shadow, and optional spring press feedback. Adapts to both Material You
 * dynamic colors and the bundled dark/light schemes.
 */
@Composable
fun TactileCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    accentBevel: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }

    val topTint = if (isDark) {
        colorScheme.surfaceVariant.copy(alpha = 0.55f)
    } else {
        Color.White.copy(alpha = 0.95f)
    }
    val bottomTint = if (isDark) {
        containerColor.copy(alpha = 0.95f)
    } else {
        colorScheme.surfaceVariant.copy(alpha = 0.28f)
    }
    val topSpecular = if (isDark) {
        if (accentBevel) colorScheme.primary.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.14f)
    } else {
        Color.White.copy(alpha = 0.85f)
    }
    val bottomShadow = if (isDark) {
        Color.Black.copy(alpha = 0.40f)
    } else {
        Color.Black.copy(alpha = 0.10f)
    }
    val borderColor = if (accentBevel) {
        colorScheme.primary.copy(alpha = if (isDark) 0.28f else 0.22f)
    } else {
        colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.70f)
    }

    val currentTopTint by rememberUpdatedState(topTint)
    val currentBottomTint by rememberUpdatedState(bottomTint)
    val currentTopSpecular by rememberUpdatedState(topSpecular)
    val currentBottomShadow by rememberUpdatedState(bottomShadow)
    val currentBorderColor by rememberUpdatedState(borderColor)

    val interactiveModifier = if (onClick != null) {
        Modifier
            .tactilePressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(interactiveModifier)
            .clip(shape)
            .background(containerColor)
            .drawWithCache {
                val radiusPx = shape.topStart.toPx(size, this)
                val strokePx = 1.dp.toPx()
                val bgBrush = Brush.verticalGradient(
                    colors = listOf(currentTopTint, currentBottomTint)
                )
                val specular = currentTopSpecular
                val shadow = currentBottomShadow
                val border = currentBorderColor
                onDrawBehind {
                    drawRoundRect(
                        brush = bgBrush,
                        cornerRadius = CornerRadius(radiusPx, radiusPx)
                    )
                    // Top specular highlight line
                    drawLine(
                        color = specular,
                        start = Offset(radiusPx * 0.6f, strokePx * 0.5f),
                        end = Offset(size.width - radiusPx * 0.6f, strokePx * 0.5f),
                        strokeWidth = strokePx
                    )
                    // Bottom rim shadow line
                    drawLine(
                        color = shadow,
                        start = Offset(radiusPx * 0.6f, size.height - strokePx * 0.5f),
                        end = Offset(size.width - radiusPx * 0.6f, size.height - strokePx * 0.5f),
                        strokeWidth = strokePx
                    )
                    // Machined outer rim
                    drawRoundRect(
                        color = border,
                        topLeft = Offset(strokePx * 0.5f, strokePx * 0.5f),
                        size = Size(size.width - strokePx, size.height - strokePx),
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                        style = Stroke(width = strokePx)
                    )
                }
            }
    ) {
        Column(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}

/**
 * Inset well surface for readouts, ADB command blocks, and search fields.
 * Creates subtle recessed depth via an inner top shadow and bottom specular lip.
 */
@Composable
fun RecessedSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < 0.5f
    val innerShadow = if (isDark) Color.Black.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.10f)
    val bottomLip = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.70f)
    val borderColor = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.60f)

    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .drawWithCache {
                val radiusPx = shape.topStart.toPx(size, this)
                val strokePx = 1.dp.toPx()
                val shadowBrush = Brush.verticalGradient(
                    colors = listOf(innerShadow, Color.Transparent),
                    startY = 0f,
                    endY = 6.dp.toPx()
                )
                onDrawBehind {
                    // Subtle top inset shadow gradient
                    drawRoundRect(
                        brush = shadowBrush,
                        cornerRadius = CornerRadius(radiusPx, radiusPx)
                    )
                    // Bottom inner specular lip
                    drawLine(
                        color = bottomLip,
                        start = Offset(radiusPx * 0.6f, size.height - strokePx * 0.5f),
                        end = Offset(size.width - radiusPx * 0.6f, size.height - strokePx * 0.5f),
                        strokeWidth = strokePx
                    )
                    drawRoundRect(
                        color = borderColor,
                        topLeft = Offset(strokePx * 0.5f, strokePx * 0.5f),
                        size = Size(size.width - strokePx, size.height - strokePx),
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                        style = Stroke(width = strokePx)
                    )
                }
            }
            .padding(contentPadding),
        content = content
    )
}

/**
 * Hardware-inspired LED indicator dot with a soft radial halo when active.
 */
@Composable
fun StatusLed(
    active: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 8.dp,
    activeColor: Color = MaterialTheme.colorScheme.secondary,
    inactiveColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
) {
    val ledColor by animateColorAsState(
        targetValue = if (active) activeColor else inactiveColor,
        label = "statusLedColor"
    )
    val haloAlpha by animateFloatAsState(
        targetValue = if (active) 0.42f else 0f,
        label = "statusLedHalo"
    )

    Box(
        modifier = modifier
            .size(size * 2f)
            .drawWithCache {
                val radius = this.size.minDimension / 2f
                val haloBrush = Brush.radialGradient(
                    colors = listOf(
                        ledColor.copy(alpha = haloAlpha),
                        ledColor.copy(alpha = 0f)
                    ),
                    center = center,
                    radius = radius
                )
                onDrawBehind {
                    if (haloAlpha > 0.01f) {
                        drawCircle(brush = haloBrush, radius = radius)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(ledColor)
                .drawWithCache {
                    onDrawBehind {
                        // Tiny specular highlight on LED lens
                        drawCircle(
                            color = Color.White.copy(alpha = if (active) 0.55f else 0.18f),
                            radius = this.size.minDimension * 0.22f,
                            center = Offset(this.size.width * 0.35f, this.size.height * 0.32f)
                        )
                    }
                }
        )
    }
}

/**
 * Compact section header with optional leading vector icon and trailing slot.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

/**
 * Unified top app bar for sub-screens with vector back navigation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevControlsTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        modifier = modifier,
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back"
                )
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    )
}
