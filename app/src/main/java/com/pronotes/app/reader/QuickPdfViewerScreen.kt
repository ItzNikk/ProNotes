package com.pronotes.app.reader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pronotes.app.data.PdfDisplayMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

fun resolvePdfDisplayName(context: Context, uri: Uri): String {
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = c.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "Document.pdf"
}

/**
 * Shown when tapping a PDF from outside ProNotes so the user can choose between
 * an instant zero-import Quick View or importing into their editable Library.
 */
@Composable
fun PdfOpenChoiceDialog(
    pdfName: String,
    onQuickView: () -> Unit,
    onImport: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.PictureAsPdf,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
        },
        title = {
            Text(
                text = pdfName,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Text(
                text = "Open in a temporary Quick View without cluttering your library, or import it as an editable notebook.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Button(onClick = onQuickView, shape = RoundedCornerShape(14.dp)) {
                Text("Quick View")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                OutlinedButton(onClick = onImport, shape = RoundedCornerShape(14.dp)) {
                    Text("Import")
                }
            }
        },
    )
}

/**
 * Fast, lightweight, zero-import temporary PDF reader directly backed by Android's PdfRenderer.
 * Never touches the user's ProNotes library unless they tap Import.
 */
@Composable
fun QuickPdfViewerScreen(
    uri: Uri,
    onBack: () -> Unit,
    onImportToLibrary: (Uri) -> Unit,
) {
    val context = LocalContext.current
    val title = remember(uri) { resolvePdfDisplayName(context, uri) }
    var displayMode by remember { mutableStateOf(PdfDisplayMode.LIGHT) }
    var pageCount by remember { mutableIntStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val renderMutex = remember { Mutex() }
    val pfdHolder = remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    val rendererHolder = remember { mutableStateOf<PdfRenderer?>(null) }
    val pageCache = remember(uri) {
        object : LruCache<Int, Bitmap>(12) {}
    }

    DisposableEffect(uri) {
        onDispose {
            runCatching { rendererHolder.value?.close() }
            runCatching { pfdHolder.value?.close() }
            rendererHolder.value = null
            pfdHolder.value = null
            pageCache.evictAll()
        }
    }

    LaunchedEffect(uri) {
        withContext(Dispatchers.IO) {
            runCatching {
                val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                    ?: error("Unable to open PDF")
                val renderer = PdfRenderer(pfd)
                pfdHolder.value = pfd
                rendererHolder.value = renderer
                pageCount = renderer.pageCount
            }.onFailure { err ->
                errorMsg = if (err is SecurityException) {
                    "This PDF is password-protected or locked."
                } else {
                    err.message ?: "Unable to read this PDF file."
                }
            }
        }
    }

    val listState = rememberLazyListState()
    val currentPage by remember {
        derivedStateOf { (listState.firstVisibleItemIndex + 1).coerceAtLeast(1) }
    }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
        scale = nextScale
        offset = if (nextScale > 1.02f) {
            offset + panChange
        } else {
            Offset.Zero
        }
    }

    val bgColor = when (displayMode) {
        PdfDisplayMode.LIGHT -> MaterialTheme.colorScheme.background
        PdfDisplayMode.WARM -> Color(0xFFF3E8D2)
        PdfDisplayMode.DARK -> Color(0xFF0B0D12)
    }

    val pageColorFilter = remember(displayMode) {
        when (displayMode) {
            PdfDisplayMode.LIGHT -> null
            PdfDisplayMode.WARM -> ColorFilter.colorMatrix(
                androidx.compose.ui.graphics.ColorMatrix(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, -6f,
                        0f, 0.96f, 0f, 0f, -10f,
                        0f, 0f, 0.84f, 0f, -18f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
            PdfDisplayMode.DARK -> ColorFilter.colorMatrix(
                androidx.compose.ui.graphics.ColorMatrix(
                    floatArrayOf(
                        -0.92f, 0f, 0f, 0f, 240f,
                        0f, -0.92f, 0f, 0f, 240f,
                        0f, 0f, -0.92f, 0f, 245f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor),
    ) {
        when {
            errorMsg != null -> {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error)
                    Button(onClick = onBack) { Text("Close") }
                }
            }
            pageCount <= 0 -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            else -> {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(top = 92.dp, bottom = 72.dp, start = 12.dp, end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.2f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.1f
                                    }
                                },
                            )
                        }
                        .transformable(state = transformState, lockRotationOnZoomPan = true)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        },
                ) {
                    items(pageCount) { pageIndex ->
                        val bmp by produceState<Bitmap?>(initialValue = pageCache.get(pageIndex), pageIndex, pageCount) {
                            if (value != null) return@produceState
                            value = withContext(Dispatchers.IO) {
                                pageCache.get(pageIndex)?.let { return@withContext it }
                                renderMutex.withLock {
                                    pageCache.get(pageIndex)?.let { return@withLock it }
                                    val renderer = rendererHolder.value ?: return@withLock null
                                    runCatching {
                                        renderer.openPage(pageIndex).use { page ->
                                            val targetW = 1440
                                            val targetH = ((targetW.toFloat() / page.width.coerceAtLeast(1)) * page.height).toInt().coerceAtLeast(1)
                                            val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                                            val canvas = Canvas(bitmap)
                                            canvas.drawColor(AndroidColor.WHITE)
                                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                            pageCache.put(pageIndex, bitmap)
                                            bitmap
                                        }
                                    }.getOrNull()
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            shadowElevation = 4.dp,
                            color = Color.White,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            val currentBmp = bmp
                            if (currentBmp != null) {
                                Image(
                                    bitmap = currentBmp.asImageBitmap(),
                                    contentDescription = "Page ${pageIndex + 1}",
                                    contentScale = ContentScale.FillWidth,
                                    colorFilter = pageColorFilter,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(currentBmp.width.toFloat() / currentBmp.height.coerceAtLeast(1)),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(420.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top floating header bar
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            tonalElevation = 4.dp,
            shadowElevation = 4.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Quick View (not imported)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { displayMode = displayMode.next() }) {
                    Icon(Icons.Outlined.Brightness6, contentDescription = "Reading tint")
                }
                Spacer(Modifier.width(4.dp))
                Button(
                    onClick = { onImportToLibrary(uri) },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Bottom page indicator pill
        if (pageCount > 0) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp),
            ) {
                Text(
                    text = "Page $currentPage of $pageCount",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}
