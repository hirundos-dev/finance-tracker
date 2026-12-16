package com.example.marle.feature.backup

import com.example.marle.data.Car
import com.example.marle.data.CarBackupData
import com.example.marle.data.CarBackupRecord
import com.example.marle.data.CarRecordWork
import com.example.marle.data.CarWorkKind
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.junit.Test
import java.io.ByteArrayInputStream

class BackupManagerCarTest {

    private fun String.toInputStream(): ByteArrayInputStream =
        ByteArrayInputStream(toByteArray(Charsets.UTF_8))

    private val car = Car(
        id = 3,
        brand = "Volkswagen",
        model = "Golf V",
        engineCode = "BCA",
        engineTitle = "1.4 55 кВт / 75 л.с.",
        gearbox = "MQ200",
        odometerKm = 17_600,
        createdAtMillis = 1_700_000_000_000L,
        updatedAtMillis = 1_700_000_100_000L
    )

    private val oilWork = CarRecordWork(
        id = 9,
        recordId = 5,
        workKey = "engine_oil",
        title = "Масло ДВС",
        kind = CarWorkKind.REPLACE,
        intervalKm = 8_000,
        intervalMonths = 12,
        officialKm = 15_000,
        officialMonths = 12
    )

    private val customWork = CarRecordWork(
        id = 10,
        recordId = 5,
        workKey = null,
        title = "Замена дворников",
        kind = CarWorkKind.CUSTOM
    )

    private val backup = CarBackupData(
        car = car.copy(id = 0),
        records = listOf(
            CarBackupRecord(
                dateEpochDay = 20_000L,
                odometerKm = 17_600,
                note = "Сервис на Ленина",
                photoPath = null,
                works = listOf(oilWork.copy(id = 0, recordId = 0), customWork.copy(id = 0, recordId = 0))
            )
        )
    )

    @Test
    fun `json round trip preserves the car journal`() {
        val json = BackupManager.buildJSON(
            categories = emptyList(),
            transactions = emptyList(),
            goals = emptyList(),
            car = backup
        )

        val restored = BackupManager.importFromJSON(json.toInputStream())

        restored.car shouldBe backup
    }

    @Test
    fun `json keeps nullable intervals absent`() {
        val json = BackupManager.buildJSON(
            categories = emptyList(),
            transactions = emptyList(),
            goals = emptyList(),
            car = backup
        )

        json shouldContain "\"workKey\": \"engine_oil\""
        val restored = BackupManager.importFromJSON(json.toInputStream())
        val custom = restored.car!!.records.single().works.single { it.kind == CarWorkKind.CUSTOM }

        custom.workKey shouldBe null
        custom.intervalKm shouldBe null
        custom.intervalMonths shouldBe null
        custom.officialKm shouldBe null
        custom.officialMonths shouldBe null
    }

    @Test
    fun `backup version three has no car block`() {
        val json = """{"formatVersion":3,"exportDate":0,"categories":[],"transactions":[],"goals":[]}"""

        val restored = BackupManager.importFromJSON(json.toInputStream())

        restored.car shouldBe null
    }

    @Test
    fun `backup without car keeps format version four`() {
        val json = BackupManager.buildJSON(
            categories = emptyList(),
            transactions = emptyList(),
            goals = emptyList()
        )

        json shouldContain "\"formatVersion\": 4"
        BackupManager.importFromJSON(json.toInputStream()).car shouldBe null
    }
}
