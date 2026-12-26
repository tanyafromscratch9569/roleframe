package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.HistoryStore
import com.example.data.MediaExportHelper
import com.example.data.PortraitRepository
import com.example.model.AppScreen
import com.example.model.PortraitSlot
import com.example.model.Profession
import com.example.model.ProfessionCatalog
import com.example.model.SavedCollection
import com.example.model.SlotStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

data class RoleFrameUiState(
    val currentScreen: AppScreen = AppScreen.Studio,
    val selectedPhotoUri: Uri? = null,
    val sourceBitmap: Bitmap? = null,
    val isDecodingPhoto: Boolean = false,
    val activePackId: String? = ProfessionCatalog.packs.first().id,
    val selectedProfessions: List<Profession> = ProfessionCatalog.defaultFive(),
    val slots: List<PortraitSlot> = ProfessionCatalog.defaultFive().map { PortraitSlot(it) },
    val isGenerating: Boolean = false,
    val isSavingAll: Boolean = false,
    val isSharingCollage: Boolean = false,
    val inspectedSlotIndex: Int? = null,
    val showCustomizeSheet: Boolean = false,
    val archive: List<SavedCollection> = emptyList(),
    val activeCollectionSaved: Boolean = false,
) {
    val completedCount: Int
        get() = slots.count { it.status is SlotStatus.Success }

    val failedCount: Int
        get() = slots.count { it.status is SlotStatus.Error }

    val canGenerate: Boolean
        get() = sourceBitmap != null && selectedProfessions.size == 5 && !isDecodingPhoto
}

sealed interface UiToastEvent {
    data class Message(val text: String) : UiToastEvent
}

class RoleFrameViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val repository = PortraitRepository()
    private val historyStore = HistoryStore(application.applicationContext)

    private val _uiState = MutableStateFlow(RoleFrameUiState())
    val uiState: StateFlow<RoleFrameUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiToastEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<UiToastEvent> = _events.asSharedFlow()

    private var generationJob: Job? = null

    init {
        refreshArchive()
    }

    fun refreshArchive() {
        viewModelScope.launch {
            val loaded = historyStore.loadCollections()
            _uiState.update { it.copy(archive = loaded) }
        }
    }

    fun navigateTo(screen: AppScreen) {
        _uiState.update { it.copy(currentScreen = screen, inspectedSlotIndex = null) }
    }

    fun navigateBack(): Boolean {
        val state = _uiState.value
        if (state.inspectedSlotIndex != null) {
            _uiState.update { it.copy(inspectedSlotIndex = null) }
            return true
        }
        if (state.showCustomizeSheet) {
            _uiState.update { it.copy(showCustomizeSheet = false) }
            return true
        }
        if (state.currentScreen == AppScreen.Results) {
            _uiState.update { it.copy(currentScreen = AppScreen.Studio) }
            return true
        }
        if (state.currentScreen == AppScreen.Archive) {
            _uiState.update { it.copy(currentScreen = AppScreen.Studio) }
            return true
        }
        return false
    }

    fun onPhotoSelected(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDecodingPhoto = true, selectedPhotoUri = uri) }
            val decoded = repository.decodeAndNormalizeBitmap(getApplication(), uri)
            if (decoded != null) {
                _uiState.update {
                    it.copy(
                        sourceBitmap = decoded,
                        isDecodingPhoto = false,
                        activeCollectionSaved = false
                    )
                }
            } else {
                _uiState.update { it.copy(isDecodingPhoto = false) }
                emitToast(getApplication<Application>().getString(R.string.error_decode_image))
            }
        }
    }

    fun selectPack(packId: String) {
        val pack = ProfessionCatalog.packs.firstOrNull { it.id == packId } ?: return
        val roles = pack.professionIds.mapNotNull(ProfessionCatalog::byId)
        if (roles.size == 5) {
            _uiState.update {
                it.copy(
                    activePackId = packId,
                    selectedProfessions = roles
                )
            }
        }
    }

    fun toggleCustomizeSheet(visible: Boolean) {
        _uiState.update { it.copy(showCustomizeSheet = visible) }
    }

    fun toggleProfessionSelection(profession: Profession) {
        _uiState.update { state ->
            val current = state.selectedProfessions.toMutableList()
            val existingIndex = current.indexOfFirst { it.id == profession.id }
            if (existingIndex >= 0) {
                if (current.size > 1) current.removeAt(existingIndex)
            } else if (current.size < 5) {
                current.add(profession)
            } else {
                // Replace the last slot so users can swap effortlessly even at 5 selected.
                current[current.lastIndex] = profession
            }

            val matchedPack = ProfessionCatalog.packs.firstOrNull { pack ->
                pack.professionIds.toSet() == current.map { it.id }.toSet()
            }?.id

            state.copy(
                selectedProfessions = current,
                activePackId = matchedPack
            )
        }
    }

    fun startGeneration() {
        val state = _uiState.value
        val source = state.sourceBitmap
        if (source == null) {
            emitToast(getApplication<Application>().getString(R.string.error_no_photo))
            return
        }
        if (state.selectedProfessions.size != 5) {
            emitToast("Please choose exactly 5 professions.")
            return
        }

        generationJob?.cancel()
        val chosenRoles = state.selectedProfessions.toList()
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.Results,
                isGenerating = true,
                activeCollectionSaved = false,
                inspectedSlotIndex = null,
                slots = chosenRoles.map { role ->
                    PortraitSlot(profession = role, status = SlotStatus.Generating)
                }
            )
        }

        generationJob = viewModelScope.launch {
            // Run at most 2 image generations concurrently for speed without bursting rate limits.
            val semaphore = Semaphore(2)
            val jobs = chosenRoles.mapIndexed { index, profession ->
                async {
                    semaphore.withPermit {
                        val result = repository.transformToProfession(source, profession)
                        updateSlotStatus(index) {
                            result.fold(
                                onSuccess = { bitmap -> SlotStatus.Success(bitmap) },
                                onFailure = { err ->
                                    SlotStatus.Error(
                                        err.message ?: "Failed to create ${profession.title}."
                                    )
                                }
                            )
                        }
                    }
                }
            }
            jobs.awaitAll()

            _uiState.update { it.copy(isGenerating = false) }
            persistCurrentCollectionIfReady()
        }
    }

    fun retrySlot(index: Int) {
        val state = _uiState.value
        val source = state.sourceBitmap ?: run {
            emitToast("Original photo not available. Pick a new photo in Studio.")
            return
        }
        val slot = state.slots.getOrNull(index) ?: return

        viewModelScope.launch {
            updateSlotStatus(index) { SlotStatus.Generating }
            _uiState.update { it.copy(isGenerating = true) }
            val result = repository.transformToProfession(source, slot.profession)
            updateSlotStatus(index) {
                result.fold(
                    onSuccess = { bitmap -> SlotStatus.Success(bitmap) },
                    onFailure = { err ->
                        SlotStatus.Error(err.message ?: "Failed to recreate ${slot.profession.title}.")
                    }
                )
            }
            val stillBusy = _uiState.value.slots.any { it.status is SlotStatus.Generating }
            _uiState.update { it.copy(isGenerating = stillBusy) }
            if (!stillBusy) {
                persistCurrentCollectionIfReady()
            }
        }
    }

    fun openInspector(index: Int) {
        if (_uiState.value.slots.getOrNull(index)?.status is SlotStatus.Success) {
            _uiState.update { it.copy(inspectedSlotIndex = index) }
        }
    }

    fun closeInspector() {
        _uiState.update { it.copy(inspectedSlotIndex = null) }
    }

    fun saveSlotToGallery(index: Int) {
        val slot = _uiState.value.slots.getOrNull(index) ?: return
        val status = slot.status as? SlotStatus.Success ?: return
        viewModelScope.launch {
            val result = MediaExportHelper.saveBitmapToGallery(
                context = getApplication(),
                bitmap = status.bitmap,
                displayName = slot.profession.title
            )
            result.fold(
                onSuccess = {
                    updateSlotStatus(index) { status.copy(isSavedToGallery = true) }
                    emitToast(getApplication<Application>().getString(R.string.saved_to_gallery))
                },
                onFailure = {
                    emitToast(getApplication<Application>().getString(R.string.save_failed))
                }
            )
        }
    }

    fun saveAllToGallery() {
        val state = _uiState.value
        if (state.isSavingAll) return
        val readyIndices = state.slots.mapIndexedNotNull { idx, slot ->
            val ok = slot.status as? SlotStatus.Success
            if (ok != null && !ok.isSavedToGallery) idx to (slot.profession.title to ok.bitmap) else null
        }
        val alreadyAllSaved = readyIndices.isEmpty() && state.completedCount > 0
        if (alreadyAllSaved) {
            emitToast("All ready portraits are already saved to Gallery.")
            return
        }
        if (readyIndices.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingAll = true) }
            var savedCount = 0
            for ((index, pair) in readyIndices) {
                val res = MediaExportHelper.saveBitmapToGallery(
                    context = getApplication(),
                    bitmap = pair.second,
                    displayName = pair.first
                )
                if (res.isSuccess) {
                    savedCount++
                    updateSlotStatus(index) { current ->
                        if (current is SlotStatus.Success) current.copy(isSavedToGallery = true) else current
                    }
                }
            }
            _uiState.update { it.copy(isSavingAll = false) }
            if (savedCount > 0) {
                emitToast(
                    getApplication<Application>().getString(R.string.saved_all_to_gallery, savedCount)
                )
            } else {
                emitToast(getApplication<Application>().getString(R.string.save_failed))
            }
        }
    }

    fun shareSlot(index: Int) {
        val slot = _uiState.value.slots.getOrNull(index) ?: return
        val status = slot.status as? SlotStatus.Success ?: return
        viewModelScope.launch {
            val res = MediaExportHelper.shareBitmap(
                context = getApplication(),
                bitmap = status.bitmap,
                fileName = slot.profession.title,
                caption = "Reimagined as a ${slot.profession.title} with RoleFrame"
            )
            if (res.isFailure) {
                emitToast(getApplication<Application>().getString(R.string.share_failed))
            }
        }
    }

    fun shareFivePackCollage() {
        val state = _uiState.value
        val ready = state.slots.mapNotNull { slot ->
            val ok = slot.status as? SlotStatus.Success
            ok?.let { slot.profession.title to it.bitmap }
        }
        if (ready.isEmpty() || state.isSharingCollage) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSharingCollage = true) }
            try {
                val collage = MediaExportHelper.buildFivePackCollage(getApplication(), ready)
                val res = MediaExportHelper.shareBitmap(
                    context = getApplication(),
                    bitmap = collage,
                    fileName = "five_lives_pack",
                    caption = "One photo, five lives — created with RoleFrame"
                )
                if (res.isFailure) {
                    emitToast(getApplication<Application>().getString(R.string.share_failed))
                }
            } finally {
                _uiState.update { it.copy(isSharingCollage = false) }
            }
        }
    }

    fun openArchivedCollection(collection: SavedCollection) {
        viewModelScope.launch {
            val orig = collection.originalPath?.let { historyStore.loadBitmapFromPath(it) }
            val loadedSlots = collection.imagePaths.mapIndexedNotNull { idx, path ->
                val bmp = historyStore.loadBitmapFromPath(path) ?: return@mapIndexedNotNull null
                val title = collection.professionTitles.getOrElse(idx) { "Portrait ${idx + 1}" }
                val matched = ProfessionCatalog.all.firstOrNull {
                    it.title.equals(title, ignoreCase = true)
                } ?: ProfessionCatalog.all.first().copy(id = "saved_$idx", title = title)
                PortraitSlot(
                    profession = matched,
                    status = SlotStatus.Success(bmp, isSavedToGallery = false)
                )
            }
            if (loadedSlots.isNotEmpty()) {
                _uiState.update {
                    it.copy(
                        sourceBitmap = orig ?: it.sourceBitmap,
                        slots = loadedSlots,
                        isGenerating = false,
                        activeCollectionSaved = true,
                        currentScreen = AppScreen.Results
                    )
                }
            }
        }
    }

    fun shareArchivedCollage(collection: SavedCollection) {
        viewModelScope.launch {
            val items = collection.imagePaths.mapIndexedNotNull { idx, path ->
                val bmp = historyStore.loadBitmapFromPath(path) ?: return@mapIndexedNotNull null
                val title = collection.professionTitles.getOrElse(idx) { "Role ${idx + 1}" }
                title to bmp
            }
            if (items.isEmpty()) return@launch
            val collage = MediaExportHelper.buildFivePackCollage(getApplication(), items)
            val res = MediaExportHelper.shareBitmap(
                context = getApplication(),
                bitmap = collage,
                fileName = "archive_pack",
                caption = "One photo, five lives — created with RoleFrame"
            )
            if (res.isFailure) {
                emitToast(getApplication<Application>().getString(R.string.share_failed))
            }
        }
    }

    fun deleteArchivedCollection(id: String) {
        viewModelScope.launch {
            historyStore.deleteCollection(id)
            refreshArchive()
            emitToast("Collection deleted.")
        }
    }

    private suspend fun persistCurrentCollectionIfReady() {
        val state = _uiState.value
        val ready = state.slots.mapNotNull { slot ->
            val ok = slot.status as? SlotStatus.Success
            ok?.let { slot.profession.title to it.bitmap }
        }
        if (ready.isEmpty()) return
        val packLabel = ProfessionCatalog.packs
            .firstOrNull { it.id == state.activePackId }?.label ?: "Custom 5"
        val saved = historyStore.saveCollection(
            title = packLabel,
            originalBitmap = state.sourceBitmap,
            portraits = ready
        )
        if (saved != null) {
            _uiState.update { it.copy(activeCollectionSaved = true) }
            refreshArchive()
        }
    }

    private fun updateSlotStatus(index: Int, transform: (SlotStatus) -> SlotStatus) {
        _uiState.update { state ->
            val updated = state.slots.toMutableList()
            val slot = updated.getOrNull(index) ?: return@update state
            updated[index] = slot.copy(status = transform(slot.status))
            state.copy(slots = updated)
        }
    }

    private fun emitToast(text: String) {
        _events.tryEmit(UiToastEvent.Message(text))
    }
}
