package mob.alarm.solupp.features.settings.presentation.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mob.alarm.solupp.core.ui.theme.LocalGradient
import mob.alarm.solupp.core.ui.theme.LocalIsDark
import mob.alarm.solupp.features.alarm.alarm_main.MainEvent
import mob.alarm.solupp.features.common.edit_alarm.presentation.SoundTab.sound_list_item.*
import mob.alarm.solupp.features.common.components.TopBar

@Composable
fun SettingsHubScreen(
    onBack: () -> Unit,
    onNavigateToAppearance: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToAlarmDefaults: () -> Unit,
    onNavigateToCardVault: () -> Unit
) {
    val isGradientEnabled = LocalGradient.current
    val isDark = LocalIsDark.current
    val colorScheme = MaterialTheme.colorScheme

    val gradientIndex = remember {
        (0 .. 15).random()
    }

    val gradient = remember(gradientIndex, isDark, isGradientEnabled) {
        if (isDark) getDarkGradient(gradientIndex)
        else getLightGradient(gradientIndex)
    }

    // Shared values
    val shape = RoundedCornerShape(16.dp)
    val outlineColor = colorScheme.outline.copy(alpha = 0.2f)
    val surfaceColor = colorScheme.surfaceContainerLow
    val shadeColor = colorScheme.primary.copy(alpha = 0.17f)

    // Cache all modifiers with proper dependencies
    val appearanceModifier = remember(
        isGradientEnabled,
        gradient,
        shape,
        outlineColor,
        colorScheme
    ) {
        Modifier.gradientBackground(
            isEnabled = isGradientEnabled,
            shape = shape,
            outlineColor = outlineColor,
            gradient = gradient,
            colorScheme = colorScheme
        )
    }

    val solidModifier = remember(shape, outlineColor, surfaceColor) {
        Modifier.solidBackground(
            shape = shape,
            outlineColor = outlineColor,
            surfaceColor = surfaceColor
        )
    }

    val cardVaultModifier = remember(
        isGradientEnabled,
        shape,
        outlineColor,
        gradient,
        colorScheme
    ) {
        Modifier.cardVaultBackground(
            isGradientEnabled = isGradientEnabled,
            shape = shape,
            outlineColor = outlineColor,
            gradient = gradient,
            colorScheme = colorScheme,
            // Add dark shade background when gradient is disabled
        )
    }



    BackHandler {
       onBack()
    }



    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        TopBar(
            goBack = onBack,
            text = "settings hub",
            rightButtonText = { false },
            rightButtonCallBack = {}
        )

//        HorizontalDivider(
//            modifier = Modifier.padding( bottom = 10.dp),
//            thickness = 0.6.dp,
//            color = colorScheme.outlineVariant
//        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp)).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            SectionHeader(
                title = "general",
                colorScheme = colorScheme
            )

            SettingsItem(
                title = "appearance",
                subtitle = "theme and alarm image",
                icon = Icons.Filled.Style,
                onClick = onNavigateToAppearance,
                modifier = appearanceModifier,
                colorScheme = colorScheme,
                shadeColor = shadeColor,
                isHighlighted = true
            )

            SettingsItem(
                title = "permissions",
                subtitle = "system permissions and fail-safe mode",
                onClick = onNavigateToPermissions,
                modifier = solidModifier,
                colorScheme = colorScheme
            )

            SettingsItem(
                title = "about",
                onClick = onNavigateToAbout,
                modifier = solidModifier,
                colorScheme = colorScheme
            )

            Spacer(modifier = Modifier.height(12.dp))

            SectionHeader(
                title = "alarms",
                colorScheme = colorScheme
            )

            SettingsItem(
                title = "alarm defaults",
                subtitle = "sounds and settings for new alarms",
                onClick = onNavigateToAlarmDefaults,
                modifier = solidModifier,
                colorScheme = colorScheme
            )

            Spacer(modifier = Modifier.height(16.dp))

            FeaturedDivider(colorScheme = colorScheme)

            Spacer(modifier = Modifier.height(8.dp))

            CardVaultItem(
                onClick = onNavigateToCardVault,
                modifier = cardVaultModifier,
                colorScheme = colorScheme
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    colorScheme: ColorScheme
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = colorScheme.primary.copy(alpha = 0.5f),
        fontWeight = FontWeight.Medium,
        letterSpacing = 2.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, bottom = 4.dp)
    )
}

@Composable
private fun FeaturedDivider(
    colorScheme: ColorScheme
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(
            color = colorScheme.outline.copy(alpha = 0.1f),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "  featured  ",
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.outline.copy(alpha = 0.4f),
            fontWeight = FontWeight.Medium,
            letterSpacing = 2.sp,
            fontSize = 10.sp
        )
        HorizontalDivider(
            color = colorScheme.outline.copy(alpha = 0.1f),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CardVaultItem(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colorScheme: ColorScheme
) {
    Box(
        modifier = modifier
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon container with gradient
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                colorScheme.tertiaryContainer.copy(0.3f),
                                colorScheme.primary
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Layers,
                    contentDescription = "cards",
                    tint = colorScheme.onSurface.copy(alpha = 0.8f),
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Card Vault",
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.W400
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "view and edit your collection",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurface.copy(alpha = 0.55f)
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colorScheme.onSurface.copy(alpha = 0.15f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun SettingsItem(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
    colorScheme: ColorScheme,
    shadeColor: Color = Color.Transparent,
    isHighlighted: Boolean = false,
    ) {
    Row(
        modifier = modifier
            .clickable(onClick = onClick)
            .then(
                if (isHighlighted && shadeColor != Color.Transparent) {
                    Modifier.drawBehind {
                        // Slightly larger fade area
                        val fadeHeight = size.height * 0.66f
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    shadeColor
                                ),
                                startY = size.height - fadeHeight,
                                endY = size.height
                            ),
                            topLeft = Offset(0f, size.height - fadeHeight),
                            size = Size(size.width, fadeHeight)
                        )
                    }
                } else Modifier
            )
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    )
    {
        icon?.let {
            Icon(
                imageVector = it,
                contentDescription = null,
                tint = colorScheme.primary.copy(alpha = 0.5f),
                modifier = Modifier
                    .size(20.dp)
                    .padding(end = 14.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = colorScheme.onSurface,
                fontWeight = if (isHighlighted) FontWeight.Medium else FontWeight.Normal,
                fontSize = if (isHighlighted) 15.sp else 14.sp
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurface.copy(alpha = 0.5f),
                    fontSize = 12.sp
                )
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colorScheme.onSurface.copy(alpha = 0.15f),
            modifier = Modifier.size(20.dp)
        )
    }
}