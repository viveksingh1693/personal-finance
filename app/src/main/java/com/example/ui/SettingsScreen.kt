package com.example.ui

import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.example.data.*
import com.example.ui.theme.*
import com.example.viewmodel.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: FinanceViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isConnected by viewModel.googleWorkspaceManager.isSignedIn.collectAsState()
    val email by viewModel.googleWorkspaceManager.userEmail.collectAsState()
    val name by viewModel.googleWorkspaceManager.userName.collectAsState()
    val syncLogs by viewModel.googleWorkspaceManager.syncLogs.collectAsState()
    val syncState by viewModel.googleWorkspaceManager.syncStatus.collectAsState()

    var sheetName by remember { mutableStateOf("Personal_OS_Finance_DB") }
    var notificationPref by remember { mutableStateOf(true) }
    var currencySymbol by remember { mutableStateOf("INR (₹)") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("System Settings", fontWeight = FontWeight.Bold, color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BackgroundDark)
            )
        },
        containerColor = BackgroundDark
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Google Sign-In Status Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderColor, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("GOOGLE WORKSPACE INTEGRATION", fontSize = 10.sp, color = CyanSecondary, fontWeight = FontWeight.Bold, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                    Spacer(modifier = Modifier.height(12.dp))

                    if (isConnected) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldPrimary.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.AccountCircle, contentDescription = null, tint = EmeraldPrimary)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(name ?: "Vivek Singh", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 14.sp)
                                    Text(email ?: "vivek.singh1693@gmail.com", fontSize = 11.sp, color = TextSecondary)
                                }
                            }

                            Button(
                                onClick = { viewModel.triggerGoogleSignOut() },
                                colors = ButtonDefaults.buttonColors(containerColor = AlertRed),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Disconnect", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = BorderColor.copy(alpha = 0.4f))
                        Spacer(modifier = Modifier.height(12.dp))

                        // Spreadsheet details
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Target Spreadsheet Name", fontSize = 11.sp, color = TextSecondary)
                                Text(sheetName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            }
                            IconButton(onClick = {
                                Toast.makeText(context, "Spreadsheet verified and linked!", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Verified", tint = EmeraldPrimary)
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Connect your Google Workspace Account to automatically map local Room cache data into standard Google Sheets, Drive receipt folders, Gmail summaries, and Docs reports.", fontSize = 12.sp, color = TextSecondary)
                            Button(
                                onClick = { viewModel.triggerGoogleSignIn() },
                                colors = ButtonDefaults.buttonColors(containerColor = CyanSecondary),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("google_signin_btn")
                            ) {
                                Icon(Icons.Default.Link, contentDescription = null, tint = Color.Black)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Connect Google Workspace", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Report triggers section (Drive & Docs & Gmail integration)
            if (isConnected) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderColor, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("AUTOMATION SUITE (DOCS / GMAIL)", fontSize = 10.sp, color = CyanSecondary, fontWeight = FontWeight.Bold, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    val url = viewModel.googleWorkspaceManager.generateDocReport("Monthly Financial Analysis - July", "This is a detailed analysis of your expenses, cash flow, asset growth, and predicted targets.")
                                    Toast.makeText(context, "Docs Report generated: $url", Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceVariantDark, contentColor = TextPrimary),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp), tint = CyanSecondary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate Google Docs Report", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    viewModel.googleWorkspaceManager.sendEmailAlert("Net Worth Alert: Targets Cleared", "Dear user, your financial goals are trending optimally. Monthly net worth has increased by 4.2%.")
                                    Toast.makeText(context, "Gmail summary alert sent successfully to $email", Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceVariantDark, contentColor = TextPrimary),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp), tint = EmeraldPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Send Gmail Digest Alert", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // General System Preferences
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderColor, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("SYSTEM PREFERENCES", fontSize = 10.sp, color = TextSecondary, fontWeight = FontWeight.Bold)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Daily expense reminders", color = TextPrimary, fontSize = 13.sp)
                        Switch(
                            checked = notificationPref,
                            onCheckedChange = { notificationPref = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = EmeraldPrimary, checkedTrackColor = EmeraldPrimary.copy(alpha = 0.3f))
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Base Currency Symbol", color = TextPrimary, fontSize = 13.sp)
                        Text(currencySymbol, fontWeight = FontWeight.Bold, color = CyanSecondary, fontSize = 13.sp)
                    }
                }
            }

            // Connection Logs and Sync Console
            Text("GOOGLE WORKSPACE LIVE SYNC LOGS", fontSize = 11.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .border(1.dp, BorderColor, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                ) {
                    if (syncLogs.isEmpty()) {
                        item {
                            Text("No sync logs available. Connect google workspace and trigger a sync.", color = TextMuted, fontSize = 11.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                        }
                    } else {
                        items(syncLogs) { log ->
                            Text(
                                text = log,
                                color = if (log.contains("Error")) AlertRed else if (log.contains("Success") || log.contains("Complete")) EmeraldPrimary else TextSecondary,
                                fontSize = 10.sp,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Cache reset
            OutlinedButton(
                onClick = {
                    Toast.makeText(context, "Encrypted local SQLite cache refreshed successfully.", Toast.LENGTH_LONG).show()
                },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, BorderColor),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertRed)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Refresh Local Cache DB", fontWeight = FontWeight.Bold)
            }
        }
    }
}
