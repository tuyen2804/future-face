package com.hlt.facelab.ui.home

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hlt.facelab.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToFaceStudio: () -> Unit,
    modifier: Modifier = Modifier,
    homeViewModel: HomeViewModel = viewModel()
) {
    val uiState by homeViewModel.uiState.collectAsState()
    val context = LocalContext.current

    // Dialog state for permissions
    var showPermissionRequest by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            FaceLabToolbar(
                isUserPro = uiState.isUserPro,
                onProBadgeClick = {
                    homeViewModel.toggleSubscription()
                    val msg = if (homeViewModel.uiState.value.isUserPro) "Pro Subscription Activated" else "Pro Subscription Cancelled"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                },
                onSettingsClick = {
                    Toast.makeText(context, "Settings Clicked", Toast.LENGTH_SHORT).show()
                }
            )
        },
        containerColor = Color(0xFF121212) // Dark sleek background y-hệt facelab
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Top 2x2 Grid (Quick Tools)
            item {
                QuickToolsGrid(
                    onToolClick = { toolName ->
                        onNavigateToFaceStudio()
                    }
                )
            }

            // 2. Wide Card: Hair Studio
            item {
                WideFeatureCard(
                    title = "Hair Studio",
                    subtitle = "Try new hairstyles effortlessly",
                    backgroundImageRes = R.drawable.surveylib_hair_style_male,
                    isPro = false,
                    onTryClick = {
                        onNavigateToFaceStudio()
                    }
                )
            }

            // 3. Wide Card: Shine with Trendy Colors
            item {
                WideFeatureCard(
                    title = "Shine with Trendy Colors",
                    subtitle = "Bring a fresh, fashionable twist to your hair",
                    backgroundImageRes = R.drawable.surveylib_hair_color_female,
                    isPro = false,
                    onTryClick = {
                        onNavigateToFaceStudio()
                    }
                )
            }

            // 4. Wide Card: Beard Makeover
            item {
                WideFeatureCard(
                    title = "Beard Makeover",
                    subtitle = "Transform your look with a beard",
                    backgroundImageRes = R.drawable.surveylib_beard_makeover_male,
                    isPro = false,
                    onTryClick = {
                        onNavigateToFaceStudio()
                    }
                )
            }

            // 5. Section Header: For a Flawless Selfie
            item {
                Text(
                    text = "For a Flawless Selfie",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                )
            }

            // 6. List Item: Glasses
            item {
                SelfieToolRow(
                    title = "Glasses",
                    subtitle = "Try classic eyewear styles",
                    leftImageRes = R.drawable.surveylib_male_18_24,
                    rightImageRes = R.drawable.surveylib_female_18_24,
                    onTryClick = {
                        onNavigateToFaceStudio()
                    }
                )
            }

            // 7. List Item: Smile
            item {
                SelfieToolRow(
                    title = "Smile",
                    subtitle = "Add a beautiful, natural smile",
                    leftImageRes = R.drawable.surveylib_female_18_24,
                    rightImageRes = R.drawable.surveylib_male_18_24,
                    onTryClick = {
                        onNavigateToFaceStudio()
                    }
                )
            }

            // 8. List Item: Bald Hair
            item {
                SelfieToolRow(
                    title = "Bald Hair",
                    subtitle = "Experience the bold bald look",
                    leftImageRes = R.drawable.surveylib_male_18_24,
                    rightImageRes = R.drawable.surveylib_female_18_24,
                    onTryClick = {
                        onNavigateToFaceStudio()
                    }
                )
            }

            // 9. Neon Pro Upgrade Banner
            item {
                NeonProBanner(
                    onUpgradeClick = {
                        homeViewModel.toggleSubscription()
                        Toast.makeText(context, "Upgraded to PRO!", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            // 10. Wide Card: Youth Revival
            item {
                WideFeatureCard(
                    title = "Youth Revival",
                    subtitle = "See yourself as a teenager!",
                    backgroundImageRes = R.drawable.surveylib_female_18_24,
                    isPro = true,
                    isProActive = uiState.isUserPro,
                    onTryClick = {
                        if (uiState.isUserPro) {
                            onNavigateToFaceStudio()
                        } else {
                            Toast.makeText(context, "Youth Revival requires PRO!", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }

            // 11. Wide Card: Golden Years
            item {
                WideFeatureCard(
                    title = "Golden Years",
                    subtitle = "See your future self",
                    backgroundImageRes = R.drawable.surveylib_aging_video_male,
                    isPro = true,
                    isProActive = uiState.isUserPro,
                    onTryClick = {
                        if (uiState.isUserPro) {
                            onNavigateToFaceStudio()
                        } else {
                            Toast.makeText(context, "Golden Years requires PRO!", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }

            // 12. Wide Card: Hair color options
            item {
                WideFeatureCard(
                    title = "Discover Colors",
                    subtitle = "Bring a fresh twist to your hair",
                    backgroundImageRes = R.drawable.surveylib_wedding_couple,
                    isPro = false,
                    onTryClick = {
                        onNavigateToFaceStudio()
                    }
                )
            }
        }
    }

    // Feed Cancel Survey Dialog (triggered if survey eligibility is active)
    if (uiState.feedSurveyAvailable) {
        FeedSurveyDialog(
            onDismiss = { homeViewModel.dismissSurvey() },
            onRenew = {
                homeViewModel.toggleSubscription()
                Toast.makeText(context, "Subscription Renewed!", Toast.LENGTH_SHORT).show()
            },
            onDone = {
                homeViewModel.dismissSurvey()
                Toast.makeText(context, "Thank you for your feedback!", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
fun FaceLabToolbar(
    isUserPro: Boolean,
    onProBadgeClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF161616))
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .statusBarsPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // PRO badge on left
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF5E7BFF), Color(0xFF86A3FF))
                    )
                )
                .clickable { onProBadgeClick() }
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.facelab_ic_diamond),
                    contentDescription = "PRO",
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (isUserPro) "PRO ACTIVE" else "PRO",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        // Title
        Text(
            text = "FaceLab",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        // Settings Button
        IconButton(
            onClick = onSettingsClick,
            modifier = Modifier.size(36.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.settings),
                contentDescription = "Settings",
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun QuickToolsGrid(
    onToolClick: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Face Studio
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(115.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFFFA06A)) // Exact Orange-Peach background from FaceLab
                    .clickable { onToolClick("Face Studio") }
            ) {
                Text(
                    text = "Face\nStudio",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                )
                Image(
                    painter = painterResource(id = R.drawable.newsurvey_male_aging),
                    contentDescription = "Face Studio",
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(0.95f)
                        .align(Alignment.BottomEnd),
                    contentScale = ContentScale.Fit
                )
            }

            // 2. Reshape
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(115.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFFF7482)) // Exact Salmon-Pink background from FaceLab
                    .clickable { onToolClick("Reshape") }
            ) {
                Text(
                    text = "Reshape",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                )
                Image(
                    painter = painterResource(id = R.drawable.newsurvey_female_faceshape),
                    contentDescription = "Reshape",
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(0.95f)
                        .align(Alignment.BottomEnd),
                    contentScale = ContentScale.Fit
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 3. Hair Studio
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(115.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF84C08D)) // Exact Sage-Green background from FaceLab
                    .clickable { onToolClick("Hair Studio") }
            ) {
                Text(
                    text = "Hair\nStudio",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                )
                Image(
                    painter = painterResource(id = R.drawable.newsurvey_female_hairstyle),
                    contentDescription = "Hair Studio",
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(0.95f)
                        .align(Alignment.BottomEnd),
                    contentScale = ContentScale.Fit
                )
            }

            // 4. Start With Photo
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(115.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFB495E4)) // Exact Purple background from FaceLab
                    .clickable { onToolClick("Start With Photo") }
            ) {
                Text(
                    text = "Start\nWith Photo",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                )
                Image(
                    painter = painterResource(id = R.drawable.surveylib_new_welcome_img),
                    contentDescription = "Start With Photo",
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(0.95f)
                        .align(Alignment.BottomEnd),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

@Composable
fun WideFeatureCard(
    title: String,
    subtitle: String,
    backgroundImageRes: Int,
    isPro: Boolean,
    isProActive: Boolean = false,
    onTryClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onTryClick() },
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Background Image
            Image(
                painter = painterResource(id = backgroundImageRes),
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // Bottom Shadow gradient for text readability
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f)),
                            startY = 300f
                        )
                    )
            )

            // Content Overlay
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = Color.LightGray,
                    fontSize = 13.sp
                )
            }

            // PRO Badge on Top-Left
            if (isPro && !isProActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.facelab_ic_diamond_2),
                            contentDescription = "PRO",
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "PRO",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // White "Try" Button on Bottom-Right
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .clickable { onTryClick() }
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Try",
                    color = Color.Black,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
fun SelfieToolRow(
    title: String,
    subtitle: String,
    leftImageRes: Int,
    rightImageRes: Int,
    onTryClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(95.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onTryClick() },
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Image
            Image(
                painter = painterResource(id = leftImageRes),
                contentDescription = null,
                modifier = Modifier
                    .size(75.dp)
                    .clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Center content: text and button
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = Color.Gray,
                        fontSize = 12.sp,
                        maxLines = 2
                    )
                }

                // White "Try" Button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White)
                        .clickable { onTryClick() }
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Try",
                        color = Color.Black,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Right Image peeking
            Image(
                painter = painterResource(id = rightImageRes),
                contentDescription = null,
                modifier = Modifier
                    .size(75.dp)
                    .clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
fun NeonProBanner(
    onUpgradeClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(95.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onUpgradeClick() },
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF535FF0), Color(0xFF904FE0), Color(0xFFFF4EA0))
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.facelab_ic_diamond),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Enhance your experience",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Enjoy unlimited professional features",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp
                    )
                }

                // Decorative colorful head overlay image representation
                Image(
                    painter = painterResource(id = R.drawable.facelab_crosspromo),
                    contentDescription = null,
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            }
        }
    }
}

@Composable
fun FeedSurveyDialog(
    onDismiss: () -> Unit,
    onRenew: () -> Unit,
    onDone: () -> Unit
) {
    val surveyOptions = listOf(
        stringResource(id = R.string.feed_survey_answer_1),
        stringResource(id = R.string.feed_survey_answer_2),
        stringResource(id = R.string.feed_survey_answer_3),
        stringResource(id = R.string.feed_survey_answer_4),
        stringResource(id = R.string.feed_survey_answer_5)
    )

    var selectedIndex by remember { mutableStateOf(-1) }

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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.feed_survey_title),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center
                )

                // Render Multi-choice checklist
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    surveyOptions.forEachIndexed { index, option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selectedIndex == index) Color(0xFF333333) else Color.Transparent)
                                .clickable { selectedIndex = index }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedIndex == index,
                                onClick = { selectedIndex = index },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = Color(0xFFFFD700),
                                    unselectedColor = Color.Gray
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = option,
                                color = Color.White,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                // Renew Section
                HorizontalDivider(color = Color.DarkGray)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(id = R.string.feed_survey_renew_text),
                        color = Color.LightGray,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(onClick = onRenew) {
                        Text(
                            text = stringResource(id = R.string.feed_survey_renew_button).uppercase(),
                            color = Color(0xFFFFD700),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Actions Skip / Done
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = stringResource(id = R.string.feed_survey_dismiss_button),
                            color = Color.Gray
                        )
                    }

                    Button(
                        onClick = onDone,
                        enabled = selectedIndex != -1,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFFD700),
                            contentColor = Color.Black,
                            disabledContainerColor = Color(0xFF444444),
                            disabledContentColor = Color.Gray
                        )
                    ) {
                        Text(
                            text = stringResource(id = R.string.feed_survey_confirm_button),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

