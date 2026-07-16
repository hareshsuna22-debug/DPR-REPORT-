package com.example.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.*
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

sealed class TabItem(val route: String, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Dashboard : TabItem("dashboard", "Dashboard", Icons.Default.Dashboard)
    object FullEntry : TabItem("full_entry", "Full Entry", Icons.Default.Edit)
    object DailyDpr : TabItem("daily_dpr", "Daily DPR", Icons.Default.List)
    object Machines : TabItem("machines", "Machines", Icons.Default.PrecisionManufacturing)
    object Breakdowns : TabItem("breakdowns", "Breakdowns", Icons.Default.Construction)
    object Reports : TabItem("reports", "Reports", Icons.Default.Assessment)
    object Backup : TabItem("backup", "Backup", Icons.Default.Backup)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DprAppScreen(viewModel: DprViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf<TabItem>(TabItem.Dashboard) }

    // --- State values from ViewModel ---
    val machines by viewModel.machines.collectAsState()
    val dprEntries by viewModel.dprEntries.collectAsState()
    val breakdowns by viewModel.breakdowns.collectAsState()
    val meta by viewModel.meta.collectAsState()

    val companyName = meta.find { it.key == "company_name" }?.value ?: "SBD INFRA-TECH PVT. LTD."
    val siteName = meta.find { it.key == "site_name" }?.value ?: "NH-58 Highway Project"

    // --- Dialog/Sheet States ---
    var showMachineDialog by remember { mutableStateOf(false) }
    var selectedMachineToEdit by remember { mutableStateOf<MachineEntity?>(null) }

    var showEntryDialog by remember { mutableStateOf(false) }
    var selectedEntryToEdit by remember { mutableStateOf<DprEntryEntity?>(null) }

    var showBreakdownDialog by remember { mutableStateOf(false) }
    var selectedBreakdownToEdit by remember { mutableStateOf<BreakdownEntity?>(null) }

    var showAiResultDialog by remember { mutableStateOf(false) }
    var aiDialogTitle by remember { mutableStateOf("AI Operations Analysis") }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = IndustrialBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "🏗 Machinery DPR Tracker",
                            color = IndustrialAmber,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            fontFamily = FontFamily.SansSerif
                        )
                        Text(
                            text = "Daily Progress Report Tracker",
                            color = IndustrialMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.clearAiState()
                            aiDialogTitle = "AI Fleet Assistant"
                            viewModel.runAiExecutiveSummary(viewModel.todayDateString)
                            showAiResultDialog = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Assistant",
                            tint = IndustrialAmber
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = IndustrialPanel,
                    titleContentColor = Color.White
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = IndustrialPanel,
                tonalElevation = 8.dp
            ) {
                val tabs = listOf(
                    TabItem.Dashboard,
                    TabItem.FullEntry,
                    TabItem.DailyDpr,
                    TabItem.Machines,
                    TabItem.Breakdowns,
                    TabItem.Reports,
                    TabItem.Backup
                )
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = activeTab.route == tab.route,
                        onClick = { activeTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = { Text(tab.title, fontSize = 9.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            selectedTextColor = IndustrialAmber,
                            indicatorColor = IndustrialNavy,
                            unselectedIconColor = IndustrialMuted,
                            unselectedTextColor = IndustrialMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (activeTab) {
                TabItem.Dashboard -> DashboardScreen(
                    viewModel = viewModel,
                    machines = machines,
                    dprEntries = dprEntries,
                    breakdowns = breakdowns,
                    onViewDprTab = { activeTab = TabItem.DailyDpr },
                    onOpenAiSummary = { title, date ->
                        viewModel.clearAiState()
                        aiDialogTitle = title
                        viewModel.runAiExecutiveSummary(date)
                        showAiResultDialog = true
                    }
                )
                TabItem.FullEntry -> FullEntryScreen(
                    viewModel = viewModel,
                    machines = machines,
                    dprEntries = dprEntries,
                    breakdowns = breakdowns
                )
                TabItem.DailyDpr -> DailyDprScreen(
                    viewModel = viewModel,
                    machines = machines,
                    dprEntries = dprEntries,
                    companyName = companyName,
                    siteName = siteName,
                    onEditEntry = { entry ->
                        selectedEntryToEdit = entry
                        showEntryDialog = true
                    }
                )
                TabItem.Machines -> MachinesScreen(
                    viewModel = viewModel,
                    machines = machines,
                    onAddMachine = {
                        selectedMachineToEdit = null
                        showMachineDialog = true
                    },
                    onEditMachine = { machine ->
                        selectedMachineToEdit = machine
                        showMachineDialog = true
                    }
                )
                TabItem.Breakdowns -> BreakdownsScreen(
                    viewModel = viewModel,
                    breakdowns = breakdowns,
                    machines = machines,
                    onAddBreakdown = {
                        selectedBreakdownToEdit = null
                        showBreakdownDialog = true
                    },
                    onEditBreakdown = { bd ->
                        selectedBreakdownToEdit = bd
                        showBreakdownDialog = true
                    },
                    onRunDiagnostics = { bd ->
                        viewModel.clearAiState()
                        aiDialogTitle = "AI Diagnostics: ${bd.machineName}"
                        viewModel.runAiBreakdownDiagnostic(bd.machineName, bd.issue)
                        showAiResultDialog = true
                    }
                )
                TabItem.Reports -> ReportsScreen(
                    viewModel = viewModel,
                    machines = machines,
                    dprEntries = dprEntries,
                    breakdowns = breakdowns,
                    companyName = companyName,
                    siteName = siteName
                )
                TabItem.Backup -> BackupScreen(
                    viewModel = viewModel,
                    machines = machines,
                    dprEntries = dprEntries,
                    breakdowns = breakdowns
                )
            }
        }
    }

    // --- DIALOG IMPLEMENTATIONS ---

    if (showMachineDialog) {
        MachineEditDialog(
            machine = selectedMachineToEdit,
            onDismiss = { showMachineDialog = false },
            onSave = { machine ->
                viewModel.saveMachine(machine)
                showMachineDialog = false
            }
        )
    }

    if (showEntryDialog) {
        EntryEditDialog(
            entry = selectedEntryToEdit,
            machines = machines,
            onDismiss = { showEntryDialog = false },
            onSave = { entry ->
                viewModel.saveDprEntry(entry)
                showEntryDialog = false
            }
        )
    }

    if (showBreakdownDialog) {
        BreakdownEditDialog(
            breakdown = selectedBreakdownToEdit,
            machines = machines,
            onDismiss = { showBreakdownDialog = false },
            onSave = { bd ->
                viewModel.saveBreakdown(bd)
                showBreakdownDialog = false
            }
        )
    }

    if (showAiResultDialog) {
        val aiLoading by viewModel.aiLoading.collectAsState()
        val aiResultText by viewModel.aiResultText.collectAsState()
        val aiError by viewModel.aiError.collectAsState()

        Dialog(onDismissRequest = { showAiResultDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = IndustrialPanel),
                border = BorderStroke(1.dp, IndustrialLine)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(IndustrialNavy2)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI",
                            tint = IndustrialAmber,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = aiDialogTitle,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Content
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (aiLoading) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = IndustrialAmber)
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "AI thinking... site data analyze ho raha hai...",
                                    color = IndustrialMuted,
                                    fontSize = 12.sp
                                )
                            }
                        } else if (aiError.isNotEmpty()) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Error",
                                    tint = IndustrialRed,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = aiError,
                                    color = IndustrialRed,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                item {
                                    Text(
                                        text = aiResultText,
                                        color = IndustrialText,
                                        fontSize = 14.sp,
                                        lineHeight = 22.sp
                                    )
                                }
                            }
                        }
                    }

                    // Footer Actions
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(BorderStroke(1.dp, IndustrialLine))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Button(
                            onClick = {
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, aiResultText)
                                    type = "text/plain"
                                }
                                val shareIntent = Intent.createChooser(sendIntent, "Share AI Summary")
                                context.startActivity(shareIntent)
                            },
                            enabled = aiResultText.isNotEmpty() && !aiLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = IndustrialNavy),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share", fontSize = 12.sp)
                        }

                        TextButton(
                            onClick = { showAiResultDialog = false },
                            colors = ButtonDefaults.textButtonColors(contentColor = IndustrialAmber)
                        ) {
                            Text("Close", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// --- SCREEN 1: DASHBOARD SCREEN ---

@Composable
fun DashboardScreen(
    viewModel: DprViewModel,
    machines: List<MachineEntity>,
    dprEntries: List<DprEntryEntity>,
    breakdowns: List<BreakdownEntity>,
    onViewDprTab: () -> Unit,
    onOpenAiSummary: (String, String) -> Unit
) {
    val date = viewModel.todayDateString
    val todayEntries = dprEntries.filter { it.date == date }
    val filledCount = todayEntries.filter { it.status.isNotEmpty() }.size
    val totalKm = todayEntries.sumOf { it.totalKm }
    val totalDiesel = todayEntries.sumOf { it.diesel }
    val totalTrips = todayEntries.sumOf { it.trips }
    val openBd = breakdowns.filter { it.status != "Resolved" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        item {
            // Hero card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = IndustrialPanel2),
                border = BorderStroke(1.dp, IndustrialAmber)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "OPERATIONS OVERVIEW",
                            color = IndustrialAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(IndustrialAmberDim)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "TODAY",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = formatDateString(date),
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Button(
                            onClick = onViewDprTab,
                            colors = ButtonDefaults.buttonColors(containerColor = IndustrialNavy),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Icon(Icons.Default.List, contentDescription = "DPR")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("View DPR", fontSize = 12.sp)
                        }

                        Button(
                            onClick = { onOpenAiSummary("AI Daily Summary — ${formatDateString(date)}", date) },
                            colors = ButtonDefaults.buttonColors(containerColor = IndustrialAmber),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "AI", tint = Color.Black)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Generate AI Report", color = Color.Black, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Stats Grid
        item {
            Text(
                text = "📊 QUICK METRICS",
                color = IndustrialAmber,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            val stats = listOf(
                StatItem("Total Fleet", "${machines.size}", "Machines"),
                StatItem("Filled Today", "$filledCount", "Entries"),
                StatItem("Pending Today", "${machines.size - filledCount}", "Entries"),
                StatItem("Fuel Intake", "${totalDiesel.toInt()} L", "Diesel"),
                StatItem("Performance", "${totalKm.toInt()}", "Hrs/KM"),
                StatItem("Trips Done", "${totalTrips.toInt()}", "Trips"),
                StatItem("Critical Issues", "${openBd.size}", "Breakdowns")
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (i in stats.indices step 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(stats[i], modifier = Modifier.weight(1f))
                        if (i + 1 < stats.size) {
                            StatCard(stats[i + 1], modifier = Modifier.weight(1f))
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Pending / No status list
        item {
            Text(
                text = "⏳ PENDING STATUS LIST",
                color = IndustrialAmber,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        val pendingMachines = machines.filter { m ->
            todayEntries.find { it.machineId == m.id && it.shift == "day" }?.status.isNullOrEmpty()
        }

        if (pendingMachines.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = IndustrialGreenBg),
                    border = BorderStroke(1.dp, IndustrialGreen)
                ) {
                    Text(
                        text = "🎉 Sab entries completed ho chuki hain!",
                        color = IndustrialGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(pendingMachines) { m ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = IndustrialPanel),
                    border = BorderStroke(1.dp, IndustrialLine)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(m.type, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                if (m.regd.isNotEmpty()) m.regd else "RegNo: —",
                                color = IndustrialMuted,
                                fontSize = 11.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(IndustrialRedBg)
                                .border(1.dp, IndustrialRed, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Pending", color = IndustrialRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(8.dp)) }
        }

        // Open breakdowns list
        item {
            Text(
                text = "🛠 OPEN BREAKDOWNS",
                color = IndustrialAmber,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        if (openBd.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = IndustrialGreenBg),
                    border = BorderStroke(1.dp, IndustrialGreen)
                ) {
                    Text(
                        text = "✅ Koi open breakdowns nahi hai currently.",
                        color = IndustrialGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(openBd) { b ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = IndustrialPanel),
                    border = BorderStroke(1.dp, IndustrialLine)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(b.machineName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(IndustrialRedBg)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(b.status, color = IndustrialRed, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(b.issue, color = IndustrialText, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Downtime: ${b.downtime} hours", color = IndustrialMuted, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

data class StatItem(val title: String, val value: String, val unit: String)

@Composable
fun StatCard(stat: StatItem, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = IndustrialPanel),
        border = BorderStroke(1.dp, IndustrialLine)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stat.value, color = IndustrialAmber, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "${stat.title} (${stat.unit})",
                color = IndustrialMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

// --- SCREEN 2: FULL ENTRY SCREEN (SINGLE ROW SPREADSHEET CONCEPT) ---

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullEntryScreen(
    viewModel: DprViewModel,
    machines: List<MachineEntity>,
    dprEntries: List<DprEntryEntity>,
    breakdowns: List<BreakdownEntity>
) {
    val date by viewModel.bulkDate.collectAsState()
    val search by viewModel.bulkSearch.collectAsState()
    val catFilter by viewModel.bulkCatFilter.collectAsState()
    val pendingFilterOn by viewModel.bulkPendingFilterOn.collectAsState()

    val context = LocalContext.current
    var expandedRowId by remember { mutableStateOf<String?>(null) }

    val scanLoading by viewModel.scanLoading.collectAsState()
    val scanError by viewModel.scanError.collectAsState()
    val scannedResults by viewModel.scannedResults.collectAsState()

    val scannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, it)
                    ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, it)
                }
                viewModel.scanDprPhoto(bitmap)
            } catch (e: Exception) {
                Toast.makeText(context, "Error reading image: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Filtered machines
    val filteredMachines = machines.filter { m ->
        val catMatch = catFilter == "all" || m.category == catFilter
        val searchMatch = search.isEmpty() ||
                m.type.contains(search, ignoreCase = true) ||
                m.regd.contains(search, ignoreCase = true) ||
                m.category.contains(search, ignoreCase = true)

        val entry = dprEntries.find { it.date == date && it.machineId == m.id && it.shift == "day" }
        val pendingMatch = !pendingFilterOn || entry == null || entry.status.isEmpty()

        catMatch && searchMatch && pendingMatch
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Date & Control Section
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = IndustrialPanel,
            border = BorderStroke(1.dp, IndustrialLine)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.shiftBulkDate(-1) }) {
                        Icon(Icons.Default.ArrowBackIos, contentDescription = "Prev", tint = Color.White)
                    }
                    Text(
                        text = formatDateString(date),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    IconButton(onClick = { viewModel.shiftBulkDate(1) }) {
                        Icon(Icons.Default.ArrowForwardIos, contentDescription = "Next", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextField(
                        value = search,
                        onValueChange = { viewModel.setBulkSearch(it) },
                        placeholder = { Text("Search machinery...", fontSize = 12.sp, color = IndustrialMuted) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = IndustrialBg,
                            unfocusedContainerColor = IndustrialBg,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedIndicatorColor = IndustrialAmber,
                            unfocusedIndicatorColor = IndustrialLine
                        ),
                        shape = RoundedCornerShape(8.dp),
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = IndustrialMuted) }
                    )

                    // Pending Toggle button
                    Button(
                        onClick = { viewModel.toggleBulkPendingFilter() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (pendingFilterOn) IndustrialAmber else IndustrialPanel2
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text(
                            text = if (pendingFilterOn) "Pending Only" else "All Machines",
                            color = if (pendingFilterOn) Color.Black else Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.copyYesterdayCloseReadings() },
                        colors = ButtonDefaults.buttonColors(containerColor = IndustrialNavy),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.weight(1.1f)
                    ) {
                        Text("Copy Yesterday", fontSize = 11.sp)
                    }

                    Button(
                        onClick = { scannerLauncher.launch("image/*") },
                        colors = ButtonDefaults.buttonColors(containerColor = IndustrialAmber),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = "Scan DPR Photo",
                            tint = Color.Black,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Scan DPR Photo", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    // Reset button for filter
                    TextButton(
                        onClick = {
                            viewModel.setBulkSearch("")
                            viewModel.setBulkCatFilter("all")
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = IndustrialAmber),
                        modifier = Modifier.weight(0.7f)
                    ) {
                        Text("Reset", fontSize = 11.sp)
                    }
                }

                // --- Scanning Overlays & Dialogs ---
                if (scanLoading) {
                    Dialog(onDismissRequest = {}) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = IndustrialPanel),
                            border = BorderStroke(1.dp, IndustrialAmber),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = IndustrialAmber)
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Analyzing Handwriting Photo...",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Gemini is digitizing the handwritten progress sheet and mapping entries to fleet machines. Please wait...",
                                    color = IndustrialMuted,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                if (scanError.isNotEmpty()) {
                    AlertDialog(
                        onDismissRequest = { viewModel.clearScannedResults() },
                        title = { Text("Scanner Result", color = Color.White) },
                        text = { Text(scanError, color = Color.White) },
                        containerColor = IndustrialPanel,
                        confirmButton = {
                            Button(
                                onClick = { viewModel.clearScannedResults() },
                                colors = ButtonDefaults.buttonColors(containerColor = IndustrialAmber)
                            ) {
                                Text("OK", color = Color.Black)
                            }
                        }
                    )
                }

                if (scannedResults.isNotEmpty()) {
                    ScannedResultsConfirmDialog(
                        results = scannedResults,
                        date = date,
                        onDismiss = { viewModel.clearScannedResults() },
                        onConfirm = { confirmedList ->
                            viewModel.applyScannedResults(date, "day", confirmedList)
                            Toast.makeText(context, "DPR Entries Auto-filled successfully!", Toast.LENGTH_LONG).show()
                        }
                    )
                }
            }
        }

        // Fleet List
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            items(filteredMachines, key = { it.id }) { machine ->
                val dayEntry = dprEntries.find { it.date == date && it.machineId == machine.id && it.shift == "day" }
                val nightEntry = dprEntries.find { it.date == date && it.machineId == machine.id && it.shift == "night" }
                val isExpanded = expandedRowId == machine.id

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(IndustrialPanel)
                        .border(
                            BorderStroke(
                                if (isExpanded) 1.5.dp else 1.dp,
                                if (isExpanded) IndustrialAmber else IndustrialLine
                            ),
                            RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            expandedRowId = if (isExpanded) null else machine.id
                        }
                        .padding(14.dp)
                ) {
                    // Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = machine.type,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                val hasBd = breakdowns.any { it.machineId == machine.id && it.status != "Resolved" }
                                if (hasBd) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.Build,
                                        contentDescription = "Active Breakdown",
                                        tint = IndustrialRed,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${machine.category} • ${if (machine.regd.isNotEmpty()) machine.regd else "Reg: —"}",
                                color = IndustrialMuted,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        // Badge showing fill status
                        val filled = dayEntry != null && dayEntry.status.isNotEmpty()
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (filled) IndustrialGreenBg else IndustrialRedBg)
                                .border(
                                    1.dp,
                                    if (filled) IndustrialGreen else IndustrialRed,
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (filled) "Saved" else "Pending",
                                color = if (filled) IndustrialGreen else IndustrialRed,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Expanded detail edit block
                    if (isExpanded) {
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = IndustrialLine, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "☀️ DAY SHIFT ENTRY",
                            color = IndustrialAmber,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        // Editable parameters
                        var driver by remember { mutableStateOf(dayEntry?.driverName ?: machine.driverName) }
                        var mobile by remember { mutableStateOf(dayEntry?.driverMobile ?: machine.driverMobile) }
                        var startKm by remember { mutableStateOf(dayEntry?.startKm?.toString() ?: "0.0") }
                        var closeKm by remember { mutableStateOf(dayEntry?.closeKm?.toString() ?: "0.0") }
                        var diesel by remember { mutableStateOf(dayEntry?.diesel?.toString() ?: "0.0") }
                        var trips by remember { mutableStateOf(dayEntry?.trips?.toString() ?: "0.0") }
                        var status by remember { mutableStateOf(dayEntry?.status ?: "") }
                        var remark by remember { mutableStateOf(dayEntry?.workDesc ?: "") }

                        val totalKmCalculated = (closeKm.toDoubleOrNull() ?: 0.0) - (startKm.toDoubleOrNull() ?: 0.0)
                        val finalTotal = if (totalKmCalculated > 0) totalKmCalculated else 0.0
                        val dVal = diesel.toDoubleOrNull() ?: 0.0
                        val mileageCalculated = if (dVal > 0) finalTotal / dVal else 0.0

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextField(
                                    value = driver,
                                    onValueChange = { driver = it },
                                    label = { Text("Driver Name", fontSize = 11.sp) },
                                    modifier = Modifier.weight(1f),
                                    colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                )
                                TextField(
                                    value = mobile,
                                    onValueChange = { mobile = it },
                                    label = { Text("Mobile No", fontSize = 11.sp) },
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextField(
                                    value = startKm,
                                    onValueChange = { startKm = it },
                                    label = { Text("Start Reading", fontSize = 11.sp) },
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                )
                                TextField(
                                    value = closeKm,
                                    onValueChange = { closeKm = it },
                                    label = { Text("Close Reading", fontSize = 11.sp) },
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Total Hrs/KM: ${String.format("%.2f", finalTotal)}",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Mileage: ${if (mileageCalculated > 0) String.format("%.2f", mileageCalculated) else "—"}",
                                    color = IndustrialAmber,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextField(
                                    value = diesel,
                                    onValueChange = { diesel = it },
                                    label = { Text("Diesel (Ltr)", fontSize = 11.sp) },
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                )
                                TextField(
                                    value = trips,
                                    onValueChange = { trips = it },
                                    label = { Text("Trips Count", fontSize = 11.sp) },
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                )
                            }

                            // Status selectors row
                            Text("STATUS TYPE:", color = IndustrialMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val statusOptions = listOf("Working", "Idle", "Breakdown", "Off")
                                statusOptions.forEach { opt ->
                                    val isSelected = status == opt
                                    val bg = if (isSelected) {
                                        when (opt) {
                                            "Working" -> IndustrialGreenBg
                                            "Idle" -> IndustrialAmberDim
                                            "Breakdown" -> IndustrialRedBg
                                            else -> IndustrialPanel2
                                        }
                                    } else IndustrialBg

                                    val borderCol = if (isSelected) {
                                        when (opt) {
                                            "Working" -> IndustrialGreen
                                            "Idle" -> IndustrialAmber
                                            "Breakdown" -> IndustrialRed
                                            else -> IndustrialLine
                                        }
                                    } else IndustrialLine

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(bg)
                                            .border(1.dp, borderCol, RoundedCornerShape(6.dp))
                                            .clickable { status = opt }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = opt,
                                            color = if (isSelected) Color.White else IndustrialMuted,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Remarks with AI Auto-remark trigger
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                TextField(
                                    value = remark,
                                    onValueChange = { remark = it },
                                    label = { Text("Remark / Work Description", fontSize = 11.sp) },
                                    modifier = Modifier.weight(1f),
                                    colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(IndustrialNavy)
                                        .clickable {
                                            if (status.isEmpty()) {
                                                Toast.makeText(context, "Please select status first for AI Auto-Remarks", Toast.LENGTH_SHORT).show()
                                                return@clickable
                                            }
                                            viewModel.generateAiRemark(
                                                category = machine.category,
                                                type = machine.type,
                                                status = status,
                                                runTime = finalTotal,
                                                diesel = dVal
                                            ) { generated ->
                                                remark = generated
                                            }
                                        }
                                        .padding(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "AI Remarks",
                                        tint = IndustrialAmber,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            // Day Save Button
                            Button(
                                onClick = {
                                    val entry = DprEntryEntity(
                                        id = dayEntry?.id ?: UUID.randomUUID().toString(),
                                        date = date,
                                        machineId = machine.id,
                                        shift = "day",
                                        category = machine.category,
                                        machineType = machine.type,
                                        regd = machine.regd,
                                        agency = machine.agency,
                                        driverName = driver,
                                        driverMobile = mobile,
                                        startKm = startKm.toDoubleOrNull() ?: 0.0,
                                        closeKm = closeKm.toDoubleOrNull() ?: 0.0,
                                        totalKm = finalTotal,
                                        diesel = dVal,
                                        mileage = mileageCalculated,
                                        trips = trips.toDoubleOrNull() ?: 0.0,
                                        workDesc = remark,
                                        status = status
                                    )
                                    viewModel.saveDprEntry(entry)
                                    Toast.makeText(context, "☀️ Day Shift Entry Saved", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = IndustrialGreen),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Save, contentDescription = "Save")
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Day Entry", fontWeight = FontWeight.Bold)
                            }
                        }

                        // NIGHT SHIFT TOGGLE / ENTRY IF ACTIVE
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = IndustrialLine, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(16.dp))

                        var showNightSection by remember { mutableStateOf(nightEntry != null) }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🌙 NIGHT SHIFT ENTRY",
                                color = IndustrialAmber,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Switch(
                                checked = showNightSection,
                                onCheckedChange = {
                                    showNightSection = it
                                    if (!it && nightEntry != null) {
                                        viewModel.deleteDprEntry(nightEntry.id)
                                    }
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = IndustrialAmber, checkedTrackColor = IndustrialNavy)
                            )
                        }

                        if (showNightSection) {
                            Spacer(modifier = Modifier.height(10.dp))
                            var nDriver by remember { mutableStateOf(nightEntry?.driverName ?: machine.driverName) }
                            var nMobile by remember { mutableStateOf(nightEntry?.driverMobile ?: machine.driverMobile) }
                            var nStartKm by remember { mutableStateOf(nightEntry?.startKm?.toString() ?: closeKm) }
                            var nCloseKm by remember { mutableStateOf(nightEntry?.closeKm?.toString() ?: "0.0") }
                            var nDiesel by remember { mutableStateOf(nightEntry?.diesel?.toString() ?: "0.0") }
                            var nTrips by remember { mutableStateOf(nightEntry?.trips?.toString() ?: "0.0") }
                            var nStatus by remember { mutableStateOf(nightEntry?.status ?: "") }
                            var nRemark by remember { mutableStateOf(nightEntry?.workDesc ?: "") }

                            val nTotalKmCalculated = (nCloseKm.toDoubleOrNull() ?: 0.0) - (nStartKm.toDoubleOrNull() ?: 0.0)
                            val nFinalTotal = if (nTotalKmCalculated > 0) nTotalKmCalculated else 0.0
                            val ndVal = nDiesel.toDoubleOrNull() ?: 0.0
                            val nMileageCalculated = if (ndVal > 0) nFinalTotal / ndVal else 0.0

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextField(
                                        value = nDriver,
                                        onValueChange = { nDriver = it },
                                        label = { Text("Night Driver Name", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f),
                                        colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                    )
                                    TextField(
                                        value = nMobile,
                                        onValueChange = { nMobile = it },
                                        label = { Text("Mobile No", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextField(
                                        value = nStartKm,
                                        onValueChange = { nStartKm = it },
                                        label = { Text("Night Start Reading", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                    )
                                    TextField(
                                        value = nCloseKm,
                                        onValueChange = { nCloseKm = it },
                                        label = { Text("Night Close Reading", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Night Total Hrs/KM: ${String.format("%.2f", nFinalTotal)}",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Night Mileage: ${if (nMileageCalculated > 0) String.format("%.2f", nMileageCalculated) else "—"}",
                                        color = IndustrialAmber,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextField(
                                        value = nDiesel,
                                        onValueChange = { nDiesel = it },
                                        label = { Text("Diesel (Ltr)", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                    )
                                    TextField(
                                        value = nTrips,
                                        onValueChange = { nTrips = it },
                                        label = { Text("Trips Count", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                    )
                                }

                                // Status selectors row for night
                                Text("STATUS TYPE:", color = IndustrialMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val statusOptions = listOf("Working", "Idle", "Breakdown", "Off")
                                    statusOptions.forEach { opt ->
                                        val isSelected = nStatus == opt
                                        val bg = if (isSelected) {
                                            when (opt) {
                                                "Working" -> IndustrialGreenBg
                                                "Idle" -> IndustrialAmberDim
                                                "Breakdown" -> IndustrialRedBg
                                                else -> IndustrialPanel2
                                            }
                                        } else IndustrialBg

                                        val borderCol = if (isSelected) {
                                            when (opt) {
                                                "Working" -> IndustrialGreen
                                                "Idle" -> IndustrialAmber
                                                "Breakdown" -> IndustrialRed
                                                else -> IndustrialLine
                                            }
                                        } else IndustrialLine

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(bg)
                                                .border(1.dp, borderCol, RoundedCornerShape(6.dp))
                                                .clickable { nStatus = opt }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = opt,
                                                color = if (isSelected) Color.White else IndustrialMuted,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                // Remarks with AI Auto-remark trigger for night
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    TextField(
                                        value = nRemark,
                                        onValueChange = { nRemark = it },
                                        label = { Text("Remark / Work Description", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f),
                                        colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(IndustrialNavy)
                                            .clickable {
                                                if (nStatus.isEmpty()) {
                                                    Toast.makeText(context, "Please select status first for AI Auto-Remarks", Toast.LENGTH_SHORT).show()
                                                    return@clickable
                                                }
                                                viewModel.generateAiRemark(
                                                    category = machine.category,
                                                    type = machine.type,
                                                    status = nStatus,
                                                    runTime = nFinalTotal,
                                                    diesel = ndVal
                                                ) { generated ->
                                                    nRemark = generated
                                                }
                                            }
                                            .padding(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = "AI Remarks",
                                            tint = IndustrialAmber,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                // Night Save Button
                                Button(
                                    onClick = {
                                        val entry = DprEntryEntity(
                                            id = nightEntry?.id ?: UUID.randomUUID().toString(),
                                            date = date,
                                            machineId = machine.id,
                                            shift = "night",
                                            category = machine.category,
                                            machineType = machine.type,
                                            regd = machine.regd,
                                            agency = machine.agency,
                                            driverName = nDriver,
                                            driverMobile = nMobile,
                                            startKm = nStartKm.toDoubleOrNull() ?: 0.0,
                                            closeKm = nCloseKm.toDoubleOrNull() ?: 0.0,
                                            totalKm = nFinalTotal,
                                            diesel = ndVal,
                                            mileage = nMileageCalculated,
                                            trips = nTrips.toDoubleOrNull() ?: 0.0,
                                            workDesc = nRemark,
                                            status = nStatus
                                        )
                                        viewModel.saveDprEntry(entry)
                                        Toast.makeText(context, "🌙 Night Shift Entry Saved", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = IndustrialNavy),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = "Save")
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save Night Entry", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- SCREEN 3: DAILY DPR SCREEN ---

@Composable
fun DailyDprScreen(
    viewModel: DprViewModel,
    machines: List<MachineEntity>,
    dprEntries: List<DprEntryEntity>,
    companyName: String,
    siteName: String,
    onEditEntry: (DprEntryEntity?) -> Unit
) {
    val date by viewModel.dailyDate.collectAsState()
    val pendingFilterOn by viewModel.dailyPendingFilterOn.collectAsState()

    // Filtered entries for current date
    val dayEntries = dprEntries.filter { e ->
        e.date == date && (!pendingFilterOn || e.status.isEmpty())
    }

    // Grouping by Category
    val groupedEntries = dayEntries.groupBy { it.category }

    Column(modifier = Modifier.fillMaxSize()) {
        // Meta header
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = IndustrialPanel,
            border = BorderStroke(1.dp, IndustrialLine)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Meta inputs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextField(
                        value = companyName,
                        onValueChange = { viewModel.saveMetaValue("company_name", it) },
                        label = { Text("Company Name", fontSize = 11.sp) },
                        modifier = Modifier.weight(1.2f),
                        colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialBg, unfocusedContainerColor = IndustrialBg, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )

                    TextField(
                        value = siteName,
                        onValueChange = { viewModel.saveMetaValue("site_name", it) },
                        label = { Text("Site Project", fontSize = 11.sp) },
                        modifier = Modifier.weight(0.8f),
                        colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialBg, unfocusedContainerColor = IndustrialBg, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Date control
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.shiftDailyDate(-1) }) {
                        Icon(Icons.Default.ArrowBackIos, contentDescription = "Prev", tint = Color.White)
                    }
                    Text(
                        text = formatDateString(date),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    IconButton(onClick = { viewModel.shiftDailyDate(1) }) {
                        Icon(Icons.Default.ArrowForwardIos, contentDescription = "Next", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.toggleDailyPendingFilter() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (pendingFilterOn) IndustrialAmber else IndustrialPanel2
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (pendingFilterOn) "Pending Only" else "Show All Entries",
                            color = if (pendingFilterOn) Color.Black else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Add Entry
                    Button(
                        onClick = { onEditEntry(null) },
                        colors = ButtonDefaults.buttonColors(containerColor = IndustrialAmber),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.Black)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Manual", color = Color.Black, fontSize = 12.sp)
                    }
                }
            }
        }

        // List
        if (dayEntries.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.List,
                        contentDescription = "Empty",
                        tint = IndustrialMuted,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Koi entries nahi hai is tareekh ke liye.\nFull Entry tab se update karein ya + Add Manual use karein.",
                        color = IndustrialMuted,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp)
            ) {
                groupedEntries.forEach { (category, entriesList) ->
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(IndustrialNavy2, RoundedCornerShape(4.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "$category (${entriesList.size} Nos)",
                                color = IndustrialAmber,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    items(entriesList) { entry ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            colors = CardDefaults.cardColors(containerColor = IndustrialPanel),
                            border = BorderStroke(1.dp, IndustrialLine)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = entry.machineType,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                            if (entry.shift == "night") {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(IndustrialNavy2)
                                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                                ) {
                                                    Text("🌙 Night", color = IndustrialAmber, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                        Text(
                                            text = "Reg: ${if (entry.regd.isNotEmpty()) entry.regd else "—"} • Agency: ${entry.agency}",
                                            color = IndustrialMuted,
                                            fontSize = 11.sp
                                        )
                                    }

                                    Row {
                                        IconButton(onClick = { onEditEntry(entry) }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = IndustrialAmber, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { viewModel.deleteDprEntry(entry.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = IndustrialRed, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider(color = IndustrialLine, thickness = 0.5.dp)
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                        Column {
                                            Text("KM/HRS", color = IndustrialMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            Text("${entry.totalKm}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Column {
                                            Text("DIESEL", color = IndustrialMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            Text("${entry.diesel} L", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Column {
                                            Text("MILEAGE", color = IndustrialMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            Text("${entry.mileage}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Column {
                                            Text("TRIPS", color = IndustrialMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            Text("${entry.trips}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    // Badge
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                when (entry.status) {
                                                    "Working" -> IndustrialGreenBg
                                                    "Idle" -> IndustrialAmberDim
                                                    "Breakdown" -> IndustrialRedBg
                                                    else -> IndustrialBg
                                                }
                                            )
                                            .border(
                                                1.dp,
                                                when (entry.status) {
                                                    "Working" -> IndustrialGreen
                                                    "Idle" -> IndustrialAmber
                                                    "Breakdown" -> IndustrialRed
                                                    else -> IndustrialLine
                                                },
                                                RoundedCornerShape(12.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (entry.status.isNotEmpty()) entry.status else "Pending",
                                            color = when (entry.status) {
                                                "Working" -> IndustrialGreen
                                                "Idle" -> IndustrialAmber
                                                "Breakdown" -> IndustrialRed
                                                else -> IndustrialMuted
                                            },
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                if (entry.workDesc.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Remark: ${entry.workDesc}",
                                        color = IndustrialText,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.SansSerif,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(IndustrialPanel2, RoundedCornerShape(4.dp))
                                            .padding(6.dp)
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(12.dp)) }
                }
            }
        }
    }
}

// --- SCREEN 4: MACHINES SCREEN (FLEET MASTER) ---

@Composable
fun MachinesScreen(
    viewModel: DprViewModel,
    machines: List<MachineEntity>,
    onAddMachine: () -> Unit,
    onEditMachine: (MachineEntity) -> Unit
) {
    val search by viewModel.machineSearch.collectAsState()
    val catFilter by viewModel.machineCatFilter.collectAsState()

    val filtered = machines.filter { m ->
        val catMatch = catFilter == "all" || m.category == catFilter
        val searchMatch = search.isEmpty() ||
                m.type.contains(search, ignoreCase = true) ||
                m.regd.contains(search, ignoreCase = true) ||
                m.driverName.contains(search, ignoreCase = true)

        catMatch && searchMatch
    }

    val grouped = filtered.groupBy { it.category }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = IndustrialPanel,
            border = BorderStroke(1.dp, IndustrialLine)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                TextField(
                    value = search,
                    onValueChange = { viewModel.setMachineSearch(it) },
                    placeholder = { Text("Search machine name, number, default driver...", fontSize = 12.sp, color = IndustrialMuted) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = IndustrialBg,
                        unfocusedContainerColor = IndustrialBg,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedIndicatorColor = IndustrialAmber,
                        unfocusedIndicatorColor = IndustrialLine
                    ),
                    shape = RoundedCornerShape(8.dp),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = IndustrialMuted) }
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Category filter dropdown selection
                    var dropdownExpanded by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.weight(1f)) {
                        Button(
                            onClick = { dropdownExpanded = true },
                            colors = ButtonDefaults.buttonColors(containerColor = IndustrialPanel2),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Category: ${catFilter.uppercase()}",
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                            modifier = Modifier.background(IndustrialPanel)
                        ) {
                            val list = listOf("all", "DUMPER", "EXCAVATOR", "LOADER", "WATER TANKER", "PAVER", "UTILITY VEHICLES", "GRADER & ROLLER", "BACKHOE LOADER", "PLANT", "DG SET", "OTHER")
                            list.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(opt, color = Color.White) },
                                    onClick = {
                                        viewModel.setMachineCatFilter(opt)
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onAddMachine,
                        colors = ButtonDefaults.buttonColors(containerColor = IndustrialAmber),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.Black)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Machine", color = Color.Black, fontSize = 11.sp)
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Koi machinery records nahi mile.\nCategory filter ya query badal kar dekhein.",
                    color = IndustrialMuted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp)
            ) {
                grouped.forEach { (cat, machinesList) ->
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(IndustrialNavy2, RoundedCornerShape(4.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "$cat (${machinesList.size} Nos)",
                                color = IndustrialAmber,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    items(machinesList) { machine ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            colors = CardDefaults.cardColors(containerColor = IndustrialPanel),
                            border = BorderStroke(1.dp, IndustrialLine)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = machine.type,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "Reg No: ${if (machine.regd.isNotEmpty()) machine.regd else "—"} • Agency: ${machine.agency}",
                                        color = IndustrialMuted,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )

                                    if (machine.driverName.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "👤 Driver: ${machine.driverName} ${if (machine.driverMobile.isNotEmpty()) "(${machine.driverMobile})" else ""}",
                                            color = IndustrialText,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                Row {
                                    IconButton(onClick = { onEditMachine(machine) }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = IndustrialAmber, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { viewModel.deleteMachine(machine.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = IndustrialRed, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(10.dp)) }
                }

                // Reset data block in footer
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 32.dp),
                        colors = CardDefaults.cardColors(containerColor = IndustrialRedBg),
                        border = BorderStroke(1.dp, IndustrialRed)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("DANGER ZONE", color = IndustrialRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Database se saara progress reports data, custom machines aur breakdowns clean karke original fleet list load karega.",
                                color = IndustrialMuted,
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { viewModel.resetAllData() },
                                colors = ButtonDefaults.buttonColors(containerColor = IndustrialRed),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text("Reset All Data", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- SCREEN 5: BREAKDOWNS SCREEN ---

@Composable
fun BreakdownsScreen(
    viewModel: DprViewModel,
    breakdowns: List<BreakdownEntity>,
    machines: List<MachineEntity>,
    onAddBreakdown: () -> Unit,
    onEditBreakdown: (BreakdownEntity) -> Unit,
    onRunDiagnostics: (BreakdownEntity) -> Unit
) {
    val filterStatus by viewModel.bdFilterStatus.collectAsState()

    val filtered = breakdowns.filter { b ->
        filterStatus == "all" || b.status == filterStatus
    }.sortedByDescending { it.date }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = IndustrialPanel,
            border = BorderStroke(1.dp, IndustrialLine)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Filter dropdown
                var dropdownExpanded by remember { mutableStateOf(false) }
                Box {
                    Button(
                        onClick = { dropdownExpanded = true },
                        colors = ButtonDefaults.buttonColors(containerColor = IndustrialPanel2),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text("Issues Filter: ${filterStatus.uppercase()}", fontSize = 12.sp)
                    }

                    DropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false },
                        modifier = Modifier.background(IndustrialPanel)
                    ) {
                        val options = listOf("all", "Pending", "In Progress", "Resolved")
                        options.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(opt, color = Color.White) },
                                onClick = {
                                    viewModel.setBdFilterStatus(opt)
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Button(
                    onClick = onAddBreakdown,
                    colors = ButtonDefaults.buttonColors(containerColor = IndustrialAmber),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.Black)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Report Issue", color = Color.Black, fontSize = 12.sp)
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Koi breakdown records nahi mile.",
                    color = IndustrialMuted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp)
            ) {
                items(filtered) { bd ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        colors = CardDefaults.cardColors(containerColor = IndustrialPanel),
                        border = BorderStroke(1.dp, IndustrialLine)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            // Header row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bd.machineName,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "Reported: ${formatDateString(bd.date)} • Downtime: ${bd.downtime} hrs",
                                        color = IndustrialMuted,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(top = 1.dp)
                                    )
                                }

                                Row {
                                    IconButton(onClick = { onEditBreakdown(bd) }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = IndustrialAmber, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { viewModel.deleteBreakdown(bd.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = IndustrialRed, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Problem: ${bd.issue}",
                                color = IndustrialText,
                                fontSize = 13.sp
                            )

                            if (bd.notes.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Notes: ${bd.notes}",
                                    color = IndustrialMuted,
                                    fontSize = 11.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = IndustrialLine, thickness = 0.5.dp)
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Diagnostic advice button
                                Button(
                                    onClick = { onRunDiagnostics(bd) },
                                    colors = ButtonDefaults.buttonColors(containerColor = IndustrialNavy),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = "AI Diagnostics", modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("AI Site Diagnostics", fontSize = 11.sp)
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                when (bd.status) {
                                                    "Resolved" -> IndustrialGreenBg
                                                    "In Progress" -> IndustrialAmberDim
                                                    else -> IndustrialRedBg
                                                }
                                            )
                                            .border(
                                                1.dp,
                                                when (bd.status) {
                                                    "Resolved" -> IndustrialGreen
                                                    "In Progress" -> IndustrialAmber
                                                    else -> IndustrialRed
                                                },
                                                RoundedCornerShape(12.dp)
                                            )
                                            .padding(horizontal = 10.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = bd.status,
                                            color = when (bd.status) {
                                                "Resolved" -> IndustrialGreen
                                                "In Progress" -> IndustrialAmber
                                                else -> IndustrialRed
                                            },
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    if (bd.status != "Resolved") {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        IconButton(
                                            onClick = {
                                                viewModel.saveBreakdown(bd.copy(status = "Resolved"))
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Resolve",
                                                tint = IndustrialGreen,
                                                modifier = Modifier.size(20.dp)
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
}

// --- SCREEN 6: REPORTS SCREEN ---

@Composable
fun ReportsScreen(
    viewModel: DprViewModel,
    machines: List<MachineEntity>,
    dprEntries: List<DprEntryEntity>,
    breakdowns: List<BreakdownEntity>,
    companyName: String,
    siteName: String
) {
    var dateFrom by remember { mutableStateOf(viewModel.todayDateString) }
    var dateTo by remember { mutableStateOf(viewModel.todayDateString) }

    val context = LocalContext.current

    // Generate Range Report Data
    val rangeEntries = dprEntries.filter { e ->
        e.date in dateFrom..dateTo
    }.sortedBy { it.date }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Report banner preview
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = IndustrialPanel),
            border = BorderStroke(1.dp, IndustrialAmber)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = companyName,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "PROJECT SITE: ${siteName.uppercase()}",
                    color = IndustrialCream,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = IndustrialLine, thickness = 1.dp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "MACHINERY DAILY PROGRESS REPORT (DPR)",
                    color = IndustrialAmber,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Text(
            text = "📅 REPORT DATE RANGE",
            color = IndustrialAmber,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TextField(
                value = dateFrom,
                onValueChange = { dateFrom = it },
                label = { Text("From Date", fontSize = 11.sp) },
                placeholder = { Text("YYYY-MM-DD") },
                modifier = Modifier.weight(1f),
                colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel, unfocusedContainerColor = IndustrialPanel, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
            )

            TextField(
                value = dateTo,
                onValueChange = { dateTo = it },
                label = { Text("To Date", fontSize = 11.sp) },
                placeholder = { Text("YYYY-MM-DD") },
                modifier = Modifier.weight(1f),
                colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel, unfocusedContainerColor = IndustrialPanel, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            colors = CardDefaults.cardColors(containerColor = IndustrialPanel),
            border = BorderStroke(1.dp, IndustrialLine)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Report Summary (${rangeEntries.size} entries found)",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                val runSum = rangeEntries.sumOf { it.totalKm }
                val dieselSum = rangeEntries.sumOf { it.diesel }
                val tripsSum = rangeEntries.sumOf { it.trips }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportStatRow("Total Performance Run:", "${String.format("%.2f", runSum)} Hrs/KM")
                    ReportStatRow("Total Diesel Intake:", "${dieselSum.toInt()} Liters")
                    ReportStatRow("Avg Fuel Mileage:", if (dieselSum > 0) "${String.format("%.2f", runSum / dieselSum)} Hrs/KM per Liter" else "—")
                    ReportStatRow("Total Output Trips:", "${tripsSum.toInt()} Trips")
                }

                Button(
                    onClick = {
                        if (rangeEntries.isEmpty()) {
                            Toast.makeText(context, "No records to export!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        // Build CSV string
                        val csv = StringBuilder()
                        csv.append("DPR Date,Category,Machine Type,Regd No,Agency,Driver Name,Start Reading,Close Reading,Total KM/HRS,Diesel Ltr,Trips,Status,Remark\n")
                        rangeEntries.forEach { e ->
                            csv.append("${e.date},${e.category},${e.machineType},${e.regd},${e.agency},${e.driverName},${e.startKm},${e.closeKm},${e.totalKm},${e.diesel},${e.trips},${e.status},\"${e.workDesc.replace("\"", "\"\"")}\"\n")
                        }

                        val intent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, csv.toString())
                            putExtra(Intent.EXTRA_SUBJECT, "DPR_Report_${dateFrom}_to_${dateTo}")
                            type = "text/csv"
                        }
                        context.startActivity(Intent.createChooser(intent, "Export Report via..."))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = IndustrialAmber),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = "Export", tint = Color.Black)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export CSV / Excel Format", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ReportStatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(IndustrialPanel2, RoundedCornerShape(4.dp))
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = IndustrialMuted, fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

// --- SCREEN 7: BACKUP SCREEN ---

@Composable
fun BackupScreen(
    viewModel: DprViewModel,
    machines: List<MachineEntity>,
    dprEntries: List<DprEntryEntity>,
    breakdowns: List<BreakdownEntity>
) {
    val context = LocalContext.current
    var inputBackupJson by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = IndustrialPanel),
                border = BorderStroke(1.dp, IndustrialLine)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("💾 BACKUP ALL SYSTEM DATA", color = IndustrialAmber, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Saara local progress data, custom machines aur reported active issues ko string format database backup JSON me generate karein. Isey share karke safe rakh sakte hain.",
                        color = IndustrialMuted,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            try {
                                val root = JSONObject()
                                root.put("app", "Machinery DPR Tracker")
                                root.put("version", 1)

                                val machinesArr = JSONArray()
                                machines.forEach { m ->
                                    val mObj = JSONObject()
                                    mObj.put("id", m.id)
                                    mObj.put("category", m.category)
                                    mObj.put("type", m.type)
                                    mObj.put("regd", m.regd)
                                    mObj.put("agency", m.agency)
                                    mObj.put("driverName", m.driverName)
                                    mObj.put("driverMobile", m.driverMobile)
                                    machinesArr.put(mObj)
                                }
                                root.put("machines", machinesArr)

                                val entriesArr = JSONArray()
                                dprEntries.forEach { e ->
                                    val eObj = JSONObject()
                                    eObj.put("id", e.id)
                                    eObj.put("date", e.date)
                                    eObj.put("machineId", e.machineId)
                                    eObj.put("shift", e.shift)
                                    eObj.put("category", e.category)
                                    eObj.put("machineType", e.machineType)
                                    eObj.put("regd", e.regd)
                                    eObj.put("agency", e.agency)
                                    eObj.put("driverName", e.driverName)
                                    eObj.put("driverMobile", e.driverMobile)
                                    eObj.put("startKm", e.startKm)
                                    eObj.put("closeKm", e.closeKm)
                                    eObj.put("totalKm", e.totalKm)
                                    eObj.put("diesel", e.diesel)
                                    eObj.put("mileage", e.mileage)
                                    eObj.put("trips", e.trips)
                                    eObj.put("workDesc", e.workDesc)
                                    eObj.put("status", e.status)
                                    entriesArr.put(eObj)
                                }
                                root.put("entries", entriesArr)

                                val bdsArr = JSONArray()
                                breakdowns.forEach { b ->
                                    val bObj = JSONObject()
                                    bObj.put("id", b.id)
                                    bObj.put("date", b.date)
                                    bObj.put("machineId", b.machineId)
                                    bObj.put("machineName", b.machineName)
                                    bObj.put("issue", b.issue)
                                    bObj.put("downtime", b.downtime)
                                    bObj.put("status", b.status)
                                    bObj.put("notes", b.notes)
                                    bdsArr.put(bObj)
                                }
                                root.put("breakdowns", bdsArr)

                                val intent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, root.toString(2))
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(intent, "Save Backup JSON"))
                            } catch (e: Exception) {
                                Toast.makeText(context, "Backup failed: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = IndustrialAmber),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = "Backup", tint = Color.Black)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export Backup JSON File", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 32.dp),
                colors = CardDefaults.cardColors(containerColor = IndustrialPanel),
                border = BorderStroke(1.dp, IndustrialLine)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("📂 RESTORE SYSTEM BACKUP", color = IndustrialRed, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Pehle export kiya hua backup JSON string yahan paste karke database restore karein. WARNING: Issey current data delete hokar overwrite ho jayega.",
                        color = IndustrialMuted,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    TextField(
                        value = inputBackupJson,
                        onValueChange = { inputBackupJson = it },
                        placeholder = { Text("Paste Backup JSON here...", fontSize = 11.sp, color = IndustrialMuted) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialBg, unfocusedContainerColor = IndustrialBg, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            if (inputBackupJson.trim().isEmpty()) {
                                Toast.makeText(context, "Backup string is empty!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            try {
                                val root = JSONObject(inputBackupJson)

                                val machinesArr = root.optJSONArray("machines") ?: JSONArray()
                                val newMachines = mutableListOf<MachineEntity>()
                                for (i in 0 until machinesArr.length()) {
                                    val obj = machinesArr.getJSONObject(i)
                                    newMachines.add(
                                        MachineEntity(
                                            id = obj.getString("id"),
                                            category = obj.getString("category"),
                                            type = obj.getString("type"),
                                            regd = obj.optString("regd", ""),
                                            agency = obj.optString("agency", ""),
                                            driverName = obj.optString("driverName", ""),
                                            driverMobile = obj.optString("driverMobile", "")
                                        )
                                    )
                                }

                                val entriesArr = root.optJSONArray("entries") ?: JSONArray()
                                val newEntries = mutableListOf<DprEntryEntity>()
                                for (i in 0 until entriesArr.length()) {
                                    val obj = entriesArr.getJSONObject(i)
                                    newEntries.add(
                                        DprEntryEntity(
                                            id = obj.getString("id"),
                                            date = obj.getString("date"),
                                            machineId = obj.getString("machineId"),
                                            shift = obj.optString("shift", "day"),
                                            category = obj.getString("category"),
                                            machineType = obj.getString("machineType"),
                                            regd = obj.optString("regd", ""),
                                            agency = obj.optString("agency", ""),
                                            driverName = obj.optString("driverName", ""),
                                            driverMobile = obj.optString("driverMobile", ""),
                                            startKm = obj.optDouble("startKm", 0.0),
                                            closeKm = obj.optDouble("closeKm", 0.0),
                                            totalKm = obj.optDouble("totalKm", 0.0),
                                            diesel = obj.optDouble("diesel", 0.0),
                                            mileage = obj.optDouble("mileage", 0.0),
                                            trips = obj.optDouble("trips", 0.0),
                                            workDesc = obj.optString("workDesc", ""),
                                            status = obj.optString("status", "")
                                        )
                                    )
                                }

                                val bdsArr = root.optJSONArray("breakdowns") ?: JSONArray()
                                val newBreakdowns = mutableListOf<BreakdownEntity>()
                                for (i in 0 until bdsArr.length()) {
                                    val obj = bdsArr.getJSONObject(i)
                                    newBreakdowns.add(
                                        BreakdownEntity(
                                            id = obj.getString("id"),
                                            date = obj.getString("date"),
                                            machineId = obj.getString("machineId"),
                                            machineName = obj.getString("machineName"),
                                            issue = obj.getString("issue"),
                                            downtime = obj.optDouble("downtime", 0.0),
                                            status = obj.getString("status"),
                                            notes = obj.optString("notes", "")
                                        )
                                    )
                                }

                                viewModel.importBackup(newMachines, newEntries, newBreakdowns, emptyMap())
                                inputBackupJson = ""
                                Toast.makeText(context, "System Data Restored Successfully", Toast.LENGTH_LONG).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, "Restore failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = IndustrialRed),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Import & Restore System Data", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// --- SHARED HELPER FUNCTIONS ---

fun formatDateString(dateString: String): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val formatter = SimpleDateFormat("dd MMMM, yyyy", Locale.getDefault())
        val date = parser.parse(dateString)
        if (date != null) formatter.format(date) else dateString
    } catch (e: Exception) {
        dateString
    }
}

// --- DIALOGS COMPONENTS ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MachineEditDialog(
    machine: MachineEntity?,
    onDismiss: () -> Unit,
    onSave: (MachineEntity) -> Unit
) {
    val categories = listOf("DUMPER", "EXCAVATOR", "LOADER", "WATER TANKER", "PAVER", "UTILITY VEHICLES", "GRADER & ROLLER", "BACKHOE LOADER", "PLANT", "DG SET", "OTHER")

    var category by remember { mutableStateOf(machine?.category ?: categories.first()) }
    var type by remember { mutableStateOf(machine?.type ?: "") }
    var regd by remember { mutableStateOf(machine?.regd ?: "") }
    var agency by remember { mutableStateOf(machine?.agency ?: "SBD") }
    var driver by remember { mutableStateOf(machine?.driverName ?: "") }
    var mobile by remember { mutableStateOf(machine?.driverMobile ?: "") }

    var catDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (machine == null) "Add Machine" else "Edit Machine", color = Color.White) },
        containerColor = IndustrialPanel,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Category Selector
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { catDropdownExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Text("Category: $category")
                    }

                    DropdownMenu(
                        expanded = catDropdownExpanded,
                        onDismissRequest = { catDropdownExpanded = false },
                        modifier = Modifier.background(IndustrialPanel)
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat, color = Color.White) },
                                onClick = {
                                    category = cat
                                    catDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                TextField(
                    value = type,
                    onValueChange = { type = it },
                    label = { Text("Machinery / Type") },
                    placeholder = { Text("e.g. Dumper, L&T 130") },
                    colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )

                TextField(
                    value = regd,
                    onValueChange = { regd = it },
                    label = { Text("Vehicle / Regd No.") },
                    placeholder = { Text("e.g. MH 18 BG 5327") },
                    colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )

                TextField(
                    value = agency,
                    onValueChange = { agency = it },
                    label = { Text("Name of Agency") },
                    colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )

                TextField(
                    value = driver,
                    onValueChange = { driver = it },
                    label = { Text("Default Driver Name") },
                    colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )

                TextField(
                    value = mobile,
                    onValueChange = { mobile = it },
                    label = { Text("Default Driver Mobile") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (type.trim().isEmpty()) return@Button
                    val entity = MachineEntity(
                        id = machine?.id ?: UUID.randomUUID().toString(),
                        category = category,
                        type = type.trim(),
                        regd = regd.trim(),
                        agency = agency.trim(),
                        driverName = driver.trim(),
                        driverMobile = mobile.trim()
                    )
                    onSave(entity)
                },
                colors = ButtonDefaults.buttonColors(containerColor = IndustrialAmber)
            ) {
                Text("Save", color = Color.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, colors = ButtonDefaults.textButtonColors(contentColor = IndustrialAmber)) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryEditDialog(
    entry: DprEntryEntity?,
    machines: List<MachineEntity>,
    onDismiss: () -> Unit,
    onSave: (DprEntryEntity) -> Unit
) {
    if (machines.isEmpty()) return

    var selectedMachine by remember { mutableStateOf(machines.find { it.id == entry?.machineId } ?: machines.first()) }
    var driver by remember { mutableStateOf(entry?.driverName ?: selectedMachine.driverName) }
    var mobile by remember { mutableStateOf(entry?.driverMobile ?: selectedMachine.driverMobile) }
    var startKm by remember { mutableStateOf(entry?.startKm?.toString() ?: "0.0") }
    var closeKm by remember { mutableStateOf(entry?.closeKm?.toString() ?: "0.0") }
    var diesel by remember { mutableStateOf(entry?.diesel?.toString() ?: "0.0") }
    var trips by remember { mutableStateOf(entry?.trips?.toString() ?: "0.0") }
    var status by remember { mutableStateOf(entry?.status ?: "Working") }
    var remark by remember { mutableStateOf(entry?.workDesc ?: "") }
    var shift by remember { mutableStateOf(entry?.shift ?: "day") }

    var machineDropdownExpanded by remember { mutableStateOf(false) }
    var statusDropdownExpanded by remember { mutableStateOf(false) }

    val totalKmCalculated = (closeKm.toDoubleOrNull() ?: 0.0) - (startKm.toDoubleOrNull() ?: 0.0)
    val finalTotal = if (totalKmCalculated > 0) totalKmCalculated else 0.0
    val dVal = diesel.toDoubleOrNull() ?: 0.0
    val mileageCalculated = if (dVal > 0) finalTotal / dVal else 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (entry == null) "Add DPR Entry" else "Edit DPR Entry", color = Color.White) },
        containerColor = IndustrialPanel,
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    // Machine Selector
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { machineDropdownExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Text("Machine: ${selectedMachine.type} (${selectedMachine.regd})")
                        }

                        DropdownMenu(
                            expanded = machineDropdownExpanded,
                            onDismissRequest = { machineDropdownExpanded = false },
                            modifier = Modifier.background(IndustrialPanel)
                        ) {
                            machines.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text("${m.type} [${m.regd}]", color = Color.White) },
                                    onClick = {
                                        selectedMachine = m
                                        driver = m.driverName
                                        mobile = m.driverMobile
                                        machineDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(
                            value = driver,
                            onValueChange = { driver = it },
                            label = { Text("Driver Name") },
                            modifier = Modifier.weight(1f),
                            colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                        )
                        TextField(
                            value = mobile,
                            onValueChange = { mobile = it },
                            label = { Text("Mobile No") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                        )
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(
                            value = startKm,
                            onValueChange = { startKm = it },
                            label = { Text("Start Reading") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                        )
                        TextField(
                            value = closeKm,
                            onValueChange = { closeKm = it },
                            label = { Text("Close Reading") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Hrs/KM: ${String.format("%.2f", finalTotal)}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("Mileage: ${if (mileageCalculated > 0) String.format("%.2f", mileageCalculated) else "—"}", color = IndustrialAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(
                            value = diesel,
                            onValueChange = { diesel = it },
                            label = { Text("Diesel (Ltr)") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                        )
                        TextField(
                            value = trips,
                            onValueChange = { trips = it },
                            label = { Text("Trips") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                        )
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Shift
                        Box(modifier = Modifier.weight(1f)) {
                            var shiftDropdownExpanded by remember { mutableStateOf(false) }
                            OutlinedButton(
                                onClick = { shiftDropdownExpanded = true },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                Text("Shift: ${shift.uppercase()}")
                            }
                            DropdownMenu(
                                expanded = shiftDropdownExpanded,
                                onDismissRequest = { shiftDropdownExpanded = false },
                                modifier = Modifier.background(IndustrialPanel)
                            ) {
                                DropdownMenuItem(text = { Text("Day Shift", color = Color.White) }, onClick = { shift = "day"; shiftDropdownExpanded = false })
                                DropdownMenuItem(text = { Text("Night Shift", color = Color.White) }, onClick = { shift = "night"; shiftDropdownExpanded = false })
                            }
                        }

                        // Status Selector
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { statusDropdownExpanded = true },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                Text("Status: $status")
                            }

                            DropdownMenu(
                                expanded = statusDropdownExpanded,
                                onDismissRequest = { statusDropdownExpanded = false },
                                modifier = Modifier.background(IndustrialPanel)
                            ) {
                                val statuses = listOf("Working", "Idle", "Breakdown", "Off")
                                statuses.forEach { st ->
                                    DropdownMenuItem(
                                        text = { Text(st, color = Color.White) },
                                        onClick = {
                                            status = st
                                            statusDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    TextField(
                        value = remark,
                        onValueChange = { remark = it },
                        label = { Text("Remark / Description") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val entryEntity = DprEntryEntity(
                        id = entry?.id ?: UUID.randomUUID().toString(),
                        date = entry?.date ?: SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()),
                        machineId = selectedMachine.id,
                        shift = shift,
                        category = selectedMachine.category,
                        machineType = selectedMachine.type,
                        regd = selectedMachine.regd,
                        agency = selectedMachine.agency,
                        driverName = driver.trim(),
                        driverMobile = mobile.trim(),
                        startKm = startKm.toDoubleOrNull() ?: 0.0,
                        closeKm = closeKm.toDoubleOrNull() ?: 0.0,
                        totalKm = finalTotal,
                        diesel = dVal,
                        mileage = mileageCalculated,
                        trips = trips.toDoubleOrNull() ?: 0.0,
                        workDesc = remark.trim(),
                        status = status
                    )
                    onSave(entryEntity)
                },
                colors = ButtonDefaults.buttonColors(containerColor = IndustrialAmber)
            ) {
                Text("Save", color = Color.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, colors = ButtonDefaults.textButtonColors(contentColor = IndustrialAmber)) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BreakdownEditDialog(
    breakdown: BreakdownEntity?,
    machines: List<MachineEntity>,
    onDismiss: () -> Unit,
    onSave: (BreakdownEntity) -> Unit
) {
    if (machines.isEmpty()) return

    var selectedMachine by remember { mutableStateOf(machines.find { it.id == breakdown?.machineId } ?: machines.first()) }
    var issue by remember { mutableStateOf(breakdown?.issue ?: "") }
    var downtime by remember { mutableStateOf(breakdown?.downtime?.toString() ?: "0.0") }
    var status by remember { mutableStateOf(breakdown?.status ?: "Pending") }
    var notes by remember { mutableStateOf(breakdown?.notes ?: "") }

    var machineDropdownExpanded by remember { mutableStateOf(false) }
    var statusDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (breakdown == null) "Report Breakdown" else "Edit Breakdown", color = Color.White) },
        containerColor = IndustrialPanel,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Machine Selector
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { machineDropdownExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Text("Machine: ${selectedMachine.type} (${selectedMachine.regd})")
                    }

                    DropdownMenu(
                        expanded = machineDropdownExpanded,
                        onDismissRequest = { machineDropdownExpanded = false },
                        modifier = Modifier.background(IndustrialPanel)
                    ) {
                        machines.forEach { m ->
                            DropdownMenuItem(
                                text = { Text("${m.type} [${m.regd}]", color = Color.White) },
                                onClick = {
                                    selectedMachine = m
                                    machineDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                TextField(
                    value = issue,
                    onValueChange = { issue = it },
                    label = { Text("Issue Description") },
                    placeholder = { Text("e.g. engine overheating") },
                    colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )

                TextField(
                    value = downtime,
                    onValueChange = { downtime = it },
                    label = { Text("Downtime (Hours)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )

                // Status
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { statusDropdownExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Text("Status: $status")
                    }

                    DropdownMenu(
                        expanded = statusDropdownExpanded,
                        onDismissRequest = { statusDropdownExpanded = false },
                        modifier = Modifier.background(IndustrialPanel)
                    ) {
                        val statuses = listOf("Pending", "In Progress", "Resolved")
                        statuses.forEach { st ->
                            DropdownMenuItem(
                                text = { Text(st, color = Color.White) },
                                onClick = {
                                    status = st
                                    statusDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                TextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Action Taken / Technical Notes") },
                    colors = TextFieldDefaults.colors(focusedContainerColor = IndustrialPanel2, unfocusedContainerColor = IndustrialPanel2, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (issue.trim().isEmpty()) return@Button
                    val entity = BreakdownEntity(
                        id = breakdown?.id ?: UUID.randomUUID().toString(),
                        date = breakdown?.date ?: SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()),
                        machineId = selectedMachine.id,
                        machineName = "${selectedMachine.type} (${selectedMachine.regd})",
                        issue = issue.trim(),
                        downtime = downtime.toDoubleOrNull() ?: 0.0,
                        status = status,
                        notes = notes.trim()
                    )
                    onSave(entity)
                },
                colors = ButtonDefaults.buttonColors(containerColor = IndustrialAmber)
            ) {
                Text("Save", color = Color.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, colors = ButtonDefaults.textButtonColors(contentColor = IndustrialAmber)) {
                Text("Cancel")
            }
        }
    )
}

// --- SCAN CONFIRMATION DIALOG ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannedResultsConfirmDialog(
    results: List<ScannedDprEntry>,
    date: String,
    onDismiss: () -> Unit,
    onConfirm: (List<ScannedDprEntry>) -> Unit
) {
    val editableResults = remember { mutableStateListOf<ScannedDprEntry>().apply { addAll(results) } }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = IndustrialPanel),
            border = BorderStroke(1.dp, IndustrialAmber),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "AI Scanner",
                        tint = IndustrialAmber,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Verify Scanner Results",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "AI has read the handwriting sheet. Please verify and edit values below to maintain 100% accuracy.",
                    color = IndustrialMuted,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 350.dp)
                ) {
                    LazyColumn {
                        items(editableResults.size) { index ->
                            val item = editableResults[index]
                            Card(
                                colors = CardDefaults.cardColors(containerColor = IndustrialBg),
                                border = BorderStroke(1.dp, IndustrialLine),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Machine No: ${item.machineId}",
                                            color = IndustrialAmber,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        IconButton(
                                            onClick = { editableResults.removeAt(index) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete scanned row",
                                                tint = Color.Red,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = item.startKm.toString(),
                                            onValueChange = { newValue ->
                                                val parsed = newValue.toDoubleOrNull() ?: 0.0
                                                editableResults[index] = item.copy(startKm = parsed)
                                            },
                                            label = { Text("Start Reading", fontSize = 10.sp, color = IndustrialMuted) },
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = Color.White,
                                                focusedBorderColor = IndustrialAmber,
                                                unfocusedBorderColor = IndustrialLine
                                            ),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.weight(1f)
                                        )

                                        OutlinedTextField(
                                            value = item.closeKm.toString(),
                                            onValueChange = { newValue ->
                                                val parsed = newValue.toDoubleOrNull() ?: 0.0
                                                editableResults[index] = item.copy(closeKm = parsed)
                                            },
                                            label = { Text("Close Reading", fontSize = 10.sp, color = IndustrialMuted) },
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = Color.White,
                                                focusedBorderColor = IndustrialAmber,
                                                unfocusedBorderColor = IndustrialLine
                                            ),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = item.diesel.toString(),
                                            onValueChange = { newValue ->
                                                val parsed = newValue.toDoubleOrNull() ?: 0.0
                                                editableResults[index] = item.copy(diesel = parsed)
                                            },
                                            label = { Text("Diesel Ltr", fontSize = 10.sp, color = IndustrialMuted) },
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = Color.White,
                                                focusedBorderColor = IndustrialAmber,
                                                unfocusedBorderColor = IndustrialLine
                                            ),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.weight(1f)
                                        )

                                        OutlinedTextField(
                                            value = item.trips.toString(),
                                            onValueChange = { newValue ->
                                                val parsed = newValue.toDoubleOrNull() ?: 0.0
                                                editableResults[index] = item.copy(trips = parsed)
                                            },
                                            label = { Text("Trips", fontSize = 10.sp, color = IndustrialMuted) },
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = Color.White,
                                                focusedBorderColor = IndustrialAmber,
                                                unfocusedBorderColor = IndustrialLine
                                            ),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    OutlinedTextField(
                                        value = item.workDesc,
                                        onValueChange = { newValue ->
                                            editableResults[index] = item.copy(workDesc = newValue)
                                        },
                                        label = { Text("Remarks / Work Description", fontSize = 10.sp, color = IndustrialMuted) },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = IndustrialAmber,
                                            unfocusedBorderColor = IndustrialLine
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, Color.White),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = { onConfirm(editableResults) },
                        colors = ButtonDefaults.buttonColors(containerColor = IndustrialAmber, contentColor = Color.Black),
                        modifier = Modifier.weight(1.5f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Confirm & Apply", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
