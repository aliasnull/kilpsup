package app.aliasnull.klipsup.ui.album

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import app.aliasnull.klipsup.ui.theme.KlipsupColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DeviceMediaItem(
    val uri: Uri,
    val name: String,
    val isVideo: Boolean,
    val durationMs: Long,
    val dateAdded: Long
)

private enum class AlbumFilter(val label: String) {
    ALL("All"),
    VIDEO("Video"),
    PHOTO("Photo")
}

@Composable
fun AlbumPickerScreen(
    onCreateEmptyProject: () -> Unit,
    onConfirmSelection: (List<DeviceMediaItem>) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val requiredPerms = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    var hasPermission by remember {
        mutableStateOf(
            requiredPerms.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
        )
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { map ->
        hasPermission = map.values.any { it }
    }

    var filter by remember { mutableStateOf(AlbumFilter.ALL) }
    var mediaItems by remember { mutableStateOf<List<DeviceMediaItem>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<DeviceMediaItem>() }

    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            loading = true
            mediaItems = queryDeviceMedia(context)
            loading = false
        }
    }

    val visibleItems = remember(mediaItems, filter) {
        when (filter) {
            AlbumFilter.ALL -> mediaItems
            AlbumFilter.VIDEO -> mediaItems.filter { it.isVideo }
            AlbumFilter.PHOTO -> mediaItems.filter { !it.isVideo }
        }
    }

    Scaffold(
        containerColor = KlipsupColors.BgObsidian,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(KlipsupColors.BgObsidian)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = KlipsupColors.TextPrimary)
                    }
                    Text("Album", color = KlipsupColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(48.dp))
                }

                // Filter Tabs: All | Video | Photo
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    AlbumFilter.entries.forEach { tab ->
                        val active = filter == tab
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { filter = tab }
                        ) {
                            Text(
                                text = tab.label,
                                color = if (active) KlipsupColors.AccentCyan else KlipsupColors.TextSecondary,
                                fontSize = 14.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(2.dp)
                                    .background(if (active) KlipsupColors.AccentCyan else Color.Transparent)
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = KlipsupColors.SurfaceCard,
                border = BorderStroke(0.5.dp, KlipsupColors.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = onCreateEmptyProject,
                        border = BorderStroke(1.dp, KlipsupColors.AccentCyan),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = KlipsupColors.AccentCyan, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Empty Project", color = KlipsupColors.AccentCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = { onConfirmSelection(selected.toList()) },
                        enabled = selected.isNotEmpty(),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KlipsupColors.AccentCyan,
                            contentColor = KlipsupColors.BgObsidian,
                            disabledContainerColor = KlipsupColors.SurfaceElevated,
                            disabledContentColor = KlipsupColors.TextMuted
                        )
                    ) {
                        Text(
                            text = if (selected.isEmpty()) "Add" else "Add (${selected.size})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (!hasPermission) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.PermMedia, contentDescription = null, tint = KlipsupColors.AccentCyan, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Allow Gallery Access", color = KlipsupColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Grant photo & video permission to select clips from your device, or tap Empty Project below to create with AI Agent.",
                        color = KlipsupColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { permLauncher.launch(requiredPerms) },
                        colors = ButtonDefaults.buttonColors(containerColor = KlipsupColors.AccentCyan, contentColor = KlipsupColors.BgObsidian)
                    ) {
                        Text("Grant Media Permission", fontWeight = FontWeight.Bold)
                    }
                }
            } else if (loading) {
                CircularProgressIndicator(color = KlipsupColors.AccentCyan, modifier = Modifier.align(Alignment.Center))
            } else if (visibleItems.isEmpty()) {
                Text(
                    text = "No media found. Tap Empty Project below to start.",
                    color = KlipsupColors.TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(visibleItems, key = { it.uri.toString() }) { item ->
                        val selIndex = selected.indexOfFirst { it.uri == item.uri }
                        AlbumGridCell(
                            item = item,
                            selectionNumber = if (selIndex >= 0) selIndex + 1 else null,
                            onToggle = {
                                if (selIndex >= 0) selected.removeAt(selIndex) else selected.add(item)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumGridCell(
    item: DeviceMediaItem,
    selectionNumber: Int?,
    onToggle: () -> Unit
) {
    val context = LocalContext.current
    val thumb by produceState<Bitmap?>(initialValue = null, key1 = item.uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.loadThumbnail(item.uri, Size(280, 280), null)
            }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .background(KlipsupColors.SurfaceCard)
            .clickable(onClick = onToggle)
    ) {
        if (thumb != null) {
            Image(
                bitmap = thumb!!.asImageBitmap(),
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Selection circle (top-right, numbered like KwaiCut/CapCut)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(if (selectionNumber != null) KlipsupColors.AccentCyan else Color.Black.copy(alpha = 0.45f))
                .border(1.5.dp, if (selectionNumber != null) KlipsupColors.AccentCyan else Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selectionNumber != null) {
                Text(
                    text = selectionNumber.toString(),
                    color = KlipsupColors.BgObsidian,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (item.isVideo && item.durationMs > 0) {
            val sec = (item.durationMs / 1000).toInt()
            Text(
                text = String.format("%02d:%02d", sec / 60, sec % 60),
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            )
        }
    }
}

private suspend fun queryDeviceMedia(context: Context): List<DeviceMediaItem> = withContext(Dispatchers.IO) {
    val result = mutableListOf<DeviceMediaItem>()
    val cr = context.contentResolver

    // Query Videos
    runCatching {
        cr.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.DURATION,
                MediaStore.Video.Media.DATE_ADDED
            ),
            null,
            null,
            "${MediaStore.Video.Media.DATE_ADDED} DESC"
        )?.use { c ->
            val idIdx = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameIdx = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val durIdx = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val dateIdx = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            var count = 0
            while (c.moveToNext() && count < 150) {
                val id = c.getLong(idIdx)
                result.add(
                    DeviceMediaItem(
                        uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id),
                        name = c.getString(nameIdx) ?: "video.mp4",
                        isVideo = true,
                        durationMs = c.getLong(durIdx),
                        dateAdded = c.getLong(dateIdx)
                    )
                )
                count++
            }
        }
    }

    // Query Images
    runCatching {
        cr.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.DATE_ADDED
            ),
            null,
            null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )?.use { c ->
            val idIdx = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameIdx = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val dateIdx = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            var count = 0
            while (c.moveToNext() && count < 150) {
                val id = c.getLong(idIdx)
                result.add(
                    DeviceMediaItem(
                        uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id),
                        name = c.getString(nameIdx) ?: "image.jpg",
                        isVideo = false,
                        durationMs = 4000L,
                        dateAdded = c.getLong(dateIdx)
                    )
                )
                count++
            }
        }
    }

    result.sortedByDescending { it.dateAdded }
}
