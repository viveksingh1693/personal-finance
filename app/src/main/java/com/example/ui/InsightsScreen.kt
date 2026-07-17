package com.example.ui

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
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
import androidx.compose.ui.window.Dialog
import com.example.data.*
import com.example.ui.theme.*
import com.example.viewmodel.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    viewModel: FinanceViewModel
) {
    val insights by viewModel.geminiInsights.collectAsState()
    val isInsightsLoading by viewModel.isInsightsLoading.collectAsState()
    val budgets by viewModel.budgets.collectAsState()

    val chatHistory by viewModel.chatHistory.collectAsState()
    val isChatLoading by viewModel.isChatLoading.collectAsState()
    val voiceState by viewModel.voiceParseState.collectAsState()

    var messageText by remember { mutableStateOf("") }
    var voiceTextSimulation by remember { mutableStateOf("") }
    var isVoiceDialogShown by remember { mutableStateOf(false) }

    var selectedSegment by remember { mutableStateOf(0) } // 0: Analyzer & Charts, 1: AI Chat Agent
    val context = LocalContext.current

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "AI Insights Hub",
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 18.sp
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = BackgroundDark)
            )
        },
        containerColor = BackgroundDark
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Segment Switcher Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceDark)
                    .padding(4.dp)
            ) {
                listOf("AI Analyzer", "AI Chat Agent").forEachIndexed { index, segmentTitle ->
                    val isSelected = selectedSegment == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) CyanSecondary.copy(alpha = 0.2f) else Color.Transparent)
                            .border(1.5.dp, if (isSelected) CyanSecondary else Color.Transparent, RoundedCornerShape(8.dp))
                            .clickable { selectedSegment = index }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Icon(
                                imageVector = if (index == 0) Icons.Default.Analytics else Icons.Default.ChatBubbleOutline,
                                contentDescription = null,
                                tint = if (isSelected) CyanSecondary else TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = segmentTitle,
                                color = if (isSelected) TextPrimary else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            // Main Content Area
            if (selectedSegment == 0) {
                // Analyzer Tab
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header Card
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, BorderColor, RoundedCornerShape(16.dp)),
                        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(CyanSecondary.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CyanSecondary, modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("GEMINI ANALYTICS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CyanSecondary)
                                    Text("Generative Cash Flow Advisor", fontSize = 13.sp, color = TextPrimary)
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            if (isInsightsLoading) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CircularProgressIndicator(color = CyanSecondary, strokeWidth = 3.dp)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text("Invoking Gemini models & scanning spreadsheet...", color = TextSecondary, fontSize = 12.sp)
                                }
                            } else {
                                Text(
                                    text = insights,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { viewModel.generateGeminiInsights() },
                                colors = ButtonDefaults.buttonColors(containerColor = CyanSecondary),
                                modifier = Modifier.fillMaxWidth().testTag("insights_refresh_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Black)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("REFRESH AI REPORT", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }

                    // Budget utilization details
                    if (budgets.isNotEmpty()) {
                        Text("BUDGET HEALTHCHECKS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                        BudgetChartSection(budgets)

                        // Budget cards
                        budgets.forEach { b ->
                            val progress = if (b.amount > 0) (b.spent / b.amount).toFloat().coerceIn(0f, 1f) else 0f
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, BorderColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(b.category, fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 13.sp)
                                        Text("Spent ₹${String.format("%,.0f", b.spent)} of ₹${String.format("%,.0f", b.amount)}", fontSize = 12.sp, color = TextSecondary)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(BorderColor)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(progress)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(if (progress > 0.85f) AlertRed else EmeraldPrimary)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // AI Chat Tab
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Suggestions list
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "How much did I spend on food?",
                            "What can I save this month?",
                            "When will I reach my goal?",
                            "Why is my spending high?"
                        ).forEach { prompt ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(SurfaceDark)
                                    .border(1.dp, BorderColor, RoundedCornerShape(16.dp))
                                    .clickable { viewModel.sendChatMessage(prompt) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(prompt, color = CyanSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    // Chat messages container
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .border(1.dp, BorderColor, RoundedCornerShape(16.dp)),
                        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                    ) {
                        if (chatHistory.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("Ask anything about your spreadsheets, loans or net worth", color = TextSecondary, fontSize = 12.sp)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                reverseLayout = false
                            ) {
                                items(chatHistory) { msg ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(
                                                    RoundedCornerShape(
                                                        topStart = 12.dp,
                                                        topEnd = 12.dp,
                                                        bottomStart = if (msg.isUser) 12.dp else 2.dp,
                                                        bottomEnd = if (msg.isUser) 2.dp else 12.dp
                                                    )
                                                )
                                                .background(if (msg.isUser) CyanSecondary.copy(alpha = 0.2f) else GlassBg)
                                                .border(
                                                    1.dp,
                                                    if (msg.isUser) CyanSecondary else BorderColor,
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .padding(10.dp)
                                                .widthIn(max = 260.dp)
                                        ) {
                                            Text(
                                                text = msg.text,
                                                color = TextPrimary,
                                                fontSize = 13.sp,
                                                lineHeight = 18.sp
                                            )
                                        }
                                    }
                                }

                                if (isChatLoading) {
                                    item {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.Start
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(GlassBg)
                                                    .padding(10.dp)
                                            ) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = CyanSecondary, strokeWidth = 2.dp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Text & Voice Input Block
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = messageText,
                            onValueChange = { messageText = it },
                            placeholder = { Text("Ask your spreadsheet...", color = TextMuted) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_input_text_field"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyanSecondary,
                                unfocusedBorderColor = BorderColor,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedContainerColor = SurfaceDark,
                                unfocusedContainerColor = SurfaceDark
                            ),
                            shape = RoundedCornerShape(20.dp),
                            singleLine = true
                        )

                        // Voice simulation key
                        IconButton(
                            onClick = { isVoiceDialogShown = true },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(SurfaceDark)
                                .border(1.dp, BorderColor, CircleShape)
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = "Voice Agent Mode", tint = CyanSecondary)
                        }

                        // Send Key
                        IconButton(
                            onClick = {
                                if (messageText.trim().isNotEmpty()) {
                                    viewModel.sendChatMessage(messageText)
                                    messageText = ""
                                }
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(CyanSecondary)
                        ) {
                            Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.Black)
                        }
                    }
                }
            }
        }
    }

    // Voice Dialogue
    if (isVoiceDialogShown) {
        Dialog(onDismissRequest = { isVoiceDialogShown = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderColor, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Voice Transcription Engine", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                    Text("Speak your expense (e.g., 'Spent 400 on lunch at Dominoes today')", fontSize = 12.sp, color = TextSecondary)

                    OutlinedTextField(
                        value = voiceTextSimulation,
                        onValueChange = { voiceTextSimulation = it },
                        placeholder = { Text("Tap microphone or enter voice simulation here...", color = TextMuted) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanSecondary, unfocusedBorderColor = BorderColor, focusedTextColor = TextPrimary)
                    )

                    when (voiceState) {
                        is VoiceParseState.Parsing -> {
                            CircularProgressIndicator(color = CyanSecondary, strokeWidth = 2.dp)
                            Text("AI NLP Parsing in progress...", fontSize = 11.sp, color = CyanSecondary)
                        }
                        is VoiceParseState.Success -> {
                            val parsed = (voiceState as VoiceParseState.Success).parsed
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(EmeraldPrimary.copy(alpha = 0.1f))
                                    .padding(8.dp)
                            ) {
                                Text(
                                    "Successfully Extracted:\n• Title: ${parsed.title}\n• Amount: ₹${parsed.amount}\n• Category: ${parsed.category}",
                                    fontSize = 12.sp,
                                    color = TextPrimary
                                )
                            }
                        }
                        else -> {
                            Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(36.dp), tint = CyanSecondary)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(
                            onClick = {
                                viewModel.clearVoiceState()
                                isVoiceDialogShown = false
                            }
                        ) { Text("Dismiss", color = TextSecondary) }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (voiceState is VoiceParseState.Success) {
                            Button(
                                onClick = {
                                    val parsed = (voiceState as VoiceParseState.Success).parsed
                                    viewModel.addTransaction(
                                        title = parsed.title,
                                        amount = parsed.amount,
                                        type = "EXPENSE",
                                        category = parsed.category,
                                        note = "Spoken command transcription note",
                                        paymentMode = "UPI",
                                        merchant = parsed.title
                                    )
                                    viewModel.triggerSheetsSync()
                                    viewModel.clearVoiceState()
                                    isVoiceDialogShown = false
                                    Toast.makeText(context, "Added transaction & Synced spreadsheet", Toast.LENGTH_LONG).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                            ) {
                                Text("Add & Record", color = Color.Black)
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (voiceTextSimulation.isNotEmpty()) {
                                        viewModel.startVoiceParsing(voiceTextSimulation)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CyanSecondary)
                            ) {
                                Text("Process Transcription", color = Color.Black)
                            }
                        }
                    }
                }
            }
        }
    }
}
