package mob.alarm.solupp.features.settings

import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mob.alarm.solupp.features.common.components.TopBar
import compose.icons.FontAwesomeIcons
import compose.icons.SimpleIcons
import compose.icons.fontawesomeicons.Brands
import compose.icons.fontawesomeicons.brands.Telegram
import compose.icons.simpleicons.Gmail
import com.google.android.gms.oss.licenses.v2.OssLicensesMenuActivity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val secondaryTransparent = MaterialTheme.colorScheme.primary.copy(0.79f)

    BackHandler {
        onBack()
    }

    Scaffold(
        topBar = {
            TopBar(
                goBack = onBack,
                text = "about",
                rightButtonText = { false },
                rightButtonCallBack = {}
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues).clip(RoundedCornerShape(16.dp))
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ============================================================
            //  APP ICON & NAME
            // ============================================================
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    modifier = Modifier.size(62.dp).padding(end = 15.dp, top = 4.dp, start = 2.dp),
                    tint = MaterialTheme.colorScheme.inverseOnSurface
                )

                Text(
                    "solupp ",
//                   style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    fontSize = 30.sp
                )
            }

            Spacer(Modifier.height(2.2.dp))

            Text(
                "Version 1.0",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                "Build config 29039",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )

            Divider(modifier = Modifier.padding(vertical = 8.dp))

            // ============================================================
            //  OPEN SOURCE LICENSES
            // ============================================================
            AboutCard(
                icon = Icons.Default.Code,
                title = "Open Source Licenses",
                iconTint = secondaryTransparent
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "This app uses open source libraries",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "See the full list",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryTransparent,
                        modifier = Modifier.clickable {
                            val intent = Intent(context, OssLicensesMenuActivity::class.java)
                            context.startActivity(intent)
                        }
                    )
                }
            }

            // ============================================================
            //  SYSTEM INFO
            // ============================================================
            AboutCard(
                icon = Icons.Default.Build,
                title = "System Info",
                iconTint = secondaryTransparent
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SystemInfoRow("Android Version", Build.VERSION.RELEASE)
                    SystemInfoRow("API Level", Build.VERSION.SDK_INT.toString())
                    SystemInfoRow("Device", Build.MANUFACTURER + " " + Build.MODEL)
//                    SystemInfoRow("Build", "BuildConfig.BUILD_TYPE")
                }
            }

            // ============================================================
            //  CONTACT
            // ============================================================
            AboutCard(
                icon = Icons.Default.AlternateEmail,
                title = "Contact",
                iconTint = secondaryTransparent
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(30.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Telegram
                    Icon(
                        imageVector = FontAwesomeIcons.Brands.Telegram,
                        contentDescription = "Telegram",
                        modifier = Modifier
                            .size(30.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                val intent = android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse("https://t.me/lv139")
                                )
                                context.startActivity(intent)
                            },
                        tint = secondaryTransparent
                    )

                    Icon(
                        imageVector = SimpleIcons.Gmail,
                        contentDescription = "Gmail",
                        modifier = Modifier
                            .size(28.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                val intent = android.content.Intent(
                                    android.content.Intent.ACTION_SEND
                                ).apply {
                                    type = "text/plain"
                                    putExtra(android.content.Intent.EXTRA_EMAIL, arrayOf("support.solupp@gmail.com"))
                                    putExtra(android.content.Intent.EXTRA_SUBJECT, "Support inquiry")
                                }
                                context.startActivity(Intent.createChooser(intent, "Send email with"))
                            },
                        tint = secondaryTransparent
                    )
                }
            }

            // ============================================================
            //  FOOTER
            // ============================================================
            Spacer(modifier = Modifier.weight(1f))
            Text(
                "© ${java.time.Year.now().value} Solupp",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )

            Text(
                "Made with Kotlin & Jetpack Compose",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            )
        }
    }
}

// ============================================================
//  COMPOSABLE HELPERS
// ============================================================

@Composable
private fun AboutCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    iconTint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun SystemInfoRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ContactRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit
) {
    val secondaryTransparent = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = secondaryTransparent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}