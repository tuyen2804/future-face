package com.hlt.facelab

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.hlt.facelab.ui.home.HomeScreen
import com.hlt.facelab.ui.photoedit.PhotoEditScreen

enum class AppScreen {
    HOME,
    PHOTO_EDIT
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var currentScreen by remember { mutableStateOf(AppScreen.HOME) }
            var selectedUri by remember { mutableStateOf<String?>(null) }
            var selectedResId by remember { mutableStateOf(R.drawable.surveylib_male_18_24) }

            // Active choice dialog overlay state
            var showPhotoSourceDialog by remember { mutableStateOf(false) }
            val context = LocalContext.current

            // System Photo Picker launcher
            val photoPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                if (uri != null) {
                    selectedUri = uri.toString()
                    selectedResId = 0
                    currentScreen = AppScreen.PHOTO_EDIT
                } else {
                    Toast.makeText(context, "No photo selected", Toast.LENGTH_SHORT).show()
                }
            }

            when (currentScreen) {
                AppScreen.HOME -> {
                    HomeScreen(
                        onNavigateToFaceStudio = {
                            showPhotoSourceDialog = true
                        }
                    )
                }
                AppScreen.PHOTO_EDIT -> {
                    PhotoEditScreen(
                        selectedUri = selectedUri,
                        selectedResId = selectedResId,
                        onBack = {
                            currentScreen = AppScreen.HOME
                        }
                    )
                }
            }

            // Photo Source Selection Dialog
            if (showPhotoSourceDialog) {
                PhotoSourceDialog(
                    onDismiss = { showPhotoSourceDialog = false },
                    onSelectGallery = {
                        showPhotoSourceDialog = false
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onSelectSample = { resId ->
                        showPhotoSourceDialog = false
                        selectedUri = null
                        selectedResId = resId
                        currentScreen = AppScreen.PHOTO_EDIT
                    }
                )
            }
        }
    }
}

@Composable
fun PhotoSourceDialog(
    onDismiss: () -> Unit,
    onSelectGallery: () -> Unit,
    onSelectSample: (Int) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Select Photo Source",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Choose an image to edit in FaceStudio. You can pick your own photo or use a preset portrait.",
                    color = Color.Gray,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Gallery Option
                Button(
                    onClick = onSelectGallery,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E7BFF)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Choose from Gallery", fontWeight = FontWeight.Bold)
                }

                // Sample Male Option
                Button(
                    onClick = { onSelectSample(R.drawable.surveylib_male_18_24) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E2E2E)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Try with Sample Male Portrait", color = Color.White)
                }

                // Sample Female Option
                Button(
                    onClick = { onSelectSample(R.drawable.surveylib_female_18_24) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E2E2E)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Try with Sample Female Portrait", color = Color.White)
                }

                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        }
    }
}
