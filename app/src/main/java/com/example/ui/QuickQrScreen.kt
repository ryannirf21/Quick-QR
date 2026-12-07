package com.example.ui

import android.Manifest
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.QrComplexityOption
import com.example.model.QrResolutionOption
import com.example.ui.components.AnimatedSlidingSegmentedControl
import com.example.ui.components.QuickQrHeader
import com.example.ui.components.SegmentedOption
import com.example.ui.components.tactilePressScale
import com.example.ui.theme.QuickQrTheme

@Composable
fun QuickQrScreen(
    viewModel: QuickQrViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val palette = QuickQrTheme.palette
    val snackbarHostState = remember { SnackbarHostState() }

    val legacyStoragePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.saveToGallery(context)
        } else {
            viewModel.notifyStoragePermissionDenied()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshClipboard(readClipboardPlainText(context))
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is QuickQrEvent.ShowSavedSnackbar -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.snackbar_saved_success, event.resolutionPx),
                        actionLabel = context.getString(R.string.snackbar_open_gallery),
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        val opened = openUriInGallery(context, event.uri)
                        if (!opened) {
                            snackbarHostState.showSnackbar(
                                message = context.getString(R.string.snackbar_open_error),
                                duration = SnackbarDuration.Short
                            )
                        }
                    }
                }
                is QuickQrEvent.ShowErrorSnackbar -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = context.getString(event.messageRes),
                        duration = SnackbarDuration.Short
                    )
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.Center),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                ) { data ->
                    QuickQrSnackbar(
                        message = data.visuals.message,
                        actionLabel = data.visuals.actionLabel,
                        onAction = { data.performAction() }
                    )
                }
            },
            bottomBar = {
                BottomSaveActionDock(
                    hasContent = uiState.hasContent && uiState.previewState !is QrPreviewState.Error,
                    saveState = uiState.saveState,
                    onSaveClick = {
                        focusManager.clearFocus()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            viewModel.saveToGallery(context)
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.WRITE_EXTERNAL_STORAGE
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                viewModel.saveToGallery(context)
                            } else {
                                legacyStoragePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                            }
                        }
                    },
                    modifier = Modifier
                        .navigationBarsPadding()
                        .imePadding()
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 12.dp)
            ) {
                QuickQrHeader(isQrActive = uiState.hasContent && uiState.previewState is QrPreviewState.Ready)

                Spacer(modifier = Modifier.height(6.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SmartInputCard(
                        inputText = uiState.inputText,
                        clipboardBannerPreview = uiState.clipboardBannerPreview,
                        isLink = uiState.isLink,
                        onInputChange = viewModel::onInputChanged,
                        onBannerClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            focusManager.clearFocus()
                            viewModel.pasteFromClipboard(readClipboardPlainText(context))
                        },
                        onPasteClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            focusManager.clearFocus()
                            viewModel.pasteFromClipboard(readClipboardPlainText(context))
                        },
                        onClearClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.clearInput()
                        }
                    )

                    HeroQrPreviewCard(
                        inputText = uiState.inputText,
                        previewState = uiState.previewState,
                        complexityOption = uiState.complexityOption,
                        resolutionOption = uiState.resolutionOption
                    )

                    CustomizationCard(
                        selectedComplexity = uiState.complexityOption,
                        selectedResolution = uiState.resolutionOption,
                        onSelectComplexity = viewModel::selectComplexity,
                        onSelectResolution = viewModel::selectResolution
                    )
                }
            }
        }
    }
}

@Composable
private fun SmartInputCard(
    inputText: String,
    clipboardBannerPreview: String?,
    isLink: Boolean,
    onInputChange: (String) -> Unit,
    onBannerClick: () -> Unit,
    onPasteClick: () -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = QuickQrTheme.palette

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnimatedVisibility(
                visible = clipboardBannerPreview != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                val preview = clipboardBannerPreview.orEmpty()
                val bannerInteraction = remember { MutableInteractionSource() }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .tactilePressScale(bannerInteraction, pressedScale = 0.98f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(
                            interactionSource = bannerInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onBannerClick
                        )
                        .testTag("clipboard_banner"),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.emerald.copy(alpha = if (palette.isDark) 0.14f else 0.10f),
                    border = BorderStroke(1.dp, palette.emerald.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = stringResource(R.string.cd_clipboard_banner),
                            tint = palette.emerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.clipboard_banner_prefix, preview),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp
                            ),
                            color = palette.primaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Borderless soft-tonal input field
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 66.dp, max = 96.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.inputFill)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.TopStart
            ) {
                if (inputText.isEmpty()) {
                    Text(
                        text = stringResource(R.string.input_placeholder),
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.secondaryInk
                    )
                }
                BasicTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qr_input_field"),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = palette.primaryInk
                    ),
                    cursorBrush = SolidColor(palette.primaryInk),
                    maxLines = 3
                )
            }

            // Action row inside card
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val pasteInteraction = remember { MutableInteractionSource() }
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .tactilePressScale(pasteInteraction)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = pasteInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = onPasteClick
                            )
                            .testTag("paste_button"),
                        shape = CircleShape,
                        color = palette.primaryActionFill
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = stringResource(R.string.cd_action_paste),
                                tint = palette.primaryActionContent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(R.string.action_paste),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.primaryActionContent
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = inputText.isNotEmpty(),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        val clearInteraction = remember { MutableInteractionSource() }
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .tactilePressScale(clearInteraction)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = clearInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onClearClick
                                )
                                .testTag("clear_button"),
                            shape = CircleShape,
                            color = palette.inputFill,
                            border = BorderStroke(1.dp, palette.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_action_clear),
                                    tint = palette.secondaryInk,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(R.string.action_clear),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.primaryInk
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = inputText.isNotBlank(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.inputFill)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isLink) Icons.Rounded.Link else Icons.AutoMirrored.Rounded.Notes,
                            contentDescription = null,
                            tint = palette.secondaryInk,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(
                                if (isLink) R.string.content_type_link else R.string.content_type_text
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = palette.secondaryInk
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroQrPreviewCard(
    inputText: String,
    previewState: QrPreviewState,
    complexityOption: QrComplexityOption,
    resolutionOption: QrResolutionOption,
    modifier: Modifier = Modifier
) {
    val palette = QuickQrTheme.palette

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (previewState) {
                is QrPreviewState.Empty -> {
                    EmptyQrPlaceholder()
                }
                is QrPreviewState.Loading -> {
                    Box(
                        modifier = Modifier.size(210.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            color = palette.primaryInk,
                            strokeWidth = 2.5.dp
                        )
                    }
                }
                is QrPreviewState.Error -> {
                    Box(
                        modifier = Modifier
                            .size(210.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(palette.inputFill)
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = palette.error,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = stringResource(R.string.qr_error_generation),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.secondaryInk,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                is QrPreviewState.Ready -> {
                    Surface(
                        modifier = Modifier
                            .size(210.dp)
                            .testTag("qr_preview_frame"),
                        shape = RoundedCornerShape(20.dp),
                        color = palette.qrWhite,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (palette.isDark) Color.Transparent else palette.cardBorder
                        )
                    ) {
                        Crossfade(
                            targetState = previewState.preview.bitmap,
                            label = "qr_bitmap_crossfade"
                        ) { bitmap ->
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = stringResource(
                                    R.string.cd_generated_qr,
                                    inputText.trim().take(40)
                                ),
                                contentScale = ContentScale.Fit,
                                filterQuality = FilterQuality.None,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp)
                            )
                        }
                    }

                    // Live Spec Pill Bar
                    Surface(
                        shape = CircleShape,
                        color = palette.inputFill,
                        modifier = Modifier.testTag("qr_spec_pill")
                    ) {
                        Text(
                            text = stringResource(
                                R.string.qr_spec_format,
                                resolutionOption.pixels,
                                stringResource(complexityOption.subtitleRes),
                                complexityOption.recoveryPercent
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondaryInk,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyQrPlaceholder(modifier: Modifier = Modifier) {
    val palette = QuickQrTheme.palette
    val dashColor = palette.secondaryInk.copy(alpha = 0.30f)

    Box(
        modifier = modifier
            .size(210.dp)
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(
                width = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f), 0f)
            )
            drawRoundRect(
                color = dashColor,
                cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                style = stroke
            )
        }

        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.inputFill),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = stringResource(R.string.cd_empty_qr_viewfinder),
                    tint = palette.secondaryInk,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = stringResource(R.string.empty_qr_helper),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryInk,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CustomizationCard(
    selectedComplexity: QrComplexityOption,
    selectedResolution: QrResolutionOption,
    onSelectComplexity: (QrComplexityOption) -> Unit,
    onSelectResolution: (QrResolutionOption) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = QuickQrTheme.palette

    val complexityOptions = listOf(
        SegmentedOption(
            value = QrComplexityOption.LOW,
            title = stringResource(QrComplexityOption.LOW.labelRes),
            subtitle = stringResource(QrComplexityOption.LOW.subtitleRes),
            testTag = "complexity_option_low"
        ),
        SegmentedOption(
            value = QrComplexityOption.MEDIUM,
            title = stringResource(QrComplexityOption.MEDIUM.labelRes),
            subtitle = stringResource(QrComplexityOption.MEDIUM.subtitleRes),
            testTag = "complexity_option_medium"
        ),
        SegmentedOption(
            value = QrComplexityOption.HIGH,
            title = stringResource(QrComplexityOption.HIGH.labelRes),
            subtitle = stringResource(QrComplexityOption.HIGH.subtitleRes),
            testTag = "complexity_option_high"
        )
    )

    val resolutionOptions = listOf(
        SegmentedOption(
            value = QrResolutionOption.LOW,
            title = stringResource(QrResolutionOption.LOW.labelRes),
            subtitle = stringResource(R.string.resolution_px_format, QrResolutionOption.LOW.pixels),
            testTag = "resolution_option_low"
        ),
        SegmentedOption(
            value = QrResolutionOption.MEDIUM,
            title = stringResource(QrResolutionOption.MEDIUM.labelRes),
            subtitle = stringResource(R.string.resolution_px_format, QrResolutionOption.MEDIUM.pixels),
            testTag = "resolution_option_medium"
        ),
        SegmentedOption(
            value = QrResolutionOption.HIGH,
            title = stringResource(QrResolutionOption.HIGH.labelRes),
            subtitle = stringResource(R.string.resolution_px_format, QrResolutionOption.HIGH.pixels),
            testTag = "resolution_option_high"
        )
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.section_qr_complexity),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryInk
                    )
                    Text(
                        text = stringResource(selectedComplexity.hintRes),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = palette.secondaryInk
                    )
                }
                AnimatedSlidingSegmentedControl(
                    options = complexityOptions,
                    selectedValue = selectedComplexity,
                    onSelect = onSelectComplexity
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.section_resolution),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryInk
                    )
                    Text(
                        text = stringResource(R.string.resolution_px_format, selectedResolution.pixels),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryInk
                    )
                }
                AnimatedSlidingSegmentedControl(
                    options = resolutionOptions,
                    selectedValue = selectedResolution,
                    onSelect = onSelectResolution
                )
            }
        }
    }
}

@Composable
private fun BottomSaveActionDock(
    hasContent: Boolean,
    saveState: SaveState,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = QuickQrTheme.palette
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    val isSuccess = saveState is SaveState.Success
    val isSaving = saveState is SaveState.Saving
    val isEnabled = hasContent && !isSaving

    val buttonContainerColor by animateColorAsState(
        targetValue = when {
            isSuccess -> palette.emerald
            hasContent -> palette.primaryActionFill
            else -> palette.primaryActionFill.copy(alpha = 0.38f)
        },
        animationSpec = spring(stiffness = 420f),
        label = "cta_bg_color"
    )

    val buttonContentColor by animateColorAsState(
        targetValue = when {
            isSuccess -> Color.White
            hasContent -> palette.primaryActionContent
            else -> palette.primaryActionContent.copy(alpha = 0.85f)
        },
        animationSpec = spring(stiffness = 420f),
        label = "cta_content_color"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .tactilePressScale(interactionSource = interactionSource, enabled = isEnabled)
                .clip(RoundedCornerShape(18.dp))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = isEnabled,
                    role = Role.Button,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSaveClick()
                    }
                )
                .testTag("save_gallery_button"),
            shape = RoundedCornerShape(18.dp),
            color = buttonContainerColor
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (saveState) {
                    is SaveState.Saving -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = buttonContentColor,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.size(10.dp))
                        Text(
                            text = stringResource(R.string.action_saving),
                            style = MaterialTheme.typography.labelLarge,
                            color = buttonContentColor
                        )
                    }
                    is SaveState.Success -> {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = buttonContentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.action_saved_to_gallery),
                            style = MaterialTheme.typography.labelLarge,
                            color = buttonContentColor
                        )
                    }
                    is SaveState.Idle -> {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = buttonContentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.action_save_to_gallery),
                            style = MaterialTheme.typography.labelLarge,
                            color = buttonContentColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickQrSnackbar(
    message: String,
    actionLabel: String?,
    onAction: () -> Unit
) {
    val palette = QuickQrTheme.palette
    Snackbar(
        shape = RoundedCornerShape(16.dp),
        containerColor = if (palette.isDark) palette.card else palette.primaryInk,
        contentColor = if (palette.isDark) palette.primaryInk else Color.White,
        action = if (actionLabel != null) {
            {
                TextButton(
                    onClick = onAction,
                    modifier = Modifier.testTag("snackbar_open_action")
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = palette.emerald
                    )
                }
            }
        } else {
            null
        }
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium
            )
        )
    }
}

fun readClipboardPlainText(context: Context): String? {
    return try {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return null
        if (!clipboard.hasPrimaryClip()) return null
        val description = clipboard.primaryClipDescription
        val supportsText = description?.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) == true ||
            description?.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML) == true ||
            description == null
        if (!supportsText) return null
        val clip = clipboard.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        clip.getItemAt(0)?.coerceToText(context)?.toString()?.takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

private fun openUriInGallery(context: Context, uri: Uri): Boolean {
    return try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "image/png")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}
