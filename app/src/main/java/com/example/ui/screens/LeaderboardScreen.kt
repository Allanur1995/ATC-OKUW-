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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LeaderboardEntry
import com.example.data.TrainingLog
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.*
import com.example.viewmodel.UiState

@Composable
fun LeaderboardScreen(
    currentUserId: String,
    displayName: String,
    myEntry: LeaderboardEntry?,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    trainingLogsState: UiState<List<TrainingLog>>,
    isFirebaseConfigured: Boolean = true,
    onSignInWithGoogle: () -> Unit = {},
    onUpdateDisplayName: (String, (Boolean, String?) -> Unit) -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Leaderboard, 1 = My Logs
    var showEditNameDialog by remember { mutableStateOf(false) }
    var editedName by remember(displayName, myEntry?.displayName) {
        mutableStateOf(myEntry?.displayName?.takeIf { it.isNotBlank() } ?: displayName)
    }
    var nameError by remember { mutableStateOf<String?>(null) }

    val shownName = myEntry?.displayName?.takeIf { it.isNotBlank() } ?: displayName
    val totalScore = myEntry?.totalScore ?: 0L
    val rankTitle = myEntry?.rankTitle ?: "Täze Başlaýan Dispetçer"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AtcBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Header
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
                        text = s.leaderboardTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = RadarCyan
                    )
                    Text(
                        text = s.leaderboardSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = RadarTextGray
                    )
                }
            }

            IconButton(
                onClick = onSignOut,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Sign Out",
                    tint = RadarRed
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // My Profile Summary Card
        Card(
            modifier = Modifier.fillMaxWidth().testTag("profile_summary_card"),
            colors = CardDefaults.cardColors(containerColor = AtcSurface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = shownName,
                                color = RadarTextWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = {
                                    editedName = shownName
                                    nameError = null
                                    showEditNameDialog = true
                                },
                                modifier = Modifier.size(32.dp).testTag("edit_name_button")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Name", tint = RadarCyan, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            text = rankTitle,
                            color = RadarAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Surface(
                        color = RadarGreen.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RadarGreen.copy(alpha = 0.6f))
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("$totalScore", color = RadarGreen, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("BAL", color = RadarGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                HorizontalDivider(color = RadarCyan.copy(alpha = 0.15f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    ProfileStatPill("Synag (+10)", "${myEntry?.quizCorrectCount ?: 0}", RadarCyan)
                    ProfileStatPill("R/T (+15)", "${myEntry?.phraseologyPassCount ?: 0}", RadarGreen)
                    ProfileStatPill("Awariýa (+25)", "${myEntry?.emergencyPassCount ?: 0}", RadarRed)
                }
            }
        }

        if (isFirebaseConfigured) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = RadarCyan.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CloudDone, contentDescription = null, tint = RadarCyan, modifier = Modifier.size(16.dp))
                    Text(
                        text = "UTAM Umumy Bulut Bazasy • Ähli telefonlardan we kompýuterlerden birikilen dispetçerler",
                        color = RadarCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.height(10.dp))
            Card(
                modifier = Modifier.fillMaxWidth().testTag("offline_google_banner"),
                colors = CardDefaults.cardColors(containerColor = RadarAmber.copy(alpha = 0.14f)),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RadarAmber.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Ýerli (Offline) Režim — Umumy Bulut Reýtingi üçin Google bilen giriň",
                        color = RadarAmber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = onSignInWithGoogle,
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RadarCyan),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(s.signInGoogle, color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LeaderboardTabChip(
                title = s.tabLeaderboard,
                selected = activeTab == 0,
                modifier = Modifier.weight(1f).testTag("tab_leaderboard"),
                onClick = { activeTab = 0 }
            )
            LeaderboardTabChip(
                title = s.tabHistory,
                selected = activeTab == 1,
                modifier = Modifier.weight(1f).testTag("tab_history"),
                onClick = { activeTab = 1 }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (activeTab == 0) {
            when (leaderboardState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = RadarCyan)
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "⚠ ${leaderboardState.message}",
                            color = RadarRed,
                            fontSize = 13.sp
                        )
                    }
                }
                is UiState.Success -> {
                    val entries = leaderboardState.data
                    if (entries.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Entek reýting ýazgysy ýok. Ilkinji soraglary ýerine ýetiriň!",
                                color = RadarTextGray,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize().testTag("leaderboard_list")
                        ) {
                            itemsIndexed(entries, key = { _, item -> item.userId }) { index, entry ->
                                val isMe = entry.userId == currentUserId
                                val rankColor = when (index) {
                                    0 -> RadarAmber
                                    1 -> RadarCyan
                                    2 -> RadarGreen
                                    else -> RadarTextGray
                                }
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isMe) RadarCyan.copy(alpha = 0.12f) else AtcSurface
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isMe) RadarCyan else RadarCyan.copy(alpha = 0.2f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            color = rankColor.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "#${index + 1}",
                                                    color = rankColor,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.displayName + if (isMe) " (Siz)" else "",
                                                color = RadarTextWhite,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "${entry.rankTitle} • Q:${entry.quizCorrectCount} R/T:${entry.phraseologyPassCount} E:${entry.emergencyPassCount}",
                                                color = RadarTextGray,
                                                fontSize = 11.sp
                                            )
                                        }
                                        Text(
                                            text = "${entry.totalScore} bal",
                                            color = RadarGreen,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            when (trainingLogsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = RadarCyan)
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        Text(text = "⚠ ${trainingLogsState.message}", color = RadarRed, fontSize = 13.sp)
                    }
                }
                is UiState.Success -> {
                    val logs = trainingLogsState.data
                    if (logs.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Tälim taryhy boş. Frazeologiýa, Synag ýa-da Awariýa modullaryny geçiň!",
                                color = RadarTextGray,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize().testTag("training_logs_list")
                        ) {
                            itemsIndexed(logs, key = { idx, item -> item.id.ifEmpty { "$idx" } }) { _, log ->
                                val modColor = when (log.module) {
                                    "EMERGENCY" -> RadarRed
                                    "PHRASEOLOGY" -> RadarGreen
                                    else -> RadarCyan
                                }
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = AtcSurface),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, modColor.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${log.module} • ${log.protocol}",
                                                color = modColor,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = log.title,
                                                color = RadarTextWhite,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Surface(
                                            color = RadarGreen.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "+${log.scoreAwarded} bal",
                                                color = RadarGreen,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            containerColor = AtcSurface,
            title = { Text(s.editNameTitle, color = RadarCyan, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        singleLine = true,
                        label = { Text("Callsign / Name") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RadarCyan,
                            unfocusedBorderColor = RadarCyan.copy(alpha = 0.4f),
                            focusedTextColor = RadarTextWhite,
                            unfocusedTextColor = RadarTextWhite
                        )
                    )
                    if (nameError != null) {
                        Text(nameError ?: "", color = RadarRed, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateDisplayName(editedName) { ok, err ->
                            if (ok) showEditNameDialog = false else nameError = err
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RadarCyan)
                ) {
                    Text(s.saveBtn, color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text(s.cancelBtn, color = RadarTextGray)
                }
            }
        )
    }
}

@Composable
private fun ProfileStatPill(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, color = color, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(text = label, color = RadarTextGray, fontSize = 11.sp)
    }
}

@Composable
private fun LeaderboardTabChip(
    title: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(44.dp)
            .clickable(onClick = onClick),
        color = if (selected) RadarCyan.copy(alpha = 0.18f) else AtcSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) RadarCyan else RadarCyan.copy(alpha = 0.25f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = title,
                color = if (selected) RadarCyan else RadarTextGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
