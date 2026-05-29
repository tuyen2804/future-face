package com.hlt.facelab.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadFeedItems()
    }

    private fun loadFeedItems() {
        viewModelScope.launch {
            try {
                val jsonString = getApplication<Application>()
                    .assets
                    .open("android_facelab_feed_items.json")
                    .bufferedReader()
                    .use { it.readText() }

                val feedItemsRemote = Gson().fromJson(jsonString, FeedItemsRemote::class.java)

                _uiState.update { currentState ->
                    currentState.copy(
                        feedUiModels = feedItemsRemote.sections
                    )
                }
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }
    }

    fun toggleSubscription() {
        _uiState.update { currentState ->
            val newProStatus = !currentState.isUserPro
            currentState.copy(
                isUserPro = newProStatus,
                // If user unsubscribes/cancels, trigger survey dialog eligibility
                feedSurveyAvailable = !newProStatus,
                // If user is premium, trial reminder is not needed
                trialReminderAvailable = !newProStatus
            )
        }
    }

    fun setStorageAccess(granted: Boolean) {
        _uiState.update { currentState ->
            currentState.copy(
                storageAccessGranted = granted,
                photosList = if (granted) {
                    // Simulate local gallery photos list
                    listOf(
                        "gallery_pic_1",
                        "gallery_pic_2",
                        "gallery_pic_3",
                        "gallery_pic_4",
                        "gallery_pic_5",
                        "gallery_pic_6"
                    )
                } else {
                    emptyList()
                }
            )
        }
    }

    fun dismissSurvey() {
        _uiState.update { currentState ->
            currentState.copy(feedSurveyAvailable = false)
        }
    }

    fun triggerTrialReminder(available: Boolean) {
        _uiState.update { currentState ->
            currentState.copy(trialReminderAvailable = available && !currentState.isUserPro)
        }
    }
}
