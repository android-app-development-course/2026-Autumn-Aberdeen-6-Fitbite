package com.group6.fitbite

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.util.AtomicFile
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.group6.fitbite.data.*
import com.group6.fitbite.ui.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class DiaryTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val file = File(context.cacheDir, "test-${UUID.randomUUID()}.json")
    private val date = LocalDate.of(2026, 12, 15)
    private fun open() = FitBiteStore(context, AtomicFile(file)).apply { selectDate(date) }

    private fun FitBiteStore.commit(change: FitBiteStore.() -> Unit) {
        val saved = CountDownLatch(1)
        instrumentation.runOnMainSync { save(change) { saved.countDown() } }
        assertTrue(message ?: "Save timed out", saved.await(8, TimeUnit.SECONDS))
    }

    @Test fun editReopenAndRemovePlanWithoutChangingActual() {
        val diary = open()
        diary.commit { addExamplePlans() }
        assertNull(diary.reportSnapshot().averageActualKcal)
        val lunch = diary.plan("lunch")!!
        diary.commit { logPlanMeal(lunch, lunch.entries) }
        val id = diary.records.single().id
        diary.commit { logPlanMeal(lunch, listOf(FoodEntry("rice", 120), FoodEntry("chicken", 100), FoodEntry("broccoli", 0))) }
        val restored = open()
        assertEquals(150, restored.plan("lunch")!!.entries.first().grams)
        assertEquals(304, restored.actualKcal())
        assertEquals(id, restored.records.single().id)
        assertEquals(2, restored.reportSnapshot().foodLines.size)
        restored.commit { editPlanEntry("lunch", "rice", 0) }
        assertFalse(open().plan("lunch")!!.entries.any { it.foodId == "rice" })
        assertEquals(304, open().actualKcal())
    }

    @Test fun datesTemplatesCustomFoodsAndMissingDays() {
        val diary = open()
        diary.selectDate(date.minusDays(6))
        diary.commit {
            val id = addCustomFood("白水", "主食", 0.0, 0.0, 0.0, 0.0, "测试")
            addIndependentActual(FoodEntry(id, 100))
            setTrainingDay(false)
            setGoal(null, "灵活记录")
        }
        diary.selectDate(date)
        diary.commit {
            copyTemplate(templates.first(), "lunch")
            addIndependentActual(FoodEntry("rice", 100))
        }
        val reloaded = open()
        assertEquals(listOf(0,null,null,null,null,null,116), reloaded.weeklyActuals().map { it.second })
        assertEquals(58, reloaded.reportSnapshot().averageActualKcal)
        assertEquals(3, reloaded.plan("lunch")!!.entries.size)
        assertNull(reloaded.dailyGoal)
        reloaded.selectDate(date.minusDays(6))
        assertFalse(reloaded.trainingDay)
        assertEquals("白水", reloaded.reportSnapshot().foodLines.single().food)
        reloaded.commit { removeRecord(records.single().id) }
        assertEquals(1, open().reportSnapshot().recordedDays)
    }

    @Test fun writeFailureRollsBackAndAllowsRetry() {
        val obstacle = File(context.cacheDir, UUID.randomUUID().toString())
        obstacle.writeText("busy")
        val diary = FitBiteStore(context, AtomicFile(File(obstacle, "state.json")))
        var success = false
        instrumentation.runOnMainSync { diary.save({ addIndependentActual(FoodEntry("rice", 100)) }) { success = true } }
        val deadline = android.os.SystemClock.elapsedRealtime() + 5000
        while (diary.saving && android.os.SystemClock.elapsedRealtime() < deadline) Thread.sleep(20)
        assertFalse(success)
        assertNotNull(diary.message)
        assertTrue(diary.records.isEmpty())
        assertTrue(obstacle.delete())
        diary.commit { addIndependentActual(FoodEntry("rice", 100)) }
        assertEquals(116, diary.actualKcal())
    }

    @Test fun unreadableStateIsNotOverwritten() {
        file.writeText("{broken")
        val diary = open()
        assertNotNull(diary.message)
        instrumentation.runOnMainSync { diary.save({ addExamplePlans() }) }
        assertEquals("{broken", file.readText())
        assertEquals(0, diary.plannedKcal())
    }

    @Test fun rotatedLargePhotoIsSampledAndOriented() {
        val uri = newMealPhoto(context)
        val bitmap = Bitmap.createBitmap(3200, 800, Bitmap.Config.ARGB_8888)
        context.contentResolver.openOutputStream(uri)!!.use { assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it)) }
        bitmap.recycle()
        context.contentResolver.openFileDescriptor(uri, "rw")!!.use {
            val exif = ExifInterface(it.fileDescriptor)
            exif.setAttribute(ExifInterface.TAG_ORIENTATION, "6")
            exif.saveAttributes()
        }
        val decoded = readMealPhoto(context, uri)
        assertEquals(400, decoded.width)
        assertEquals(1600, decoded.height)
    }

    @Test fun fullReportAndSpreadsheetEscaping() {
        val diary = open()
        diary.commit {
            val id = addCustomFood("燕麦,\"测试\"与无糖酸奶混合坚果水果谷物包装食品长名称示例", "主食", 110.0, 5.0, 15.0, 3.0, "测试")
            val formula = addCustomFood("=1+2", "主食", 80.0, 2.0, 13.0, 2.0, "测试")
            repeat(30) { addIndependentActual(FoodEntry(when (it) { 0 -> id; 29 -> formula; else -> foods[it % 15].id }, 30 + it)) }
        }
        val snapshot = diary.reportSnapshot()
        val csv = FitBiteReportExporter.writeCsv(context, snapshot)
        val pdf = FitBiteReportExporter.writePdf(context, snapshot)
        assertEquals(31, csv.readLines().size)
        assertTrue(csv.readText().startsWith("\uFEFF日期,"))
        assertTrue(csv.readText().contains("燕麦,\"\"测试\"\""))
        assertTrue(csv.readText().contains("\"'=1+2\""))
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", pdf)
        PdfRenderer(context.contentResolver.openFileDescriptor(uri, "r")!!).use { assertEquals(3, it.pageCount) }
        pdf.copyTo(File(context.cacheDir, "test-report.pdf"), overwrite = true)
        csv.copyTo(File(context.cacheDir, "test-report.csv"), overwrite = true)
    }
}
