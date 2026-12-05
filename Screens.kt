package com.taher.wallpaper.ui

import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.graphics.ImageDecoder
import android.net.Uri
import android.widget.ImageView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.DisposableEffect
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.taher.wallpaper.data.CollectionEntity
import com.taher.wallpaper.data.MediaKind
import com.taher.wallpaper.data.ScaleMode
import com.taher.wallpaper.data.WallpaperEntity
import com.taher.wallpaper.data.WallpaperSettings
import com.taher.wallpaper.util.WallpaperLauncher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

// ---------------------------------------------------------------- HOME

@Composable
fun HomeScreen(vm: MainViewModel, onOpen: (Long) -> Unit) {
    val all by vm.wallpapers.collectAsState()
    val recent by vm.recent.collectAsState()
    val s by vm.settings.collectAsState()
    val active = all.find { it.id == s.activeId }
    val ctx = LocalContext.current

    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text("Taher", style = MaterialTheme.typography.headlineLarge)
            Text("Wallpaper Engine · offline", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .glass()
                    .clickable(enabled = active != null) { active?.let { onOpen(it.id) } }
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.56f)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    if (active != null) {
                        WallpaperThumb(active.uri, MediaKind.valueOf(active.kind), Modifier.fillMaxSize())
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Import videos, GIFs or images to begin")
                        }
                    }
                }
                Text(active?.displayName ?: "No wallpaper selected", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    buildString {
                        append(if (s.slideshowCollectionId >= 0) "Slideshow · every ${s.slideshowIntervalSec}s" else "Single wallpaper")
                        append(" · ${"%.2f".format(s.speed)}x")
                        if (s.batterySaver) append(" · battery saver")
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { active?.let { vm.activate(it) }; WallpaperLauncher.openLivePreview(ctx) },
                    enabled = active != null
                ) { Text("Apply live wallpaper") }
                OutlinedButton(onClick = { vm.randomPick() }) {
                    Icon(Icons.Filled.Shuffle, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Random")
                }
            }
        }
        item { Text("Recently used", style = MaterialTheme.typography.titleMedium) }
        item {
            if (recent.isEmpty()) {
                Text("Wallpapers you apply will appear here.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recent, key = { it.id }) { item ->
                        WallpaperThumb(
                            item.uri,
                            MediaKind.valueOf(item.kind),
                            Modifier
                                .size(width = 110.dp, height = 150.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onOpen(item.id) }
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- LIBRARY

@Composable
fun LibraryScreen(vm: MainViewModel, onOpen: (Long) -> Unit) {
    val filtered by vm.filtered.collectAsState()
    val query by vm.query.collectAsState()
    val kind by vm.kindFilter.collectAsState()
    val favOnly by vm.favoritesOnly.collectAsState()
    var renaming by remember { mutableStateOf<WallpaperEntity?>(null) }
    var deleting by remember { mutableStateOf<WallpaperEntity?>(null) }

    val pickFiles = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) vm.importUris(uris)
    }
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let { vm.importFolder(it) }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("My Wallpapers", style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(
                    value = query,
                    onValueChange = { vm.query.value = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Search") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = kind == null, onClick = { vm.kindFilter.value = null }, label = { Text("All") })
                    FilterChip(selected = kind == MediaKind.VIDEO, onClick = { vm.kindFilter.value = MediaKind.VIDEO }, label = { Text("Video") })
                    FilterChip(selected = kind == MediaKind.GIF, onClick = { vm.kindFilter.value = MediaKind.GIF }, label = { Text("GIF") })
                    FilterChip(selected = kind == MediaKind.IMAGE, onClick = { vm.kindFilter.value = MediaKind.IMAGE }, label = { Text("Image") })
                    FilterChip(selected = favOnly, onClick = { vm.favoritesOnly.value = !favOnly }, label = { Text("★ Favorites") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { pickFiles.launch(arrayOf("video/*", "image/*")) }) {
                        Icon(Icons.Filled.UploadFile, null); Spacer(Modifier.width(6.dp)); Text("Import files")
                    }
                    OutlinedButton(onClick = { pickFolder.launch(null) }) {
                        Icon(Icons.Filled.FolderOpen, null); Spacer(Modifier.width(6.dp)); Text("Folder")
                    }
                }
            }
        }
        items(filtered, key = { it.id }) { item ->
            WallpaperCard(
                item = item,
                onOpen = { onOpen(item.id) },
                onFavorite = { vm.toggleFavorite(item) },
                onActivate = { vm.activate(item) },
                onRename = { renaming = item },
                onDelete = { deleting = item }
            )
        }
    }

    renaming?.let { item ->
        NameDialog(
            title = "Rename wallpaper",
            initial = item.displayName,
            onDismiss = { renaming = null },
            onConfirm = { vm.rename(item, it); renaming = null }
        )
    }
    deleting?.let { item ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete “${item.displayName}”?") },
            text = { Text("This removes it from the app. Your original file is not touched.") },
            confirmButton = { TextButton(onClick = { vm.delete(item); deleting = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun WallpaperCard(
    item: WallpaperEntity,
    onOpen: () -> Unit,
    onFavorite: () -> Unit,
    onActivate: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    val kind = MediaKind.valueOf(item.kind)
    Column(
        Modifier
            .glass(RoundedCornerShape(22.dp))
            .clickable(onClick = onOpen)
            .padding(8.dp)
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.7f).clip(RoundedCornerShape(16.dp))) {
            WallpaperThumb(item.uri, kind, Modifier.fillMaxSize())
            IconButton(onClick = onFavorite, modifier = Modifier.align(Alignment.TopEnd)) {
                Icon(
                    if (item.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (item.favorite) MaterialTheme.colorScheme.primary else Color.White
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(item.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(kind.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "More") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Set as active") }, onClick = { menu = false; onActivate() })
                    DropdownMenuItem(text = { Text("Rename") }, onClick = { menu = false; onRename() })
                    DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; onDelete() })
                }
            }
        }
    }
}

// ---------------------------------------------------------------- COLLECTIONS

@Composable
fun CollectionsScreen(vm: MainViewModel) {
    val cols by vm.collections.collectAsState()
    val s by vm.settings.collectAsState()
    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CollectionEntity?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { creating = true },
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("New collection") }
            )
        }
    ) { inner ->
        LazyColumn(
            Modifier.padding(inner).padding(horizontal = 20.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { Text("Collections", style = MaterialTheme.typography.headlineMedium) }
            if (cols.isEmpty()) {
                item {
                    Text(
                        "Create a collection, add images to it, then use it as a slideshow wallpaper.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(cols, key = { it.id }) { c ->
                val isSlideshow = s.slideshowCollectionId == c.id
                Column(Modifier.fillMaxWidth().glass().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(c.name, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { vm.setSlideshow(if (isSlideshow) null else c.id) }) {
                            Text(if (isSlideshow) "Stop slideshow" else "Use as slideshow")
                        }
                        OutlinedButton(onClick = { editing = c }) { Text("Edit items") }
                        IconButton(onClick = { vm.deleteCollection(c.id) }) { Icon(Icons.Filled.Delete, "Delete collection") }
                    }
                }
            }
        }
    }

    if (creating) {
        NameDialog(
            title = "New collection",
            initial = "",
            confirmLabel = "Create",
            onDismiss = { creating = false },
            onConfirm = { vm.createCollection(it); creating = false }
        )
    }
    editing?.let { c -> MembershipDialog(vm, c) { editing = null } }
}

@Composable
private fun MembershipDialog(vm: MainViewModel, c: CollectionEntity, onDone: () -> Unit) {
    val all by vm.wallpapers.collectAsState()
    val members by vm.membership(c.id).collectAsState(initial = emptySet())
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text("Items in “${c.name}”") },
        text = {
            LazyColumn(Modifier.height(360.dp)) {
                items(all, key = { it.id }) { w ->
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            vm.setMember(c.id, w.id, add = w.id !in members)
                        }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = w.id in members, onCheckedChange = null)
                        Text(w.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDone) { Text("Done") } }
    )
}

// ---------------------------------------------------------------- SETTINGS

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val s by vm.settings.collectAsState()
    fun set(block: (WallpaperSettings) -> WallpaperSettings) = vm.updateSettings(block)

    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Text("Settings", style = MaterialTheme.typography.headlineMedium) }

        item {
            SettingsSection("Playback") {
                SliderRow("Speed", s.speed, 0.5f..2f, { "%.2fx".format(it) }) { v -> set { it.copy(speed = v) } }
                SwitchRow("Loop", "Seamless repeat for videos", s.loop) { v -> set { it.copy(loop = v) } }
                SwitchRow("Audio", "Video sound (only if the wallpaper allows it)", !s.muted) { v -> set { it.copy(muted = !v) } }
                Text("Fit / fill", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScaleMode.entries.forEach { mode ->
                        FilterChip(
                            selected = s.scale == mode,
                            onClick = { set { it.copy(scale = mode) } },
                            label = { Text(if (mode == ScaleMode.FIT) "Fit" else "Fill / crop") }
                        )
                    }
                }
            }
        }

        item {
            SettingsSection("Display") {
                SliderRow("Brightness", s.brightness, 0.5f..1.5f, { "%.0f%%".format(it * 100) }) { v -> set { it.copy(brightness = v) } }
                SliderRow("Dim", s.dimPercent.toFloat(), 0f..80f, { "${it.roundToInt()}%" }) { v -> set { it.copy(dimPercent = v.roundToInt()) } }
                Text(
                    "Brightness and dim apply to images and GIFs. Video frames are shown as decoded.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SettingsSection("Slideshow") {
                SliderRow("Interval", s.slideshowIntervalSec.toFloat(), 5f..300f, { "${it.roundToInt()}s" }) { v -> set { it.copy(slideshowIntervalSec = v.roundToInt()) } }
                SwitchRow("Random order", "Shuffle slideshow images", s.randomize) { v -> set { it.copy(randomize = v) } }
            }
        }

        item {
            SettingsSection("Power") {
                SwitchRow("Battery saver", "Pauses video, 15 fps for images and GIFs", s.batterySaver) { v -> set { it.copy(batterySaver = v) } }
            }
        }

        item {
            SettingsSection("Appearance") {
                SwitchRow("Dark theme", null, s.darkTheme) { v -> set { it.copy(darkTheme = v) } }
            }
        }

        item {
            SettingsSection("About the lock screen") {
                Text(
                    "Android renders live wallpapers on the home screen. Most devices do not show a live wallpaper on the lock screen, so the lock screen follows the system setting. Some manufacturers add their own options.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().glass().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        content()
    }
}

// ---------------------------------------------------------------- PREVIEW

@Composable
fun PreviewScreen(vm: MainViewModel, id: Long, onBack: () -> Unit) {
    val all by vm.wallpapers.collectAsState()
    val item = all.find { it.id == id }
    if (item == null) {
        LaunchedPop(onBack)
        return
    }
    val ctx = LocalContext.current
    val kind = MediaKind.valueOf(item.kind)
    var renaming by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text(item.displayName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(Color.Black)
        ) {
            if (kind == MediaKind.VIDEO) VideoPreview(item.uri) else StillPreview(item.uri)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(onClick = { vm.toggleFavorite(item) }) {
                Icon(if (item.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, null)
                Spacer(Modifier.width(6.dp))
                Text(if (item.favorite) "Favorited" else "Favorite")
            }
            IconButton(onClick = { renaming = true }) { Icon(Icons.Filled.Edit, "Rename") }
        }
        if (renaming) {
            NameDialog(
                title = "Rename wallpaper",
                initial = item.displayName,
                onDismiss = { renaming = false },
                onConfirm = { vm.rename(item, it); renaming = false }
            )
        }
        Button(
            onClick = { vm.activate(item); WallpaperLauncher.openLivePreview(ctx) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Set as live wallpaper") }
        Text(
            "Android's own preview opens next. Confirm there to apply. Video audio plays only where the wallpaper allows it.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LaunchedPop(onBack: () -> Unit) {
    androidx.compose.runtime.LaunchedEffect(Unit) { onBack() }
}

@Composable
private fun VideoPreview(uri: String) {
    val ctx = LocalContext.current
    val player = remember(uri) {
        ExoPlayer.Builder(ctx).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    AndroidView(
        factory = { c ->
            PlayerView(c).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                setPlayer(player)
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun StillPreview(uri: String) {
    val ctx = LocalContext.current
    val drawable by produceState<Drawable?>(null, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                ImageDecoder.decodeDrawable(ImageDecoder.createSource(ctx.contentResolver, Uri.parse(uri))) { d, info, _ ->
                    d.setTargetSampleSize(max(1, info.size.width / 1080))
                }
            }.getOrNull()
        }
    }
    val d = drawable ?: return
    AndroidView(
        factory = { c -> ImageView(c).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
        update = { v ->
            v.setImageDrawable(d)
            (d as? AnimatedImageDrawable)?.start()
        },
        modifier = Modifier.fillMaxSize()
    )
}
