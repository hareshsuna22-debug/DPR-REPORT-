package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class Repository(private val db: AppDatabase) {

    val machinesFlow: Flow<List<MachineEntity>> = db.machineDao().getAllMachinesFlow()
    val dprEntriesFlow: Flow<List<DprEntryEntity>> = db.dprEntryDao().getAllEntriesFlow()
    val breakdownsFlow: Flow<List<BreakdownEntity>> = db.breakdownDao().getAllBreakdownsFlow()
    val metaFlow: Flow<List<MetaEntity>> = db.metaDao().getAllMetaFlow()

    suspend fun insertMachine(machine: MachineEntity) {
        db.machineDao().insertMachine(machine)
    }

    suspend fun deleteMachine(id: String) {
        db.machineDao().deleteMachineById(id)
    }

    suspend fun insertEntry(entry: DprEntryEntity) {
        db.dprEntryDao().insertEntry(entry)
    }

    suspend fun insertEntries(entries: List<DprEntryEntity>) {
        db.dprEntryDao().insertEntries(entries)
    }

    suspend fun deleteEntry(id: String) {
        db.dprEntryDao().deleteEntryById(id)
    }

    suspend fun insertBreakdown(breakdown: BreakdownEntity) {
        db.breakdownDao().insertBreakdown(breakdown)
    }

    suspend fun deleteBreakdown(id: String) {
        db.breakdownDao().deleteBreakdownById(id)
    }

    suspend fun saveMeta(key: String, value: String) {
        db.metaDao().insertMeta(MetaEntity(key, value))
    }

    suspend fun getMetaValue(key: String): String? {
        return db.metaDao().getValueByKey(key)
    }

    suspend fun getEntriesByDate(date: String): List<DprEntryEntity> {
        return db.dprEntryDao().getEntriesByDate(date)
    }

    suspend fun clearAllData() {
        db.machineDao().clearMachines()
        db.dprEntryDao().clearEntries()
        db.breakdownDao().clearBreakdowns()
        db.metaDao().clearMeta()
    }

    suspend fun seedFleetIfNeeded() {
        val existing = db.machineDao().getAllMachines()
        if (existing.isEmpty()) {
            val fleet = listOf(
                MachineEntity(UUID.randomUUID().toString(), "DUMPER", "Dumper", "MH 18 BG 5327", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "DUMPER", "Dumper", "MH 18 BG 3384", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "DUMPER", "Dumper", "MH 18 BG 5349", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "DUMPER", "Dumper", "MH 18 BG 3902", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "DUMPER", "Dumper", "MH 18 BG 3160", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "DUMPER", "Dumper", "MH 18 BG 4029", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "DUMPER", "Dumper", "MH 18 BG 5323", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "DUMPER", "Dumper", "MH 18 BG 2877", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "DUMPER", "Dumper", "MH 18 BG 5348", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "DUMPER", "Dumper", "MH 18 BG 5350", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "DUMPER", "Dumper", "MH 18 BZ 4076", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "DUMPER", "Dumper", "MH 18 BG 5346", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "DUMPER", "Dumper", "MH 18 BZ 4080", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "DUMPER", "Dumper", "MH 18 M 4860", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "EXCAVATOR", "L&T 130 Excavator", "", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "EXCAVATOR", "Hyundai 215 With Braker Excavator", "", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "EXCAVATOR", "XCMG 230 Excavator", "", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "EXCAVATOR", "Hyundai 150 Excavator", "", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "LOADER", "New JCB Loader", "", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "LOADER", "L&T Loader", "", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "WATER TANKER", "Water Tanker 12KL", "MH18BZ7778", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "WATER TANKER", "Water Tanker 12KL", "MH18M0601", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "WATER TANKER", "Water Tanker 12KL", "MH186806", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "WATER TANKER", "Water Tanker 20KL", "MH18BZ4743", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "PAVER", "DLC Paver", "", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "UTILITY VEHICLES", "Camper", "MH18BZ2764", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "UTILITY VEHICLES", "Camper", "MH18K1100", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "UTILITY VEHICLES", "Bolero", "", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "UTILITY VEHICLES", "Diesel Tanker", "MH18BZ3983", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "GRADER & ROLLER", "Liugong Grader", "MH18CE5317", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "GRADER & ROLLER", "JCB Grader", "MH18M4739", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "GRADER & ROLLER", "Tractor Grader", "MH18BC0482", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "GRADER & ROLLER", "L&T Soil Compactor", "", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "GRADER & ROLLER", "XCMG Roller", "", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "GRADER & ROLLER", "XCMG Tandem Roller", "", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "GRADER & ROLLER", "JCB Soil Compactor (1190D)", "", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "BACKHOE LOADER", "Tata Hitachi JCB", "", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "PLANT", "Puzzolana Crusher Plant 300 tph", "", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "DG SET", "Cummins DG 250 KVA", "", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "DG SET", "Cummins DG 250 KVA", "", "SBD", "", ""),
                MachineEntity(UUID.randomUUID().toString(), "DG SET", "Cummins DG 100 KVA", "", "SBD", "", "")
            )
            db.machineDao().insertMachines(fleet)
        }
    }
}
