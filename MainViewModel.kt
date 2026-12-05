package com.taher.wallpaper.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.taher.wallpaper.TaherApp
import com.taher.wallpaper.data.MediaKind
import com.taher.wallpaper.data.CollectionEntity
import com.taher.wallpaper.data.WallpaperEntity
import com.taher.wallpaper.data.WallpaperSettings
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as TaherApp
    private val repo = app.repository
    private val store = app.settings

    val wallpapers = repo.wallpapers.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val recent = repo.recent.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val collections = repo.collections.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList<CollectionEntity>())
    val settings = store.flow.stateIn(viewModelScope, SharingStarted.Eagerly, WallpaperSettings())

    val query = MutableStateFlow("")
    val kindFilter = MutableStateFlow<MediaKind?>(null)
    val favoritesOnly = MutableStateFlow(false)

    val filtered = combine(wallpapers, query, kindFilter, favoritesOnly) { list, q, kind, favOnly ->
        list.filter {
            (kind == null || it.kind == kind.name) &&
                (!favOnly || it.favorite) &&
                (q.isBlank() || it.displayName.contains(q, ignoreCase = true))
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList<WallpaperEntity>())

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    fun importUris(uris: List<Uri>) = viewModelScope.launch {
        _events.emit("Imported ${repo.importUris(uris)} item(s)")
    }

    fun importFolder(tree: Uri) = viewModelScope.launch {
        _events.emit("Imported ${repo.importFolder(tree)} item(s) from folder")
    }

    fun rename(item: WallpaperEntity, name: String) = viewModelScope.launch {
        repo.update(item.copy(displayName = name.trim().ifBlank { item.displayName }))
    }

    fun delete(item: WallpaperEntity) = viewModelScope.launch {
        repo.delete(item)
        if (settings.value.activeId == item.id) {
            store.update { it.copy(activeId = -1L) }
        }
    }

    fun toggleFavorite(item: WallpaperEntity) = viewModelScope.launch {
        repo.update(item.copy(favorite = !item.favorite))
    }

    fun activate(item: WallpaperEntity) = viewModelScope.launch {
        repo.markUsed(item.id)
        store.update { it.copy(activeId = item.id, slideshowCollectionId = -1L) }
    }

    fun randomPick() = viewModelScope.launch {
        val id = repo.randomId()
        if (id == null) {
            _events.emit("Import wallpapers first")
        } else {
            repo.markUsed(id)
            store.update { it.copy(activeId = id, slideshowCollectionId = -1L) }
        }
    }

    fun createCollection(name: String) = viewModelScope.launch {
        if (name.isNotBlank()) repo.createCollection(name.trim())
    }

    fun deleteCollection(id: Long) = viewModelScope.launch {
        repo.deleteCollection(id)
        if (settings.value.slideshowCollectionId == id) {
            store.update { it.copy(slideshowCollectionId = -1L) }
        }
    }

    fun setSlideshow(collectionId: Long?) = viewModelScope.launch {
        store.update { it.copy(slideshowCollectionId = collectionId ?: -1L) }
    }

    fun membership(collectionId: Long) =
        repo.memberIds(collectionId).map { it.toSet() }

    fun setMember(collectionId: Long, wallpaperId: Long, add: Boolean) = viewModelScope.launch {
        repo.setMember(collectionId, wallpaperId, add)
    }

    fun updateSettings(block: (WallpaperSettings) -> WallpaperSettings) = viewModelScope.launch {
        store.update(block)
    }
}
