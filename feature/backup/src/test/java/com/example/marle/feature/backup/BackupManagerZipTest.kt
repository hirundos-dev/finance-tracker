package com.example.marle.feature.backup

import com.example.marle.data.Bank
import com.example.marle.data.CashbackBackupData
import com.example.marle.data.CashbackCategory
import com.example.marle.data.Category
import com.example.marle.data.TransactionType
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.After
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupManagerZipTest {

    private val uuid = "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee"
    private val tempDir = File(
        System.getProperty("java.io.tmpdir"),
        "marle-zip-test-${System.nanoTime()}"
    )

    @After
    fun tearDown() {
        tempDir.deleteRecursively()
    }

    @Test
    fun `buildZip and readZip round-trip json and visuals`() {
        tempDir.mkdirs()
        File(tempDir, "$uuid.jpg").writeBytes(byteArrayOf(1, 2, 3))
        File(tempDir, "readme.txt").writeText("не фото")

        val zip = BackupManager.buildZip("""{"a":1}""", tempDir)
        val parsed = BackupManager.readZip(zip.inputStream())

        parsed shouldNotBe null
        parsed!!.json shouldBe """{"a":1}"""
        parsed.visuals.keys shouldBe setOf("$uuid.jpg")
        parsed.visuals.getValue("$uuid.jpg").toList() shouldBe listOf<Byte>(1, 2, 3)
    }

    @Test
    fun `readZip returns null for zip without backup json`() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("xl/workbook.xml"))
            zip.write(byteArrayOf(1, 2, 3))
            zip.closeEntry()
        }

        BackupManager.readZip(out.toByteArray().inputStream()) shouldBe null
    }

    @Test
    fun `readZip ignores visuals with unsafe names`() {
        val parsed = BackupManager.readZip(
            zipOf(
                "backup.json" to "{}".toByteArray(),
                "visuals/../evil.jpg" to byteArrayOf(1),
                "visuals/$uuid.jpg" to byteArrayOf(2)
            ).inputStream()
        )

        parsed!!.visuals.keys shouldBe setOf("$uuid.jpg")
    }

    @Test
    fun `readZip rejects oversized visual`() {
        val big = ByteArray(BackupManager.MAX_VISUAL_BYTES.toInt() + 1)
        val zip = zipOf(
            "backup.json" to "{}".toByteArray(),
            "visuals/$uuid.jpg" to big
        )

        shouldThrow<IllegalArgumentException> {
            BackupManager.readZip(zip.inputStream())
        }
    }

    @Test
    fun `isSafeVisualName accepts uuid jpg only`() {
        BackupManager.isSafeVisualName("$uuid.jpg") shouldBe true
        BackupManager.isSafeVisualName("$uuid.png") shouldBe false
        BackupManager.isSafeVisualName("../$uuid.jpg") shouldBe false
        BackupManager.isSafeVisualName("visuals/$uuid.jpg") shouldBe false
        BackupManager.isSafeVisualName("short.jpg") shouldBe false
    }

    @Test
    fun `writeVisuals writes only safe names`() {
        val target = File(tempDir, "visuals")

        val written = BackupManager.writeVisuals(
            mapOf(
                "$uuid.jpg" to byteArrayOf(1, 2),
                "../evil-$uuid.jpg" to byteArrayOf(3)
            ),
            target
        )

        written shouldBe 1
        File(target, "$uuid.jpg").readBytes().toList() shouldBe listOf<Byte>(1, 2)
        File(tempDir, "evil-$uuid.jpg").exists() shouldBe false
    }

    @Test
    fun `writeVisuals skips empty map`() {
        val target = File(tempDir, "visuals")

        BackupManager.writeVisuals(emptyMap(), target) shouldBe 0
        target.exists() shouldBe false
    }

    @Test
    fun `json round-trip keeps image paths`() {
        val json = BackupManager.buildJSON(
            categories = listOf(
                Category(
                    id = 1,
                    name = "Еда",
                    type = TransactionType.EXPENSE,
                    imagePath = "visuals/$uuid.jpg"
                )
            ),
            transactions = emptyList(),
            goals = emptyList(),
            cashback = CashbackBackupData(
                banks = listOf(Bank(name = "Банк", imagePath = "visuals/bank.jpg")),
                categories = listOf(
                    CashbackCategory(name = "Кофе", imagePath = "visuals/coffee.jpg")
                ),
                entries = emptyList()
            )
        )

        val data = BackupManager.importFromJSON(json.byteInputStream())

        data.categories.single().imagePath shouldBe "visuals/$uuid.jpg"
        data.cashback!!.banks.single().imagePath shouldBe "visuals/bank.jpg"
        data.cashback!!.categories.single().imagePath shouldBe "visuals/coffee.jpg"
    }

    @Test
    fun `json without image paths parses to empty strings`() {
        val json = """
            {
              "formatVersion": 3,
              "categories": [{"name": "Еда", "type": "EXPENSE"}],
              "transactions": [],
              "goals": [],
              "cashback": {"banks": [{"name": "Банк"}], "categories": [{"name": "Кофе"}], "entries": []}
            }
        """.trimIndent()

        val data = BackupManager.importFromJSON(json.byteInputStream())

        data.categories.single().imagePath shouldBe ""
        data.cashback!!.banks.single().imagePath shouldBe ""
        data.cashback!!.categories.single().imagePath shouldBe ""
    }

    @Test
    fun `zip with only json has no visuals`() {
        val parsed = BackupManager.readZip(
            zipOf("backup.json" to "{\"categories\":[]}".toByteArray()).inputStream()
        )

        parsed!!.visuals shouldBe emptyMap()
    }

    private fun zipOf(vararg entries: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            for ((name, bytes) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }
}
