package com.hlt.facelab.ui.home

data class HomeUiState(
    val feedUiModels: List<FeedSection> = emptyList(),
    val isUserPro: Boolean = false,
    val sessionStartCompleted: Boolean = true,
    val trialReminderAvailable: Boolean = false,
    val feedSurveyAvailable: Boolean = false,
    val photosList: List<String> = emptyList(),
    val storageAccessGranted: Boolean = false
)
