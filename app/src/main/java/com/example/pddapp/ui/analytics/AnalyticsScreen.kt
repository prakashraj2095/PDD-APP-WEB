package com.example.pddapp.ui.analytics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pddapp.data.AppRepository

data class BarData(
    val dayLabel: String,
    val heightFraction: Float,
    val isHighlighted: Boolean
)

@Composable
fun AnalyticsScreen(
    userEmail: String = "",
    onTabSelected: (Int) -> Unit = {},
    selectedTab: Int = 2
) {
    val context = LocalContext.current
    val repository = remember { AppRepository.getInstance(context) }

    val studyHistory by repository.studyHistory.collectAsState()
    val subjectsList by repository.subjects.collectAsState()
    val userSettings by repository.userSettings.collectAsState()

    val scrollState = rememberScrollState()

    val totalCompletedSessions = studyHistory.count { it.status.equals("Completed", ignoreCase = true) }
    val totalSessions = studyHistory.size
    val disciplinePercent = if (totalSessions > 0) {
        ((totalCompletedSessions.toFloat() / totalSessions.toFloat()) * 100).toInt()
    } else 0

    val totalMinutes = studyHistory.sumOf { it.durationMinutes }
    val totalHours = totalMinutes / 60
    val remainingMins = totalMinutes % 60
    val avgDailyMinutes = if (studyHistory.isNotEmpty()) totalMinutes / 7 else 0

    val weeklyBars = remember(studyHistory, userSettings.dailyGoalHours) {
        val dayKeyFmt = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US)
        val dayLabelFmt = java.text.SimpleDateFormat("EEEEE", java.util.Locale.US)
        val goalMinutes = (userSettings.dailyGoalHours * 60f).coerceAtLeast(60f)
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_YEAR, -6)
        (0..6).map {
            val key = dayKeyFmt.format(cal.time)
            val label = dayLabelFmt.format(cal.time)
            val dayMins = studyHistory
                .filter { entry -> dayKeyFmt.format(java.util.Date(entry.recordedAtMillis)) == key }
                .sumOf { it.durationMinutes }
            val fraction = (dayMins / goalMinutes).coerceIn(0.05f, 1f)
            val actualFraction = if (dayMins == 0) 0.05f else fraction
            val highlighted = dayMins >= goalMinutes * 0.7f
            cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
            BarData(label, actualFraction, highlighted)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 72.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // --- TOP HEADER ---
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Analytics",
                    color = Color(0xFF1E1B4B),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Weekly study hours & discipline score",
                    color = Color(0xFF64748B),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // --- STAT CARDS ROW (Discipline & Peak Hours) ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Discipline Card
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(115.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFF1F5F9))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Discipline",
                            color = Color(0xFF64748B),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )

                        Text(
                            text = "$disciplinePercent%",
                            color = Color(0xFF1E1B4B),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "$totalCompletedSessions / $totalSessions done",
                            color = Color(0xFF15803D),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Peak Hours Card
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(115.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFF1F5F9))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Daily Average",
                            color = Color(0xFF64748B),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )

                        Text(
                            text = "${avgDailyMinutes / 60}h ${avgDailyMinutes % 60}m",
                            color = Color(0xFF1E1B4B),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "$totalSessions total sessions",
                            color = Color(0xFF5B2ECA),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // --- WEEKLY STUDY HOURS BAR CHART CARD ---
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFF1F5F9))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Weekly Study Hours",
                            color = Color(0xFF1E1B4B),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "${totalHours}h ${remainingMins}m",
                            color = Color(0xFF5B2ECA),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Bar Chart Area
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        weeklyBars.forEach { bar ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.weight(1f)
                            ) {
                                // Bar Column
                                Box(
                                    modifier = Modifier
                                        .width(28.dp)
                                        .height(110.dp),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(bar.heightFraction)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (bar.isHighlighted) Color(0xFF5B2ECA) else Color(0xFFE8E5FF)
                                            )
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Day Label
                                Text(
                                    text = bar.dayLabel,
                                    color = if (bar.dayLabel == "T" && bar.isHighlighted) Color(0xFF5B2ECA) else Color(0xFF64748B),
                                    fontSize = 13.sp,
                                    fontWeight = if (bar.isHighlighted) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // --- SUBJECT DISTRIBUTION CARD ---
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFF1F5F9))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Text(
                        text = "Subject Distribution",
                        color = Color(0xFF1E1B4B),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    val colorsList = listOf(Color(0xFF4F46E5), Color(0xFF7C3AED), Color(0xFF15803D), Color(0xFFD97706))
                    subjectsList.forEachIndexed { index, sub ->
                        val subColor = colorsList[index % colorsList.size]
                        val progressFraction = (sub.progressPercentage / 100f).coerceIn(0.05f, 1f)
                        val hoursCalc = String.format(java.util.Locale.US, "%.1fh (%d%%)", sub.goalHoursPerWeek * (sub.progressPercentage / 100f), sub.progressPercentage)

                        SubjectDistributionItem(
                            subjectName = sub.title,
                            statsText = hoursCalc,
                            progress = progressFraction,
                            color = subColor
                        )

                        if (index < subjectsList.lastIndex) {
                            Spacer(modifier = Modifier.height(18.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        // --- BOTTOM NAVIGATION BAR ---
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.White)
                .navigationBarsPadding()
        ) {
            Column {
                HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottomNavItem(
                        icon = Icons.Outlined.Home,
                        label = "Home",
                        isSelected = selectedTab == 0,
                        onClick = { onTabSelected(0) },
                        modifier = Modifier.weight(1f)
                    )
                    BottomNavItem(
                        icon = Icons.Outlined.Timer,
                        label = "Focus",
                        isSelected = selectedTab == 1,
                        onClick = { onTabSelected(1) },
                        modifier = Modifier.weight(1f)
                    )
                    BottomNavItem(
                        icon = Icons.Filled.BarChart,
                        label = "Analytics",
                        isSelected = selectedTab == 2,
                        onClick = { onTabSelected(2) },
                        modifier = Modifier.weight(1f)
                    )
                    BottomNavItem(
                        icon = Icons.Outlined.AutoAwesome,
                        label = "Planner",
                        isSelected = selectedTab == 3,
                        onClick = { onTabSelected(3) },
                        modifier = Modifier.weight(1f)
                    )
                    BottomNavItem(
                        icon = Icons.Outlined.Person,
                        label = "Profile",
                        isSelected = selectedTab == 4,
                        onClick = { onTabSelected(4) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/**
 * Subject Progress Item Component
 */
@Composable
private fun SubjectDistributionItem(
    subjectName: String,
    statsText: String,
    progress: Float,
    color: Color
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = subjectName,
                color = Color(0xFF1E1B4B),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = statsText,
                color = Color(0xFF1E1B4B),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Thick Progress Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(Color(0xFFF1F5F9))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .fillMaxWidth(progress)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

/**
 * Bottom Navigation Item
 */
@Composable
private fun BottomNavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (isSelected) Color(0xFF5B2ECA) else Color(0xFF64748B)

    Column(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AnalyticsScreenPreview() {
    AnalyticsScreen()
}
