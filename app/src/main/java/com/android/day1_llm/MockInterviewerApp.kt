package com.android.day1_llm

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.android.day1_llm.ui.theme.Day1_LLMTheme
import com.android.day1_llm.ui.theme.accent
import com.android.day1_llm.ui.theme.warning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

@Composable
fun MockInterviewerApp() {
    var uiState by remember { mutableStateOf(MockInterviewerUiState()) }

    MockInterviewerContent(
        uiState = uiState,
        onTopicToggle = { topic ->
            val updated = if (uiState.selectedTopics.contains(topic)) {
                if (uiState.selectedTopics.size > 1) uiState.selectedTopics - topic else uiState.selectedTopics
            } else {
                uiState.selectedTopics + topic
            }
            uiState = uiState.copy(selectedTopics = updated)
        },
        onLevelSelect = { level ->
            uiState = uiState.copy(selectedLevel = level)
        },
        onStartInterview = {
            uiState = uiState.copy(currentScreen = Screen.Interview)
        },
        onInputChange = { text ->
            uiState = uiState.copy(answerInputText = text)
        },
        onSendMessage = {
            if (uiState.answerInputText.isNotBlank()) {
                val newMsg = ChatMessage(
                    id = System.currentTimeMillis().toString(),
                    sender = MessageSender.USER,
                    content = uiState.answerInputText.trim(),
                    timestamp = "10:05 AM"
                )
                uiState = uiState.copy(
                    messages = uiState.messages + newMsg,
                    answerInputText = "",
                    isWaitingForResponse = true
                )
            }
        },
        onViewScorecard = {
            uiState = uiState.copy(currentScreen = Screen.Scorecard)
        },
        onNewInterview = {
            uiState = uiState.copy(
                currentScreen = Screen.Setup,
                answerInputText = "",
                isWaitingForResponse = false
            )
        }
    )
}

@Composable
fun MockInterviewerContent(
    uiState: MockInterviewerUiState,
    onTopicToggle: (String) -> Unit,
    onLevelSelect: (String) -> Unit,
    onStartInterview: () -> Unit,
    onInputChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onViewScorecard: () -> Unit,
    onNewInterview: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when (uiState.currentScreen) {
            Screen.Setup -> SetupScreen(
                uiState = uiState,
                onTopicToggle = onTopicToggle,
                onLevelSelect = onLevelSelect,
                onStartInterview = onStartInterview
            )
            Screen.Interview -> InterviewScreen(
                uiState = uiState,
                onInputChange = onInputChange,
                onSendMessage = onSendMessage,
                onViewScorecard = onViewScorecard
            )
            Screen.Scorecard -> ScorecardScreen(
                scorecardData = uiState.scorecardData,
                onNewInterview = onNewInterview
            )
        }
    }
}

// ==========================================
// SCREEN 1: SETUP SCREEN
// ==========================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(
    uiState: MockInterviewerUiState,
    onTopicToggle: (String) -> Unit,
    onLevelSelect: (String) -> Unit,
    onStartInterview: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Ready for your interview?",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = "Select your target topics and experience level to customize your practice session.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Topics Section
            Text(
                text = "Topics",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                uiState.availableTopics.forEach { topic ->
                    val isSelected = uiState.selectedTopics.contains(topic)
                    FilterChip(
                        selected = isSelected,
                        onClick = { onTopicToggle(topic) },
                        label = {
                            Text(
                                text = topic,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        },
                        leadingIcon = if (isSelected) {
                            {
                                CheckIcon(
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.surface,
                            labelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = MaterialTheme.colorScheme.outline,
                            selectedBorderColor = MaterialTheme.colorScheme.primary,
                            borderWidth = 1.dp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Level Section
            Text(
                text = "Level",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                uiState.availableLevels.forEach { level ->
                    val isSelected = uiState.selectedLevel == level
                    FilterChip(
                        selected = isSelected,
                        onClick = { onLevelSelect(level) },
                        label = {
                            Text(
                                text = level,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        },
                        leadingIcon = if (isSelected) {
                            {
                                CheckIcon(
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.surface,
                            labelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = MaterialTheme.colorScheme.outline,
                            selectedBorderColor = MaterialTheme.colorScheme.primary,
                            borderWidth = 1.dp
                        )
                    )
                }
            }
        }

        // Start Interview Button
        Button(
            onClick = onStartInterview,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Text(
                text = "Start interview",
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

// ==========================================
// SCREEN 2: INTERVIEW SCREEN
// ==========================================

@Composable
fun InterviewScreen(
    uiState: MockInterviewerUiState,
    onInputChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onViewScorecard: () -> Unit
) {
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Header
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Question ${uiState.currentQuestionIndex} of ${uiState.totalQuestions}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Text(
                    text = "Finish",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable { onViewScorecard() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            // 5-step Segmented Progress Bar
            SegmentedProgressBar(
                currentStep = uiState.currentQuestionIndex,
                totalSteps = uiState.totalQuestions,
                modifier = Modifier.fillMaxWidth()
            )

            // Token Meter
            TokenMeter(
                usageText = uiState.tokenUsageText,
                bars = uiState.tokenMeterBars,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Chat Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(uiState.messages) { message ->
                ChatMessageItem(message = message)
            }

            if (uiState.isWaitingForResponse) {
                item {
                    InterviewerWaitingBubble()
                }
            }
        }

        // Bottom Answer Box & Send Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = uiState.answerInputText,
                onValueChange = onInputChange,
                placeholder = {
                    Text(
                        text = "Type your answer...",
                        style = MaterialTheme.typography.bodyLarge
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp),
                shape = RoundedCornerShape(16.dp),
                minLines = 1,
                maxLines = 4,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                    unfocusedIndicatorColor = MaterialTheme.colorScheme.outline,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                )
            )

            IconButton(
                onClick = onSendMessage,
                enabled = uiState.answerInputText.isNotBlank(),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (uiState.answerInputText.isNotBlank()) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
            ) {
                SendIcon(
                    tint = if (uiState.answerInputText.isNotBlank()) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SegmentedProgressBar(
    currentStep: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.height(8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (i in 1..totalSteps) {
            val isFilled = i <= currentStep
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (isFilled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
            )
        }
    }
}

@Composable
fun TokenMeter(
    usageText: String,
    bars: List<Float>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = usageText,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Small bar per request growing left to right
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.height(18.dp)
            ) {
                bars.forEach { relativeSize ->
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .fillMaxHeight(relativeSize.coerceIn(0.2f, 1.0f))
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.accent)
                    )
                }
            }
        }
    }
}

@Composable
fun ChatMessageItem(message: ChatMessage) {
    val isUser = message.sender == MessageSender.USER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (isUser) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .defaultMinSize(minHeight = 48.dp),
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = 16.dp,
                    bottomEnd = 4.dp
                ),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .defaultMinSize(minHeight = 48.dp),
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = 4.dp,
                    bottomEnd = 16.dp
                ),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@Composable
fun InterviewerWaitingBubble() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        OutlinedCard(
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = 4.dp,
                bottomEnd = 16.dp
            ),
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Interviewer is thinking",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AnimatedThreeDots()
            }
        }
    }
}

@Composable
fun AnimatedThreeDots() {
    val infiniteTransition = rememberInfiniteTransition(label = "dots")

    val dot1Alpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot1"
    )

    val dot2Alpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, delayMillis = 200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot2"
    )

    val dot3Alpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, delayMillis = 400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot3"
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .graphicsLayer { alpha = dot1Alpha }
                .background(MaterialTheme.colorScheme.primary, CircleShape)
        )
        Box(
            modifier = Modifier
                .size(6.dp)
                .graphicsLayer { alpha = dot2Alpha }
                .background(MaterialTheme.colorScheme.primary, CircleShape)
        )
        Box(
            modifier = Modifier
                .size(6.dp)
                .graphicsLayer { alpha = dot3Alpha }
                .background(MaterialTheme.colorScheme.primary, CircleShape)
        )
    }
}

// ==========================================
// SCREEN 3: SCORECARD SCREEN
// ==========================================

@Composable
fun ScorecardScreen(
    scorecardData: ScorecardData,
    onNewInterview: () -> Unit
) {
    val context = LocalContext.current
    val graphicsLayer = rememberGraphicsLayer()
    val coroutineScope = rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithContent {
                        graphicsLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(graphicsLayer)
                    },
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Interview Scorecard",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 8.dp)
                )

                // Count-up Huge Score Display
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Overall Score",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        CountUpScore(
                            targetScore = scorecardData.score,
                            maxScore = scorecardData.maxScore
                        )
                    }
                }

                // Three Feedback Cards
                FeedbackCard(
                    title = scorecardData.strongestAnswerTitle,
                    content = scorecardData.strongestAnswerText,
                    icon = { tint -> StarIcon(tint = tint) },
                    accentColor = MaterialTheme.colorScheme.primary
                )

                FeedbackCard(
                    title = scorecardData.weakestAnswerTitle,
                    content = scorecardData.weakestAnswerText,
                    icon = { tint -> WarningIcon(tint = tint) },
                    accentColor = MaterialTheme.colorScheme.warning
                )

                FeedbackCard(
                    title = scorecardData.studyNextTitle,
                    content = scorecardData.studyNextText,
                    icon = { tint -> InfoIcon(tint = tint) },
                    accentColor = MaterialTheme.colorScheme.accent
                )

                // Memory Comparison Table (2 columns)
                MemoryComparisonTable(
                    fullMemoryScore = scorecardData.fullMemoryScore,
                    fullMemoryTokens = scorecardData.fullMemoryTokens,
                    last3TurnsScore = scorecardData.last3TurnsScore,
                    last3TurnsTokens = scorecardData.last3TurnsTokens
                )
            }
        }

        // Bottom Action Buttons
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        shareScorecardImage(context, graphicsLayer, coroutineScope)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    ShareIcon(tint = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Share",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Button(
                    onClick = onNewInterview,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = "New interview",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

private fun shareScorecardImage(
    context: Context,
    graphicsLayer: androidx.compose.ui.graphics.layer.GraphicsLayer,
    coroutineScope: kotlinx.coroutines.CoroutineScope
) {
    coroutineScope.launch(Dispatchers.IO) {
        try {
            val imageBitmap = graphicsLayer.toImageBitmap()
            val bitmap = imageBitmap.asAndroidBitmap()

            val file = File(context.cacheDir, "scorecard_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "Interviewed by my own AI app · #31DaysOfAndroidAI")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "Share Scorecard").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

@Composable
fun CountUpScore(
    targetScore: Int,
    maxScore: Int
) {
    val animScore = remember { Animatable(0f) }

    LaunchedEffect(targetScore) {
        animScore.animateTo(
            targetValue = targetScore.toFloat(),
            animationSpec = tween(durationMillis = 1200, easing = LinearEasing)
        )
    }

    val displayScore = animScore.value.roundToInt()

    Text(
        text = "$displayScore/$maxScore",
        fontSize = 54.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center
    )
}

@Composable
fun FeedbackCard(
    title: String,
    content: String,
    icon: @Composable (tint: Color) -> Unit,
    accentColor: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                icon(accentColor)
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun MemoryComparisonTable(
    fullMemoryScore: String,
    fullMemoryTokens: String,
    last3TurnsScore: String,
    last3TurnsTokens: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Memory Efficiency Comparison",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Column 1: Full Memory
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Full memory",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Score: $fullMemoryScore",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = fullMemoryTokens,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Column 2: Last 3 Turns
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Last 3 turns",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Score: $last3TurnsScore",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = last3TurnsTokens,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// ==========================================
// CUSTOM CANVAS ICONS
// ==========================================

@Composable
fun CheckIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.2f, size.height * 0.5f)
            lineTo(size.width * 0.45f, size.height * 0.75f)
            lineTo(size.width * 0.85f, size.height * 0.25f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun SendIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.15f, size.height * 0.15f)
            lineTo(size.width * 0.85f, size.height * 0.5f)
            lineTo(size.width * 0.15f, size.height * 0.85f)
            lineTo(size.width * 0.35f, size.height * 0.5f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}

@Composable
fun StarIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.5f, size.height * 0.08f)
            lineTo(size.width * 0.63f, size.height * 0.36f)
            lineTo(size.width * 0.92f, size.height * 0.39f)
            lineTo(size.width * 0.70f, size.height * 0.59f)
            lineTo(size.width * 0.77f, size.height * 0.88f)
            lineTo(size.width * 0.5f, size.height * 0.72f)
            lineTo(size.width * 0.23f, size.height * 0.88f)
            lineTo(size.width * 0.30f, size.height * 0.59f)
            lineTo(size.width * 0.08f, size.height * 0.39f)
            lineTo(size.width * 0.37f, size.height * 0.36f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}

@Composable
fun WarningIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val triangle = Path().apply {
            moveTo(size.width * 0.5f, size.height * 0.10f)
            lineTo(size.width * 0.92f, size.height * 0.88f)
            lineTo(size.width * 0.08f, size.height * 0.88f)
            close()
        }
        drawPath(path = triangle, color = tint)

        drawLine(
            color = Color.White,
            start = Offset(size.width * 0.5f, size.height * 0.38f),
            end = Offset(size.width * 0.5f, size.height * 0.60f),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color.White,
            radius = 1.5.dp.toPx(),
            center = Offset(size.width * 0.5f, size.height * 0.74f)
        )
    }
}

@Composable
fun InfoIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        drawCircle(color = tint)

        drawCircle(
            color = Color.White,
            radius = 1.5.dp.toPx(),
            center = Offset(size.width * 0.5f, size.height * 0.28f)
        )
        drawLine(
            color = Color.White,
            start = Offset(size.width * 0.5f, size.height * 0.44f),
            end = Offset(size.width * 0.5f, size.height * 0.74f),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun ShareIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(18.dp)) {
        val r = 2.2.dp.toPx()
        val c1 = Offset(size.width * 0.75f, size.height * 0.25f)
        val c2 = Offset(size.width * 0.25f, size.height * 0.5f)
        val c3 = Offset(size.width * 0.75f, size.height * 0.75f)

        drawLine(color = tint, start = c2, end = c1, strokeWidth = 2.dp.toPx())
        drawLine(color = tint, start = c2, end = c3, strokeWidth = 2.dp.toPx())

        drawCircle(color = tint, radius = r, center = c1)
        drawCircle(color = tint, radius = r, center = c2)
        drawCircle(color = tint, radius = r, center = c3)
    }
}

// ==========================================
// PREVIEWS
// ==========================================

@Preview(name = "Setup - Light", showBackground = true)
@Preview(name = "Setup - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PreviewSetupScreen() {
    Day1_LLMTheme {
        SetupScreen(
            uiState = MockInterviewerUiState(currentScreen = Screen.Setup),
            onTopicToggle = {},
            onLevelSelect = {},
            onStartInterview = {}
        )
    }
}

@Preview(name = "Interview - Light", showBackground = true)
@Preview(name = "Interview - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PreviewInterviewScreen() {
    Day1_LLMTheme {
        InterviewScreen(
            uiState = MockInterviewerUiState(currentScreen = Screen.Interview),
            onInputChange = {},
            onSendMessage = {},
            onViewScorecard = {}
        )
    }
}

@Preview(name = "Scorecard - Light", showBackground = true)
@Preview(name = "Scorecard - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PreviewScorecardScreen() {
    Day1_LLMTheme {
        ScorecardScreen(
            scorecardData = FakeInterview.defaultScorecard,
            onNewInterview = {}
        )
    }
}
