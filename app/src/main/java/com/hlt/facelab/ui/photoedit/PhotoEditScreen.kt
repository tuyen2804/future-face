package com.hlt.facelab.ui.photoedit

import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hlt.facelab.R

class FractionalClipShape(private val fraction: Float) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        return Outline.Rectangle(
            Rect(
                left = size.width * fraction,
                top = 0f,
                right = size.width,
                bottom = size.height
            )
        )
    }
}

@Composable
fun rememberImageSourcePainter(source: ImageSource): Painter {
    val context = LocalContext.current
    return when (source) {
        is ImageSource.Resource -> painterResource(id = source.resId)
        is ImageSource.UriSource -> {
            var imageBitmap by remember(source.uriString) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }

            LaunchedEffect(source.uriString) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    try {
                        val bitmap = if (source.uriString.startsWith("http://") || source.uriString.startsWith("https://")) {
                            // Asynchronously download from web
                            val url = java.net.URL(source.uriString)
                            val connection = url.openConnection() as java.net.HttpURLConnection
                            connection.doInput = true
                            connection.connect()
                            val input = connection.inputStream
                            BitmapFactory.decodeStream(input)?.asImageBitmap()
                        } else {
                            // Load from local file/content URI
                            val uri = Uri.parse(source.uriString)
                            val inputStream = context.contentResolver.openInputStream(uri)
                            BitmapFactory.decodeStream(inputStream)?.asImageBitmap()
                        }
                        imageBitmap = bitmap
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }

            val bitmap = imageBitmap
            if (bitmap != null) {
                remember(bitmap) { BitmapPainter(bitmap) }
            } else {
                painterResource(id = R.drawable.surveylib_male_18_24)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoEditScreen(
    selectedUri: String?,
    selectedResId: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PhotoEditViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val baseImageSource by viewModel.baseImageSource.collectAsState()
    val currentImageSource by viewModel.currentImageSource.collectAsState()
    val context = LocalContext.current

    // Initialize image sources when first opening the screen
    LaunchedEffect(selectedUri, selectedResId) {
        viewModel.initImage(selectedUri, selectedResId)
    }

    // Unsaved changes confirmation dialog
    var showDiscardDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            PhotoEditTopBar(
                canUndo = uiState.canUndo,
                canRedo = uiState.canRedo,
                onBackClick = {
                    if (uiState.canUndo) {
                        showDiscardDialog = true
                    } else {
                        onBack()
                    }
                },
                onUndoClick = { viewModel.undo() },
                onRedoClick = { viewModel.redo() },
                onSaveClick = {
                    Toast.makeText(context, "Image saved successfully!", Toast.LENGTH_SHORT).show()
                    onBack()
                }
            )
        },
        containerColor = Color(0xFF121212)
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (uiState.state) {
                is EditorState.Analyzing -> {
                    AnalyzingLayout()
                }
                is EditorState.Processing -> {
                    val message = (uiState.state as EditorState.Processing).message
                    ProcessingLayout(message = message)
                }
                is EditorState.Idle -> {
                    // Workspace with sliding compare
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(Color(0xFF0F0F0F))
                    ) {
                        CompareSliderWorkspace(
                            baseImageSource = baseImageSource,
                            currentImageSource = currentImageSource
                        )

                        // Helper tip overlay
                        Text(
                            text = stringResource(id = R.string.photo_edit_compare_tip),
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp)
                                .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    // Bottom editing panel
                    PhotoEditBottomPanel(
                        uiState = uiState,
                        ageVariants = viewModel.ageVariants,
                        beardVariants = viewModel.beardVariants,
                        hairVariants = viewModel.hairVariants,
                        reshapeVariants = viewModel.reshapeVariants,
                        onCategorySelect = { viewModel.selectCategory(it) },
                        onFilterSelect = { viewModel.applyFilter(it) },
                        onGenderToggle = { viewModel.toggleGenderMode() }
                    )
                }
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(stringResource(id = R.string.photo_edit_discard_changes_dialog_title)) },
            text = { Text(stringResource(id = R.string.photo_edit_discard_changes_dialog_description)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onBack()
                    }
                ) {
                    Text(
                        stringResource(id = R.string.photo_edit_discard_changes_dialog_confirm_button),
                        color = Color.Red
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun PhotoEditTopBar(
    canUndo: Boolean,
    canRedo: Boolean,
    onBackClick: () -> Unit,
    onUndoClick: () -> Unit,
    onRedoClick: () -> Unit,
    onSaveClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1E1E1E))
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .statusBarsPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Back Button
        IconButton(onClick = onBackClick) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close",
                tint = Color.White
            )
        }

        // Undo & Redo in center
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onUndoClick,
                enabled = canUndo
            ) {
                Image(
                    painter = painterResource(id = R.drawable.arrow_undo_shadow),
                    contentDescription = "Undo",
                    modifier = Modifier.size(24.dp),
                    alpha = if (canUndo) 1.0f else 0.4f
                )
            }

            IconButton(
                onClick = onRedoClick,
                enabled = canRedo
            ) {
                Image(
                    painter = painterResource(id = R.drawable.arrow_redo_shadow),
                    contentDescription = "Redo",
                    modifier = Modifier.size(24.dp),
                    alpha = if (canRedo) 1.0f else 0.4f
                )
            }
        }

        // Save Button
        Button(
            onClick = onSaveClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF5E7BFF),
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(20.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            modifier = Modifier.height(36.dp)
        ) {
            Text(
                text = stringResource(id = R.string.photo_edit_save_button),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
fun CompareSliderWorkspace(
    baseImageSource: ImageSource,
    currentImageSource: ImageSource
) {
    var sliderFraction by remember { mutableStateOf(0f) } // Default to 0f so 100% processed image is visible
    var isPressing by remember { mutableStateOf(false) }

    // Auto-slide to show 100% processed image when a new filter is applied
    LaunchedEffect(currentImageSource) {
        sliderFraction = 0f
    }

    val basePainter = rememberImageSourcePainter(source = baseImageSource)
    val currentPainter = rememberImageSourcePainter(source = currentImageSource)

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val constraintsMaxWidth = maxWidth

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            isPressing = true
                            tryAwaitRelease()
                            isPressing = false
                        }
                    )
                }
        ) {
            // 1. Bottom Layer: Original "Before" image
            Image(
                painter = basePainter,
                contentDescription = "Before image",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // 2. Top Layer: Processed "After" image (cropped fractionally, hidden on long-press compare)
            if (!isPressing) {
                Image(
                    painter = currentPainter,
                    contentDescription = "After image",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(FractionalClipShape(sliderFraction)),
                    contentScale = ContentScale.Crop
                )

                // 3. Draggable divider line
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(2.dp)
                        .background(Color.White)
                        .align(Alignment.CenterStart)
                        .offset(x = (constraintsMaxWidth * sliderFraction) - 1.dp)
                )

                // 4. Drag handle pill in the middle
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, Color.LightGray, CircleShape)
                        .align(Alignment.CenterStart)
                        .offset(x = (constraintsMaxWidth * sliderFraction) - 18.dp)
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val newX = (widthPx * sliderFraction) + dragAmount.x
                                sliderFraction = (newX / widthPx).coerceIn(0f, 1f)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(2.dp, 10.dp).background(Color.DarkGray))
                        Box(modifier = Modifier.size(2.dp, 10.dp).background(Color.DarkGray))
                    }
                }
            }
        }
    }
}

@Composable
fun PhotoEditBottomPanel(
    uiState: PhotoEditUiState,
    ageVariants: List<FilterVariant>,
    beardVariants: List<FilterVariant>,
    hairVariants: List<FilterVariant>,
    reshapeVariants: List<FilterVariant>,
    onCategorySelect: (FilterCategory) -> Unit,
    onFilterSelect: (FilterVariant) -> Unit,
    onGenderToggle: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1E1E1E))
            .navigationBarsPadding()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Current category variants scrolling row
        val currentVariants = when (uiState.selectedCategory) {
            FilterCategory.AGE -> ageVariants
            FilterCategory.BEARD -> beardVariants
            FilterCategory.HAIR -> hairVariants
            FilterCategory.RESHAPE -> reshapeVariants
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(currentVariants) { variant ->
                FilterVariantItem(
                    variant = variant,
                    isSelected = uiState.selectedFilterId == variant.id,
                    isUserPro = uiState.isUserPro,
                    onSelect = { onFilterSelect(variant) }
                )
            }
        }

        // 2. Categories selector & gender switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Scrollable categories list
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(FilterCategory.values()) { category ->
                    val isSelected = uiState.selectedCategory == category
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) Color(0xFF333333) else Color.Transparent)
                            .clickable { onCategorySelect(category) }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = category.displayName,
                            color = if (isSelected) Color(0xFFFFD700) else Color.LightGray,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            // Gender Switch Toggle
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF2C2C2C))
                    .clickable { onGenderToggle() }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (uiState.genderMode) "MALE" else "FEMALE",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
fun FilterVariantItem(
    variant: FilterVariant,
    isSelected: Boolean,
    isUserPro: Boolean,
    onSelect: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clickable { onSelect() }
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(
                    width = 2.dp,
                    color = if (isSelected) Color(0xFFFFD700) else Color.Transparent,
                    shape = RoundedCornerShape(12.dp)
                )
                .background(Color(0xFF2E2E2E))
        ) {
            Image(
                painter = painterResource(id = variant.previewImageRes),
                contentDescription = variant.displayName,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // PRO lock indicator overlay
            if (variant.isPro && !isUserPro) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(4.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.facelab_ic_diamond_2),
                        contentDescription = "PRO",
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = variant.displayName,
            color = if (isSelected) Color(0xFFFFD700) else Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun AnalyzingLayout() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = Color(0xFF5E7BFF))
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(id = R.string.photo_edit_process_analyzing),
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ProcessingLayout(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212).copy(alpha = 0.8f)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = Color(0xFFFFD700))
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = message,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
