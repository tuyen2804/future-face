package com.hlt.facelab.ui.photoedit

import androidx.compose.ui.graphics.Color

sealed class EditorState {
    object Analyzing : EditorState()
    object Idle : EditorState()
    data class Processing(val message: String) : EditorState()
}

enum class FilterCategory(val displayName: String) {
    AGE("Age"),
    BEARD("Beard"),
    HAIR("Hair"),
    RESHAPE("Reshape")
}

data class FilterVariant(
    val id: String,
    val displayName: String,
    val category: FilterCategory,
    val previewImageRes: Int,
    val isPro: Boolean = false
)

data class PhotoEditUiState(
    val state: EditorState = EditorState.Analyzing,
    val selectedCategory: FilterCategory = FilterCategory.AGE,
    val selectedFilterId: String = "none",
    val genderMode: Boolean = false, // false = Female, true = Male
    val isUserPro: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false
)
