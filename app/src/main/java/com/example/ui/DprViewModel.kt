package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class DprViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = Repository(db)

    // --- State Streams from Room ---
    val machines = repository.machinesFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val dprEntries = repository.dprEntriesFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val breakdowns = repository.breakdownsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val meta = repository.metaFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Active UI Filters & Selected Values ---
    val todayDateString = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    private val _bulkDate = MutableStateFlow(todayDateString)
    val bulkDate: StateFlow<String> = _bulkDate.asStateFlow()

    private val _dailyDate = MutableStateFlow(todayDateString)
    val dailyDate: StateFlow<String> = _dailyDate.asStateFlow()

    private val _machineSearch = MutableStateFlow("")
    val machineSearch: StateFlow<String> = _machineSearch.asStateFlow()

    private val _machineCatFilter = MutableStateFlow("all")
    val machineCatFilter: StateFlow<String> = _machineCatFilter.asStateFlow()

    private val _bulkSearch = MutableStateFlow("")
    val bulkSearch: StateFlow<String> = _bulkSearch.asStateFlow()

    private val _bulkCatFilter = MutableStateFlow("all")
    val bulkCatFilter: StateFlow<String> = _bulkCatFilter.asStateFlow()

    private val _bulkPendingFilterOn = MutableStateFlow(false)
    val bulkPendingFilterOn: StateFlow<Boolean> = _bulkPendingFilterOn.asStateFlow()

    private val _dailyPendingFilterOn = MutableStateFlow(false)
    val dailyPendingFilterOn: StateFlow<Boolean> = _dailyPendingFilterOn.asStateFlow()

    private val _bdFilterStatus = MutableStateFlow("all")
    val bdFilterStatus: StateFlow<String> = _bdFilterStatus.asStateFlow()

    // --- AI Feature State ---
    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    private val _aiResultText = MutableStateFlow("")
    val aiResultText: StateFlow<String> = _aiResultText.asStateFlow()

    private val _aiError = MutableStateFlow("")
    val aiError: StateFlow<String> = _aiError.asStateFlow()

    // --- Scanned Image State ---
    private val _scanLoading = MutableStateFlow(false)
    val scanLoading: StateFlow<Boolean> = _scanLoading.asStateFlow()

    private val _scanError = MutableStateFlow("")
    val scanError: StateFlow<String> = _scanError.asStateFlow()

    private val _scannedResults = MutableStateFlow<List<ScannedDprEntry>>(emptyList())
    val scannedResults: StateFlow<List<ScannedDprEntry>> = _scannedResults.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedFleetIfNeeded()
            // Set default meta if empty
            val company = repository.getMetaValue("company_name")
            if (company == null) {
                repository.saveMeta("company_name", "SBD INFRA-TECH PVT. LTD.")
                repository.saveMeta("site_name", "NH-58 Highway Project")
            }
        }
    }

    // --- Date Control functions ---
    fun setBulkDate(date: String) { _bulkDate.value = date }
    fun setDailyDate(date: String) { _dailyDate.value = date }

    fun shiftBulkDate(days: Int) {
        _bulkDate.value = adjustDate(_bulkDate.value, days)
    }

    fun shiftDailyDate(days: Int) {
        _dailyDate.value = adjustDate(_dailyDate.value, days)
    }

    private fun adjustDate(currentDateStr: String, days: Int): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val date = sdf.parse(currentDateStr) ?: Date()
            val cal = Calendar.getInstance().apply {
                time = date
                add(Calendar.DAY_OF_YEAR, days)
            }
            sdf.format(cal.time)
        } catch (e: Exception) {
            todayDateString
        }
    }

    // --- Filter Setters ---
    fun setMachineSearch(q: String) { _machineSearch.value = q }
    fun setMachineCatFilter(cat: String) { _machineCatFilter.value = cat }
    fun setBulkSearch(q: String) { _bulkSearch.value = q }
    fun setBulkCatFilter(cat: String) { _bulkCatFilter.value = cat }
    fun toggleBulkPendingFilter() { _bulkPendingFilterOn.value = !_bulkPendingFilterOn.value }
    fun toggleDailyPendingFilter() { _dailyPendingFilterOn.value = !_dailyPendingFilterOn.value }
    fun setBdFilterStatus(status: String) { _bdFilterStatus.value = status }

    // --- DB Modification Actions ---

    fun saveMachine(machine: MachineEntity) {
        viewModelScope.launch {
            repository.insertMachine(machine)
        }
    }

    fun deleteMachine(id: String) {
        viewModelScope.launch {
            repository.deleteMachine(id)
        }
    }

    fun saveDprEntry(entry: DprEntryEntity) {
        viewModelScope.launch {
            repository.insertEntry(entry)
            // If entry is a breakdown, auto create a breakdown record if it doesn't exist
            if (entry.status == "Breakdown") {
                val existingBd = breakdowns.value.find { it.machineId == entry.machineId && it.status != "Resolved" }
                if (existingBd == null) {
                    val m = machines.value.find { it.id == entry.machineId }
                    val name = m?.let { "${it.type} (${it.regd})" } ?: entry.machineType
                    repository.insertBreakdown(
                        BreakdownEntity(
                            id = UUID.randomUUID().toString(),
                            date = entry.date,
                            machineId = entry.machineId,
                            machineName = name,
                            issue = if (entry.workDesc.isNotEmpty()) entry.workDesc else "Reported in DPR",
                            downtime = 0.0,
                            status = "Pending",
                            notes = "Auto-created from Daily DPR."
                        )
                    )
                }
            }
        }
    }

    fun deleteDprEntry(id: String) {
        viewModelScope.launch {
            repository.deleteEntry(id)
        }
    }

    fun saveBreakdown(breakdown: BreakdownEntity) {
        viewModelScope.launch {
            repository.insertBreakdown(breakdown)
        }
    }

    fun deleteBreakdown(id: String) {
        viewModelScope.launch {
            repository.deleteBreakdown(id)
        }
    }

    fun saveMetaValue(key: String, value: String) {
        viewModelScope.launch {
            repository.saveMeta(key, value)
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            repository.seedFleetIfNeeded()
            repository.saveMeta("company_name", "SBD INFRA-TECH PVT. LTD.")
            repository.saveMeta("site_name", "NH-58 Highway Project")
        }
    }

    fun importBackup(importedMachines: List<MachineEntity>, importedEntries: List<DprEntryEntity>, importedBreakdowns: List<BreakdownEntity>, importedMeta: Map<String, String>) {
        viewModelScope.launch {
            repository.clearAllData()
            importedMachines.forEach { repository.insertMachine(it) }
            repository.insertEntries(importedEntries)
            importedBreakdowns.forEach { repository.insertBreakdown(it) }
            importedMeta.forEach { (k, v) -> repository.saveMeta(k, v) }
        }
    }

    // --- Bulk Copy Yesterday's Close Reading to Today's Start ---
    fun copyYesterdayCloseReadings() {
        viewModelScope.launch {
            val date = _bulkDate.value
            val yesterdayStr = adjustDate(date, -1)
            val yesterdayEntries = repository.getEntriesByDate(yesterdayStr)
            val todayEntries = repository.getEntriesByDate(date)

            var copiedCount = 0
            machines.value.forEach { machine ->
                // Look for yesterday's closing reading
                val yesterdayClose = yesterdayEntries.find { it.machineId == machine.id && it.shift == "day" }?.closeKm ?: 0.0
                if (yesterdayClose > 0.0) {
                    val existingToday = todayEntries.find { it.machineId == machine.id && it.shift == "day" }
                    if (existingToday == null) {
                        repository.insertEntry(
                            DprEntryEntity(
                                id = UUID.randomUUID().toString(),
                                date = date,
                                machineId = machine.id,
                                shift = "day",
                                category = machine.category,
                                machineType = machine.type,
                                regd = machine.regd,
                                agency = machine.agency,
                                driverName = machine.driverName,
                                driverMobile = machine.driverMobile,
                                startKm = yesterdayClose,
                                closeKm = 0.0,
                                totalKm = 0.0,
                                diesel = 0.0,
                                mileage = 0.0,
                                trips = 0.0,
                                workDesc = "",
                                status = ""
                            )
                        )
                        copiedCount++
                    } else if (existingToday.startKm == 0.0) {
                        repository.insertEntry(
                            existingToday.copy(
                                startKm = yesterdayClose,
                                totalKm = if (existingToday.closeKm > yesterdayClose) existingToday.closeKm - yesterdayClose else 0.0
                            )
                        )
                        copiedCount++
                    }
                }
            }
        }
    }

    // --- AI FUTURE ACTIONS ---

    fun clearAiState() {
        _aiResultText.value = ""
        _aiError.value = ""
        _aiLoading.value = false
    }

    /**
     * AI Feature 1: Executive Analytics Summary
     * Analyzes all filled records of the current daily date, and generates a structured premium management brief.
     */
    fun runAiExecutiveSummary(date: String) {
        viewModelScope.launch {
            _aiLoading.value = true
            _aiResultText.value = ""
            _aiError.value = ""

            val todayEntries = dprEntries.value.filter { it.date == date }
            val companyName = meta.value.find { it.key == "company_name" }?.value ?: "SBD INFRA-TECH PVT. LTD."
            val siteName = meta.value.find { it.key == "site_name" }?.value ?: "Site Project"

            if (todayEntries.isEmpty()) {
                _aiResultText.value = "AI Note: Iss date (${formatDateString(date)}) ke liye koi bhi DPR entries nahi mili. Summary generate karne ke liye kripya pehle entries bharein."
                _aiLoading.value = false
                return@launch
            }

            val totalMachines = machines.value.size
            val filledEntries = todayEntries.filter { it.status.isNotEmpty() }
            val working = filledEntries.filter { it.status == "Working" }.size
            val idle = filledEntries.filter { it.status == "Idle" }.size
            val breakdown = filledEntries.filter { it.status == "Breakdown" }.size
            val off = filledEntries.filter { it.status == "Off" }.size
            val totalHoursKm = todayEntries.sumOf { it.totalKm }
            val totalDiesel = todayEntries.sumOf { it.diesel }
            val totalTrips = todayEntries.sumOf { it.trips }

            val prompt = """
                You are the Chief AI Operations Auditor for a premium civil infrastructure and mining machinery company.
                Provide a highly professional, strategic Executive Summary for the machinery daily progress report (DPR).
                
                --- SITE METADATA ---
                Company Name: $companyName
                Site Location: $siteName
                DPR Date: ${formatDateString(date)}
                
                --- DAILY METRICS ---
                - Total Fleet size: $totalMachines machines
                - DPR Entries Filled: ${filledEntries.size} / $totalMachines
                - Active Working Machines: $working
                - Idle Machines (Yellow Alert): $idle
                - Machine Breakdowns (Critical Red Alert): $breakdown
                - Off-Duty / Inactive: $off
                - Total Fleet Utilization Output: $totalHoursKm Hours/KM
                - Total HSD (Diesel) consumed: $totalDiesel Liters
                - Total Trips executed: $totalTrips trips
                
                --- SPECIFIC VEHICLE WORK DATA ---
                ${todayEntries.joinToString("\n") { 
                    "- ${it.machineType} [RegNo: ${it.regd}] [Agency: ${it.agency}] -> Status: ${it.status}, Run: ${it.totalKm} units, HSD: ${it.diesel} Ltr, Trips: ${it.trips}. Work Details: ${it.workDesc}"
                }}

                --- OUTPUT REQUIREMENTS ---
                1. Professional Tone (English, cleanly styled).
                2. Key Operational highlights, listing top productive categories.
                3. Efficiency & Diesel consumption analysis (identify any abnormally high consumption or low performance).
                4. Urgent breakdown advisory/alert for the fleet managers.
                5. Recommendation Checklist to optimize fleet performance tomorrow.
                Use bullet points, bold key terms, and keep it crisp, direct and highly polished without technical developer jargon.
            """.trimIndent()

            val result = GeminiClient.getAiResponse(prompt)
            if (result.startsWith("Error:") || result.startsWith("API Call Failed:")) {
                _aiError.value = result
            } else {
                _aiResultText.value = result
            }
            _aiLoading.value = false
        }
    }

    /**
     * AI Feature 2: Smart Auto-Remark Generator
     * Automatically suggests work remarks based on vehicle category, status and parameters.
     */
    fun generateAiRemark(category: String, type: String, status: String, runTime: Double, diesel: Double, onResult: (String) -> Unit) {
        viewModelScope.launch {
            _aiLoading.value = true
            _aiResultText.value = ""
            _aiError.value = ""

            val prompt = """
                Generate a single, realistic, and highly professional work description / remark for an infrastructure project site.
                The remark must be written in simple English mixed with site terminology, e.g., "Excavation and loading of murrum into dumper", "HSD filling and path maintenance", "Breakdown: Engine overheating and gasket leakage".
                
                Vehicle Details:
                - Category: $category
                - Machine Type: $type
                - Status: $status
                - Performance: Running of $runTime Hours/KM, Diesel consumed: $diesel Liters.

                Rules:
                - If status is 'Idle', give a realistic operational reason for being idle (e.g., waiting for surveyor, path under mud, no dumper available).
                - If status is 'Breakdown', mention a typical engineering mechanical issue (e.g., starter motor failure, hydraulic line burst).
                - If status is 'Working', specify actual highway/canal work activity typical for $type (e.g. grading subgrade, water sprinkling, puzzle-crusher feeding).
                - Generate ONLY the remark string. Do not include any intro, quotes, or conversational phrases. Keep it under 15 words.
            """.trimIndent()

            val result = GeminiClient.getAiResponse(prompt)
            onResult(result.trim().replace("\"", ""))
            _aiLoading.value = false
        }
    }

    /**
     * AI Feature 3: Breakdown Diagnostic Advisor
     * Diagnoses a reported machine issue and suggests steps for resolution.
     */
    fun runAiBreakdownDiagnostic(machineName: String, issue: String) {
        viewModelScope.launch {
            _aiLoading.value = true
            _aiResultText.value = ""
            _aiError.value = ""

            val prompt = """
                You are a senior mechanical engineering troubleshooting supervisor for a large construction fleet.
                Provide a quick diagnostic report and emergency corrective action advice for the following breakdown issue.

                Machine: $machineName
                Issue Description: $issue

                Format the response nicely in standard English:
                1. Likely Root Causes (mechanical or electrical).
                2. Immediate Field Inspection Checklist (what the driver/mechanic should check first at site).
                3. Remedial Action / Spare parts recommendation.
                4. Safety Precaution warning.
                
                Keep it short, clear, highly practical for an on-site mechanic, and professional.
            """.trimIndent()

            val result = GeminiClient.getAiResponse(prompt)
            if (result.startsWith("Error:") || result.startsWith("API Call Failed:")) {
                _aiError.value = result
            } else {
                _aiResultText.value = result
            }
            _aiLoading.value = false
        }
    }

    private fun formatDateString(dateStr: String): String {
        return try {
            val from = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val to = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val date = from.parse(dateStr)
            if (date != null) to.format(date) else dateStr
        } catch (e: Exception) {
            dateStr
        }
    }

    // --- Handwriting OCR Photo Scanner Functions ---

    fun clearScannedResults() {
        _scannedResults.value = emptyList()
        _scanError.value = ""
        _scanLoading.value = false
    }

    fun scanDprPhoto(bitmap: Bitmap) {
        viewModelScope.launch {
            _scanLoading.value = true
            _scanError.value = ""
            _scannedResults.value = emptyList()

            val prompt = """
                You are an expert high-accuracy handwriting OCR digitizer for construction and mining site Daily Progress Reports (DPR).
                Analyze this handwritten daily progress sheet image. Focus on extracting rows of machinery logs.
                
                For each machinery record/row, extract:
                1. machineId: The machine number or ID (e.g. EX-200, J-05, D-80, COMP-1, TR-12, or custom reg number). Look carefully for short IDs.
                2. shift: Shift of operation ("day" or "night"). If not mentioned, default to "day".
                3. startKm: Starting hourmeter/odometer reading (decimal number).
                4. closeKm: Closing hourmeter/odometer reading (decimal number).
                5. diesel: Quantity of HSD/diesel filled in Liters (decimal number, default 0.0).
                6. trips: Number of trips completed (decimal number, default 0.0).
                7. status: The machine's status ("Working", "Idle", "Breakdown", "Off"). If not mentioned, determine based on work description (e.g. if worked hours > 0, it's "Working").
                8. workDesc: Brief summary of the work done / remarks / breakdown reasons (e.g. "highway excavation", "idle due to rain", "engine overhaul").
                
                Guidelines for handwriting recognition:
                - Maintain maximum accuracy for digits. Pay close attention to handwriting style (e.g., distinguishing 1 from 7, 5 from 6, 0 from 8).
                - Work descriptions might be written in simple columns or notes. Scan the entire sheet.
                - Output a valid JSON ARRAY of objects. No markdown, no "```json" backticks. Do not add introductory or trailing text.
                
                JSON Schema:
                [
                  {
                    "machineId": "string",
                    "shift": "string",
                    "startKm": double,
                    "closeKm": double,
                    "diesel": double,
                    "trips": double,
                    "status": "string",
                    "workDesc": "string"
                  }
                ]
            """.trimIndent()

            try {
                // Resize bitmap to a max dimension of 1200 pixels for fast and reliable processing while preserving high resolution
                val scaledBitmap = resizeBitmap(bitmap, 1200)
                val jsonResponse = GeminiClient.getAiResponseWithImage(prompt, scaledBitmap)
                
                val parsedList = parseScannedEntriesJson(jsonResponse)
                if (parsedList.isEmpty()) {
                    _scanError.value = "AI failed to extract any readable data. Please ensure the handwriting is clear, well-lit, and legible."
                } else {
                    _scannedResults.value = parsedList
                }
            } catch (e: Exception) {
                _scanError.value = "Scanning failed: ${e.localizedMessage}"
            } finally {
                _scanLoading.value = false
            }
        }
    }

    private fun resizeBitmap(source: Bitmap, maxDimension: Int): Bitmap {
        val width = source.width
        val height = source.height
        val newWidth: Int
        val newHeight: Int

        if (width > height) {
            if (width <= maxDimension) return source
            newWidth = maxDimension
            newHeight = (height * (maxDimension.toDouble() / width)).toInt()
        } else {
            if (height <= maxDimension) return source
            newHeight = maxDimension
            newWidth = (width * (maxDimension.toDouble() / height)).toInt()
        }

        return Bitmap.createScaledBitmap(source, newWidth, newHeight, true)
    }

    private fun parseScannedEntriesJson(jsonStr: String): List<ScannedDprEntry> {
        val cleaned = jsonStr.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        
        return try {
            val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            val listType = com.squareup.moshi.Types.newParameterizedType(List::class.java, ScannedDprEntry::class.java)
            val adapter = moshi.adapter<List<ScannedDprEntry>>(listType)
            adapter.fromJson(cleaned) ?: emptyList()
        } catch (e: Exception) {
            android.util.Log.e("DprViewModel", "Moshi parse failed: ${e.message}. Content was: $cleaned")
            // Try to parse manually using regex if Moshi fails due to subtle json structure errors
            emptyList()
        }
    }

    fun applyScannedResults(date: String, defaultShift: String, results: List<ScannedDprEntry>) {
        viewModelScope.launch {
            results.forEach { result ->
                // Resolve matching machine ID or Regd
                val cleanScannedId = result.machineId.replace("-", "").replace(" ", "").lowercase()
                val matchedMachine = machines.value.find { m ->
                    m.id.replace("-", "").replace(" ", "").lowercase() == cleanScannedId ||
                    m.regd.replace("-", "").replace(" ", "").lowercase().contains(cleanScannedId) ||
                    cleanScannedId.contains(m.id.replace("-", "").replace(" ", "").lowercase())
                }

                if (matchedMachine != null) {
                    val entryId = UUID.randomUUID().toString()
                    val totalKm = if (result.closeKm > result.startKm) result.closeKm - result.startKm else 0.0
                    val mileage = if (result.diesel > 0.0) totalKm / result.diesel else 0.0
                    
                    val entity = DprEntryEntity(
                        id = entryId,
                        date = date,
                        machineId = matchedMachine.id,
                        shift = result.shift.ifEmpty { defaultShift },
                        category = matchedMachine.category,
                        machineType = matchedMachine.type,
                        regd = matchedMachine.regd,
                        agency = matchedMachine.agency,
                        driverName = matchedMachine.driverName,
                        driverMobile = matchedMachine.driverMobile,
                        startKm = result.startKm,
                        closeKm = result.closeKm,
                        totalKm = totalKm,
                        diesel = result.diesel,
                        mileage = mileage,
                        trips = result.trips,
                        workDesc = result.workDesc,
                        status = result.status.ifEmpty { "Working" }
                    )
                    repository.insertEntry(entity)
                } else {
                    android.util.Log.w("DprViewModel", "Could not resolve machine for scanned ID: ${result.machineId}")
                }
            }
            clearScannedResults()
        }
    }
}

// --- Scanned Entry Model for JSON parsing ---
data class ScannedDprEntry(
    val machineId: String = "",
    val shift: String = "day",
    val startKm: Double = 0.0,
    val closeKm: Double = 0.0,
    val diesel: Double = 0.0,
    val trips: Double = 0.0,
    val status: String = "Working",
    val workDesc: String = ""
)
