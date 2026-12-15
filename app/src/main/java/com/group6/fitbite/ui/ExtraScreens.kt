package com.group6.fitbite.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group6.fitbite.data.FitBiteStore
import com.group6.fitbite.data.FoodEntry
import com.group6.fitbite.data.prettyKcal
import kotlinx.coroutines.launch

@Composable
fun SuccessScreen(store: FitBiteStore, title: String, onContinue: () -> Unit, onRecap: () -> Unit) {
    val scale = remember { Animatable(.65f) }
    val trace = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, spring(dampingRatio=Spring.DampingRatioMediumBouncy)) }
        trace.animateTo(1f, tween(540, delayMillis=100))
    }
    Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState()).padding(28.dp),
        horizontalAlignment=Alignment.CenterHorizontally) {
        Spacer(Modifier.height(48.dp))
        Eyebrow("SAVED ON THIS DEVICE", color=Forest)
        Spacer(Modifier.height(24.dp))
        Canvas(Modifier.size(115.dp).graphicsLayer { scaleX=scale.value;scaleY=scale.value }) {
            drawCircle(Leaf)
            val path=Path().apply {
                moveTo(size.width*.27f,size.height*.52f)
                lineTo(size.width*.45f,size.height*.68f)
                lineTo(size.width*.75f,size.height*.34f)
            }
            val measure=PathMeasure().apply { setPath(path,false) }
            val visible=Path()
            measure.getSegment(0f,measure.length*trace.value,visible)
            drawPath(visible,Forest,style=Stroke(7.dp.toPx(),cap=StrokeCap.Round))
        }
        Spacer(Modifier.height(27.dp))
        Text(title,fontSize=27.sp,lineHeight=34.sp,fontWeight=FontWeight.ExtraBold,color=Ink,textAlign=TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text("计划与实际，各自留好。\n离线保存，退出后也能继续。",fontSize=13.sp,lineHeight=21.sp,color=Muted,textAlign=TextAlign.Center)
        Spacer(Modifier.height(30.dp))
        CardShell(Modifier.fillMaxWidth(),color=Forest) {
            Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment=Alignment.CenterHorizontally) {
                Eyebrow("${store.dayKey} · 实际摄入",color=Color(0xFFD2DBD1))
                Text(if (store.records.isEmpty()) "未记录" else "${store.actualKcal().prettyKcal()} kcal",fontSize=32.sp,fontWeight=FontWeight.Bold,color=Leaf)
                Text("${store.records.size} 餐实际记录 · 计划 ${store.plannedKcal()} kcal",fontSize=11.sp,color=Color.White)
            }
        }
        Spacer(Modifier.height(23.dp))
        PressButton("继续查看",onClick=onContinue,trailing="↗")
        Spacer(Modifier.height(10.dp))
        PressButton("查看计划与实际复盘",onClick=onRecap,outlined=true,foreground=Forest)
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun IndependentRecordScreen(store: FitBiteStore, id: String, onBack: () -> Unit, onSaved: () -> Unit) {
    val record=store.records.firstOrNull { it.id==id }
    if(record==null) { EmptyMealPage(onBack);return }
    val entry=record.entries.first()
    val food=store.food(entry.foodId)
    var grams by rememberSaveable(id) { mutableIntStateOf(entry.grams) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    if (editing) NumericAmountDialog(grams, { editing = false }, minimum = 1) { grams = it; editing = false }
    if (deleting) DeleteRecordDialog({ deleting = false }) { store.save({ removeRecord(id) }, onBack) }
    Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState()).padding(21.dp)) {
        TopBar("编辑独立加餐","实际记录不改变任何餐食计划。",onBack)
        RoundBadge(food.emoji,PaleGreen,Forest,64.dp)
        Spacer(Modifier.height(15.dp))
        Text(food.name,fontSize=25.sp,fontWeight=FontWeight.Bold,color=Ink)
        Text("${store.total(listOf(entry.copy(grams=grams)))} kcal · 通用估算",color=Muted,fontSize=14.sp)
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment=Alignment.CenterVertically) {
            PressButton("−",modifier=Modifier.width(50.dp),onClick={grams=(grams-10).coerceAtLeast(5)},outlined=true,foreground=Forest)
            Text("${grams}g",modifier=Modifier.weight(1f).clickable { editing = true },fontSize=28.sp,color=Forest,textAlign=TextAlign.Center,fontWeight=FontWeight.Bold)
            PressButton("＋",modifier=Modifier.width(50.dp),onClick={grams=(grams+10).coerceAtMost(2000)},background=Leaf,foreground=Forest)
        }
        Spacer(Modifier.height(25.dp))
        PressButton("保存实际份量",onClick={store.save({ updateIndependent(id,listOf(entry.copy(grams=grams))) },onSaved)},trailing="✓")
        Spacer(Modifier.height(10.dp))
        PressButton("删除这条加餐记录",onClick={deleting = true},outlined=true,foreground=Coral)
    }
}

@Composable
fun CustomFoodScreen(store: FitBiteStore, onBack: () -> Unit, onSaved: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var source by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("主食") }
    var kcal by rememberSaveable { mutableStateOf("") }
    var protein by rememberSaveable { mutableStateOf("") }
    var carbs by rememberSaveable { mutableStateOf("") }
    var fat by rememberSaveable { mutableStateOf("") }
    val numbers=listOf(kcal,protein,carbs,fat).map { it.toDoubleOrNull() }
    val valid=name.isNotBlank() && numbers.all { it!=null && it.isFinite() && it>=0 } &&
        (numbers[0]?:2000.0)<=1000 && numbers.drop(1).all { (it?:200.0)<=100 }
    Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState()).padding(21.dp)) {
        TopBar("添加标签食物","输入包装上每100g数值，之后可按任意克数计算。",onBack)
        EntryField("食物名称",name,{name=it.take(30)},false)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            listOf("主食","蛋白质","蔬菜","水果").forEach { item ->
                FilterChip(selected=category==item,onClick={category=item},label={Text(item,fontSize=10.sp)})
            }
        }
        Spacer(Modifier.height(5.dp))
        Eyebrow("每100g · 必填",color=Forest)
        Spacer(Modifier.height(9.dp))
        EntryField("热量 kcal",kcal,{kcal=it},true)
        Spacer(Modifier.height(9.dp))
        EntryField("蛋白质 g",protein,{protein=it},true)
        Spacer(Modifier.height(9.dp))
        EntryField("碳水化合物 g",carbs,{carbs=it},true)
        Spacer(Modifier.height(9.dp))
        EntryField("脂肪 g",fat,{fat=it},true)
        Spacer(Modifier.height(9.dp))
        EntryField("来源（例如：某品牌包装标签）",source,{source=it.take(60)},false)
        Spacer(Modifier.height(10.dp))
        Text("热量 0–1000 kcal，营养素 0–100g。若包装以 kJ 标示，请先除以4.184换算为 kcal。",fontSize=10.sp,color=Muted,lineHeight=15.sp)
        Spacer(Modifier.height(18.dp))
        PressButton("保存并选择份量",enabled=valid,onClick={
            var id = ""
            store.save({ id = addCustomFood(name,category,kcal.toDouble(),protein.toDouble(),carbs.toDouble(),fat.toDouble(),source) }) { onSaved(id) }
        },trailing="↗")
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun EntryField(label: String,value: String,onValueChange: (String)->Unit,numeric: Boolean) {
    OutlinedTextField(value=value,onValueChange={text ->
        if(!numeric || (text.length<=7 && text.all { it.isDigit() || it=='.' })) onValueChange(text)
    },label={Text(label,fontSize=12.sp)},modifier=Modifier.fillMaxWidth(),singleLine=true,
        keyboardOptions=KeyboardOptions(keyboardType=if(numeric) KeyboardType.Decimal else KeyboardType.Text),
        colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=Forest,unfocusedBorderColor=Line,focusedContainerColor=Paper,unfocusedContainerColor=Paper))
}
