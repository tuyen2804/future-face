package com.hlt.facelab.ui.photoedit

import android.app.Application
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hlt.facelab.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.ArrayDeque
import java.io.File
import java.io.FileOutputStream

sealed class ImageSource {
    data class Resource(val resId: Int) : ImageSource()
    data class UriSource(val uriString: String) : ImageSource()
}

class PhotoEditViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(PhotoEditUiState())
    val uiState: StateFlow<PhotoEditUiState> = _uiState.asStateFlow()

    // History stacks for Undo / Redo (Filter IDs)
    private val appliedHistory = ArrayDeque<String>()
    private val undoneHistory = ArrayDeque<String>()

    // History stacks for actual loaded image states (supports web URLs seamlessly)
    private val appliedHistorySources = ArrayDeque<ImageSource>()
    private val undoneHistorySources = ArrayDeque<ImageSource>()

    // Dynamic Image Sources
    private val _baseImageSource = MutableStateFlow<ImageSource>(ImageSource.Resource(R.drawable.surveylib_male_18_24))
    val baseImageSource: StateFlow<ImageSource> = _baseImageSource.asStateFlow()

    private val _currentImageSource = MutableStateFlow<ImageSource>(ImageSource.Resource(R.drawable.surveylib_male_18_24))
    val currentImageSource: StateFlow<ImageSource> = _currentImageSource.asStateFlow()

    // Pre-defined variants for Age, Beard, Hair, Reshape
    val ageVariants = listOf(
        FilterVariant("none", "None", FilterCategory.AGE, R.drawable.surveylib_male_18_24),
        FilterVariant("young_f", "Young", FilterCategory.AGE, R.drawable.surveylib_female_18_24),
        FilterVariant("old_v3_f", "Golden Years", FilterCategory.AGE, R.drawable.surveylib_aging_video_male),
        FilterVariant("child", "Child", FilterCategory.AGE, R.drawable.surveylib_female_18_24)
    )

    val beardVariants = listOf(
        FilterVariant("none", "None", FilterCategory.BEARD, R.drawable.surveylib_male_18_24),
        FilterVariant("beard", "Stubble", FilterCategory.BEARD, R.drawable.surveylib_beard_makeover_male),
        FilterVariant("beard_female", "Full Beard", FilterCategory.BEARD, R.drawable.surveylib_beard_makeover_male, isPro = true)
    )

    val hairVariants = listOf(
        FilterVariant("none", "None", FilterCategory.HAIR, R.drawable.surveylib_male_18_24),
        FilterVariant("hair", "Long Hair", FilterCategory.HAIR, R.drawable.surveylib_hair_style_male),
        FilterVariant("short", "Short Hair", FilterCategory.HAIR, R.drawable.surveylib_male_18_24),
        FilterVariant("hair_colors", "Wavy Hair", FilterCategory.HAIR, R.drawable.surveylib_hair_color_female, isPro = true)
    )

    val reshapeVariants = listOf(
        FilterVariant("none", "None", FilterCategory.RESHAPE, R.drawable.surveylib_male_18_24),
        FilterVariant("sizes", "Dotted Reshape", FilterCategory.RESHAPE, R.drawable.newsurvey_female_faceshape),
        FilterVariant("reshape", "Slim Cheek", FilterCategory.RESHAPE, R.drawable.newsurvey_female_faceshape, isPro = true)
    )

    fun initImage(uri: String?, resId: Int) {
        val source = if (uri != null) ImageSource.UriSource(uri) else ImageSource.Resource(resId)
        _baseImageSource.value = source
        _currentImageSource.value = source
        appliedHistory.clear()
        undoneHistory.clear()
        appliedHistorySources.clear()
        undoneHistorySources.clear()
        simulateAnalyzing()
    }

    private fun simulateAnalyzing() {
        viewModelScope.launch {
            _uiState.update { it.copy(state = EditorState.Analyzing) }
            delay(1200) // Simulate fast face landmark detection
            _uiState.update { it.copy(state = EditorState.Idle) }
        }
    }

    fun selectCategory(category: FilterCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun toggleGenderMode() {
        _uiState.update { currentState ->
            val newGender = !currentState.genderMode
            // Update preview image depending on gender selection (if using resource mode)
            if (_baseImageSource.value is ImageSource.Resource) {
                val defaultPreview = if (newGender) R.drawable.surveylib_male_18_24 else R.drawable.surveylib_female_18_24
                _baseImageSource.value = ImageSource.Resource(defaultPreview)
                _currentImageSource.value = ImageSource.Resource(defaultPreview)
            }
            currentState.copy(genderMode = newGender)
        }
    }

    /**
     * Helper utility to write raw ImageSource binary out into a real local Cache File
     * to avoid FileNotFoundException during OkHttp binary S3 uploads.
     */
    private fun createTempFileFromSource(source: ImageSource): File {
        val context = getApplication<Application>()
        val tempFile = File(context.cacheDir, "temp_upload_face.jpg")
        try {
            val inputStream = when (source) {
                is ImageSource.Resource -> context.resources.openRawResource(source.resId)
                is ImageSource.UriSource -> context.contentResolver.openInputStream(Uri.parse(source.uriString))
            }
            if (inputStream != null) {
                FileOutputStream(tempFile).use { output ->
                    inputStream.use { input ->
                        input.copyTo(output)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return tempFile
    }

    fun applyFilter(variant: FilterVariant) {
        if (variant.isPro && !_uiState.value.isUserPro) {
            // Trigger pro redirection
            return
        }

        viewModelScope.launch {
            try {
                // Export base image out into a real cache file
                val tempFile = createTempFileFromSource(_baseImageSource.value)

                // 1. Upload local photo to secure S3 storage and fetch state
                _uiState.update { it.copy(state = EditorState.Processing("Uploading image to secure S3 server...")) }
                val (imageId, faceId, correlationId) = FaceLabApiClient.uploadPhotoAndFetchState(tempFile)

                // 2. Initiate Cloud AI Filter Generation Job on FaceLab servers
                _uiState.update { it.copy(state = EditorState.Processing("Applying AI ${variant.displayName} filter...")) }
                val jobId = FaceLabApiClient.applyFilter(imageId, faceId, variant.id, correlationId)

                // 3. Poll status recursively until process complete and retrieve URL
                _uiState.update { it.copy(state = EditorState.Processing("Generating AI face models...")) }
                val resultUrl = FaceLabApiClient.pollJobStatus(jobId)

                // Push to history
                appliedHistory.push(variant.id)
                undoneHistory.clear() // Clear redo stack on new action

                val processedSource = ImageSource.UriSource(resultUrl)
                appliedHistorySources.push(processedSource)
                undoneHistorySources.clear()

                // Update workspace with the actual returned AI processed web URL!
                _currentImageSource.value = processedSource

                _uiState.update {
                    it.copy(
                        state = EditorState.Idle,
                        selectedFilterId = variant.id,
                        canUndo = true,
                        canRedo = false
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _uiState.update {
                    it.copy(state = EditorState.Idle)
                }
            }
        }
    }

    fun undo() {
        if (appliedHistory.isEmpty() || appliedHistorySources.isEmpty()) return

        val undoneId = appliedHistory.pop()
        undoneHistory.push(undoneId)

        val undoneSource = appliedHistorySources.pop()
        undoneHistorySources.push(undoneSource)

        // Restore to previous processed URL, or base original if stack is empty
        val previousSource = if (appliedHistorySources.isEmpty()) {
            _baseImageSource.value
        } else {
            appliedHistorySources.peek()
        }

        _currentImageSource.value = previousSource

        val previousFilterId = if (appliedHistory.isEmpty()) "none" else appliedHistory.peek()
        _uiState.update {
            it.copy(
                selectedFilterId = previousFilterId,
                canUndo = appliedHistory.isNotEmpty(),
                canRedo = true
            )
        }
    }

    fun redo() {
        if (undoneHistory.isEmpty() || undoneHistorySources.isEmpty()) return

        val redoneId = undoneHistory.pop()
        appliedHistory.push(redoneId)

        val redoneSource = undoneHistorySources.pop()
        appliedHistorySources.push(redoneSource)

        // Re-display the popped redo source
        _currentImageSource.value = redoneSource

        _uiState.update {
            it.copy(
                selectedFilterId = redoneId,
                canUndo = true,
                canRedo = undoneHistory.isNotEmpty()
            )
        }
    }

    fun toggleSubscription() {
        _uiState.update { it.copy(isUserPro = !it.isUserPro) }
    }
}
