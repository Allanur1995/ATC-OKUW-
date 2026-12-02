package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.LocalAppStrings
import com.example.model.QuizQuestion
import com.example.ui.theme.*

@Composable
fun QuizScreen(
    questions: List<QuizQuestion>,
    totalRatingScore: Long,
    sessionScore: Int,
    pointsMessage: String?,
    onQuestionAnswered: (QuizQuestion, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var showAnswer by remember { mutableStateOf(false) }
    var showQuickRef by remember { mutableStateOf(false) }

    val q = questions.getOrNull(currentIndex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AtcBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = s.backDesc,
                        tint = RadarCyan
                    )
                }
                Column {
                    Text(
                        text = s.quizTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = RadarCyan
                    )
                    Text(
                        text = s.quizSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = RadarTextGray
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { showQuickRef = true },
                    modifier = Modifier.size(36.dp).testTag("quiz_quick_ref_btn")
                ) {
                    Icon(Icons.Default.MenuBook, contentDescription = s.quickRefBtnShort, tint = RadarAmber)
                }
                Surface(
                    color = AtcSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, RadarGreen.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "$totalRatingScore ($sessionScore)",
                        color = RadarGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (!pointsMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = RadarGreen.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, RadarGreen.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth().testTag("quiz_points_banner")
            ) {
                Text(
                    text = "★ $pointsMessage",
                    color = RadarGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (q != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AtcSurface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Sorag ${currentIndex + 1} / ${questions.size}",
                            color = RadarCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = q.category.uppercase(),
                            color = RadarAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = q.question,
                        color = RadarTextWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 22.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                itemsIndexed(q.options) { index, opt ->
                    val isSelected = selectedOption == index
                    val isCorrect = index == q.correctIndex

                    val borderColor = when {
                        showAnswer && isCorrect -> RadarGreen
                        showAnswer && isSelected && !isCorrect -> RadarRed
                        isSelected -> RadarCyan
                        else -> RadarCyan.copy(alpha = 0.2f)
                    }

                    val cardBg = if (isSelected) AtcPrimary.copy(alpha = 0.1f) else AtcSurface

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (!showAnswer) {
                                    selectedOption = index
                                    showAnswer = true
                                    onQuestionAnswered(q, index == q.correctIndex)
                                }
                            }
                            .testTag("quiz_option_$index"),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${('A' + index)}.",
                                color = RadarCyan,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(24.dp)
                            )
                            Text(
                                text = opt,
                                color = RadarTextWhite,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (showAnswer) {
                Spacer(modifier = Modifier.height(8.dp))
                val passed = selectedOption == q.correctIndex
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (passed) RadarGreen.copy(alpha = 0.15f) else RadarRed.copy(alpha = 0.15f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (passed) RadarGreen else RadarRed)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (passed) "✓ DOGRY (+10 bal)" else "✗ ÝALŇYŞ (Incorrect)",
                            color = if (passed) RadarGreen else RadarRed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = q.explanation, color = RadarTextWhite, fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        selectedOption = null
                        showAnswer = false
                        currentIndex = (currentIndex + 1) % questions.size
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AtcPrimary)
                ) {
                    Text(s.nextQuestionBtn, color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showQuickRef) {
        QuickReferenceBottomSheet(onDismiss = { showQuickRef = false })
    }
}
