package com.example.pddapp.ui.deepwork

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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

data class BlockableApp(
    val name: String,
    val isBlocked: Boolean
)

@Composable
fun DeepWorkScreen(
    userEmail: String = "",
    onNavigateBack: () -> Unit = {},
    onTabSelected: (Int) -> Unit = {},
    selectedTab: Int = 1
) {
    val context = LocalContext.current
    val repository = remember { AppRepository.getInstance(context) }
    val deepWorkSettings by repository.deepWorkSettings.collectAsState()

    val knownApps = listOf("Instagram", "YouTube", "Facebook", "WhatsApp")
    val appList = knownApps.map { name ->
        BlockableApp(name = name, isBlocked = deepWorkSettings.blockedApps.contains(name))
    }

    val isDeepWorkEnabled = deepWorkSettings.isEnabled
    val scrollState = rememberScrollState()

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
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular Back Button
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(BorderStroke(1.dp, Color(0xFFE2E8F0)), CircleShape)
                        .clickable { onNavigateBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = Color(0xFF1E1B4B),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(
                        text = "Deep Work Mode",
                        color = Color(0xFF1E1B4B),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "App distraction blocker",
                        color = Color(0xFF64748B),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // --- WARNING / INFO BANNER CARD ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFFFF7ED))
                    .border(BorderStroke(1.dp, Color(0xFFFFEDD5)), RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Info",
                        tint = Color(0xFF9A3412),
                        modifier = Modifier.size(20.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = "Simulated prototype mode. Android builds enforce blocking via UsageStatsManager.",
                        color = Color(0xFF9A3412),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 19.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // --- BLOCKED APPS CARD ---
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
                        text = "Blocked Apps",
                        color = Color(0xFF1E1B4B),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    appList.forEachIndexed { index, app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val updatedBlocked = if (app.isBlocked) {
                                        deepWorkSettings.blockedApps - app.name
                                    } else {
                                        (deepWorkSettings.blockedApps + app.name).distinct()
                                    }
                                    repository.updateDeepWork(isDeepWorkEnabled, updatedBlocked)
                                }
                                .padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = app.name,
                                color = Color(0xFF1E1B4B),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            Icon(
                                imageVector = if (app.isBlocked) Icons.Default.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = if (app.isBlocked) "Blocked" else "Unblocked",
                                tint = if (app.isBlocked) Color(0xFF4F46E5) else Color(0xFF94A3B8),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        if (index < appList.lastIndex) {
                            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- PRIMARY ACTION BUTTON ---
            Button(
                onClick = {
                    val nextEnabled = !isDeepWorkEnabled
                    repository.updateDeepWork(nextEnabled, deepWorkSettings.blockedApps)
                    val message = if (nextEnabled) {
                        "Deep Work Mode Enabled! Distractions blocked."
                    } else {
                        "Deep Work Mode Disabled."
                    }
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDeepWorkEnabled) Color(0xFF15803D) else Color(0xFF6334EC),
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = if (isDeepWorkEnabled) "Disable Deep Work Mode" else "Enable Deep Work Mode",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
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
                        icon = Icons.Filled.Timer,
                        label = "Focus",
                        isSelected = selectedTab == 1,
                        onClick = { onTabSelected(1) },
                        modifier = Modifier.weight(1f)
                    )
                    BottomNavItem(
                        icon = Icons.Outlined.BarChart,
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
fun DeepWorkScreenPreview() {
    DeepWorkScreen()
}
