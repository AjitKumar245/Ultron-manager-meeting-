package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanCore
import com.example.ui.theme.DeepHudNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassPanelBlue
import com.example.ui.theme.HudBorderCyan
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.viewmodel.TeachState

@Composable
fun HolographicBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(VoidNavy, DeepHudNavy, VoidNavy)
                )
            )
            .drawBehind {
                val step = 44.dp.toPx()
                val gridColor = CyanCore.copy(alpha = 0.045f)
                var x = 0f
                while (x < size.width) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(CyanCore.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.14f),
                        radius = size.width * 0.7f
                    )
                )
            }
    ) {
        content()
    }
}

@Composable
fun HudPanelCard(
    modifier: Modifier = Modifier,
    accentColor: Color = CyanCore,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .drawBehind {
                val bracket = 12.dp.toPx()
                val stroke = 2.dp.toPx()
                drawLine(accentColor, Offset(0f, 0f), Offset(bracket, 0f), strokeWidth = stroke)
                drawLine(accentColor, Offset(0f, 0f), Offset(0f, bracket), strokeWidth = stroke)
                drawLine(accentColor, Offset(size.width - bracket, size.height), Offset(size.width, size.height), strokeWidth = stroke)
                drawLine(accentColor, Offset(size.width, size.height - bracket), Offset(size.width, size.height), strokeWidth = stroke)
            },
        shape = shape,
        color = GlassPanelBlue,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.32f)),
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun ModuleHeaderWithTeach(
    code: String,
    title: String,
    testTagPrefix: String,
    onTeachClick: () -> Unit,
    accentColor: Color = CyanCore
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = code,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }
        Surface(
            onClick = onTeachClick,
            shape = RoundedCornerShape(20.dp),
            color = ElectricBlue.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, CyanCore.copy(alpha = 0.45f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("${testTagPrefix}_teach_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                    contentDescription = stringResource(R.string.teach_me_label),
                    tint = CyanCore,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.teach_me_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanBright
                )
            }
        }
    }
}

@Composable
fun UltronAvatarOrb(
    size: Dp = 112.dp,
    isActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "ultron_orb")
    val outerAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 4500 else 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_angle"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 700 else 2200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CyanCore.copy(alpha = if (isActive) 0.35f else 0.18f),
                        Color.Transparent
                    )
                ),
                radius = radius * pulse
            )
            rotate(outerAngle) {
                drawCircle(
                    color = CyanCore.copy(alpha = 0.7f),
                    radius = radius * 0.94f,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(28f, 14f), 0f)
                    )
                )
            }
            rotate(-outerAngle * 1.4f) {
                drawCircle(
                    color = ElectricBlue.copy(alpha = 0.75f),
                    radius = radius * 0.82f,
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 18f), 0f)
                    )
                )
            }
        }
        Image(
            painter = painterResource(id = R.drawable.img_ultron_avatar),
            contentDescription = "Ultron AI holographic core avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size * 0.74f)
                .clip(CircleShape)
                .border(1.5.dp, CyanCore.copy(alpha = 0.75f), CircleShape)
        )
    }
}

@Composable
fun LanguageSelectorBar(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AppLanguage.entries.forEach { lang ->
            val active = lang == selected
            Surface(
                onClick = { onSelect(lang) },
                shape = RoundedCornerShape(12.dp),
                color = if (active) CyanCore.copy(alpha = 0.22f) else DeepHudNavy,
                border = BorderStroke(
                    width = if (active) 1.5.dp else 1.dp,
                    color = if (active) CyanCore else HudBorderCyan
                ),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("lang_chip_${lang.code.lowercase()}")
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = lang.nativeLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (active) CyanBright else TextPrimary
                    )
                    Text(
                        text = lang.code,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) CyanCore else TextMuted
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModuleTeachBottomSheet(
    teachState: TeachState,
    onDismiss: () -> Unit
) {
    if (teachState is TeachState.Hidden) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepHudNavy,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = CyanCore
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val headerTitle = when (teachState) {
                        is TeachState.Loading -> teachState.moduleTitle
                        is TeachState.Ready -> teachState.guide.moduleTitle
                        is TeachState.Error -> teachState.moduleTitle
                        TeachState.Hidden -> ""
                    }
                    Text(
                        text = "Interactive Guide: $headerTitle",
                        style = MaterialTheme.typography.titleLarge,
                        color = CyanBright
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_teach_sheet")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close guide", tint = TextSecondary)
                }
            }

            when (teachState) {
                is TeachState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = CyanCore, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Ultron AI is preparing module walkthrough...", color = TextSecondary)
                    }
                }

                is TeachState.Error -> {
                    Text(
                        text = teachState.message,
                        color = StatusDanger,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                is TeachState.Ready -> {
                    val g = teachState.guide
                    TeachSectionBlock("1. What It Does", g.whatItDoes)
                    TeachSectionBlock("2. How It Works", g.howItWorks)
                    TeachSectionBlock("3. Why It Is Useful", g.whyItIsUseful)
                    TeachSectionBlock("4. How To Operate", g.howToOperate)
                    if (g.actionsPerformed.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "5. Actions It Can Perform",
                                style = MaterialTheme.typography.labelLarge,
                                color = CyanCore
                            )
                            g.actionsPerformed.forEach { action ->
                                Text(
                                    text = "• $action",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                    Surface(
                        color = ElectricBlue.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyanCore.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = CyanCore,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "6. Permissions & Approvals",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CyanBright
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = g.permissionsRequired,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                TeachState.Hidden -> Unit
            }
        }
    }
}

@Composable
private fun TeachSectionBlock(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = CyanCore
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary
        )
    }
}
