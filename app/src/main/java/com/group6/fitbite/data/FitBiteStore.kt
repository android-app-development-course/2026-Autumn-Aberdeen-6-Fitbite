package com.group6.fitbite.data

import android.content.Context
import androidx.compose.runtime.getValue
import android.util.AtomicFile
import androidx.compose.runtime.snapshots.Snapshot
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale
import java.util.UUID

data class Food(
    val id: String,
    val name: String,
    val category: String,
    val emoji: String,
    val calories: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val source: String = "通用估算条目"
)

data class FoodEntry(val foodId: String, val grams: Int)
data class MealPlan(
    val id: String,
    val name: String,
    val time: String,
    val emoji: String,
    val entries: List<FoodEntry>
)
data class ActualRecord(
    val id: String,
    val planId: String?,
    val name: String,
    val emoji: String,
    val entries: List<FoodEntry>
)
data class MealTemplate(
    val id: String,
    val name: String,
    val emoji: String,
    val entries: List<FoodEntry>
)
data class DayData(
    val plans: List<MealPlan>,
    val records: List<ActualRecord>,
    val trainingDay: Boolean
)

enum class FoodFlow { PLAN, ACTUAL }

data class ReportDay(
    val date: LocalDate,
    val plannedKcal: Int,
    val actualKcal: Int?,
    val recordCount: Int,
    val protein: Int,
    val carbs: Int,
    val fat: Int
)

data class ReportFoodLine(
    val date: LocalDate,
    val meal: String,
    val food: String,
    val grams: Int,
    val kcal: Int,
    val protein: Int,
    val carbs: Int,
    val fat: Int
)

data class ReportSnapshot(
    val generatedAt: LocalDateTime,
    val weekStart: LocalDate,
    val weekEnd: LocalDate,
    val goalKcal: Int?,
    val goalStyle: String,
    val days: List<ReportDay>,
    val foodLines: List<ReportFoodLine>
) {
    val recordedDays: Int get() = days.count { it.actualKcal != null }
    val totalActualKcal: Int get() = days.sumOf { it.actualKcal ?: 0 }
    val averageActualKcal: Int? get() = if (recordedDays == 0) null else totalActualKcal / recordedDays
    val totalProtein: Int get() = days.filter { it.actualKcal != null }.sumOf { it.protein }
    val totalCarbs: Int get() = days.filter { it.actualKcal != null }.sumOf { it.carbs }
    val totalFat: Int get() = days.filter { it.actualKcal != null }.sumOf { it.fat }
}

class FitBiteStore(context: Context, private val stateFile: AtomicFile = AtomicFile(File(context.filesDir, "fitbite.json"))) {
    private val prefs = context.getSharedPreferences("fitbite_local_demo", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    var saving by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    private var readFailed = false

    fun clearMessage() { message = null }

    // Keep changes isolated until the new file has been written successfully.
    fun save(change: FitBiteStore.() -> Unit, onSaved: () -> Unit = {}) {
        if (saving) return
        if (readFailed) {
            message = "本地数据读取失败，已保留原文件。请检查存储后重新打开应用。"
            return
        }
        saving = true
        scope.launch {
            val draft = Snapshot.takeMutableSnapshot()
            try {
                withContext(Dispatchers.IO) {
                    draft.enter {
                        change()
                        encode().toByteArray(Charsets.UTF_8)
                    }.also { data ->
                        val output = stateFile.startWrite()
                        try {
                            output.write(data)
                            output.fd.sync()
                            stateFile.finishWrite(output)
                            check(stateFile.readFully().contentEquals(data))
                        } catch (error: Exception) {
                            stateFile.failWrite(output)
                            throw error
                        }
                    }
                }
                draft.apply().check()
            } catch (_: Exception) {
                message = "保存失败，输入已保留。请检查可用空间后重试。"
                return@launch
            } finally {
                draft.dispose()
                saving = false
            }
            onSaved()
        }
    }
    private val builtInFoods: List<Food> = listOf(
        Food("rice", "米饭（熟）", "主食", "🍚", 116.0, 2.6, 25.9, 0.3),
        Food("chicken", "鸡胸肉（熟）", "蛋白质", "🍗", 165.0, 31.0, 0.0, 3.6),
        Food("broccoli", "西兰花（熟）", "蔬菜", "🥦", 35.0, 2.4, 7.2, 0.4),
        Food("oats", "燕麦片", "主食", "🥣", 389.0, 16.9, 66.3, 6.9),
        Food("yogurt", "无糖希腊酸奶", "蛋白质", "🥛", 73.0, 10.0, 3.9, 1.9),
        Food("banana", "香蕉", "水果", "🍌", 89.0, 1.1, 22.8, 0.3),
        Food("egg", "鸡蛋（水煮）", "蛋白质", "🥚", 155.0, 13.0, 1.1, 11.0),
        Food("apple", "苹果", "水果", "🍎", 52.0, 0.3, 13.8, 0.2),
        Food("milk", "纯牛奶", "蛋白质", "🥛", 61.0, 3.2, 4.8, 3.3),
        Food("salmon", "三文鱼（熟）", "蛋白质", "🐟", 208.0, 20.4, 0.0, 13.4),
        Food("potato", "土豆（熟）", "主食", "🥔", 87.0, 1.9, 20.1, 0.1),
        Food("tofu", "北豆腐", "蛋白质", "🧈", 84.0, 8.1, 4.2, 4.2),
        Food("toast", "全麦吐司", "主食", "🍞", 247.0, 13.0, 41.0, 4.2),
        Food("beef", "牛肉（瘦）", "蛋白质", "🥩", 250.0, 26.0, 0.0, 15.0),
        Food("spinach", "菠菜（熟）", "蔬菜", "🥬", 23.0, 3.0, 3.8, 0.3)
    )
    val customFoods = mutableStateListOf<Food>()
    val foods: List<Food> get() = builtInFoods + customFoods
    val favoriteIds = mutableStateListOf<String>()
    val templates = mutableStateListOf<MealTemplate>()
    private val days = mutableStateMapOf<String, DayData>()
    var dayKey by mutableStateOf(LocalDate.now().toString())
        private set
    var dailyGoal by mutableStateOf<Int?>(null)
        private set
    var goalStyle by mutableStateOf("灵活记录")
        private set

    val plans: List<MealPlan> get() = ensureDay(dayKey).plans
    val records: List<ActualRecord> get() = ensureDay(dayKey).records
    val trainingDay: Boolean get() = ensureDay(dayKey).trainingDay

    init { loadOrSeed() }

    fun food(id: String): Food = foods.first { it.id == id }
    fun plan(id: String): MealPlan? = plans.firstOrNull { it.id == id }
    fun actualForPlan(id: String): ActualRecord? = records.firstOrNull { it.planId == id }
    fun plannedCalories(plan: MealPlan): Int = total(plan.entries)
    fun actualCalories(record: ActualRecord): Int = total(record.entries)
    fun actualKcal(): Int = records.sumOf { actualCalories(it) }
    fun plannedKcal(): Int = plans.sumOf { plannedCalories(it) }
    fun amount(items: List<FoodEntry>, field: (Food) -> Double): Int =
        NutritionMath.total(items) { entry -> field(food(entry.foodId)) }
    fun total(items: List<FoodEntry>): Int = amount(items) { it.calories }
    fun protein(items: List<FoodEntry>): Int = amount(items) { it.protein }
    fun carbs(items: List<FoodEntry>): Int = amount(items) { it.carbs }
    fun fat(items: List<FoodEntry>): Int = amount(items) { it.fat }
    fun grams(items: List<FoodEntry>): Int = items.sumOf { it.grams }

    fun weeklyActuals(): List<Pair<LocalDate, Int?>> {
        val end = LocalDate.parse(dayKey)
        return (6 downTo 0).map { offset ->
            val date = end.minusDays(offset.toLong())
            val day = days[date.toString()]
            date to day?.records?.takeIf { it.isNotEmpty() }?.sumOf { total(it.entries) }
        }
    }

    fun reportSnapshot(): ReportSnapshot {
        val end = LocalDate.parse(dayKey)
        val start = end.minusDays(6)
        val reportDays = (0..6).map { offset ->
            val date = start.plusDays(offset.toLong())
            val day = days[date.toString()]
            val records = day?.records.orEmpty()
            val entries = records.flatMap { it.entries }
            ReportDay(
                date = date,
                plannedKcal = day?.plans?.sumOf { total(it.entries) } ?: 0,
                actualKcal = if (records.isEmpty()) null else total(entries),
                recordCount = records.size,
                protein = protein(entries),
                carbs = carbs(entries),
                fat = fat(entries)
            )
        }
        val lines = buildList {
            for (offset in 0..6) {
                val date = start.plusDays(offset.toLong())
                val day = days[date.toString()] ?: continue
                day.records.forEach { record ->
                    record.entries.forEach { entry ->
                        val item = food(entry.foodId)
                        add(ReportFoodLine(
                            date = date,
                            meal = record.name,
                            food = item.name,
                            grams = entry.grams,
                            kcal = total(listOf(entry)),
                            protein = amount(listOf(entry)) { it.protein },
                            carbs = amount(listOf(entry)) { it.carbs },
                            fat = amount(listOf(entry)) { it.fat }
                        ))
                    }
                }
            }
        }
        return ReportSnapshot(
            generatedAt = LocalDateTime.now(),
            weekStart = start,
            weekEnd = end,
            goalKcal = dailyGoal,
            goalStyle = goalStyle,
            days = reportDays,
            foodLines = lines
        )
    }

    fun addCustomFood(name: String, category: String, kcal: Double, protein: Double,
        carbs: Double, fat: Double, source: String): String {
        val id = UUID.randomUUID().toString()
        customFoods.add(Food(id, name.trim(), category, "🍽️", kcal, protein, carbs, fat,
            source.trim().ifBlank { "用户包装标签" }))
        return id
    }

    fun updateIndependent(recordId: String, entries: List<FoodEntry>) {
        val day = ensureDay(dayKey)
        days[dayKey] = day.copy(records = day.records.map {
            if (it.id == recordId && it.planId == null) it.copy(entries = entries) else it
        })
    }

    fun setGoal(value: Int?, style: String) {
        dailyGoal = value?.coerceIn(800, 5000)
        goalStyle = style
    }

    fun selectDate(date: LocalDate) {
        val key = date.toString()
        dayKey = key
    }

    fun setTrainingDay(value: Boolean) {
        val day = ensureDay(dayKey)
        days[dayKey] = day.copy(trainingDay = value)
    }

    fun addPlanEntry(mealId: String, entry: FoodEntry) {
        val day = ensureDay(dayKey)
        val plans = day.plans.map { meal ->
            if (meal.id == mealId) {
                val existing = meal.entries.firstOrNull { it.foodId == entry.foodId }
                meal.copy(entries = if (existing == null) meal.entries + entry else meal.entries.map {
                    if (it.foodId == entry.foodId) it.copy(grams = it.grams + entry.grams) else it
                })
            } else meal
        }
        days[dayKey] = day.copy(plans = plans)
    }

    fun editPlanEntry(mealId: String, foodId: String, grams: Int) {
        require(grams in 0..2000)
        val day = ensureDay(dayKey)
        val plans = day.plans.map { meal ->
            if (meal.id == mealId) meal.copy(entries = meal.entries.mapNotNull {
                if (it.foodId != foodId) it else if (grams == 0) null else it.copy(grams = grams)
            })
            else meal
        }
        days[dayKey] = day.copy(plans = plans)
    }

    /** Upsert by planned meal, so reopening and confirming edits one record instead of duplicating it. */
    fun logPlanMeal(meal: MealPlan, entries: List<FoodEntry>) {
        val day = ensureDay(dayKey)
        val existing = day.records.firstOrNull { it.planId == meal.id }
        val portions = entries.filter { it.grams > 0 }
        require(portions.isNotEmpty())
        val record = ActualRecord(existing?.id ?: UUID.randomUUID().toString(),
            meal.id, meal.name, meal.emoji, portions)
        val updated = if (existing == null) day.records + record
            else day.records.map { if (it.id == existing.id) record else it }
        days[dayKey] = day.copy(records = updated)
    }

    fun addIndependentActual(entry: FoodEntry) {
        val day = ensureDay(dayKey)
        val record = ActualRecord(UUID.randomUUID().toString(), null,
            "独立加餐", "🍊", listOf(entry))
        days[dayKey] = day.copy(records = day.records + record)
    }

    fun removeRecord(recordId: String) {
        val day = ensureDay(dayKey)
        days[dayKey] = day.copy(records = day.records.filterNot { it.id == recordId })
    }

    fun toggleFavorite(foodId: String) {
        if (foodId in favoriteIds) favoriteIds.remove(foodId) else favoriteIds.add(foodId)
    }

    fun saveTemplate(meal: MealPlan) {
        if (meal.entries.isEmpty()) return
        val existing = templates.indexOfFirst { it.name == meal.name }
        if (existing < 0) {
            templates.add(MealTemplate(UUID.randomUUID().toString(), meal.name,
                meal.emoji, meal.entries.toList()))
        } else templates[existing] = templates[existing].copy(entries = meal.entries.toList())
    }

    fun copyTemplate(template: MealTemplate, mealId: String) {
        val day = ensureDay(dayKey)
        val plans = day.plans.map { meal ->
            if (meal.id == mealId) meal.copy(entries = template.entries.toList()) else meal
        }
        days[dayKey] = day.copy(plans = plans)
    }

    private fun ensureDay(key: String): DayData {
        days[key]?.let { return it }
        return emptyDay()
    }

    private fun emptyDay() = DayData(
        plans = listOf(
            MealPlan("breakfast", "早餐", "08:30", "🌤️", emptyList()),
            MealPlan("lunch", "午餐", "12:20", "🍱", emptyList()),
            MealPlan("snack", "加餐", "16:00", "🍊", emptyList()),
            MealPlan("dinner", "晚餐", "19:00", "🌙", emptyList())
        ), records = emptyList(), trainingDay = true
    )

    fun addExamplePlans() {
        val day = ensureDay(dayKey)
        require(day.plans.all { it.entries.isEmpty() })
        days[dayKey] = day.copy(
        plans = listOf(
            MealPlan("breakfast", "早餐", "08:30", "🌤️", listOf(
                FoodEntry("oats", 50), FoodEntry("yogurt", 120), FoodEntry("banana", 60)
            )),
            MealPlan("lunch", "午餐", "12:20", "🍱", listOf(
                FoodEntry("rice", 150), FoodEntry("chicken", 100), FoodEntry("broccoli", 100)
            )),
            MealPlan("snack", "加餐", "16:00", "🍊", listOf(
                FoodEntry("apple", 150), FoodEntry("milk", 200)
            )),
            MealPlan("dinner", "晚餐", "19:00", "🌙", listOf(
                FoodEntry("rice", 120), FoodEntry("salmon", 100), FoodEntry("spinach", 120)
            ))
        ))
    }

    private fun loadOrSeed() {
        try {
            val encoded = if (stateFile.baseFile.exists() || File(stateFile.baseFile.path + ".bak").exists()) {
                stateFile.readFully().toString(Charsets.UTF_8)
            } else prefs.getString("state", null)
            if (encoded == null) {
                templates.add(MealTemplate("breakfast-template", "训练前早餐", "🥣",
                    listOf(FoodEntry("oats", 50), FoodEntry("yogurt", 120), FoodEntry("banana", 60))))
                favoriteIds.addAll(listOf("rice", "oats", "egg"))
                return
            }
            val root = JSONObject(encoded)
            val custom = root.optJSONArray("customFoods") ?: JSONArray()
            for (i in 0 until custom.length()) {
                val f = custom.getJSONObject(i)
                customFoods.add(Food(f.getString("id"), f.getString("name"), f.getString("category"),
                    "🍽️", f.getDouble("kcal"), f.getDouble("p"), f.getDouble("c"), f.getDouble("f"), f.getString("source")))
            }
            dailyGoal = root.optInt("goal", 2200).takeIf { it > 0 }
            goalStyle = root.optString("goalStyle", "灵活记录")
            val dayArray = root.getJSONArray("days")
            for (i in 0 until dayArray.length()) {
                val row = dayArray.getJSONObject(i)
                val key = row.getString("key")
                val plans = parsePlans(row.getJSONArray("plans"))
                require(plans.map { it.id }.toSet() == emptyDay().plans.map { it.id }.toSet())
                val records = parseRecords(row.getJSONArray("records"))
                days[key] = DayData(plans, records, row.optBoolean("training", true))
            }
            val favs = root.optJSONArray("favorites") ?: JSONArray()
            for (i in 0 until favs.length()) favoriteIds.add(favs.getString(i))
            val savedTemplates = root.optJSONArray("templates") ?: JSONArray()
            for (i in 0 until savedTemplates.length()) {
                val row = savedTemplates.getJSONObject(i)
                templates.add(MealTemplate(row.getString("id"), row.getString("name"),
                    row.getString("emoji"), parseEntries(row.optJSONArray("entries") ?: JSONArray())))
            }
        } catch (_: Exception) {
            readFailed = true
            message = "读取记录失败，原文件已保留。请检查存储后重新打开应用。"
            days.clear()
            customFoods.clear()
            favoriteIds.clear()
            templates.clear()
        }
    }

    private fun parsePlans(array: JSONArray) = buildList {
        for (i in 0 until array.length()) {
            val row = array.getJSONObject(i)
            add(MealPlan(row.getString("id"), row.getString("name"), row.getString("time"),
                row.getString("emoji"), parseEntries(row.optJSONArray("entries") ?: JSONArray())))
        }
    }

    private fun parseRecords(array: JSONArray) = buildList {
        for (i in 0 until array.length()) {
            val row = array.getJSONObject(i)
            val items = parseEntries(row.getJSONArray("entries"))
            if (items.isEmpty()) continue
            add(ActualRecord(row.getString("id"), row.optString("planId").takeIf { it.isNotEmpty() },
                row.getString("name"), row.getString("emoji"),
                items))
        }
    }

    private fun parseEntries(array: JSONArray) = buildList {
        for (i in 0 until array.length()) {
            val row = array.getJSONObject(i)
            val entry = FoodEntry(row.getString("food"), row.getInt("grams"))
            require(foods.any { it.id == entry.foodId })
            if (entry.grams > 0) add(entry)
        }
    }

    private fun entriesJson(entries: List<FoodEntry>) = JSONArray().apply {
        entries.forEach { put(JSONObject().put("food", it.foodId).put("grams", it.grams)) }
    }

    private fun encode(): String {
        val root = JSONObject()
            .put("goal", dailyGoal ?: -1)
            .put("goalStyle", goalStyle)
        root.put("customFoods", JSONArray().apply { customFoods.forEach { f ->
            put(JSONObject().put("id",f.id).put("name",f.name).put("category",f.category)
                .put("kcal",f.calories).put("p",f.protein).put("c",f.carbs).put("f",f.fat).put("source",f.source))
        } })
        val allDays = JSONArray()
        days.forEach { (key, value) ->
            val plans = JSONArray().apply {
                value.plans.forEach { meal -> put(JSONObject()
                    .put("id", meal.id).put("name", meal.name).put("time", meal.time)
                    .put("emoji", meal.emoji).put("entries", entriesJson(meal.entries)))
            }
            }
            val records = JSONArray().apply {
                value.records.forEach { record -> put(JSONObject()
                    .put("id", record.id).put("planId", record.planId ?: "")
                    .put("name", record.name).put("emoji", record.emoji)
                    .put("entries", entriesJson(record.entries)))
            }
            }
            allDays.put(JSONObject().put("key", key).put("training", value.trainingDay)
                .put("plans", plans).put("records", records))
        }
        root.put("days", allDays)
        root.put("favorites", JSONArray().apply { favoriteIds.forEach(::put) })
        root.put("templates", JSONArray().apply {
            templates.forEach { put(JSONObject().put("id", it.id).put("name", it.name)
                .put("emoji", it.emoji).put("entries", entriesJson(it.entries))) }
        })
        return root.toString()
    }
}

fun Int.prettyKcal(): String = String.format(Locale.CHINA, "%,d", this)

/** Same per-100g rule used by meal cards, daily summaries and the edit screen. */
object NutritionMath {
    fun forPortion(per100g: Double, grams: Int): Int =
        (per100g * grams.coerceAtLeast(0) / 100.0).toInt()

    fun total(entries: List<FoodEntry>, per100g: (FoodEntry) -> Double): Int =
        entries.sumOf { forPortion(per100g(it), it.grams) }
}
