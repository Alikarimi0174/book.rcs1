package com.example.ui.quiz

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Quiz
import com.example.model.QuizSubmissionResult
import com.example.ui.theme.GoldBadge
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors

@Composable
fun QuizScreen(
    quiz: Quiz,
    currentQuestionIndex: Int,
    userAnswers: Map<Int, Int>,
    result: QuizSubmissionResult?,
    onAnswerSelected: (questionId: Int, optionIndex: Int) -> Unit,
    onNextQuestion: () -> Unit,
    onPrevQuestion: () -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (result != null) {
        // Detailed Result Screen
        QuizResultScreen(
            quiz = quiz,
            result = result,
            onRetry = onRetry,
            onClose = onClose,
            modifier = modifier
        )
    } else {
        // Ongoing Quiz Question Screen
        QuizTakingScreen(
            quiz = quiz,
            currentQuestionIndex = currentQuestionIndex,
            userAnswers = userAnswers,
            onAnswerSelected = onAnswerSelected,
            onNext = onNextQuestion,
            onPrev = onPrevQuestion,
            onClose = onClose,
            modifier = modifier
        )
    }
}

@Composable
fun QuizTakingScreen(
    quiz: Quiz,
    currentQuestionIndex: Int,
    userAnswers: Map<Int, Int>,
    onAnswerSelected: (Int, Int) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    val total = quiz.questions.size
    val currentQuestion = quiz.questions.getOrNull(currentQuestionIndex) ?: return
    val selectedOption = userAnswers[currentQuestion.id]
    val progress = (currentQuestionIndex + 1).toFloat() / total

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = appColors.backgroundSubtle,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(appColors.cardSurface)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("quiz_close_button")
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "انصراف", tint = appColors.textPrimary)
                    }

                    Text(
                        text = quiz.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = appColors.textPrimary
                    )

                    Text(
                        text = "سوال ${currentQuestionIndex + 1} از $total",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.redText
                    )
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                    color = RedPrimary,
                    trackColor = appColors.redSoftContainer
                )
            }
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 8.dp,
                color = appColors.cardSurface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (currentQuestionIndex > 0) {
                        OutlinedButton(
                            onClick = onPrev,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(0.8f)
                                .height(48.dp)
                                .testTag("quiz_prev_button")
                        ) {
                            Text("قبلی", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                        }
                    }

                    Button(
                        onClick = onNext,
                        shape = RoundedCornerShape(8.dp),
                        enabled = selectedOption != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RedPrimary,
                            disabledContainerColor = appColors.borderSubtle
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("quiz_next_button")
                    ) {
                        Text(
                            text = if (currentQuestionIndex == total - 1) "ثبت و مشاهده نتیجه" else "سوال بعدی",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedOption != null) WhitePure else appColors.textMuted
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Question Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = appColors.cardSurfaceElevated),
                border = androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle)
            ) {
                Text(
                    text = currentQuestion.questionText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = appColors.textPrimary,
                    lineHeight = 26.sp,
                    modifier = Modifier.padding(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "یکی از گزینه‌های زیر را انتخاب نمایید:",
                fontSize = 13.sp,
                color = appColors.textMuted
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Options List
            currentQuestion.options.forEachIndexed { optIndex, optText ->
                val isSelected = selectedOption == optIndex
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) RedPrimary else appColors.borderSubtle,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onAnswerSelected(currentQuestion.id, optIndex) }
                        .testTag("option_${currentQuestion.id}_$optIndex"),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) appColors.redSoftContainer else appColors.cardSurface
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) RedPrimary else appColors.cardSurfaceElevated)
                                .border(1.dp, if (isSelected) RedPrimary else appColors.borderStrong, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = WhitePure,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Text(
                            text = optText,
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) appColors.redOnSoftContainer else appColors.textSecondary,
                            lineHeight = 22.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * QuizResultScreen: Highlights overall score, newly earned badges,
 * and breaks down WRONG answers vs CORRECT answers with full medical explanation!
 */
@Composable
fun QuizResultScreen(
    quiz: Quiz,
    result: QuizSubmissionResult,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = appColors.backgroundSubtle,
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 8.dp,
                color = appColors.cardSurface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRetry,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("retry_quiz_button")
                    ) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = null, tint = appColors.textPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تکرار آزمون", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                    }

                    Button(
                        onClick = onClose,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("finish_quiz_button")
                    ) {
                        Text("اتمام و بازگشت", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = WhitePure)
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Score Banner Card (Intentional high-contrast dark hero card)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quiz_result_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (result.isPassed) Color(0xFF0F172A) else Color(0xFF450A0A)
                    ),
                    border = if (appColors.isDark) androidx.compose.foundation.BorderStroke(1.dp, appColors.borderSubtle) else null
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (result.isPassed) "نتیجه آزمون: قبول شدید! 🎉" else "نتیجه آزمون: نیاز به مرور مجدد 📖",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = WhitePure
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Score percentage
                        Box(
                            modifier = Modifier
                                .size(90.dp)
                                .clip(CircleShape)
                                .background(if (result.scorePercentage == 100) GoldBadge else if (result.isPassed) SuccessGreen else RedPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${result.scorePercentage}٪",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black,
                                color = WhitePure
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Text(
                                text = "✅ صحیح: ${result.correctAnswers}",
                                color = Color(0xFF4ADE80),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "❌ غلط: ${result.wrongAnswers}",
                                color = Color(0xFFF87171),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "🌟 +${result.pointsEarned} امتیاز",
                                color = GoldBadge,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }

            // Newly Unlocked Badges Alert
            if (result.newBadges.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = appColors.warningSoftContainer),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GoldBadge)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = GoldBadge,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "مدال‌های جدید کسب شده!",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = appColors.textPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            result.newBadges.forEach { badge ->
                                Text(
                                    text = "${badge.iconEmoji} ${badge.title}: ${badge.description} (+${badge.pointsAwarded} امتیاز)",
                                    fontSize = 13.sp,
                                    color = appColors.textSecondary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Section Header: Detailed Question Review
            item {
                Text(
                    text = "بررسی سوالات و پاسخ‌های غلط:",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = appColors.textPrimary
                )
                Text(
                    text = "برای یادگیری بهتر، پاسخ‌های نادرست و راهنمای علمی مربوطه در زیر تفکیک شده‌اند:",
                    fontSize = 12.sp,
                    color = appColors.textMuted
                )
            }

            // Question items with wrong vs correct answers
            itemsIndexed(quiz.questions) { index, question ->
                val userAnswerIndex = result.userSelectedAnswers[question.id]
                val isCorrect = userAnswerIndex == question.correctOptionIndex

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_question_${question.id}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCorrect) appColors.successSoftContainer else appColors.redSoftContainer
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        width = 1.dp,
                        color = if (isCorrect) appColors.success.copy(alpha = 0.45f) else appColors.redBorder
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = if (isCorrect) "✅ سوال ${index + 1}:" else "❌ سوال ${index + 1} (اشتباه):",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (isCorrect) appColors.success else appColors.redOnSoftContainer
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = question.questionText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = appColors.textPrimary,
                                lineHeight = 20.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // User selected answer
                        if (!isCorrect) {
                            val userOptionText = if (userAnswerIndex != null && userAnswerIndex in question.options.indices) {
                                question.options[userAnswerIndex]
                            } else {
                                "پاسخی داده نشد"
                            }
                            Text(
                                text = "پاسخ انتخابی شما: $userOptionText",
                                fontSize = 12.sp,
                                color = appColors.redOnSoftContainer,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        // Correct answer
                        Text(
                            text = "پاسخ صحیح: ${question.options[question.correctOptionIndex]}",
                            fontSize = 12.sp,
                            color = appColors.success,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Medical Explanation
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = appColors.cardSurface
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(text = "💡 ", fontSize = 12.sp)
                                Text(
                                    text = "توضیح امدادی: ${question.explanation}",
                                    fontSize = 12.sp,
                                    color = appColors.textPrimary,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
