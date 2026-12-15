package com.group6.fitbite.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.group6.fitbite.data.ActualRecord
import com.group6.fitbite.data.DayData
import com.group6.fitbite.data.FitBiteStore
import com.group6.fitbite.data.Food
import com.group6.fitbite.data.FoodEntry
import com.group6.fitbite.data.FoodFlow
import com.group6.fitbite.data.MealPlan
import com.group6.fitbite.data.MealTemplate
import com.group6.fitbite.data.prettyKcal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen(store: FitBiteStore, onMeal: (String) -> Unit, onPlan: () -> Unit,
    onRecap: () -> Unit, onFood: () -> Unit,
    onGoal: () -> Unit, onRecord: (String) -> Unit) {
    val date = LocalDate.parse(store.dayKey)
    val entries = store.records.flatMap { it.entries }
    Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState())
        .padding(horizontal = 21.dp, vertical = 15.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FitLogo(39.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("fitbite", fontSize = 20.sp, color = Ink, fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-.6).sp)
                Text("EAT WITH A PLAN", fontSize = 8.sp, letterSpacing = 1.5.sp, color = Muted)
            }
            Tag(if (store.trainingDay) "TRAIN DAY" else "REST DAY",
                if (store.trainingDay) PaleGreen else PaleCoral,
                if (store.trainingDay) Forest else Coral)
            Spacer(Modifier.width(8.dp))
            PressButton("⚙", modifier = Modifier.size(42.dp), onClick = onGoal,
                outlined = true, height = 42.dp)
        }
        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow("${date.monthValue}月${date.dayOfMonth}日  ·  ${weekday(date)}")
            Spacer(Modifier.width(8.dp))
            AccentDot(Leaf, Modifier.size(7.dp))
            Spacer(Modifier.width(5.dp))
            Text("一眼看清计划与实际", fontSize = 11.sp, color = Muted)
        }
        Spacer(Modifier.height(8.dp))
        if (date != LocalDate.now()) TextButton(onClick = { store.selectDate(LocalDate.now()) }) { Text("回到今天", color = Forest) }
        Text(if (date == LocalDate.now()) "今天，吃得\n心里有数。" else "${date.monthValue}月${date.dayOfMonth}日的饮食", fontSize = 34.sp, lineHeight = 38.sp,
            fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.2).sp, color = Ink)
        Spacer(Modifier.height(17.dp))
        EnergyHero(store.actualKcal(), store.dailyGoal,
            store.plannedKcal(), entries, store)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MacroCard("蛋白质", store.protein(entries), 135, Coral, "g")
            MacroCard("碳水", store.carbs(entries), 255, Forest, "g")
            MacroCard("脂肪", store.fat(entries), 70, Color(0xFF8987D5), "g")
        }
        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("当日餐桌", fontSize = 19.sp, fontWeight = FontWeight.Bold,
                color = Ink, modifier = Modifier.weight(1f))
            TextButton(onClick = onPlan) {
                Text("看整天计划  ↗", color = Forest, fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold)
            }
        }
        Text("计划照旧保留，记录跟着实际份量走。", fontSize = 11.sp, color = Muted)
        Spacer(Modifier.height(11.dp))
        store.plans.forEachIndexed { index, meal ->
            val actual = store.actualForPlan(meal.id)
            MealCard(meal, actual, store) {
                onMeal(meal.id)
            }
            Spacer(Modifier.height(9.dp))
        }
        store.records.filter { it.planId == null }.forEach { record ->
            Card(onClick = { onRecord(record.id) }, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Paper)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    RoundBadge(record.emoji, PaleCoral, Forest)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(record.entries.joinToString { store.food(it.foodId).name }, fontSize=13.sp, color=Ink, fontWeight=FontWeight.Bold)
                        Text("独立加餐 · ${store.actualCalories(record)} kcal · 点开修改", fontSize=10.sp, color=Muted)
                    }
                    Text("›", color=Forest, fontSize=22.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            PressButton("＋  记录一项加餐", modifier = Modifier.weight(1f),
                onClick = onFood, outlined = true, height = 49.dp)
            PressButton("看七天 ↗", modifier = Modifier.weight(.74f),
                onClick = onRecap, height = 49.dp, background = Leaf, foreground = Ink)
        }
        Spacer(Modifier.height(15.dp))
        Text("营养数值为通用估算，包装食品以标签为准。",
            fontSize = 9.sp, lineHeight = 13.sp, color = Muted)
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun EnergyHero(actual: Int, goal: Int?, planned: Int, entries: List<FoodEntry>,
    store: FitBiteStore) {
    CardShell(Modifier.fillMaxWidth(), color = Forest, radius = 27.dp) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AccentDot(Leaf)
                        Spacer(Modifier.width(7.dp))
                        Eyebrow("已实际记录", color = Color(0xFFC6D1C7))
                    }
                    Spacer(Modifier.height(7.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        AnimatedContent(actual, transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(100))
                        }, label = "actualKcalNumber") { value ->
                            Text(if (entries.isEmpty()) "未记录" else value.prettyKcal(), fontSize = 32.sp, lineHeight = 40.sp,
                                fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.0).sp,
                                color = Color.White)
                        }
                        if (entries.isNotEmpty()) Text(" kcal", fontSize = 12.sp, color = Color(0xFFC6D1C7),
                            modifier = Modifier.padding(bottom = 5.dp))
                    }
                    Text(goal?.let { "个人目标 ${it.prettyKcal()} kcal" } ?: "没有设置摄入目标",
                        fontSize = 11.sp,
                        color = Color(0xFFD2DBD1))
                }
                    CalorieRing(actual, if (entries.isEmpty()) 0 else goal ?: 0, size = 79.dp)
            }
            Spacer(Modifier.height(15.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Eyebrow("按实际估算", color = Color(0xFFC6D1C7))
                    Spacer(Modifier.height(3.dp))
                    Text("${store.records.size} 餐已记录", color = Color.White,
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Eyebrow("当日计划", color = Color(0xFFC6D1C7))
                    Spacer(Modifier.height(3.dp))
                    Text("${planned.prettyKcal()} kcal", color = Leaf,
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(12.dp))
            val progress by animateFloatAsState(if (goal == null || goal <= 0) 0f else
                (actual.toFloat()/goal).coerceIn(0f,1f), spring(stiffness=Spring.StiffnessLow),
                label="dailyCalorieProgress")
            Canvas(Modifier.fillMaxWidth().height(6.dp)) {
                drawRoundRect(Color(0xFF426055), cornerRadius=androidx.compose.ui.geometry.CornerRadius(size.height/2))
                drawRoundRect(Leaf, size=androidx.compose.ui.geometry.Size(size.width*progress,size.height),
                    cornerRadius=androidx.compose.ui.geometry.CornerRadius(size.height/2))
            }
        }
    }
}

@Composable
private fun MealCard(meal: MealPlan, record: ActualRecord?, store: FitBiteStore,
    onClick: () -> Unit) {
    val shape = RoundedCornerShape(21.dp)
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = shape,
        colors = CardDefaults.cardColors(containerColor = Paper),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            RoundBadge(meal.emoji,
                if (record != null) PaleGreen else Color(0xFFF1EEE5), Ink, 43.dp)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(meal.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Ink)
                    Spacer(Modifier.width(7.dp))
                    Text(meal.time, fontSize = 10.sp, color = Muted)
                }
                Spacer(Modifier.height(4.dp))
                val kcal = if (record != null) store.actualCalories(record) else store.plannedCalories(meal)
                Text(when {
                    record != null -> "实际 ${kcal} kcal · 点开编辑"
                    meal.entries.isEmpty() -> "还没安排食物"
                    else -> "计划 ${kcal} kcal · 尚未记录"
                }, fontSize = 10.sp, color = Muted)
            }
            Column(horizontalAlignment = Alignment.End) {
                Tag(if (record != null) "已记录" else if (meal.entries.isEmpty()) "待规划" else "计划中",
                    if (record != null) PaleGreen else Color(0xFFF0EEE6),
                    if (record != null) Forest else Muted)
                Spacer(Modifier.height(3.dp))
                Text("打开  ›", fontSize = 10.sp, color = Forest)
            }
        }
    }
}

@Composable
fun PlanScreen(store: FitBiteStore, onMeal: (String) -> Unit,
    onAddFood: (String) -> Unit) {
    val date = LocalDate.parse(store.dayKey)
    var pendingTemplate by remember { mutableStateOf<MealTemplate?>(null) }
    var templateMessage by remember(date) { mutableStateOf("") }
    pendingTemplate?.let { template ->
        AlertDialog(onDismissRequest = { pendingTemplate = null },
            title = { Text("复用到哪一餐？") },
            text = { Column {
                Text("${date.monthValue}月${date.dayOfMonth}日 · ${template.name}\n替换该餐计划，保留已有实际记录。", fontSize=13.sp)
                Spacer(Modifier.height(12.dp))
                store.plans.forEach { meal ->
                    TextButton(onClick = {
                        store.save({ copyTemplate(template, meal.id) }) {
                            templateMessage = "已复用到${meal.name}"
                            pendingTemplate = null
                        }
                    }) { Text("${meal.emoji}  ${meal.name}  ${meal.time}", color=Forest) }
                }
            } }, confirmButton = { TextButton(onClick = { pendingTemplate=null }) { Text("取消") } })
    }
    Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState())
        .padding(horizontal = 21.dp, vertical = 16.dp)) {
        TopBar("餐食计划", "把想吃的写下来，实际份量可以再调整。",
            action = { Tag(if (store.trainingDay) "训练日" else "休息日",
                if (store.trainingDay) PaleGreen else PaleCoral,
                if (store.trainingDay) Forest else Coral) })
        DateStrip(date, store::selectDate)
        Spacer(Modifier.height(15.dp))
        Row(Modifier.fillMaxWidth().padding(3.dp).clip(RoundedCornerShape(18.dp))
            .background(Color(0xFFEAE7DD)).padding(3.dp)) {
            TogglePill("力量训练日", store.trainingDay, Modifier.weight(1f)) { store.save({ setTrainingDay(true) }) }
            TogglePill("休息日", !store.trainingDay, Modifier.weight(1f)) { store.save({ setTrainingDay(false) }) }
        }
        Spacer(Modifier.height(19.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Eyebrow("PLAN · ACTUAL", color = Forest)
                Text("四餐，分别管理。", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink)
            }
            Tag("计划 ${store.plannedKcal().prettyKcal()} kcal")
        }
        Spacer(Modifier.height(11.dp))
        if (store.plans.all { it.entries.isEmpty() }) {
            TextButton(onClick = { store.save({ addExamplePlans() }) }) { Text("使用示例四餐计划", color = Forest) }
        }
        store.plans.forEach { meal ->
            PlanMealCard(meal, store) { onMeal(meal.id) }
            Spacer(Modifier.height(9.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("常吃餐，可以直接复用。", fontSize = 17.sp, fontWeight = FontWeight.Bold,
                color = Ink, modifier = Modifier.weight(1f))
            Text("${store.templates.size} 个模板", fontSize = 10.sp, color = Muted)
        }
        Spacer(Modifier.height(8.dp))
        store.templates.forEach { template ->
            TemplateCard(template, store) { pendingTemplate = template }
            Spacer(Modifier.height(8.dp))
        }
        if (templateMessage.isNotEmpty()) Text(templateMessage, color=Forest, fontSize=12.sp)
        Spacer(Modifier.height(8.dp))
        PressButton("＋  搜索食物，加入午餐计划", onClick = { onAddFood("lunch") },
            trailing = "↗", background = Forest, height = 52.dp)
        Spacer(Modifier.height(14.dp))
        Text("计划与实际记录分开保存，摄入合计只统计实际记录。",
            fontSize = 10.sp, color = Muted)
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun DateStrip(date: LocalDate, onChoose: (LocalDate) -> Unit) {
    val monday = date.with(DayOfWeek.MONDAY)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { onChoose(date.minusWeeks(1)) }) { Text("上周", color = Forest) }
        Text(date.format(DateTimeFormatter.ofPattern("yyyy年M月d日")), Modifier.weight(1f),
            textAlign = TextAlign.Center, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
        TextButton(onClick = { onChoose(date.plusWeeks(1)) }) { Text("下周", color = Forest) }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        (0..6).forEach { offset ->
            val day = monday.plusDays(offset.toLong())
            val active = day == date
            androidx.compose.material3.Surface(
                onClick = { onChoose(day) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(17.dp),
                color = if (active) Forest else Color.Transparent) {
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(weekdayShort(day), fontSize = 9.sp,
                        color = if (active) Color(0xFFDAE2D8) else Muted)
                    Spacer(Modifier.height(4.dp))
                    Text("${day.dayOfMonth}", fontSize = 15.sp,
                        color = if (active) Color.White else Ink,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                }
            }
        }
    }
    if (date != LocalDate.now()) TextButton(onClick = { onChoose(LocalDate.now()) }) {
        Text("回到今天", color = Forest, fontSize = 12.sp)
    }
}

@Composable
private fun TogglePill(text: String, selected: Boolean, modifier: Modifier = Modifier,
    onClick: () -> Unit) {
    androidx.compose.material3.Surface(onClick = onClick, modifier = modifier,
        shape = RoundedCornerShape(15.dp), color = if (selected) Paper else Color.Transparent) {
        Text(text, modifier = Modifier.padding(vertical = 11.dp), textAlign = TextAlign.Center,
            fontSize = 12.sp, color = if (selected) Forest else Muted,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
private fun PlanMealCard(meal: MealPlan, store: FitBiteStore, onClick: () -> Unit) {
    val actual = store.actualForPlan(meal.id)
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(21.dp),
        colors = CardDefaults.cardColors(containerColor = Paper),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)) {
        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundBadge(meal.emoji, if (actual != null) PaleGreen else PaleCoral, Ink, 42.dp)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(meal.name, fontSize = 14.sp, color = Ink, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(7.dp))
                    Text(meal.time, fontSize = 10.sp, color = Muted)
                }
                Spacer(Modifier.height(4.dp))
                Text(if (meal.entries.isEmpty()) "点开添加食物"
                    else "${meal.entries.size} 项 · ${store.plannedCalories(meal)} kcal 计划",
                    fontSize = 10.sp, color = Muted)
            }
            Column(horizontalAlignment = Alignment.End) {
                Tag(if (actual == null) "未记录" else "已记录",
                    if (actual == null) PaleCoral else PaleGreen,
                    if (actual == null) Coral else Forest)
                Spacer(Modifier.height(3.dp))
                Text("›", color = Forest, fontSize = 20.sp)
            }
        }
    }
}

@Composable
private fun TemplateCard(template: MealTemplate, store: FitBiteStore, onCopy: () -> Unit) {
    CardShell(Modifier.fillMaxWidth(), color = Color(0xFFE9EADB), radius = 19.dp) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically) {
            RoundBadge(template.emoji, Leaf, Forest, 40.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(template.name, color = Ink, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Spacer(Modifier.height(3.dp))
                Text("${template.entries.size} 项 · ${store.total(template.entries)} kcal 示例",
                    color = Muted, fontSize = 10.sp)
            }
            PressButton("复制", modifier = Modifier.width(80.dp), onClick = onCopy,
                height = 39.dp, background = Forest, foreground = Color.White)
        }
    }
}

@Composable
fun FoodLibraryScreen(store: FitBiteStore, mode: FoodFlow, enabled: Boolean,
    onBack: () -> Unit, onSelectFood: (String) -> Unit, onCustom: () -> Unit,
    onRecognize: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("全部") }
    val filters = listOf("全部", "蛋白质", "主食", "蔬菜", "水果", "收藏")
    val foods = store.foods.filter { food ->
        val matchText = query.isBlank() || food.name.contains(query.trim(), ignoreCase = true)
        val matchFilter = when (filter) {
            "收藏" -> food.id in store.favoriteIds
            "全部" -> true
            else -> food.category == filter
        }
        matchText && matchFilter
    }
    Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState())
        .padding(horizontal = 21.dp, vertical = 16.dp)) {
        TopBar("食物库", if (mode == FoodFlow.PLAN) "选中食物会加入计划，不会计入已摄入。"
            else "${store.dayKey} · 实际加餐", onBack = onBack)
        OutlinedTextField(value = query, onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            shape = RoundedCornerShape(17.dp),
            placeholder = { Text("搜米饭、鸡蛋、燕麦…", color = Muted, fontSize = 13.sp) },
            leadingIcon = { Text("⌕", fontSize = 22.sp, color = Forest) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Paper, unfocusedContainerColor = Paper,
                unfocusedBorderColor = Line, focusedBorderColor = Forest))
        Spacer(Modifier.height(9.dp))
        PressButton("＋  添加包装标签食物", onClick=onCustom, outlined=true, height=45.dp)
        Spacer(Modifier.height(8.dp))
        AiRecognitionCard(onClick = onRecognize)
        Spacer(Modifier.height(9.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            filters.forEach { item ->
                FilterChip(selected = filter == item, onClick = { filter = item },
                    label = { Text(item, fontSize = 11.sp) },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Forest, selectedLabelColor = Color.White,
                        containerColor = Paper, labelColor = Muted))
            }
        }
        Spacer(Modifier.height(15.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow(if (filter == "收藏") "SAVED FOODS" else "LOCAL FOOD LIBRARY", color = Forest,
                modifier = Modifier.weight(1f))
            Text("${foods.size} 项 · 离线可用", fontSize = 10.sp, color = Muted)
        }
        Spacer(Modifier.height(9.dp))
        foods.forEach { food ->
            FoodResultCard(food, favorite = food.id in store.favoriteIds,
                onSelect = { if (enabled) onSelectFood(food.id) },
                onFavorite = { store.save({ toggleFavorite(food.id) }) })
            Spacer(Modifier.height(8.dp))
        }
        if (foods.isEmpty()) {
            CardShell(Modifier.fillMaxWidth(), color = Paper) {
                Text(if (filter == "收藏") "还没有收藏。点食物旁边的心形，常用条目会留在这里。"
                    else "没有找到这个名称。试试“米饭”或切换分类。",
                    Modifier.padding(17.dp), fontSize = 12.sp, color = Muted)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("每 100g 通用估算值 · 查看餐食标签与熟重信息后再选择。",
            fontSize = 9.sp, color = Muted)
    }
}

@Composable
private fun FoodResultCard(food: Food, favorite: Boolean, onSelect: () -> Unit,
    onFavorite: () -> Unit) {
    Card(onClick = onSelect, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(containerColor = Paper),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            RoundBadge(food.emoji, if (food.category == "蛋白质") PaleGreen else Color(0xFFF0EEE6), Ink, 43.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(food.name, fontSize = 13.sp, color = Ink, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    Tag(food.category, if (food.category == "蛋白质") PaleGreen else Color(0xFFF0EEE6),
                        if (food.category == "蛋白质") Forest else Muted)
                }
                Spacer(Modifier.height(4.dp))
                Text("${food.calories.toInt()} kcal · P ${food.protein.toInt()}g · 每100g",
                    fontSize = 10.sp, color = Muted)
            }
            PressButton(if (favorite) "♥" else "♡", modifier = Modifier.width(40.dp),
                onClick = onFavorite, outlined = true, height = 39.dp,
                foreground = if (favorite) Coral else Forest)
        }
    }
}

@Composable
fun FoodAmountScreen(store: FitBiteStore, foodId: String, flow: FoodFlow, mealId: String,
    enabled: Boolean, onBack: () -> Unit, onSaved: () -> Unit) {
    val food = store.food(foodId)
    var grams by rememberSaveable(foodId, flow) { mutableIntStateOf(100) }
    val estimated = store.total(listOf(FoodEntry(foodId, grams)))
    Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState())
        .padding(horizontal = 21.dp, vertical = 16.dp)) {
        TopBar("调整份量", "按熟重或包装标示输入克数；数字会即时更新。", onBack)
        Spacer(Modifier.height(6.dp))
        CardShell(Modifier.fillMaxWidth(), color = Forest, radius = 25.dp) {
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoundBadge(food.emoji, Leaf, Forest, 55.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(food.name, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text("${food.category}  ·  ${food.source}", color = Color(0xFFCAD6CC), fontSize = 10.sp)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Eyebrow("份量 / GRAMS", color = Color(0xFFC8D0C9))
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AmountStepper(grams, onChange = { grams = it })
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Text("$estimated", color = Leaf, fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold)
                        Text("kcal · 示例估算", color = Color(0xFFCAD6CC), fontSize = 10.sp)
                    }
                }
                Spacer(Modifier.height(15.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf(50, 100, 150, 200).forEach { quick ->
                        QuickAmount(quick, selected = grams == quick) { grams = quick }
                    }
                }
            }
        }
        Spacer(Modifier.height(13.dp))
        CardShell(Modifier.fillMaxWidth(), color = Paper, radius = 20.dp) {
            Column(Modifier.padding(15.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Eyebrow("ESTIMATED NUTRITION")
                        Spacer(Modifier.height(4.dp))
                        Text("${grams}g  ×  每100g数值 ÷ 100", fontSize = 12.sp, color = Ink,
                            fontWeight = FontWeight.Medium)
                    }
                    Tag("${store.protein(listOf(FoodEntry(foodId, grams)))}g 蛋白质")
                }
                Spacer(Modifier.height(11.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NutritionMini("蛋白质", store.protein(listOf(FoodEntry(foodId, grams))), "g", Coral)
                    NutritionMini("碳水", store.carbs(listOf(FoodEntry(foodId, grams))), "g", Forest)
                    NutritionMini("脂肪", store.fat(listOf(FoodEntry(foodId, grams))), "g", Color(0xFF8987D5))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        val existing = if (flow == FoodFlow.PLAN) store.plan(mealId)?.entries?.find { it.foodId == foodId }?.grams ?: 0 else 0
        if (existing > 0) Text("已计划 ${existing}g，合计 ${existing + grams}g（最多 2000g）", color = if (existing + grams > 2000) Coral else Forest)
        PressButton(if (flow == FoodFlow.PLAN) "加入${store.plan(mealId)?.name ?: "餐食"}计划" else "记入 ${store.dayKey} 的实际摄入",
            onClick = {
                val item = FoodEntry(foodId, grams)
                store.save({ if (flow == FoodFlow.PLAN) addPlanEntry(mealId, item) else addIndependentActual(item) }, onSaved)
            }, enabled = enabled && grams > 0 && existing + grams <= 2000, trailing = "↗", height = 56.dp)
        Spacer(Modifier.height(10.dp))
        Text(if (flow == FoodFlow.PLAN) "计划食物不会进入已摄入合计，吃完后再从餐次确认实际份量。"
            else "独立加餐 · 不影响计划",
            Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontSize = 10.sp,
            lineHeight = 14.sp, color = Muted)
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun AmountStepper(value: Int, onChange: (Int) -> Unit) {
    var edit by remember { mutableStateOf(false) }
    if(edit) NumericAmountDialog(value,{edit=false}, minimum = 1) { onChange(it);edit=false }
    Row(verticalAlignment = Alignment.CenterVertically) {
        PressButton("−", modifier = Modifier.width(41.dp), onClick = { onChange((value-10).coerceAtLeast(5)) },
            outlined = true, height = 42.dp, foreground = Leaf)
        Text("$value", modifier = Modifier.widthIn(min=48.dp).clickable { edit=true }.padding(horizontal=5.dp),
            textAlign = TextAlign.Center, color = Color.White, fontSize = 24.sp,
            fontWeight = FontWeight.Bold)
        PressButton("＋", modifier = Modifier.width(41.dp), onClick = { onChange((value+10).coerceAtMost(2000)) },
            background = Leaf, foreground = Forest, height = 42.dp)
        Spacer(Modifier.width(6.dp))
        Text("g", fontSize = 13.sp, color = Color.White)
    }
}

@Composable
private fun QuickAmount(value: Int, selected: Boolean, onClick: () -> Unit) {
    androidx.compose.material3.Surface(onClick = onClick, shape = RoundedCornerShape(13.dp),
        color = if (selected) Leaf else Color(0xFF2B5547)) {
        Text("${value}g", Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            fontSize = 10.sp, color = if (selected) Forest else Color.White,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
private fun RowScope.NutritionMini(label: String, value: Int, unit: String, color: Color) {
    Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0xFFF4F2EB))
        .padding(10.dp)) {
        AccentDot(color, Modifier.size(7.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 10.sp, color = Muted)
        Text("$value$unit", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
    }
}

@Composable
fun MealDetailScreen(store: FitBiteStore, meal: MealPlan, enabled: Boolean,
    onBack: () -> Unit, onAddFood: () -> Unit, onLogged: () -> Unit) {
    val saved = store.actualForPlan(meal.id)
    val displayEntries = meal.entries + (saved?.entries ?: emptyList()).filter { old ->
        meal.entries.none { it.foodId == old.foodId }
    }.map { it.copy(grams=0) }
    val initial = displayEntries.map { planned ->
        if (saved == null) planned else saved.entries.firstOrNull { it.foodId == planned.foodId }
            ?: planned.copy(grams = 0)
    }
    var changes by rememberSaveable(store.dayKey, meal.id) { mutableStateOf<Map<String, Int>>(emptyMap()) }
    val actualEntries = initial.map { it.copy(grams = changes[it.foodId] ?: it.grams) }
    var templateSaved by remember(meal.entries) { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    if (deleting && saved != null) DeleteRecordDialog({ deleting = false }) {
        store.save({ removeRecord(saved.id) }, onBack)
    }
    val planKcal = store.plannedCalories(meal)
    val actualKcal = store.total(actualEntries)
    Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState())
        .padding(horizontal = 21.dp, vertical = 16.dp)) {
        TopBar("${meal.emoji}  ${meal.name}", "${store.dayKey}  ·  ${meal.time}", onBack)
        CardShell(Modifier.fillMaxWidth(), color = Forest, radius = 23.dp) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Eyebrow("PLAN  /  ORIGINAL", color = Color(0xFFC8D0C9))
                    Spacer(Modifier.height(5.dp))
                    Text("${planKcal} kcal", color = Color.White, fontSize = 22.sp,
                        fontWeight = FontWeight.Bold)
                    Text("计划数据不会被实际记录覆盖。", color = Color(0xFFC8D0C9), fontSize = 10.sp)
                }
                RoundBadge("✓", Leaf, Forest, 38.dp)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("这餐实际吃了多少？", fontSize = 17.sp, color = Ink,
                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Tag("${actualEntries.count { it.grams > 0 }} 项")
        }
        Spacer(Modifier.height(5.dp))
        Text("点克数直接输入，或用 ＋ / − 微调；数值即时重算。", fontSize = 10.sp, color = Muted)
        Spacer(Modifier.height(9.dp))
        if (displayEntries.isEmpty()) {
            Card(onClick = onAddFood, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Paper),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("这餐还没有计划食物。先添加几项，再回来记录实际份量。",
                        Modifier.weight(1f), fontSize = 12.sp, color = Muted)
                    Spacer(Modifier.width(8.dp))
                    Text("›", fontSize = 20.sp, color = Forest)
                }
            }
        } else {
            displayEntries.forEachIndexed { index, planItem ->
                val food = store.food(planItem.foodId)
                val actualItem = actualEntries.getOrNull(index) ?: planItem
                key(food.id) { ActualEditRow(food = food, plannedGrams = planItem.grams,
                    actualGrams = actualItem.grams,
                    onChange = { grams -> changes = changes + (food.id to grams) },
                    onPlanChange = { grams, done -> store.save({ editPlanEntry(meal.id, food.id, grams) }, done) }) }
                Spacer(Modifier.height(8.dp))
            }
        }
        TextButton(onClick = onAddFood, modifier = Modifier.align(Alignment.Start)) {
            Text("＋  添加计划食物", color = Forest, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(4.dp))
        CardShell(Modifier.fillMaxWidth(), color = Color(0xFFECEADD), radius = 19.dp) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Eyebrow("计划与实际", color = Forest)
                    Spacer(Modifier.height(5.dp))
                    Text("${planKcal} → ${actualKcal} kcal", fontSize = 17.sp,
                        fontWeight = FontWeight.Bold, color = Ink)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("${actualKcal - planKcal} kcal", fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (actualKcal <= planKcal) Forest else Coral)
                    Text("差异", fontSize = 10.sp, color = Muted)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        PressButton(if (saved == null) "确认实际份量并记录" else "保存这次实际份量",
            onClick = {
                store.save({ logPlanMeal(meal, actualEntries) }, onLogged)
            }, enabled = enabled && actualEntries.any { it.grams > 0 }, trailing = "✓", height = 56.dp)
        Spacer(Modifier.height(8.dp))
        PressButton(if (templateSaved) "✓ 已保存为常吃餐模板" else "保存为常吃餐模板", onClick = { store.save({ saveTemplate(meal) }) { templateSaved = true } },
            outlined = true, enabled = meal.entries.isNotEmpty(), height = 48.dp)
        if (saved != null) TextButton(onClick = { deleting = true }, modifier=Modifier.fillMaxWidth()) {
            Text("删除这餐实际记录（保留计划）", color=Coral, fontSize=12.sp)
        }
        Spacer(Modifier.height(14.dp))
        Text("食物营养值为通用示例估算。保存后可再次打开同一餐进行编辑，不会重复计数。",
            fontSize = 9.sp, color = Muted, lineHeight = 13.sp)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun DeleteRecordDialog(onDismiss: () -> Unit, onDelete: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text("删除实际记录？") },
        text = { Text("原餐食计划会保留。") },
        confirmButton = { TextButton(onClick = onDelete) { Text("删除", color = Coral) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } })
}

@Composable
private fun ActualEditRow(food: Food, plannedGrams: Int, actualGrams: Int,
    onChange: (Int) -> Unit, onPlanChange: (Int, () -> Unit) -> Unit) {
    var edit by rememberSaveable { mutableStateOf(false) }
    var editingPlan by rememberSaveable { mutableStateOf(false) }
    if (editingPlan) NumericAmountDialog(plannedGrams, { editingPlan = false },
        title = "修改计划 · ${food.name}", plan = true) { grams ->
        onPlanChange(grams) { editingPlan = false }
    }
    if(edit) NumericAmountDialog(actualGrams,{edit=false}) { onChange(it);edit=false }
    val calorie = animateIntAsStateSafe((food.calories * actualGrams / 100).toInt())
    CardShell(Modifier.fillMaxWidth(), color = Paper, radius = 19.dp) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundBadge(food.emoji, PaleGreen, Ink, 38.dp)
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text(food.name, fontSize = 12.sp, color = Ink, fontWeight = FontWeight.Bold)
                    Text("计划 ${plannedGrams}g  ·  ${calorie} kcal 实际估算",
                        fontSize = 9.sp, color = Muted)
                }
                if (plannedGrams > 0) TextButton(onClick = { editingPlan = true }) { Text("改计划", fontSize = 12.sp, color = Forest) }
            }
            Spacer(Modifier.height(7.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onChange(0) }, modifier = Modifier.weight(1f), enabled = actualGrams > 0) {
                    Text(if (actualGrams > 0) "实际清零" else "未食用", fontSize = 11.sp, color = Muted)
                }
                PressButton("−", modifier = Modifier.width(38.dp), height = 35.dp,
                    onClick = { onChange((actualGrams-10).coerceAtLeast(0)) }, outlined = true)
                Text("${actualGrams}g", modifier = Modifier.widthIn(min=54.dp).clickable { edit=true }.padding(vertical = 10.dp), textAlign = TextAlign.Center,
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Forest)
                PressButton("＋", modifier = Modifier.width(38.dp), height = 35.dp,
                    onClick = { onChange((actualGrams+10).coerceAtMost(2000)) }, background = Leaf, foreground = Forest)
            }
        }
    }
}

@Composable
fun NumericAmountDialog(value: Int, onDismiss: () -> Unit, minimum: Int = 0,
    title: String = "输入克数", plan: Boolean = false, onSave: (Int) -> Unit) {
    var input by rememberSaveable { mutableStateOf(value.toString()) }
    val number=input.toIntOrNull()
    val valid=number!=null && number in minimum..2000
    AlertDialog(onDismissRequest=onDismiss,title={Text(title)},text={
        OutlinedTextField(value=input,onValueChange={if (it.length <= 6 && it.all(Char::isDigit)) input=it},
            label={Text("$minimum–2000 g")},singleLine=true,isError=!valid,
            supportingText = { if (plan) Text("输入 0 可移出计划，已保存的实际记录保留。") },
            keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
    },confirmButton={TextButton(enabled=valid,onClick={onSave(number!!)}) {Text(if (plan && number == 0) "移出计划" else "确定",color=Forest)}},
        dismissButton={TextButton(onClick=onDismiss) {Text("取消")}})
}

@Composable
private fun animateIntAsStateSafe(value: Int): Int {
    val animated by animateFloatAsState(value.toFloat(), tween(230), label = "actualFoodEnergy")
    return animated.toInt()
}

@Composable
fun RecapScreen(store: FitBiteStore, onPlan: () -> Unit, onToday: () -> Unit,
    onReport: () -> Unit) {
    val date = LocalDate.parse(store.dayKey)
    val planned = store.plannedKcal()
    val actual = store.actualKcal()
    val week = store.weeklyActuals()
    val values = week.map { it.second }
    Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState())
        .padding(horizontal = 21.dp, vertical = 16.dp)) {
        TopBar("一周复盘", "计划、实际和待记录状态分开看。",
            action = { Tag("${store.records.size} 餐已记") })
        DateStrip(date, store::selectDate)
        Spacer(Modifier.height(8.dp))
        Text("当日计划与实际", fontSize = 24.sp, lineHeight = 30.sp,
            color = Ink, fontWeight = FontWeight.ExtraBold, letterSpacing = (-.7).sp)
        Spacer(Modifier.height(16.dp))
        CardShell(Modifier.fillMaxWidth(), color = Forest, radius = 25.dp) {
            Column(Modifier.padding(17.dp)) {
                Eyebrow("实际摄入 · 仅算已记录", color = Color(0xFFC8D0C9))
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(if (store.records.isEmpty()) "未记录" else actual.prettyKcal(), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold,
                        color = Color.White)
                    Text(" / ${store.dailyGoal?.prettyKcal() ?: "未设目标"} kcal",
                        fontSize = 10.sp, color = Color(0xFFD5DCD4), modifier = Modifier.padding(bottom = 6.dp))
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryCell("计划", "$planned kcal", Modifier.weight(1f))
                    SummaryCell("已记录", "${store.records.size} 餐", Modifier.weight(1f))
                    SummaryCell("差异", if (store.records.isEmpty()) "—" else "${actual-planned} kcal", Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("七日摄入轨迹", fontSize = 18.sp, color = Ink, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f))
            Tag("kcal · 示例估算")
        }
        Text("${week.first().first.monthValue}/${week.first().first.dayOfMonth} — ${date.monthValue}/${date.dayOfMonth} · 留白表示未记录。",
            fontSize = 10.sp, color = Muted)
        Spacer(Modifier.height(8.dp))
        WeeklyChart(values, week.map { "${it.first.dayOfMonth}日" }, goal = store.dailyGoal ?: 0)
        if (store.dailyGoal != null) Text("横线表示个人目标，仅供对照。",color=Muted,fontSize=9.sp,modifier=Modifier.padding(top=6.dp))
        Spacer(Modifier.height(15.dp))
        CardShell(Modifier.fillMaxWidth(), color = Color(0xFFEDEBDE), radius = 20.dp) {
            Column(Modifier.padding(15.dp)) {
                Eyebrow("NEXT SMALL STEP", color = Forest)
                Spacer(Modifier.height(5.dp))
                Text(if (store.records.isEmpty()) "当天尚未记录实际摄入。"
                    else "${store.plans.count { p -> p.entries.isNotEmpty() && store.actualForPlan(p.id) == null }} 餐仍未记录。计划保留，吃多少就记多少。",
                    fontSize = 12.sp, lineHeight = 17.sp, color = Ink, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(13.dp))
        PressButton("导出七日复盘报告", onClick = onReport, trailing = "↗", height = 52.dp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            PressButton("回到今日", onClick = onToday, modifier = Modifier.weight(1f),
                outlined = true, height = 49.dp)
            PressButton("调整计划", onClick = onPlan, modifier = Modifier.weight(1f),
                background = Leaf, foreground = Forest, height = 49.dp)
        }
        Spacer(Modifier.height(12.dp))
        Text("留空目标时，只记录不评判。未记录的日子不会被当作零摄入。",
            fontSize = 9.sp, color = Muted)
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun SummaryCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(Color(0xFF285347)).padding(10.dp)) {
        Text(label, fontSize = 9.sp, color = Color(0xFFD1D9D2))
        Spacer(Modifier.height(3.dp))
        Text(value, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
private fun WeeklyChart(values: List<Int?>, labels: List<String>, goal: Int) {
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered=true }
    val reveal by animateFloatAsState(if (entered) 1f else 0f, tween(650), label="weeklyBars")
    CardShell(Modifier.fillMaxWidth(), color = Paper, radius = 21.dp) {
        Column(Modifier.padding(15.dp)) {
            Canvas(Modifier.fillMaxWidth().height(126.dp)) {
                val maxValue = maxOf(goal, values.filterNotNull().maxOrNull() ?: goal).toFloat().coerceAtLeast(1f)
                val base = size.height-9.dp.toPx()
                val gap = 8.dp.toPx()
                val barWidth = (size.width-gap*6)/7
                // Soft target guide. The view remains legible when targets change.
                val guideY = base - (goal/maxValue)*base
                if (goal > 0) drawLine(Line, androidx.compose.ui.geometry.Offset(0f,guideY),
                    androidx.compose.ui.geometry.Offset(size.width,guideY), strokeWidth=1.dp.toPx())
                values.forEachIndexed { index, value ->
                    val left = index*(barWidth+gap)
                    val height = ((value ?: 0)/maxValue)*base*reveal
                    val color = if (index == values.lastIndex) Forest else Color(0xFFDCDDD0)
                    drawRoundRect(color, topLeft=androidx.compose.ui.geometry.Offset(left,base-height),
                        size=androidx.compose.ui.geometry.Size(barWidth,height),
                        cornerRadius=androidx.compose.ui.geometry.CornerRadius(barWidth/2))
                    if (value == null) drawLine(Line, androidx.compose.ui.geometry.Offset(left+barWidth*.3f,base),
                        androidx.compose.ui.geometry.Offset(left+barWidth*.7f,base), strokeWidth=2.dp.toPx())
                }
            }
            Spacer(Modifier.height(7.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween) {
                labels.forEachIndexed { index,label ->
                    Text(label, fontSize=8.sp, color=if(index==6) Forest else Muted,
                        fontWeight=if(index==6) FontWeight.Bold else FontWeight.Normal)
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween) {
                values.forEach { Text(it?.toString() ?: "—", fontSize=8.sp, color=Muted) }
            }
        }
    }
}

@Composable
fun GoalScreen(store: FitBiteStore, onBack: () -> Unit, onSaved: () -> Unit) {
    var goal by rememberSaveable { mutableStateOf(store.dailyGoal?.toString() ?: "") }
    var style by rememberSaveable { mutableStateOf(store.goalStyle) }
    val options = listOf("灵活记录", "减脂", "增肌", "维持")
    val valid = goal.isBlank() || goal.toIntOrNull()?.let { it in 800..5000 } == true
    Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState())
        .padding(horizontal = 21.dp, vertical = 16.dp)) {
        TopBar("个人目标", "目标可修改也可留空；标签不会自动生成处方。", onBack)
        CardShell(Modifier.fillMaxWidth(), color = Forest, radius = 24.dp) {
            Column(Modifier.padding(17.dp)) {
                Eyebrow("YOUR OWN ROUTINE", color = Color(0xFFD1D9D2))
                Spacer(Modifier.height(6.dp))
                Text("只设你想看的。", color = Color.White, fontSize = 23.sp,
                    fontWeight = FontWeight.Bold)
                Text("每天热量目标由你填写。留空时，应用只汇总已记录的估算值。",
                    color = Color(0xFFD1D9D2), fontSize = 11.sp, lineHeight = 16.sp)
            }
        }
        Spacer(Modifier.height(15.dp))
        Text("记录风格", fontSize = 15.sp, color = Ink, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        options.forEach { option ->
            androidx.compose.material3.Surface(onClick = { style = option },
                modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp),
                shape = RoundedCornerShape(16.dp),
                color = if (style == option) Color(0xFFE5ECD8) else Paper) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    AccentDot(if(style==option) Forest else Line)
                    Spacer(Modifier.width(10.dp))
                    Text(option, color=Ink, fontSize=13.sp, fontWeight=if(style==option) FontWeight.Bold else FontWeight.Medium)
                    Spacer(Modifier.weight(1f))
                    if(style==option) Text("✓", color=Forest, fontWeight=FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("每日热量目标（kcal）", fontSize=15.sp, color=Ink, fontWeight=FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = goal, onValueChange = { goal = it.filter(Char::isDigit).take(4) },
            modifier=Modifier.fillMaxWidth(), singleLine=true, shape=RoundedCornerShape(17.dp),
            isError=!valid,
            keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),
            placeholder={ Text("可留空") },
            colors=OutlinedTextFieldDefaults.colors(focusedContainerColor=Paper,
                unfocusedContainerColor=Paper,focusedBorderColor=Forest,unfocusedBorderColor=Line))
        Spacer(Modifier.height(8.dp))
        Text(if(!valid) "请输入800–5000之间的数值，或留空只记录。" else "体重、疾病与训练状况会影响营养需求。FitBite 只提供个人记录与通用估算。",
            fontSize=10.sp, color=Muted, lineHeight=15.sp)
        Spacer(Modifier.height(17.dp))
        PressButton("保存我的设置", enabled=valid, onClick = {
            store.save({ setGoal(goal.toIntOrNull(), style) }, onSaved)
        }, trailing="✓", height=54.dp)
    }
}

@Composable
fun EmptyMealPage(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Canvas).padding(21.dp)) {
        TopBar("餐食不存在", onBack=onBack)
        Text("返回计划页后再选择一餐。", fontSize=13.sp, color=Muted)
    }
}

private fun weekday(date: LocalDate): String = when(date.dayOfWeek) {
    DayOfWeek.MONDAY -> "周一"
    DayOfWeek.TUESDAY -> "周二"
    DayOfWeek.WEDNESDAY -> "周三"
    DayOfWeek.THURSDAY -> "周四"
    DayOfWeek.FRIDAY -> "周五"
    DayOfWeek.SATURDAY -> "周六"
    DayOfWeek.SUNDAY -> "周日"
}

private fun weekdayShort(date: LocalDate): String = when(date.dayOfWeek) {
    DayOfWeek.MONDAY -> "一"
    DayOfWeek.TUESDAY -> "二"
    DayOfWeek.WEDNESDAY -> "三"
    DayOfWeek.THURSDAY -> "四"
    DayOfWeek.FRIDAY -> "五"
    DayOfWeek.SATURDAY -> "六"
    DayOfWeek.SUNDAY -> "日"
}
