package com.group6.fitbite.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.saveable.rememberSaveable
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.net.toUri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.graphics.get
import androidx.core.graphics.scale
import com.group6.fitbite.data.FoodFlow
import com.group6.fitbite.data.FitBiteStore
import com.group6.fitbite.data.ReportFoodLine
import com.group6.fitbite.data.ReportSnapshot
import com.group6.fitbite.data.prettyKcal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private data class VisionCandidate(
    val foodId: String,
    val match: Float,
    val reason: String
)

@Composable
fun FitBiteLaunchScreen(onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = 1050, easing = FastOutSlowInEasing))
        delay(720)
        onFinished()
    }
    val p = progress.value
    val markAlpha = (p / .38f).coerceIn(0f, 1f)
    val wordAlpha = ((p - .25f) / .55f).coerceIn(0f, 1f)

    Box(Modifier.fillMaxSize().background(Canvas).pointerInput(Unit) {
        awaitPointerEventScope { while (true) { awaitPointerEvent().changes.forEach { it.consume() } } }
    }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(PaleGreen.copy(alpha = .58f), radius = size.width * .52f,
                center = androidx.compose.ui.geometry.Offset(size.width * .82f, size.height * .15f))
            drawCircle(Leaf.copy(alpha = .10f), radius = size.width * .42f,
                center = androidx.compose.ui.geometry.Offset(size.width * .06f, size.height * .88f))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(138.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 2.5.dp.toPx()
                    drawCircle(PaleGreen.copy(alpha = .92f), radius = size.minDimension * .47f,
                        style = Stroke(stroke))
                    drawArc(Forest, startAngle = -90f, sweepAngle = 318f * p, useCenter = false,
                        style = Stroke(stroke, cap = StrokeCap.Round))
                    drawCircle(Leaf, radius = 4.dp.toPx(),
                        center = androidx.compose.ui.geometry.Offset(size.width * .74f, size.height * .27f))
                }
                Box(Modifier.size(86.dp).graphicsLayer {
                    alpha = markAlpha
                    scaleX = .72f + .28f * p
                    scaleY = .72f + .28f * p
                }) { FitLogo(86.dp) }
            }
            Spacer(Modifier.height(22.dp))
            Text("fitbite", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = Ink,
                letterSpacing = (-1.1).sp, modifier = Modifier.graphicsLayer {
                    alpha = wordAlpha
                    translationY = (1f - wordAlpha) * 16.dp.toPx()
                })
            Spacer(Modifier.height(6.dp))
            Text("EAT WITH A PLAN", fontSize = 10.sp, letterSpacing = 2.6.sp, color = Muted,
                modifier = Modifier.graphicsLayer { alpha = wordAlpha })
            Spacer(Modifier.height(14.dp))
            Text("先计划，再记录。", fontSize = 13.sp, color = Forest, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.graphicsLayer { alpha = wordAlpha })
        }
        Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AccentDot(Leaf, Modifier.size(7.dp))
                Spacer(Modifier.width(7.dp))
                Text("SMART NUTRITION JOURNAL", fontSize = 9.sp, letterSpacing = 1.4.sp, color = Muted)
            }
            Spacer(Modifier.height(8.dp))
            Text("本地记录 · 离线可用", fontSize = 9.sp, color = Muted.copy(alpha = .82f))
        }
    }
}

@Composable
fun AiRecognitionCard(onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(21.dp), color = PaleGreen) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically) {
            RoundBadge("◉", Forest, Leaf, 45.dp)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("拍照识别食物", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                }
                Spacer(Modifier.height(4.dp))
                Text("拍照或选图 · 本地初筛，确认后再加入", fontSize = 9.sp, color = Muted)
            }
            Surface(shape = CircleShape, color = Forest, modifier = Modifier.size(34.dp)) {
                Box(contentAlignment = Alignment.Center) { Text("↗", color = Leaf, fontSize = 15.sp) }
            }
        }
    }
}
@Composable
fun FoodRecognitionScreen(store: FitBiteStore, flow: FoodFlow, onBack: () -> Unit,
    onSelect: (String) -> Unit,
    onManualSearch: () -> Unit) {
    val context = LocalContext.current
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var candidates by remember { mutableStateOf<List<VisionCandidate>>(emptyList()) }
    var analyzing by remember { mutableStateOf(false) }

    var input by rememberSaveable { mutableStateOf<String?>(null) }
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(input) {
        val uri = input ?: return@LaunchedEffect
        error = null
        photo = null
        candidates = emptyList()
        analyzing = true
        try {
            val bitmap = withContext(Dispatchers.IO) { readMealPhoto(context, uri.toUri()) }
            photo = bitmap
            candidates = withContext(Dispatchers.Default) { analyzeFoodBitmap(bitmap) }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            error = "无法读取照片，请重新拍摄、选图或手动搜索。"
            input = null
        } finally {
            analyzing = false
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) input = uri.toString()
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) input = pending
        pending = null
    }

    Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState())
        .padding(horizontal = 21.dp, vertical = 16.dp)) {
        TopBar("食物识别",
            "${store.dayKey} · ${if (flow == FoodFlow.PLAN) "确认食物后加入计划" else "确认食物后记录实际克数"}",
            onBack)
        CardShell(Modifier.fillMaxWidth(), color = Forest, radius = 25.dp) {
            Column(Modifier.padding(18.dp)) {
                Eyebrow("SMART CAMERA", color = Color(0xFFC8D0C9))
                Spacer(Modifier.height(6.dp))
                Text("把这一餐，\n拍给我看。", color = Color.White, fontSize = 27.sp,
                    lineHeight = 31.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-.7).sp)
                Spacer(Modifier.height(8.dp))
                Text("本地色彩特征分析 · 无需上传照片", color = Color(0xFFD0D8D1), fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(13.dp))
        CardShell(Modifier.fillMaxWidth(), color = Paper, radius = 24.dp) {
            Box(Modifier.fillMaxWidth().height(246.dp).background(PaleGreen)) {
                val bitmap = photo
                if (bitmap != null) {
                    Image(bitmap = bitmap.asImageBitmap(), contentDescription = "待识别食物照片",
                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(72.dp).clip(CircleShape).background(Paper),
                            contentAlignment = Alignment.Center) { Text("◎", fontSize = 31.sp, color = Forest) }
                        Spacer(Modifier.height(13.dp))
                        Text("照片会显示在这里", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(Modifier.height(4.dp))
                        Text("建议从正上方拍摄，光线均匀一些", fontSize = 10.sp, color = Muted)
                    }
                }
                if (analyzing) {
                    Box(Modifier.fillMaxSize().background(Forest.copy(alpha = .18f))) {
                        val scan = rememberInfiniteTransition(label = "scanLine")
                        val line by scan.animateFloat(initialValue = .12f, targetValue = .88f,
                            animationSpec = infiniteRepeatable(tween(1050), RepeatMode.Reverse), label = "scanY")
                        Canvas(Modifier.fillMaxSize()) {
                            val y = size.height * line
                            drawRect(Leaf.copy(alpha = .10f),
                                topLeft = androidx.compose.ui.geometry.Offset(0f, y - 36.dp.toPx()),
                                size = androidx.compose.ui.geometry.Size(size.width, 72.dp.toPx()))
                            drawLine(Leaf, androidx.compose.ui.geometry.Offset(18.dp.toPx(), y),
                                androidx.compose.ui.geometry.Offset(size.width - 18.dp.toPx(), y),
                                strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                        }
                        Row(Modifier.align(Alignment.BottomCenter).padding(15.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(15.dp), color = Leaf,
                                strokeWidth = 2.dp, trackColor = Color.White.copy(alpha = .25f))
                            Spacer(Modifier.width(8.dp))
                            Text("正在分析色彩与食物特征…", color = Color.White, fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            PressButton("拍照识别", enabled = !analyzing, onClick = {
                try {
                    val uri = newMealPhoto(context)
                    pending = uri.toString()
                    cameraLauncher.launch(uri)
                } catch (_: Exception) {
                    pending = null
                    error = "相机不可用，请从相册选择或手动搜索。"
                }
            },
                modifier = Modifier.weight(1f), trailing = "◉", height = 50.dp)
            PressButton("从相册选择", enabled = !analyzing, onClick = {
                try {
                    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                } catch (_: Exception) { error = "无法打开相册，请拍照或手动搜索。" }
            }, modifier = Modifier.weight(1f), outlined = true, height = 50.dp)
        }
        error?.let { Text(it, color = Coral, fontSize = 13.sp) }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (candidates.isEmpty()) "识别结果" else "初筛结果", fontSize = 18.sp,
                color = Ink, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (candidates.isNotEmpty()) Tag("请确认")
        }
        Spacer(Modifier.height(5.dp))
        Text("匹配度来自本地色彩特征，不是医疗或营养判断。选择后仍可修改食物与克数。",
            fontSize = 10.sp, lineHeight = 15.sp, color = Muted)
        Spacer(Modifier.height(9.dp))
        if (photo != null && !analyzing && candidates.isEmpty()) {
            Text("照片特征不明显，请换个角度重拍或手动搜索。", color = Muted)
        } else if (candidates.isEmpty()) {
            CardShell(Modifier.fillMaxWidth(), color = Paper, radius = 20.dp) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("⌁", fontSize = 25.sp, color = Forest)
                    Spacer(Modifier.width(11.dp))
                    Column {
                        Text(if (analyzing) "正在分析" else "等待选择照片", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        Text("最多显示 3 种候选食物。", fontSize = 10.sp, color = Muted)
                    }
                }
            }
        } else {
            candidates.forEachIndexed { index, candidate ->
                val food = store.food(candidate.foodId)
                Surface(onClick = { onSelect(food.id) }, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(19.dp),
                    color = if (index == 0) Color(0xFFE7EEDA) else Paper) {
                    Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                        RoundBadge(food.emoji, if (index == 0) Leaf else Color(0xFFF1EEE5), Ink, 47.dp)
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(food.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                                if (index == 0) {
                                    Spacer(Modifier.width(7.dp))
                                    Tag("最可能")
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(candidate.reason, fontSize = 9.sp, color = Muted)
                            Spacer(Modifier.height(7.dp))
                            MatchBar(candidate.match, if (index == 0) Forest else Muted)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${(candidate.match * 100).roundToInt()}%", fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold, color = Forest)
                            Text("匹配", fontSize = 8.sp, color = Muted)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        TextButton(onClick = onManualSearch, modifier = Modifier.fillMaxWidth()) {
            Text("找不到？手动搜索食物  →", color = Forest, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun MatchBar(value: Float, color: Color) {
    val animated by animateFloatAsState(value.coerceIn(0f, 1f),
        spring(stiffness = Spring.StiffnessLow), label = "matchBar")
    Canvas(Modifier.fillMaxWidth().height(5.dp)) {
        drawRoundRect(Color(0xFFE3E2D8), cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2))
        drawRoundRect(color, size = androidx.compose.ui.geometry.Size(size.width * animated, size.height),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2))
    }
}

private fun analyzeFoodBitmap(bitmap: Bitmap): List<VisionCandidate> {
    val sample = bitmap.scale(42, 42, false)
    var green = 0f
    var red = 0f
    var orange = 0f
    var bright = 0f
    var brown = 0f
    var total = 0f
    for (y in 0 until sample.height) {
        for (x in 0 until sample.width) {
            val pixel = sample[x, y]
            val r = android.graphics.Color.red(pixel) / 255f
            val g = android.graphics.Color.green(pixel) / 255f
            val b = android.graphics.Color.blue(pixel) / 255f
            val hi = maxOf(r, g, b)
            val lo = minOf(r, g, b)
            val saturation = if (hi == 0f) 0f else (hi - lo) / hi
            val luma = r * .299f + g * .587f + b * .114f
            if (g > r * 1.05f && g > b * 1.05f && saturation > .12f && luma < .88f) green += 1f
            if (r > g * 1.22f && r > b * 1.18f) red += 1f
            if (r > b * 1.30f && g > b * 1.10f && r >= g) orange += 1f
            if (luma > .68f && saturation < .42f) bright += 1f
            if (r > g * 1.06f && g > b * 1.06f && saturation > .14f && luma < .66f) brown += 1f
            total += 1f
        }
    }
    if (sample !== bitmap) sample.recycle()
    val safeTotal = total.coerceAtLeast(1f)
    val greenRatio = green / safeTotal
    val redRatio = red / safeTotal
    val orangeRatio = orange / safeTotal
    val brightRatio = bright / safeTotal
    val brownRatio = brown / safeTotal
    val scores = linkedMapOf<String, Pair<Float, String>>()
    fun offer(id: String, score: Float, reason: String) {
        val previous = scores[id]
        if (previous == null || score > previous.first) scores[id] = score.coerceIn(.42f, .96f) to reason
    }
    if (greenRatio > .04f) {
        offer("broccoli", .44f + greenRatio * .82f, "绿色特征明显，可能是熟蔬菜")
        offer("spinach", .40f + greenRatio * .73f, "深绿色区域较多")
    }
    if (redRatio > .025f) {
        offer("apple", .42f + redRatio * .76f, "偏红或粉色主体")
        offer("salmon", .38f + redRatio * .64f, "暖红橙色调，可能是熟食")
    }
    if (orangeRatio > .03f) {
        offer("banana", .40f + orangeRatio * .72f, "黄色与暖色区域突出")
        offer("potato", .38f + orangeRatio * .58f, "暖色主食特征")
    }
    if (brightRatio > .06f) {
        offer("rice", .43f + brightRatio * .56f, "浅色颗粒或大面积浅色区域")
        offer("yogurt", .40f + brightRatio * .48f, "浅色、低饱和主体")
        offer("egg", .38f + brightRatio * .39f, "浅色食物，建议核对种类")
    }
    if (brownRatio > .04f) {
        offer("chicken", .41f + brownRatio * .64f, "棕褐暖色，可能是熟肉")
        offer("beef", .40f + brownRatio * .58f, "深棕主体，可能是红肉")
        offer("toast", .37f + brownRatio * .48f, "焦褐纹理，可能是烘焙主食")
    }
    return scores.entries.sortedByDescending { it.value.first }.take(3).map {
        VisionCandidate(it.key, it.value.first, it.value.second)
    }
}
@Composable
fun ReportScreen(store: FitBiteStore, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snapshot = remember(store.dayKey, store.records.size, store.actualKcal()) { store.reportSnapshot() }
    var exporting by remember { mutableStateOf("") }

    fun exportPdf() {
        if (exporting.isNotEmpty()) return
        exporting = "PDF"
        scope.launch {
            runCatching {
                val file = withContext(Dispatchers.IO) { FitBiteReportExporter.writePdf(context, snapshot) }
                FitBiteReportExporter.share(context, file, "application/pdf")
            }.onFailure { Toast.makeText(context, "PDF 导出失败：${it.message}", Toast.LENGTH_LONG).show() }
            exporting = ""
        }
    }

    fun exportCsv() {
        if (exporting.isNotEmpty()) return
        exporting = "CSV"
        scope.launch {
            runCatching {
                val file = withContext(Dispatchers.IO) { FitBiteReportExporter.writeCsv(context, snapshot) }
                FitBiteReportExporter.share(context, file, "text/csv")
            }.onFailure { Toast.makeText(context, "CSV 导出失败：${it.message}", Toast.LENGTH_LONG).show() }
            exporting = ""
        }
    }

    Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState())
        .padding(horizontal = 21.dp, vertical = 16.dp)) {
        TopBar("复盘报告", "适合保存、打印或分享给教练的周报。", onBack)
        CardShell(Modifier.fillMaxWidth(), color = Forest, radius = 25.dp) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Eyebrow("WEEKLY REPORT", color = Color(0xFFC8D0C9), modifier = Modifier.weight(1f))
                    Tag("${snapshot.weekStart.monthValue}/${snapshot.weekStart.dayOfMonth} — ${snapshot.weekEnd.monthValue}/${snapshot.weekEnd.dayOfMonth}",
                        Color(0xFF2B5547), Color.White)
                }
                Spacer(Modifier.height(9.dp))
                Text("这周，身体收到了\n什么？", fontSize = 28.sp, lineHeight = 33.sp, color = Color.White,
                    fontWeight = FontWeight.ExtraBold, letterSpacing = (-.7).sp)
                Spacer(Modifier.height(15.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(snapshot.averageActualKcal?.prettyKcal() ?: "—", fontSize = 38.sp,
                        fontWeight = FontWeight.ExtraBold, color = Leaf)
                    Text(" kcal / 已记录日均", fontSize = 10.sp, color = Color(0xFFD0D8D1),
                        modifier = Modifier.padding(bottom = 6.dp))
                }
                Text(snapshot.goalKcal?.let { "个人目标 ${it.prettyKcal()} kcal · ${snapshot.goalStyle}" }
                    ?: "未设置目标，只汇总真实记录", fontSize = 10.sp, color = Color(0xFFD0D8D1))
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReportMetric("已记录", "${snapshot.recordedDays}/7 天", Modifier.weight(1f))
            ReportMetric("总摄入", snapshot.totalActualKcal.prettyKcal(), Modifier.weight(1f), accent = true)
            ReportMetric("蛋白质", "${snapshot.totalProtein}g", Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
        Text("报告预览", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(8.dp))
        CardShell(Modifier.fillMaxWidth(), color = Paper, radius = 21.dp) {
            Column(Modifier.padding(15.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("七日摄入轨迹", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink,
                        modifier = Modifier.weight(1f))
                    Text("横向目标线仅作对照", fontSize = 8.sp, color = Muted)
                }
                Spacer(Modifier.height(11.dp))
                ReportWeekChart(snapshot)
                Spacer(Modifier.height(9.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    snapshot.days.forEach { day ->
                        Text("${day.date.dayOfMonth}日", fontSize = 8.sp,
                            color = if (day.date == snapshot.weekEnd) Forest else Muted,
                            fontWeight = if (day.date == snapshot.weekEnd) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        CardShell(Modifier.fillMaxWidth(), color = Paper, radius = 21.dp) {
            Column(Modifier.padding(15.dp)) {
                Text("最近实际记录", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(7.dp))
                val lines = snapshot.foodLines.takeLast(7).reversed()
                if (lines.isEmpty()) {
                    Text("还没有可导出的食物明细。先在今天记录一餐。", fontSize = 11.sp, color = Muted)
                } else {
                    lines.forEach { line -> ReportFoodRow(line) }
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        CardShell(Modifier.fillMaxWidth(), color = Color(0xFFEDEBDE), radius = 20.dp) {
            Column(Modifier.padding(15.dp)) {
                Eyebrow("REPORT INCLUDES", color = Forest)
                Spacer(Modifier.height(6.dp))
                Text("七日摄入、计划与实际差异、宏量营养汇总、食物克数与逐项估算。",
                    fontSize = 11.sp, lineHeight = 17.sp, color = Ink, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(15.dp))
        PressButton(
            if (exporting == "PDF") "正在生成 PDF…" else "分享 PDF 复盘报告",
            onClick = ::exportPdf,
            enabled = exporting.isEmpty(),
            trailing = "↗",
            height = 55.dp
        )
        Spacer(Modifier.height(9.dp))
        PressButton(
            if (exporting == "CSV") "正在生成 CSV…" else "导出 CSV 食物明细",
            onClick = ::exportCsv,
            enabled = exporting.isEmpty(),
            outlined = true,
            height = 50.dp
        )
        Spacer(Modifier.height(9.dp))
        Text("导出文件由本机生成，通过系统分享面板发送；应用不会自行上传。",
            fontSize = 9.sp, color = Muted, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun RowScope.ReportMetric(label: String, value: String, modifier: Modifier = Modifier,
    accent: Boolean = false) {
    CardShell(modifier, color = if (accent) Color(0xFFE5ECD8) else Paper, radius = 18.dp) {
        Column(Modifier.padding(12.dp)) {
            Text(label, fontSize = 9.sp, color = Muted)
            Spacer(Modifier.height(5.dp))
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold,
                color = if (accent) Forest else Ink)
        }
    }
}

@Composable
private fun ReportWeekChart(snapshot: ReportSnapshot) {
    val maxValue = max(
        snapshot.goalKcal ?: 0,
        snapshot.days.mapNotNull { it.actualKcal }.maxOrNull() ?: 1
    ).coerceAtLeast(1)
    Canvas(Modifier.fillMaxWidth().height(122.dp)) {
        val base = size.height - 8.dp.toPx()
        val gap = 8.dp.toPx()
        val barWidth = (size.width - gap * 6) / 7f
        val goal = snapshot.goalKcal
        if (goal != null && goal > 0) {
            val y = base - goal.toFloat() / maxValue * base
            drawLine(Line, androidx.compose.ui.geometry.Offset(0f, y),
                androidx.compose.ui.geometry.Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
        snapshot.days.forEachIndexed { index, day ->
            val left = index * (barWidth + gap)
            val value = day.actualKcal
            if (value == null) {
                drawLine(Line, androidx.compose.ui.geometry.Offset(left + barWidth * .3f, base),
                    androidx.compose.ui.geometry.Offset(left + barWidth * .7f, base), strokeWidth = 2.dp.toPx())
            } else {
                val h = value.toFloat() / maxValue * base
                drawRoundRect(if (index == 6) Forest else Color(0xFFD8DED0),
                    topLeft = androidx.compose.ui.geometry.Offset(left, base - h),
                    size = androidx.compose.ui.geometry.Size(barWidth, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2))
            }
        }
    }
}

@Composable
private fun ReportFoodRow(line: ReportFoodLine) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(PaleGreen), contentAlignment = Alignment.Center) {
            Text("•", color = Forest, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(line.food, fontSize = 11.sp, color = Ink, fontWeight = FontWeight.SemiBold)
            Text("${line.date.monthValue}/${line.date.dayOfMonth} · ${line.meal} · ${line.grams}g",
                fontSize = 8.sp, color = Muted)
        }
        Text("${line.kcal} kcal", fontSize = 10.sp, color = Forest, fontWeight = FontWeight.Bold)
    }
}
object FitBiteReportExporter {
    private val forest = 0xFF133E32.toInt()
    private val leaf = 0xFFD7F36A.toInt()
    private val ink = 0xFF18221D.toInt()
    private val muted = 0xFF778078.toInt()
    private val canvasColor = 0xFFF5F2E9.toInt()
    private val paper = 0xFFFFFEF9.toInt()
    private val line = 0xFFE8E4D8.toInt()

    fun writePdf(context: Context, snapshot: ReportSnapshot): File {
        val file = reportFile(context, "pdf")
        val details = snapshot.foodLines.chunked(27)
        val document = PdfDocument()
        try {
            for (index in 0..details.size) {
                val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, index + 1).create())
                try {
                    if (index == 0) drawPdf(page.canvas, snapshot)
                    else drawDetails(page.canvas, snapshot, details[index - 1])
                    page.canvas.drawText("${index + 1} / ${details.size + 1}", 516f, 806f, paint(9f, muted))
                } finally {
                    document.finishPage(page)
                }
            }
            FileOutputStream(file).use(document::writeTo)
        } finally {
            document.close()
        }
        return file
    }

    fun writeCsv(context: Context, snapshot: ReportSnapshot): File {
        val file = reportFile(context, "csv")
        val header = "日期,餐次,食物,克数,热量(kcal),蛋白质(g),碳水(g),脂肪(g)\r\n"
        val body = snapshot.foodLines.joinToString("") { line ->
            listOf(
                line.date.toString(), csv(line.meal), csv(line.food), line.grams.toString(),
                line.kcal.toString(), line.protein.toString(), line.carbs.toString(), line.fat.toString()
            ).joinToString(",") + "\r\n"
        }
        file.writeText("\uFEFF" + header + body, Charsets.UTF_8)
        return file
    }

    fun share(context: Context, file: File, mime: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "FitBite 复盘报告")
            clipData = ClipData.newRawUri("FitBite report", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "分享 FitBite 报告"))
        Toast.makeText(context, "报告已生成，正在打开分享面板", Toast.LENGTH_SHORT).show()
    }

    private fun reportFile(context: Context, extension: String): File {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm", Locale.CHINA))
        return File.createTempFile("FitBite_${stamp}_", ".$extension", dir)
    }

    private fun drawPdf(canvas: android.graphics.Canvas, snapshot: ReportSnapshot) {
        canvas.drawColor(canvasColor)
        val titlePaint = paint(25f, ink, true)
        val bodyPaint = paint(10f, ink)
        val mutedPaint = paint(9f, muted)
        val whitePaint = paint(10f, 0xFFFFFFFF.toInt())
        val forestPaint = paint(11f, forest, true)

        canvas.drawRoundRect(RectF(36f, 36f, 559f, 137f), 23f, 23f, fill(forest))
        canvas.drawRoundRect(RectF(52f, 53f, 87f, 88f), 11f, 11f, fill(leaf))
        canvas.drawCircle(69f, 71f, 11f, fill(forest))
        canvas.drawText("fitbite", 99f, 71f, paint(21f, 0xFFFFFFFF.toInt(), true))
        canvas.drawText("EAT WITH A PLAN", 100f, 86f, paint(7f, 0xFFC8D0C9.toInt()))
        canvas.drawText("七日复盘报告", 52f, 118f, paint(19f, 0xFFFFFFFF.toInt(), true))
        canvas.drawText(
            "${snapshot.weekStart.monthValue}/${snapshot.weekStart.dayOfMonth} — " +
                "${snapshot.weekEnd.monthValue}/${snapshot.weekEnd.dayOfMonth}",
            430f, 66f, whitePaint
        )

        canvas.drawText("七日概览", 36f, 166f, titlePaint)
        canvas.drawRoundRect(RectF(36f, 180f, 559f, 267f), 16f, 16f, fill(paper))
        canvas.drawText("已记录日均", 52f, 203f, mutedPaint)
        canvas.drawText(snapshot.averageActualKcal?.let { "${it.prettyKcal()} kcal" } ?: "尚无记录",
            52f, 235f, paint(25f, forest, true))
        canvas.drawText("已记录 ${snapshot.recordedDays}/7 天", 52f, 253f, mutedPaint)

        drawMetric(canvas, 350f, 194f, "总摄入", "${snapshot.totalActualKcal.prettyKcal()} kcal")
        drawMetric(canvas, 455f, 194f, "目标", snapshot.goalKcal?.let { "${it.prettyKcal()}" } ?: "未设置")

        canvas.drawText("七日摄入轨迹", 36f, 297f, paint(14f, ink, true))
        canvas.drawText("留白表示未记录；横线表示个人目标。", 36f, 312f, mutedPaint)
        drawPdfChart(canvas, snapshot, RectF(42f, 327f, 553f, 445f))

        canvas.drawRoundRect(RectF(36f, 461f, 559f, 522f), 15f, 15f, fill(paper))
        canvas.drawText("宏量营养合计", 51f, 482f, mutedPaint)
        val macro = "蛋白质 ${snapshot.totalProtein}g    ·    碳水 ${snapshot.totalCarbs}g    ·    脂肪 ${snapshot.totalFat}g"
        canvas.drawText(macro, 51f, 506f, paint(13f, ink, true))

        canvas.drawText("每日对照  /  kcal", 36f, 552f, paint(14f, ink, true))
        val columns = listOf(36f, 160f, 265f, 372f, 477f)
        listOf("日期", "计划", "实际", "实际减计划", "记录餐次").forEachIndexed { i, label ->
            canvas.drawText(label, columns[i], 575f, mutedPaint)
        }
        snapshot.days.forEachIndexed { index, day ->
            val y = 599f + index * 25f
            canvas.drawLine(36f, y - 15f, 559f, y - 15f, stroke(line, 1f))
            canvas.drawText(day.date.toString(), columns[0], y, bodyPaint)
            canvas.drawText(day.plannedKcal.toString(), columns[1], y, bodyPaint)
            canvas.drawText(day.actualKcal?.toString() ?: "未记录", columns[2], y, forestPaint)
            canvas.drawText(day.actualKcal?.let { (it - day.plannedKcal).toString() } ?: "—", columns[3], y, bodyPaint)
            canvas.drawText(day.recordCount.toString(), columns[4], y, bodyPaint)
        }
        canvas.drawLine(36f, 786f, 559f, 786f, stroke(line, 1f))
        canvas.drawText("FitBite · 数据来自用户本地记录与通用示例估算，不构成医疗或营养处方。",
            36f, 806f, paint(8f, muted))
        canvas.drawText("生成时间：${snapshot.generatedAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))}",
            412f, 822f, paint(7f, muted))
    }

    private fun drawDetails(canvas: android.graphics.Canvas, report: ReportSnapshot, rows: List<ReportFoodLine>) {
        canvas.drawColor(canvasColor)
        canvas.drawText("FitBite   /   食物明细", 36f, 62f, paint(20f, forest, true))
        canvas.drawText("${report.weekStart} 至 ${report.weekEnd}    共 ${report.foodLines.size} 项", 36f, 84f, paint(10f, muted))
        val columns = listOf(36f, 100f, 172f, 431f, 496f)
        listOf("日期", "餐次", "食物", "克数", "热量 kcal").forEachIndexed { i, label ->
            canvas.drawText(label, columns[i], 115f, paint(10f, muted))
        }
        rows.forEachIndexed { index, row ->
            val y = 141f + index * 24f
            canvas.drawLine(36f, y - 17f, 559f, y - 17f, stroke(line, 1f))
            val text = paint(10f, ink)
            canvas.drawText("${row.date.monthValue}/${row.date.dayOfMonth}", columns[0], y, text)
            canvas.drawText(row.meal, columns[1], y, text)
            val name = row.food.replace('\n', ' ').replace('\r', ' ')
            val namePaint = paint(10f, ink)
            namePaint.textScaleX = minOf(1f, 246f / namePaint.measureText(name).coerceAtLeast(1f))
            canvas.drawText(name, columns[2], y, namePaint)
            canvas.drawText(row.grams.toString(), columns[3], y, text)
            canvas.drawText(row.kcal.toString(), columns[4], y, paint(10f, forest, true))
        }
    }

    private fun drawMetric(canvas: android.graphics.Canvas, x: Float, y: Float, label: String, value: String) {
        canvas.drawText(label, x, y, paint(8f, muted))
        canvas.drawText(value, x, y + 22f, paint(12f, ink, true))
    }

    private fun drawPdfChart(canvas: android.graphics.Canvas, snapshot: ReportSnapshot, rect: RectF) {
        val base = rect.bottom - 18f
        val top = rect.top + 5f
        val gap = 7f
        val width = (rect.width() - gap * 6f) / 7f
        val maxValue = max(snapshot.goalKcal ?: 0,
            snapshot.days.mapNotNull { it.actualKcal }.maxOrNull() ?: 1).coerceAtLeast(1)
        snapshot.goalKcal?.takeIf { it > 0 }?.let { goal ->
            val y = base - goal.toFloat() / maxValue * (base - top)
            canvas.drawLine(rect.left, y, rect.right, y, stroke(line, 1f))
        }
        snapshot.days.forEachIndexed { index, day ->
            val left = rect.left + index * (width + gap)
            val value = day.actualKcal
            if (value == null) {
                canvas.drawLine(left + width * .3f, base, left + width * .7f, base, stroke(line, 2f))
            } else {
                val h = value.toFloat() / maxValue * (base - top)
                canvas.drawRoundRect(RectF(left, base - h, left + width, base), width / 2, width / 2,
                    fill(if (index == 6) forest else 0xFFD8DED0.toInt()))
            }
            canvas.drawText("${day.date.dayOfMonth}", left + width * .30f, base + 14f, paint(7f, muted))
            if (value != null) {
                val labelY = value.toFloat() / maxValue * (base - top)
                canvas.drawText("$value", left + width * .10f, base - labelY - 3f, paint(6f, muted))
            }
        }
    }

    private fun paint(size: Float, color: Int, bold: Boolean = false): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        }

    private fun fill(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun stroke(color: Int, width: Float): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
    }

    private fun csv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        val prefix = if (value.trimStart().firstOrNull() in listOf('=', '+', '-', '@')) "'" else ""
        return "\"$prefix$escaped\""
    }
}
