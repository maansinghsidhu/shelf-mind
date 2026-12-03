package io.appfactory.shelfmind.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.domain.ExpiryDateParser
import io.appfactory.shelfmind.ui.screens.HudState
import io.appfactory.shelfmind.ui.theme.hintItalic

/** Locked-feature card that opens the Pro preview sheet in one tap. */
@Composable
fun ProLockedCard(title: String, body: String, onUnlock: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Lock, null, tint = MaterialTheme.colorScheme.tertiary)
                Text(title, style = MaterialTheme.typography.titleLarge)
            }
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onUnlock, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(
                    stringResource(R.string.pro_locked_btn_preview),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Dual-Target Live Vision HUD Card. Free = offline barcode; Pro = barcode + stamped expiry OCR
 * with live Canvas AR bounding-box highlights and photo gallery scanning.
 */
@Composable
fun LiveScannerCard(
    pro: Boolean,
    hud: HudState,
    onFrame: suspend (Bitmap, Boolean) -> Unit,
    onPickPhotoUri: (Uri) -> Unit,
    modifier: Modifier = Modifier,
    isScanningPhoto: Boolean = false,
) {
    val context = LocalContext.current
    var open by rememberSaveable { mutableStateOf(false) }
    var torch by rememberSaveable { mutableStateOf(false) }
    var frozen by rememberSaveable { mutableStateOf(false) }
    var unavailable by remember { mutableStateOf(false) }
    val camPerm =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            open = granted
        }
    val photoPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let(onPickPhotoUri)
        }
    val haptics = rememberHaptics()
    val subtitle =
        stringResource(
            if (pro) R.string.scan_hud_subtitle_pro else R.string.scan_hud_subtitle_free,
        )

    Card(modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(if (pro) R.string.scan_hud_title_pro else R.string.scan_hud_title_free),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.hintItalic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (isScanningPhoto) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (open && !unavailable) {
                ScannerViewport(
                    pro = pro,
                    hud = hud,
                    torch = torch,
                    frozen = frozen,
                    onTorchToggle = {
                        torch = it
                        haptics.tick()
                    },
                    onFreezeToggle = {
                        frozen = !frozen
                        haptics.tick()
                    },
                    onFrame = onFrame,
                    onCameraUnavailable = { unavailable = true },
                )
            } else if (unavailable) {
                Text(
                    stringResource(R.string.scan_camera_unavailable),
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
            ScannerActionButtons(
                cameraActive = open && !unavailable,
                onOpenCamera = {
                    unavailable = false
                    val perm = Manifest.permission.CAMERA
                    val granted = ContextCompat.checkSelfPermission(context, perm) ==
                        PackageManager.PERMISSION_GRANTED
                    if (granted) open = true else camPerm.launch(perm)
                },
                onCloseCamera = { open = false },
                onPickPhoto = { photoPicker.launch("image/*") },
            )
            ScannerEngineFooter(hud = hud)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScannerActionButtons(
    cameraActive: Boolean,
    onOpenCamera: () -> Unit,
    onCloseCamera: () -> Unit,
    onPickPhoto: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (cameraActive) {
            OutlinedButton(onClick = onCloseCamera, Modifier.heightIn(min = 48.dp)) {
                Text(
                    stringResource(R.string.scan_btn_close_camera),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Button(onClick = onOpenCamera, Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Filled.CameraAlt, null)
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.scan_btn_live_camera),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        OutlinedButton(onClick = onPickPhoto, Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Filled.PhotoLibrary, null)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.scan_btn_photo), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ScannerEngineFooter(hud: HudState) {
    if (hud.engineName.isEmpty()) return
    val footerColor =
        if (hud.locked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val res =
        if (hud.locked) R.string.scan_engine_footer_locked_format else R.string.scan_engine_footer_format
    Text(
        stringResource(res, hud.engineName, hud.frames),
        style = MaterialTheme.typography.labelSmall,
        color = footerColor,
    )
}

@Composable
private fun ScannerViewport(
    pro: Boolean,
    hud: HudState,
    torch: Boolean,
    frozen: Boolean,
    onTorchToggle: (Boolean) -> Unit,
    onFreezeToggle: () -> Unit,
    onFrame: suspend (Bitmap, Boolean) -> Unit,
    onCameraUnavailable: () -> Unit,
) {
    Box(Modifier.fillMaxWidth().height(256.dp).clip(RoundedCornerShape(24.dp))) {
        CameraPreview(
            torchEnabled = torch,
            isFrozen = frozen,
            onFrameBitmap = { bmp -> onFrame(bmp, pro) },
            onCameraUnavailable = onCameraUnavailable,
            modifier = Modifier.fillMaxSize(),
        )
        LiveVisionHudOverlay(
            hud = hud,
            pro = pro,
            frozen = frozen,
            modifier = Modifier.fillMaxSize(),
        )
        Row(
            Modifier.align(Alignment.TopStart).padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            HudChip(
                stringResource(R.string.scan_chip_barcode_label),
                hud.barcode ?: stringResource(R.string.scan_chip_barcode_scanning),
                hud.barcode != null,
            )
            if (pro) {
                HudChip(
                    stringResource(R.string.scan_chip_date_label),
                    hud.parsed?.date?.toString() ?: stringResource(R.string.scan_chip_date_hunting),
                    hud.parsed != null,
                )
            }
        }
        val freezeDescription =
            stringResource(if (frozen) R.string.scan_cd_resume_camera else R.string.scan_cd_pause_camera)
        Row(
            modifier =
            Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(
                onClick = onFreezeToggle,
                modifier = Modifier.size(48.dp).semantics { contentDescription = freezeDescription },
            ) {
                Icon(if (frozen) Icons.Filled.PlayArrow else Icons.Filled.Pause, null, tint = Color.White)
            }
            IconToggleButton(
                checked = torch,
                onCheckedChange = onTorchToggle,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    Icons.Filled.FlashlightOn,
                    stringResource(R.string.scan_cd_torch),
                    tint = if (torch) Color(0xFFFFE082) else Color.White,
                )
            }
        }
    }
}

@Composable
private fun LiveVisionHudOverlay(hud: HudState, pro: Boolean, frozen: Boolean, modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "hudBeam")
    val sweepY by infinite.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(1900, easing = LinearEasing), RepeatMode.Reverse),
        label = "scanBeam",
    )
    val sage = MaterialTheme.colorScheme.primary
    val amber = MaterialTheme.colorScheme.secondary
    val matchedIndices = remember(hud.tokens, hud.parsed) {
        ExpiryDateParser.matchingTokenIndices(hud.tokens, hud.parsed)
    }
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val marginX = w * 0.10f
        val marginY = h * 0.22f
        val bracketLen = 22.dp.toPx()
        val bracketColor = if (hud.locked) Color(0xFF8FD0A9) else Color.White.copy(alpha = 0.85f)
        val stroke = 3.dp.toPx()

        // Corner brackets
        val corners = listOf(
            Offset(marginX, marginY) to (1f to 1f),
            Offset(w - marginX, marginY) to (-1f to 1f),
            Offset(marginX, h - marginY) to (1f to -1f),
            Offset(w - marginX, h - marginY) to (-1f to -1f),
        )
        corners.forEach { (pt, dir) ->
            drawLine(bracketColor, pt, Offset(pt.x + bracketLen * dir.first, pt.y), stroke, StrokeCap.Round)
            drawLine(bracketColor, pt, Offset(pt.x, pt.y + bracketLen * dir.second), stroke, StrokeCap.Round)
        }

        if (!frozen && !hud.locked) {
            val y = h * sweepY
            drawLine(
                color = sage.copy(alpha = 0.65f),
                start = Offset(marginX, y),
                end = Offset(w - marginX, y),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        if (pro) {
            hud.tokens.forEachIndexed { index, token ->
                val box = token.box ?: return@forEachIndexed
                val isDateMatch = index in matchedIndices
                val left = box.left * w
                val top = box.top * h
                val boxW = ((box.right - box.left) * w).coerceAtLeast(8f)
                val boxH = ((box.bottom - box.top) * h).coerceAtLeast(8f)
                val color = if (isDateMatch) amber else Color.White.copy(alpha = 0.35f)
                if (isDateMatch) {
                    drawRoundRect(
                        color = amber.copy(alpha = 0.22f),
                        topLeft = Offset(left, top),
                        size = Size(boxW, boxH),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(left, top),
                    size = Size(boxW, boxH),
                    cornerRadius = CornerRadius(6f, 6f),
                    style = Stroke(width = if (isDateMatch) 2.5.dp.toPx() else 1.dp.toPx()),
                )
            }
        }
    }
}

@Composable
private fun HudChip(label: String, value: String, hit: Boolean) {
    val bg =
        if (hit) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f)
        }
    val fg =
        if (hit) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
    ) {
        Text(
            text = stringResource(R.string.scan_chip_format, label, value),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}
