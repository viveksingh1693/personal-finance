package com.example.ui

import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.theme.*
import com.example.ui.components.ReusableDatePicker
import com.example.viewmodel.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import com.example.util.ReceiptParser
import com.example.util.ScannedReceiptDetails
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.window.Dialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    viewModel: FinanceViewModel,
    transactionId: Int? = null,
    onNavigateBack: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("EXPENSE") }
    var category by remember { mutableStateOf("Food") }
    var note by remember { mutableStateOf("") }
    var paymentMode by remember { mutableStateOf("UPI") }
    var merchant by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("MEDIUM") }
    var recurrence by remember { mutableStateOf("NONE") }
    var date by remember { mutableStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    var showScanOptions by remember { mutableStateOf(false) }
    var isScanning by remember { mutableStateOf(false) }
    var scannedDetails by remember { mutableStateOf<ScannedReceiptDetails?>(null) }
    var showScanResultDialog by remember { mutableStateOf(false) }
    var tempPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val createTempPhotoUri: () -> Uri = {
        val tempFile = File.createTempFile("receipt_capture_", ".jpg", context.cacheDir).apply {
            createNewFile()
            deleteOnExit()
        }
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempPhotoUri != null) {
            processReceiptImage(
                context = context,
                uri = tempPhotoUri!!,
                onScanningStarted = { isScanning = true },
                onScanningFinished = { details ->
                    isScanning = false
                    if (details != null) {
                        scannedDetails = details
                        showScanResultDialog = true
                    } else {
                        Toast.makeText(context, "Failed to parse receipt text. Please try again.", Toast.LENGTH_LONG).show()
                    }
                }
            )
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            processReceiptImage(
                context = context,
                uri = uri,
                onScanningStarted = { isScanning = true },
                onScanningFinished = { details ->
                    isScanning = false
                    if (details != null) {
                        scannedDetails = details
                        showScanResultDialog = true
                    } else {
                        Toast.makeText(context, "Failed to parse receipt text. Please try again.", Toast.LENGTH_LONG).show()
                    }
                }
            )
        }
    }

    val existingTransaction = remember(transactionId) {
        viewModel.transactions.value.find { it.id == transactionId }
    }

    LaunchedEffect(existingTransaction) {
        existingTransaction?.let { tx ->
            title = tx.title
            amountStr = tx.amount.toString()
            type = tx.type
            category = tx.category
            note = tx.note
            paymentMode = tx.paymentMode
            merchant = tx.merchant
            location = tx.location ?: ""
            tags = tx.tags
            priority = tx.priority
            recurrence = tx.recurrence
            date = tx.date
        }
    }

    val categories = if (type == "INCOME") {
        listOf("Salary", "Freelancing", "Interest", "Rental", "Business", "Cash", "Bonus", "Dividend", "Refund", "Other")
    } else {
        listOf("Food", "Groceries", "Fuel", "Transport", "Rent", "EMI", "Shopping", "Medical", "Entertainment", "Travel", "Education", "Investment", "Insurance", "Bills", "Utilities", "Gifts", "Family", "Pets", "Subscriptions", "Miscellaneous")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (transactionId == null) "New Transaction" else "Edit Transaction", fontWeight = FontWeight.Bold, color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                actions = {
                    if (transactionId != null) {
                        IconButton(
                            onClick = {
                                existingTransaction?.let { tx ->
                                    viewModel.deleteTransaction(tx)
                                    viewModel.triggerSheetsSync()
                                    Toast.makeText(context, "Transaction deleted & Synced", Toast.LENGTH_SHORT).show()
                                    onNavigateBack()
                                }
                            }
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = AlertRed)
                        }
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
            // Type Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceDark)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("EXPENSE", "INCOME").forEach { typeOption ->
                    val isSelected = type == typeOption
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSelected) {
                                    if (typeOption == "EXPENSE") AlertRed.copy(alpha = 0.2f)
                                    else EmeraldPrimary.copy(alpha = 0.2f)
                                } else Color.Transparent
                            )
                            .border(
                                1.dp,
                                if (isSelected) {
                                    if (typeOption == "EXPENSE") AlertRed else EmeraldPrimary
                                } else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                type = typeOption
                                category = if (typeOption == "INCOME") "Salary" else "Food"
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = typeOption,
                            color = if (isSelected) {
                                if (typeOption == "EXPENSE") AlertRed else EmeraldPrimary
                            } else TextSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            // Scan Receipt CTA Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        Brush.horizontalGradient(listOf(CyanSecondary, IndigoTertiary)),
                        RoundedCornerShape(16.dp)
                    )
                    .clickable { showScanOptions = true }
                    .testTag("scan_receipt_card"),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(CyanSecondary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DocumentScanner,
                            contentDescription = "Scan Receipt",
                            tint = CyanSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Scan Receipt with AI",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Auto-extract merchant, amount, & date instantly",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ArrowForwardIos,
                        contentDescription = "Open Scanner",
                        tint = TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // Receipt scanning options dialog
            if (showScanOptions) {
                AlertDialog(
                    onDismissRequest = { showScanOptions = false },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.DocumentScanner,
                                contentDescription = null,
                                tint = CyanSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Scan Receipt",
                                color = TextPrimary,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    },
                    text = {
                        Text(
                            text = "Extract transaction details instantly using AI. Choose an option to capture or upload your receipt.",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    confirmButton = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    showScanOptions = false
                                    try {
                                        val uri = createTempPhotoUri()
                                        tempPhotoUri = uri
                                        cameraLauncher.launch(uri)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Error starting camera: ${e.message}", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CyanSecondary, contentColor = Color.Black),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Take Photo with Camera", fontWeight = FontWeight.Bold)
                                }
                            }

                            FilledTonalButton(
                                onClick = {
                                    showScanOptions = false
                                    galleryLauncher.launch("image/*")
                                },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = GlassBg,
                                    contentColor = TextPrimary
                                ),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Choose from Gallery", fontWeight = FontWeight.Bold)
                                }
                            }

                            TextButton(
                                onClick = { showScanOptions = false },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Cancel", color = TextSecondary)
                            }
                        }
                    },
                    containerColor = SurfaceDark,
                    shape = RoundedCornerShape(24.dp)
                )
            }

            // Scanning Progress Overlay
            if (isScanning) {
                Dialog(onDismissRequest = {}) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .border(1.dp, BorderColor, RoundedCornerShape(24.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CircularProgressIndicator(
                                color = CyanSecondary,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "Analyzing Receipt...",
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "ML Kit is processing the image to extract merchant, total amount, and purchase date.",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Scan results confirm/review dialog
            if (showScanResultDialog && scannedDetails != null) {
                val details = scannedDetails!!
                AlertDialog(
                    onDismissRequest = { showScanResultDialog = false },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.TaskAlt,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Extraction Success!",
                                color = TextPrimary,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "We've successfully extracted the following details from your receipt:",
                                color = TextSecondary,
                                fontSize = 13.sp
                            )

                            // Extracted Merchant Card
                            Card(
                                colors = CardDefaults.cardColors(containerColor = BackgroundDark),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, BorderColor.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Storefront, contentDescription = null, tint = CyanSecondary, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("MERCHANT / TITLE", fontSize = 9.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                                        Text(details.merchant ?: "Not Detected", color = if (details.merchant != null) TextPrimary else TextMuted, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Extracted Amount Card
                            Card(
                                colors = CardDefaults.cardColors(containerColor = BackgroundDark),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, BorderColor.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Payments, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("TOTAL AMOUNT", fontSize = 9.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                                        Text(
                                            if (details.amount != null) "₹${String.format("%,.2f", details.amount)}" else "Not Detected",
                                            color = if (details.amount != null) EmeraldPrimary else TextMuted,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Extracted Date Card
                            Card(
                                colors = CardDefaults.cardColors(containerColor = BackgroundDark),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, BorderColor.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CalendarToday, contentDescription = null, tint = IndigoTertiary, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("TRANSACTION DATE", fontSize = 9.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                                        val dateStr = details.date?.let { SimpleDateFormat("dd MMMM, yyyy", Locale.getDefault()).format(Date(it)) } ?: "Not Detected"
                                        Text(dateStr, color = if (details.date != null) TextPrimary else TextMuted, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                details.merchant?.let { title = it }
                                details.amount?.let { amountStr = it.toString() }
                                details.date?.let { date = it }
                                showScanResultDialog = false
                                Toast.makeText(context, "Details applied successfully!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanSecondary, contentColor = Color.Black),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Apply Details", fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showScanResultDialog = false }) {
                            Text("Discard", color = AlertRed)
                        }
                    },
                    containerColor = SurfaceDark,
                    shape = RoundedCornerShape(24.dp)
                )
            }

            // Amount Input Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderColor, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("AMOUNT (INR)", fontSize = 11.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("₹", fontSize = 36.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        BasicTextField(
                            value = amountStr,
                            onValueChange = { amountStr = it },
                            textStyle = LocalTextStyle.current.copy(
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tx_amount_input")
                        )
                    }
                }
            }

            // Reusable M3 Date Picker integration
            if (showDatePicker) {
                ReusableDatePicker(
                    initialDateMillis = date,
                    onDateSelected = { selectedDate ->
                        date = selectedDate
                    },
                    onDismiss = { showDatePicker = false }
                )
            }

            // Date Selection Card/Row
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
                    .border(1.dp, BorderColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = "Select Date",
                            tint = CyanSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "TRANSACTION DATE",
                                color = TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            val sdf = SimpleDateFormat("dd MMMM, yyyy", Locale.getDefault())
                            Text(
                                text = sdf.format(Date(date)),
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Change Date",
                        tint = CyanSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Core Details Form
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title / Transaction Description", color = TextSecondary) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_title_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanSecondary,
                    unfocusedBorderColor = BorderColor,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            // Category select row
            var catExpanded by remember { mutableStateOf(false) }
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { catExpanded = true },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, BorderColor),
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceDark)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Category: $category", color = TextPrimary, fontSize = 15.sp)
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = TextSecondary)
                    }
                }
                DropdownMenu(
                    expanded = catExpanded,
                    onDismissRequest = { catExpanded = false },
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .background(SurfaceDark)
                ) {
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat, color = TextPrimary) },
                            onClick = {
                                category = cat
                                catExpanded = false
                            }
                        )
                    }
                }
            }

            // Payment mode selection row
            Text("PAYMENT MODE", fontSize = 11.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("CASH", "CARD", "UPI", "NET_BANKING").forEach { mode ->
                    val isSelected = paymentMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) CyanSecondary.copy(alpha = 0.2f) else SurfaceDark)
                            .border(1.dp, if (isSelected) CyanSecondary else BorderColor, RoundedCornerShape(8.dp))
                            .clickable { paymentMode = mode }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(mode.replace("_", " "), fontSize = 10.sp, color = if (isSelected) TextPrimary else TextSecondary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Merchant / Payee & Location
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text("Merchant / Payee", color = TextSecondary) },
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanSecondary,
                        unfocusedBorderColor = BorderColor,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location", color = TextSecondary) },
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanSecondary,
                        unfocusedBorderColor = BorderColor,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }

            // Tags, Recurrence & Priority
            OutlinedTextField(
                value = tags,
                onValueChange = { tags = it },
                label = { Text("Tags (comma separated, e.g. work, travel)", color = TextSecondary) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanSecondary,
                    unfocusedBorderColor = BorderColor,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Priority dropdown
                var priorityExpanded by remember { mutableStateOf(false) }
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { priorityExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, BorderColor),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceDark)
                    ) {
                        Text("Priority: $priority", color = TextPrimary, fontSize = 12.sp)
                    }
                    DropdownMenu(
                        expanded = priorityExpanded,
                        onDismissRequest = { priorityExpanded = false },
                        modifier = Modifier.background(SurfaceDark)
                    ) {
                        listOf("LOW", "MEDIUM", "HIGH").forEach { p ->
                            DropdownMenuItem(
                                text = { Text(p, color = TextPrimary) },
                                onClick = {
                                    priority = p
                                    priorityExpanded = false
                                }
                            )
                        }
                    }
                }

                // Recurrence dropdown
                var recurExpanded by remember { mutableStateOf(false) }
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { recurExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, BorderColor),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceDark)
                    ) {
                        Text("Repeat: $recurrence", color = TextPrimary, fontSize = 12.sp)
                    }
                    DropdownMenu(
                        expanded = recurExpanded,
                        onDismissRequest = { recurExpanded = false },
                        modifier = Modifier.background(SurfaceDark)
                    ) {
                        listOf("NONE", "WEEKLY", "MONTHLY", "YEARLY").forEach { r ->
                            DropdownMenuItem(
                                text = { Text(r, color = TextPrimary) },
                                onClick = {
                                    recurrence = r
                                    recurExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // Notes input
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Add Notes...", color = TextSecondary) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanSecondary,
                    unfocusedBorderColor = BorderColor,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            // Scan Receipt Section (Mock)
            var scanStatus by remember { mutableStateOf("No Receipt Attached") }
            var isScanning by remember { mutableStateOf(false) }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderColor, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = CyanSecondary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("RECEIPT SCANNER (DRIVE INTEGRATED)", fontSize = 11.sp, color = CyanSecondary, fontWeight = FontWeight.Bold)
                            Text(scanStatus, fontSize = 12.sp, color = TextSecondary)
                        }
                    }

                    if (isScanning) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = CyanSecondary, strokeWidth = 2.dp)
                    } else {
                        Button(
                            onClick = {
                                isScanning = true
                                Toast.makeText(context, "Scanning & uploading receipt to Google Drive...", Toast.LENGTH_SHORT).show()
                                scanStatus = "Uploading receipt..."
                                // Trigger mock upload
                                val dummyBytes = "DummyReceiptBytes".toByteArray()
                                coroutineScope.launch {
                                    val url = viewModel.googleWorkspaceManager.uploadReceiptToDrive("receipt_july.jpg", dummyBytes)
                                    scanStatus = "receipt_july.jpg uploaded"
                                    isScanning = false
                                    Toast.makeText(context, "Uploaded to Drive! URL set.", Toast.LENGTH_LONG).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanSecondary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Scan", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Save Transaction Button
            Button(
                onClick = {
                    val amount = amountStr.toDoubleOrNull() ?: 0.0
                    if (title.isNotEmpty() && amount > 0.0) {
                        if (transactionId != null && existingTransaction != null) {
                            viewModel.updateTransaction(
                                existingTransaction.copy(
                                    title = title,
                                    amount = amount,
                                    type = type,
                                    category = category,
                                    date = date,
                                    note = note,
                                    paymentMode = paymentMode,
                                    merchant = merchant,
                                    recurrence = recurrence,
                                    isEmi = category.equals("EMI", ignoreCase = true)
                                )
                            )
                            Toast.makeText(context, "Transaction updated successfully", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.addTransaction(
                                title = title,
                                amount = amount,
                                type = type,
                                category = category,
                                note = note,
                                paymentMode = paymentMode,
                                merchant = merchant,
                                recurrence = recurrence,
                                isEmi = category.equals("EMI", ignoreCase = true),
                                date = date
                            )
                            Toast.makeText(context, "Transaction recorded successfully", Toast.LENGTH_SHORT).show()
                        }
                        // Trigger sheets sync automatically on add/edit
                        viewModel.triggerSheetsSync()
                        onNavigateBack()
                    } else {
                        Toast.makeText(context, "Please enter title and valid amount", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .testTag("save_tx_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text(if (transactionId == null) "RECORD TRANSACTION" else "UPDATE TRANSACTION", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

/**
 * Loads an image from URI, initializes ML Kit Text Recognition,
 * processes it and sends the parsed details to onScanningFinished.
 */
private fun processReceiptImage(
    context: android.content.Context,
    uri: Uri,
    onScanningStarted: () -> Unit,
    onScanningFinished: (ScannedReceiptDetails?) -> Unit
) {
    onScanningStarted()
    try {
        val image = InputImage.fromFilePath(context, uri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                val details = ReceiptParser.parse(visionText.text)
                onScanningFinished(details)
            }
            .addOnFailureListener { e ->
                Log.e("AddTransactionScreen", "Error recognizing text", e)
                onScanningFinished(null)
            }
    } catch (e: Exception) {
        Log.e("AddTransactionScreen", "Error loading image", e)
        onScanningFinished(null)
    }
}
