package com.sift.sms.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.sift.sms.R
import com.sift.sms.data.local.PreferencesDataSource
import com.sift.sms.domain.model.AppIcon
import com.sift.sms.launcher.AppIconManager
import com.sift.sms.ui.theme.SiftSpacing
import com.sift.sms.ui.theme.SiftTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

// Shared vector geometry matching res/drawable/ic_launcher_*_foreground.xml (108x108 viewport)
private val SiftBubblePath: Path by lazy {
    PathParser().parsePathString(
        "M34,34h40c4.42,0 8,3.58 8,8v20c0,4.42 -3.58,8 -8,8H46l-10,10v-10h-2c-4.42,0 -8,-3.58 -8,-8V42c0,-4.42 3.58,-8 8,-8z"
    ).toPath()
}
private val SiftLine1Path: Path by lazy {
    PathParser().parsePathString("M38,47h24v3.5H38z").toPath()
}
private val SiftLine2Path: Path by lazy {
    PathParser().parsePathString("M38,55h14v3.5H38z").toPath()
}
private val SiftDotPath: Path by lazy {
    PathParser().parsePathString(
        "M67,56.75m-4.25,0a4.25,4.25 0,1 1,8.5 0a4.25,4.25 0,1 1,-8.5 0"
    ).toPath()
}

internal fun AppIcon.nameRes(): Int = when (this) {
    AppIcon.CLASSIC -> R.string.app_icon_name_classic
    AppIcon.MIDNIGHT -> R.string.app_icon_name_midnight
    AppIcon.SAGE -> R.string.app_icon_name_sage
    AppIcon.EMBER -> R.string.app_icon_name_ember
    AppIcon.MONO -> R.string.app_icon_name_mono
    AppIcon.LAVENDER -> R.string.app_icon_name_lavender
    AppIcon.OBSIDIAN -> R.string.app_icon_name_obsidian
    AppIcon.SNOW -> R.string.app_icon_name_snow
}

private fun AppIcon.descRes(): Int = when (this) {
    AppIcon.CLASSIC -> R.string.app_icon_desc_classic
    AppIcon.MIDNIGHT -> R.string.app_icon_desc_midnight
    AppIcon.SAGE -> R.string.app_icon_desc_sage
    AppIcon.EMBER -> R.string.app_icon_desc_ember
    AppIcon.MONO -> R.string.app_icon_desc_mono
    AppIcon.LAVENDER -> R.string.app_icon_desc_lavender
    AppIcon.OBSIDIAN -> R.string.app_icon_desc_obsidian
    AppIcon.SNOW -> R.string.app_icon_desc_snow
}

@HiltViewModel
class AppIconViewModel @Inject constructor(
    private val preferencesDataSource: PreferencesDataSource,
    private val appIconManager: AppIconManager
) : ViewModel() {

    val selectedIcon: StateFlow<AppIcon> = preferencesDataSource.preferences
        .map { it.appIcon }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppIcon.DEFAULT)

    fun selectIcon(icon: AppIcon, onResult: (Boolean) -> Unit) {
        if (selectedIcon.value == icon) return
        viewModelScope.launch {
            val previous = selectedIcon.value
            // Persist first so the chosen state survives even if an OEM launcher resets the task.
            preferencesDataSource.setAppIcon(icon)
            val applied = withContext(Dispatchers.IO) {
                appIconManager.applyIcon(icon)
            }
            if (!applied) {
                preferencesDataSource.setAppIcon(previous)
            }
            onResult(applied)
        }
    }
}

@Composable
fun AppIconScreen(
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
    viewModel: AppIconViewModel = hiltViewModel()
) {
    val selectedIcon by viewModel.selectedIcon.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back)
                )
            }
            Text(
                text = stringResource(R.string.app_icon_screen_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = SiftTheme.colors.hairline)

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = SiftSpacing.md,
                end = SiftSpacing.md,
                top = SiftSpacing.md,
                bottom = SiftSpacing.xl
            ),
            horizontalArrangement = Arrangement.spacedBy(SiftSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(SiftSpacing.sm)
        ) {
            item(span = { GridItemSpan(2) }) {
                Text(
                    text = stringResource(R.string.app_icon_screen_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = SiftSpacing.xs)
                )
            }

            items(AppIcon.entries, key = { it.id }) { icon ->
                AppIconCard(
                    icon = icon,
                    isSelected = icon == selectedIcon,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val iconName = context.getString(icon.nameRes())
                        viewModel.selectIcon(icon) { applied ->
                            scope.launch {
                                val message = if (applied) {
                                    context.getString(R.string.app_icon_changed_snackbar, iconName)
                                } else {
                                    context.getString(R.string.app_icon_change_failed_snackbar)
                                }
                                snackbarHostState.showSnackbar(message)
                            }
                        }
                    }
                )
            }

            item(span = { GridItemSpan(2) }) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = SiftSpacing.xs)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = SiftTheme.colors.mutedText,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.app_icon_footer_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIconCard(
    icon: AppIcon,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val name = stringResource(icon.nameRes())
    val desc = stringResource(icon.descRes())
    val a11yDescription = stringResource(
        if (isSelected) R.string.app_icon_preview_selected_cd
        else R.string.app_icon_preview_cd,
        name
    )

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "iconCardScale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else SiftTheme.colors.hairline,
        animationSpec = tween(180),
        label = "iconCardBorder"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) 1.5.dp else 0.8.dp,
        animationSpec = tween(180),
        label = "iconCardBorderWidth"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(180),
        label = "iconCardBg"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .background(containerColor)
            .border(borderWidth, borderColor, RoundedCornerShape(18.dp))
            .semantics {
                selected = isSelected
                contentDescription = a11yDescription
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(vertical = 18.dp, horizontal = 12.dp)
    ) {
        // Checkmark badge in top-end corner when selected
        AnimatedVisibility(
            visible = isSelected,
            enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.7f),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.7f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 0.dp, end = 0.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppIconPreview(icon = icon, size = 68.dp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (isSelected) stringResource(R.string.app_icon_selected_label) else desc,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (isSelected) MaterialTheme.colorScheme.primary else SiftTheme.colors.mutedText,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Renders a crisp launcher-masked preview of [icon] using the exact same vector paths
 * and colors as Sift's adaptive launcher resources.
 */
@Composable
fun AppIconPreview(
    icon: AppIcon,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val bg = Color(icon.backgroundColor)
    val bubble = Color(icon.bubbleColor)
    val lines = Color(icon.linesColor)
    val dot = Color(icon.dotColor)
    val cornerRadius = size * 0.26f

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(bg)
            .border(
                width = 0.6.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                shape = RoundedCornerShape(cornerRadius)
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Mirror the 108dp adaptive icon viewport with safe-zone crop (~72x72 centered region)
            val cropSize = 72f
            val factor = this.size.width / cropSize
            val offset = -18f * factor
            translate(left = offset, top = offset) {
                scale(scaleX = factor, scaleY = factor, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                    drawPath(path = SiftBubblePath, color = bubble)
                    drawPath(path = SiftLine1Path, color = lines)
                    drawPath(path = SiftLine2Path, color = lines)
                    drawPath(path = SiftDotPath, color = dot)
                }
            }
        }
    }
}
