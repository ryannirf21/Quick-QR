package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.model.QrComplexityOption
import com.example.model.QrResolutionOption
import com.example.qr.GallerySaver
import com.example.qr.GeneratedQrPreview
import com.example.qr.QrGenerator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface QrPreviewState {
    data object Empty : QrPreviewState
    data object Loading : QrPreviewState
    data class Ready(val preview: GeneratedQrPreview) : QrPreviewState
    data object Error : QrPreviewState
}

sealed interface SaveState {
    data object Idle : SaveState
    data object Saving : SaveState
    data class Success(val savedUri: Uri, val resolutionPx: Int) : SaveState
}

sealed interface QuickQrEvent {
    data class ShowSavedSnackbar(val uri: Uri, val resolutionPx: Int) : QuickQrEvent
    data class ShowErrorSnackbar(@StringRes val messageRes: Int) : QuickQrEvent
}

data class QuickQrUiState(
    val inputText: String = "",
    val clipboardText: String? = null,
    val complexityOption: QrComplexityOption = QrComplexityOption.MEDIUM,
    val resolutionOption: QrResolutionOption = QrResolutionOption.MEDIUM,
    val previewState: QrPreviewState = QrPreviewState.Empty,
    val saveState: SaveState = SaveState.Idle
) {
    val hasContent: Boolean
        get() = inputText.isNotBlank()

    val isLink: Boolean
        get() {
            val trimmed = inputText.trim().lowercase()
            return trimmed.startsWith("http://") ||
                trimmed.startsWith("https://") ||
                trimmed.startsWith("www.")
        }

    val clipboardBannerPreview: String?
        get() {
            val clip = clipboardText?.trim().orEmpty()
            if (clip.isEmpty() || clip == inputText.trim()) return null
            val singleLine = clip.replace(Regex("\\s+"), " ")
            return if (singleLine.length > 28) {
                singleLine.take(27) + "…"
            } else {
                singleLine
            }
        }
}

class QuickQrViewModel(
    private val computeDispatcher: CoroutineDispatcher
) : ViewModel() {

    constructor() : this(Dispatchers.Default)

    private val _uiState = MutableStateFlow(QuickQrUiState())
    val uiState: StateFlow<QuickQrUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<QuickQrEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<QuickQrEvent> = _events.asSharedFlow()

    private var qrGenerationJob: Job? = null
    private var saveSuccessResetJob: Job? = null

    fun onInputChanged(newText: String) {
        if (newText == _uiState.value.inputText) return
        _uiState.update { it.copy(inputText = newText) }
        regenerateQr()
    }

    fun onSharedTextReceived(sharedText: String) {
        val normalized = sharedText.trim()
        if (normalized.isEmpty()) return
        _uiState.update { it.copy(inputText = normalized) }
        regenerateQr()
    }

    fun refreshClipboard(clipboardContent: String?) {
        val sanitized = clipboardContent?.takeIf { it.isNotBlank() }
        if (sanitized != _uiState.value.clipboardText) {
            _uiState.update { it.copy(clipboardText = sanitized) }
        }
    }

    fun pasteFromClipboard(clipboardContent: String?) {
        val textToPaste = clipboardContent?.takeIf { it.isNotBlank() }
            ?: _uiState.value.clipboardText?.takeIf { it.isNotBlank() }

        if (textToPaste == null) {
            _events.tryEmit(QuickQrEvent.ShowErrorSnackbar(R.string.clipboard_empty_notice))
            return
        }

        _uiState.update {
            it.copy(
                inputText = textToPaste,
                clipboardText = textToPaste
            )
        }
        regenerateQr()
    }

    fun clearInput() {
        qrGenerationJob?.cancel()
        _uiState.update {
            it.copy(
                inputText = "",
                previewState = QrPreviewState.Empty
            )
        }
    }

    fun selectComplexity(option: QrComplexityOption) {
        if (option == _uiState.value.complexityOption) return
        _uiState.update { it.copy(complexityOption = option) }
        if (_uiState.value.hasContent) {
            regenerateQr()
        }
    }

    fun selectResolution(option: QrResolutionOption) {
        if (option == _uiState.value.resolutionOption) return
        _uiState.update { it.copy(resolutionOption = option) }
    }

    fun saveToGallery(context: Context) {
        val currentState = _uiState.value
        val content = currentState.inputText.trim()
        if (content.isEmpty() || currentState.saveState is SaveState.Saving) return

        val complexityOption = currentState.complexityOption
        val resolutionOption = currentState.resolutionOption

        viewModelScope.launch {
            _uiState.update { it.copy(saveState = SaveState.Saving) }
            try {
                val exportBitmap = QrGenerator.generateExportBitmap(
                    content = content,
                    complexityOption = complexityOption,
                    resolutionOption = resolutionOption,
                    dispatcher = computeDispatcher
                )
                val result = GallerySaver.saveQrPngToGallery(
                    context = context.applicationContext,
                    bitmap = exportBitmap,
                    resolutionPx = resolutionOption.pixels,
                    complexityTag = complexityOption.fileTag
                )
                result.onSuccess { uri ->
                    _uiState.update {
                        it.copy(saveState = SaveState.Success(uri, resolutionOption.pixels))
                    }
                    _events.tryEmit(QuickQrEvent.ShowSavedSnackbar(uri, resolutionOption.pixels))
                    scheduleSaveStateReset()
                }.onFailure {
                    _uiState.update { it.copy(saveState = SaveState.Idle) }
                    _events.tryEmit(QuickQrEvent.ShowErrorSnackbar(R.string.snackbar_save_error))
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                _uiState.update { it.copy(saveState = SaveState.Idle) }
                _events.tryEmit(QuickQrEvent.ShowErrorSnackbar(R.string.snackbar_save_error))
            }
        }
    }

    fun notifyStoragePermissionDenied() {
        _events.tryEmit(QuickQrEvent.ShowErrorSnackbar(R.string.snackbar_storage_permission_denied))
    }

    private fun scheduleSaveStateReset() {
        saveSuccessResetJob?.cancel()
        saveSuccessResetJob = viewModelScope.launch {
            delay(2200L)
            _uiState.update { state ->
                if (state.saveState is SaveState.Success) {
                    state.copy(saveState = SaveState.Idle)
                } else {
                    state
                }
            }
        }
    }

    private fun regenerateQr() {
        qrGenerationJob?.cancel()
        val state = _uiState.value
        val content = state.inputText.trim()
        if (content.isEmpty()) {
            _uiState.update { it.copy(previewState = QrPreviewState.Empty) }
            return
        }

        qrGenerationJob = viewModelScope.launch {
            if (_uiState.value.previewState is QrPreviewState.Empty) {
                _uiState.update { it.copy(previewState = QrPreviewState.Loading) }
            }
            try {
                val preview = QrGenerator.generatePreview(
                    content = content,
                    complexityOption = state.complexityOption,
                    dispatcher = computeDispatcher
                )
                _uiState.update { it.copy(previewState = QrPreviewState.Ready(preview)) }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                _uiState.update { it.copy(previewState = QrPreviewState.Error) }
            }
        }
    }
}
