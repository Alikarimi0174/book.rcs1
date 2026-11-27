package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GoldBadge
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.WhitePure
import com.example.ui.theme.appColors

data class QuickQuizItem(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class QuickQuizTopic(
    val id: String,
    val title: String,
    val questions: List<QuickQuizItem>
)

private val defaultQuickQuizTopics = listOf(
    QuickQuizTopic(
        id = "cpr",
        title = "احیای قلبی (CPR)",
        questions = listOf(
            QuickQuizItem(
                question = "سرعت مناسب ماساژ قفسه سینه در احیای قلبی بزرگسالان چند فشار در دقیقه است؟",
                options = listOf(
                    "۶۰ تا ۸۰ فشار در دقیقه",
                    "۱۰۰ تا ۱۲۰ فشار در دقیقه",
                    "۱۴۰ تا ۱۶۰ فشار در دقیقه",
                    "۴۰ تا ۵۰ فشار در دقیقه"
                ),
                correctIndex = 1,
                explanation = "طبق دستورالعمل استاندارد احیا، ریتم صحیح ماساژ قلبی ۱۰۰ تا ۱۲۰ فشار در دقیقه با عمق ۵ تا ۶ سانتی‌متر است."
            ),
            QuickQuizItem(
                question = "نسبت استاندارد ماساژ قلبی به تنفس مصنوعی در احیای تک‌نفره بزرگسالان کدام است؟",
                options = listOf(
                    "۱۵ ماساژ و ۲ تنفس",
                    "۳۰ ماساژ و ۲ تنفس",
                    "۱۰ ماساژ و ۱ تنفس",
                    "۵۰ ماساژ و ۵ تنفس"
                ),
                correctIndex = 1,
                explanation = "در احیای تک‌نفره بزرگسالان پس از هر ۳۰ ماساژ قفسه سینه، ۲ تنفس نجات‌بخش داده می‌شود (یا در صورت عدم آموزش، ماساژ پیوسته)."
            ),
            QuickQuizItem(
                question = "در مواجهه با فرد بیهوش و بدون تنفس عادی، اولین اقدام حیاتی چیست؟",
                options = listOf(
                    "خوراندن آب قند به مصدوم",
                    "تماس با اورژانس و شروع فوری ماساژ قلبی",
                    "بالا نگه داشتن سر با بالش بلند",
                    "انتظار ۱۵ دقیقه‌ای برای بهوش آمدن"
                ),
                correctIndex = 1,
                explanation = "در ایست قلبی هر ثانیه طلایی است؛ بلافاصله ایمنی صحنه را چک کرده، با ۱۱۵/۱۱۲ تماس بگیرید و ماساژ قلبی را شروع کنید."
            )
        )
    ),
    QuickQuizTopic(
        id = "choking",
        title = "خفگی (هایملیک)",
        questions = listOf(
            QuickQuizItem(
                question = "در بزرگسال هوشیار دچار انسداد کامل راه هوایی (ناتوانی در سرفه و صحبت)، اقدام صحیح چیست؟",
                options = listOf(
                    "۵ ضربه بین دو کتف و سپس ۵ فشار شکمی (هایملیک)",
                    "خوراندن یک لیوان آب سریع",
                    "خواباندن فوری به پشت بدون فشار",
                    "فرو بردن انگشت در گلو بدون دید"
                ),
                correctIndex = 0,
                explanation = "ترکیب ۵ ضربه محکم بین دو کتف و ۵ فشار شکمی به سمت داخل و بالا (مانور هایملیک) تا خروج جسم خارجی تکرار می‌شود."
            ),
            QuickQuizItem(
                question = "برای رفع خفگی نوزاد زیر یک سال چه روشی ایمن و استاندارد است؟",
                options = listOf(
                    "فشار شکمی (مانور هایملیک بزرگسالان)",
                    "۵ ضربه ملایم به پشت و ۵ فشار با دو انگشت روی جناغ سینه",
                    "تکان دادن نوزاد از مچ پا",
                    "فقط ضربه به صورت"
                ),
                correctIndex = 1,
                explanation = "فشار شکمی برای نوزادان خطر آسیب کبدی دارد؛ باید ۵ ضربه پشت و ۵ فشار سینه با دو انگشت انجام شود."
            ),
            QuickQuizItem(
                question = "اگر فرد دچار خفگی قادر به سرفه قوی باشد چه باید کرد؟",
                options = listOf(
                    "تشویق به ادامه سرفه و مراقبت نزدیک",
                    "شروع فوری ماساژ قلبی",
                    "خواباندن به پهلو و ترک صحنه",
                    "دادن نان خشک برای بلع جسم"
                ),
                correctIndex = 0,
                explanation = "تا زمانی که سرفه مؤثر وجود دارد، انسداد ناقص است و بهترین کار تشویق مصدوم به سرفه و آماده بودن برای انسداد کامل است."
            )
        )
    ),
    QuickQuizTopic(
        id = "burns",
        title = "سوختگی",
        questions = listOf(
            QuickQuizItem(
                question = "اولین و مهم‌ترین اقدام برای سوختگی حرارتی سطحی یا درجه دو چیست؟",
                options = listOf(
                    "مالیدن خمیردندان یا کره روی زخم",
                    "قرار دادن زیر آب خنک (نه یخ) به مدت ۱۰ تا ۲۰ دقیقه",
                    "ترکاندن تاول‌ها با سوزن",
                    "چسباندن پنبه خشک روی سوختگی"
                ),
                correctIndex = 1,
                explanation = "آب خنک جاری به مدت ۱۰ تا ۲۰ دقیقه حرارت بافت را کاهش داده و عمق سوختگی را محدود می‌کند؛ مواد خانگی باعث عفونت می‌شوند."
            ),
            QuickQuizItem(
                question = "برخورد صحیح با تاول‌های ناشی از سوختگی چیست؟",
                options = listOf(
                    "سوراخ کردن تاول برای تخلیه مایع",
                    "دست نزدن به تاول و پوشاندن با پانسمان استریل نچسب",
                    "کندن پوست روی تاول",
                    "مالیدن الکل روی تاول"
                ),
                correctIndex = 1,
                explanation = "تاول یک سد محافظ طبیعی در برابر عفونت است و نباید ترکیده یا کنده شود."
            ),
            QuickQuizItem(
                question = "در سوختگی شیمیایی ناشی از پودر خشک، پیش از شستشو با آب چه کاری انجام می‌شود؟",
                options = listOf(
                    "شستشوی فوری با فشار بالا بدون پاک کردن پودر",
                    "پاک کردن آرام پودر خشک از روی پوست با دستکش یا برس نرم",
                    "بستن محکم با باند کشی",
                    "استفاده از آب داغ"
                ),
                correctIndex = 1,
                explanation = "برخی مواد شیمیایی خشک در تماس با آب واکنش حرارتی می‌دهند؛ ابتدا پودر را کنار بزنید و سپس با آب فراوان بشویید."
            )
        )
    ),
    QuickQuizTopic(
        id = "bleeding",
        title = "خونریزی شدید",
        questions = listOf(
            QuickQuizItem(
                question = "مؤثرترین اقدام اولیه برای کنترل خونریزی شدید خارجی چیست؟",
                options = listOf(
                    "فشار مستقیم و مداوم روی زخم با گاز استریل یا پارچه تمیز",
                    "شستن مداوم زخم بدون فشار",
                    "ریختن پودر قهوه یا زردچوبه روی زخم",
                    "برداشتن پانسمان آغشته به خون هر ۳۰ ثانیه"
                ),
                correctIndex = 0,
                explanation = "فشار مستقیم و مداوم با پانسمان تمیز مهم‌ترین راه بند آوردن خونریزی است؛ در صورت خیس شدن گاز، لایه جدید روی آن بگذارید."
            ),
            QuickQuizItem(
                question = "اگر جسم تیزی مانند چاقو یا شیشه در زخم فرو رفته باشد چه باید کرد؟",
                options = listOf(
                    "بیرون کشیدن سریع جسم برای شستشو",
                    "ثابت نگه داشتن جسم در جای خود و پانسمان اطراف آن",
                    "فشار دادن مستقیم روی سر جسم",
                    "خم کردن مفصل روی جسم"
                ),
                correctIndex = 1,
                explanation = "خارج کردن جسم فرورفته می‌تواند باعث خونریزی مرگبار شود؛ جسم باید بی‌حرکت تثبیت شده و اطراف آن پانسمان شود."
            ),
            QuickQuizItem(
                question = "بستن تورنیکت (شریان‌بند) در چه شرایطی مجاز است؟",
                options = listOf(
                    "در هر خراش ساده انگشت",
                    "فقط در خونریزی تهدیدکننده حیات اندام که با فشار مستقیم کنترل نشود",
                    "برای جلوگیری از کبودی",
                    "روی ناحیه گردن"
                ),
                correctIndex = 1,
                explanation = "تورنیکت آخرین راهکار برای خونریزی شدید اندام است و باید ۵ تا ۷ سانتی‌متر بالاتر از زخم بسته شده و زمان آن ثبت شود."
            )
        )
    )
)

@Composable
fun InteractiveQuickQuizSection(
    onQuizCompleted: (topicTitle: String, correctCount: Int, totalCount: Int) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val appColors = MaterialTheme.appColors
    var selectedTopicIndex by remember { mutableIntStateOf(0) }
    var questionIndex by remember { mutableIntStateOf(0) }
    var selectedOptionIndex by remember { mutableStateOf<Int?>(null) }
    var correctAnswersCount by remember { mutableIntStateOf(0) }
    var isFinished by remember { mutableStateOf(false) }

    val currentTopic = defaultQuickQuizTopics[selectedTopicIndex]
    val currentQuestion = currentTopic.questions[questionIndex]
    val hasAnswered = selectedOptionIndex != null

    fun resetQuizForTopic(topicIdx: Int) {
        selectedTopicIndex = topicIdx
        questionIndex = 0
        selectedOptionIndex = null
        correctAnswersCount = 0
        isFinished = false
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("quick_quiz_section_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.cardSurface),
        border = BorderStroke(1.2.dp, RedPrimary.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(appColors.redSoftContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Quiz,
                            contentDescription = null,
                            tint = RedPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "آزمون سریع اضطراری (Quick Quiz)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = appColors.textPrimary
                        )
                        Text(
                            text = "تست دانش فوری در خفگی، سوختگی، CPR و خونریزی",
                            fontSize = 11.sp,
                            color = appColors.textMuted
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = appColors.infoSoftContainer
                ) {
                    Text(
                        text = "$correctAnswersCount / ${currentTopic.questions.size}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = appColors.infoBlue,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("quick_quiz_score_badge")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Topic selector chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_quiz_topics_row")
            ) {
                items(defaultQuickQuizTopics) { topic ->
                    val idx = defaultQuickQuizTopics.indexOf(topic)
                    val isSelected = idx == selectedTopicIndex
                    FilterChip(
                        selected = isSelected,
                        onClick = { resetQuizForTopic(idx) },
                        label = {
                            Text(
                                text = topic.title,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RedPrimary,
                            selectedLabelColor = WhitePure,
                            containerColor = appColors.cardSurfaceElevated,
                            labelColor = appColors.textPrimary
                        ),
                        modifier = Modifier.testTag("quick_quiz_topic_${topic.id}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val progressFraction = if (isFinished) {
                1f
            } else {
                (questionIndex + (if (hasAnswered) 1 else 0)).toFloat() / currentTopic.questions.size.toFloat()
            }
            LinearProgressIndicator(
                progress = { progressFraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (isFinished) appColors.success else RedPrimary,
                trackColor = appColors.cardSurfaceElevated
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (isFinished) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = appColors.cardSurfaceElevated,
                    border = BorderStroke(1.dp, appColors.success.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_quiz_summary")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = GoldBadge,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "نتیجه آزمون ${currentTopic.title}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$correctAnswersCount پاسخ صحیح از ${currentTopic.questions.size} سوال",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (correctAnswersCount >= 2) appColors.success else appColors.redText
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { resetQuizForTopic(selectedTopicIndex) },
                                colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("quick_quiz_retry_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = WhitePure, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تکرار آزمون", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WhitePure)
                            }
                            OutlinedButton(
                                onClick = {
                                    val nextTopic = (selectedTopicIndex + 1) % defaultQuickQuizTopics.size
                                    resetQuizForTopic(nextTopic)
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("quick_quiz_next_topic_btn")
                            ) {
                                Text("موضوع بعدی", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "سوال ${questionIndex + 1} از ${currentTopic.questions.size} • ${currentTopic.title}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.redText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = currentQuestion.question,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary,
                    lineHeight = 22.sp,
                    modifier = Modifier.testTag("quick_quiz_question_text")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    currentQuestion.options.forEachIndexed { optIdx, optionText ->
                        val isPicked = selectedOptionIndex == optIdx
                        val isCorrectOption = optIdx == currentQuestion.correctIndex

                        val containerColor = when {
                            !hasAnswered -> appColors.cardSurfaceElevated
                            isCorrectOption -> appColors.success.copy(alpha = 0.16f)
                            isPicked && !isCorrectOption -> appColors.redSoftContainer
                            else -> appColors.cardSurfaceElevated
                        }
                        val borderColor = when {
                            !hasAnswered -> appColors.borderSubtle
                            isCorrectOption -> appColors.success
                            isPicked && !isCorrectOption -> RedPrimary
                            else -> appColors.borderSubtle
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = containerColor,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !hasAnswered) {
                                    selectedOptionIndex = optIdx
                                    if (optIdx == currentQuestion.correctIndex) {
                                        correctAnswersCount += 1
                                    }
                                }
                                .testTag("quick_quiz_option_$optIdx")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = optionText,
                                    fontSize = 12.sp,
                                    fontWeight = if (isPicked || (hasAnswered && isCorrectOption)) FontWeight.Bold else FontWeight.Medium,
                                    color = appColors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (hasAnswered) {
                                    if (isCorrectOption) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "پاسخ صحیح",
                                            tint = appColors.success,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else if (isPicked) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "پاسخ نادرست",
                                            tint = RedPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = hasAnswered) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = appColors.infoSoftContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_quiz_explanation")
                        ) {
                            Text(
                                text = currentQuestion.explanation,
                                fontSize = 12.sp,
                                lineHeight = 19.sp,
                                color = appColors.textPrimary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = {
                                if (questionIndex < currentTopic.questions.lastIndex) {
                                    questionIndex += 1
                                    selectedOptionIndex = null
                                } else {
                                    isFinished = true
                                    onQuizCompleted(
                                        currentTopic.title,
                                        correctAnswersCount,
                                        currentTopic.questions.size
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("quick_quiz_next_btn")
                        ) {
                            Text(
                                text = if (questionIndex < currentTopic.questions.lastIndex) "سوال بعدی" else "مشاهده نتیجه آزمون",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = WhitePure
                            )
                        }
                    }
                }
            }
        }
    }
}
