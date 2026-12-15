package com.group6.fitbite.ui

import android.os.Bundle
import android.app.Application
import androidx.activity.viewModels
import androidx.lifecycle.AndroidViewModel
import java.time.LocalDate
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.pointerInput
import com.group6.fitbite.data.FitBiteStore
import com.group6.fitbite.data.FoodFlow

enum class AppPage(val order: Int) {
    TODAY(0), PLAN(1), RECAP(2), REPORT(3), RECOGNIZE(4), LIBRARY(5), FOOD_AMOUNT(6),
    MEAL_DETAIL(7), GOAL(8), CUSTOM(9), RECORD(10), SUCCESS(11)
}

class DiaryModel(application: Application) : AndroidViewModel(application) {
    val store = FitBiteStore(application)
}

class MainActivity : ComponentActivity() {
    private val diary by viewModels<DiaryModel>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.getString("date")?.let { diary.store.selectDate(LocalDate.parse(it)) }
        setContent { FitBiteTheme { FitBiteApp(diary.store) } }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("date", diary.store.dayKey)
        super.onSaveInstanceState(outState)
    }
}

@Composable
fun FitBiteApp(store: FitBiteStore) {
    var showLaunch by rememberSaveable { mutableStateOf(true) }
    Box(Modifier.fillMaxSize().background(Canvas)) {
        FitBiteMainContent(store)
        store.message?.let { message ->
            LaunchedEffect(message) { kotlinx.coroutines.delay(5000); store.clearMessage() }
            androidx.compose.material3.Snackbar(Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
                .safeDrawingPadding().padding(16.dp)) { androidx.compose.material3.Text(message) }
        }
        AnimatedVisibility(visible = showLaunch, exit = fadeOut(tween(420))) {
            FitBiteLaunchScreen(onFinished = { showLaunch = false })
        }
    }
}

@Composable
private fun FitBiteMainContent(store: FitBiteStore) {
    var mealOrigin by rememberSaveable { mutableStateOf(AppPage.PLAN) }
    var amountOrigin by rememberSaveable { mutableStateOf(AppPage.LIBRARY) }
    var page by rememberSaveable { mutableStateOf(AppPage.TODAY) }
    var selectedMealId by rememberSaveable { mutableStateOf("lunch") }
    var selectedFoodId by rememberSaveable { mutableStateOf("rice") }
    var foodFlow by rememberSaveable { mutableStateOf(FoodFlow.PLAN) }
    var returnPage by rememberSaveable { mutableStateOf(AppPage.PLAN) }
    var recordId by rememberSaveable { mutableStateOf("") }
    var successTitle by rememberSaveable { mutableStateOf("记录已保存") }
    var successTarget by rememberSaveable { mutableStateOf(AppPage.TODAY) }
    val pageTransition = androidx.compose.animation.core.updateTransition(page,
        label = "FitBite page change")
    val controlsEnabled = !pageTransition.isRunning && !store.saving

    fun openLibrary(mealId: String, mode: FoodFlow, from: AppPage) {
        selectedMealId = mealId
        foodFlow = mode
        returnPage = from
        amountOrigin = AppPage.LIBRARY
        page = AppPage.LIBRARY
    }

    fun goMain(destination: AppPage) {
        if (destination == AppPage.TODAY) store.selectDate(LocalDate.now())
        if (destination in listOf(AppPage.TODAY, AppPage.PLAN, AppPage.RECAP)) page = destination
    }

    BackHandler(enabled = page != AppPage.TODAY || store.saving) {
        if (controlsEnabled) {
            page = when (page) {
                AppPage.LIBRARY -> returnPage
                AppPage.FOOD_AMOUNT -> amountOrigin
                AppPage.MEAL_DETAIL -> mealOrigin
                AppPage.GOAL -> AppPage.TODAY
                AppPage.CUSTOM -> AppPage.LIBRARY
                AppPage.SUCCESS -> successTarget
                AppPage.REPORT -> AppPage.RECAP
                AppPage.RECOGNIZE -> AppPage.LIBRARY
                else -> AppPage.TODAY
            }
        }
    }

    Surface(Modifier.fillMaxSize(), color = Canvas) {
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(Modifier.fillMaxSize()) {
            pageTransition.AnimatedContent(
                contentAlignment = androidx.compose.ui.Alignment.TopStart,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    val direction = if (targetState.order >= initialState.order) 1 else -1
                    ContentTransform(
                        targetContentEnter = fadeIn(tween(230, delayMillis = 40)) +
                            slideInHorizontally(tween(300)) { direction * it / 9 },
                        initialContentExit = fadeOut(tween(150)) +
                            slideOutHorizontally(tween(260)) { -direction * it / 12 },
                        sizeTransform = SizeTransform(clip = true))
                },
            ) { target ->
                when (target) {
                    AppPage.TODAY -> TodayScreen(store,
                        onMeal = { id -> mealOrigin = AppPage.TODAY; selectedMealId = id; page = AppPage.MEAL_DETAIL },
                        onPlan = { page = AppPage.PLAN },
                        onRecap = { page = AppPage.RECAP },
                        onFood = { openLibrary("snack", FoodFlow.ACTUAL, AppPage.TODAY) },
                        onGoal = { page = AppPage.GOAL },
                        onRecord = { id -> recordId=id; page=AppPage.RECORD })
                    AppPage.PLAN -> PlanScreen(store,
                        onMeal = { id -> mealOrigin = AppPage.PLAN; selectedMealId = id; page = AppPage.MEAL_DETAIL },
                        onAddFood = { id -> openLibrary(id, FoodFlow.PLAN, AppPage.PLAN) })
                    AppPage.RECAP -> RecapScreen(store,
                        onPlan = { page = AppPage.PLAN }, onToday = { goMain(AppPage.TODAY) },
                        onReport = { page = AppPage.REPORT })
                    AppPage.REPORT -> ReportScreen(store, onBack = { page = AppPage.RECAP })
                    AppPage.RECOGNIZE -> FoodRecognitionScreen(store, flow = foodFlow,
                        onBack = { page = AppPage.LIBRARY },
                        onSelect = { id ->
                            selectedFoodId = id
                            amountOrigin = AppPage.RECOGNIZE
                            page = AppPage.FOOD_AMOUNT
                        },
                        onManualSearch = { page = AppPage.LIBRARY })
                    AppPage.LIBRARY -> FoodLibraryScreen(store,
                        mode = foodFlow, enabled = true,
                        onBack = { page = returnPage },
                        onSelectFood = { id -> selectedFoodId = id; page = AppPage.FOOD_AMOUNT },
                        onCustom = { page=AppPage.CUSTOM },
                        onRecognize = { page = AppPage.RECOGNIZE })
                    AppPage.FOOD_AMOUNT -> FoodAmountScreen(
                        store = store, foodId = selectedFoodId, flow = foodFlow,
                        mealId = selectedMealId, enabled = true,
                        onBack = { page = amountOrigin },
                        onSaved = {
                            successTitle=if(foodFlow==FoodFlow.PLAN) "已加入餐食计划" else "实际加餐已记录"
                            successTarget=if(foodFlow==FoodFlow.PLAN) returnPage else AppPage.TODAY
                            page=AppPage.SUCCESS
                        })
                    AppPage.MEAL_DETAIL -> {
                        val meal = store.plan(selectedMealId)
                        if (meal == null) EmptyMealPage(onBack = { page = AppPage.PLAN })
                        else MealDetailScreen(store, meal,
                            enabled = true,
                            onBack = { page = mealOrigin },
                            onAddFood = { openLibrary(meal.id, FoodFlow.PLAN, AppPage.MEAL_DETAIL) },
                            onLogged = { successTitle="${meal.name}实际份量已保存"; successTarget=AppPage.TODAY; page=AppPage.SUCCESS })
                    }
                    AppPage.GOAL -> GoalScreen(store,
                        onBack = { page = AppPage.TODAY },
                        onSaved = { page = AppPage.TODAY })
                    AppPage.CUSTOM -> CustomFoodScreen(store,
                        onBack={page=AppPage.LIBRARY}, onSaved={id -> selectedFoodId=id;page=AppPage.FOOD_AMOUNT})
                    AppPage.RECORD -> IndependentRecordScreen(store, recordId,
                        onBack={page=AppPage.TODAY}, onSaved={successTitle="加餐份量已更新";successTarget=AppPage.TODAY;page=AppPage.SUCCESS})
                    AppPage.SUCCESS -> SuccessScreen(store, successTitle,
                        onContinue={page=successTarget}, onRecap={page=AppPage.RECAP})
                }
            }

            AnimatedVisibility(visible = page in listOf(AppPage.TODAY, AppPage.PLAN, AppPage.RECAP),
                enter = fadeIn(tween(180)) + androidx.compose.animation.slideInVertically(tween(180)) { it/3 },
                exit = fadeOut(tween(100)) + androidx.compose.animation.slideOutVertically(tween(140)) { it/3 }) {
                MainNavigation(selected = page, enabled = controlsEnabled, onSelect = ::goMain)
            }
        }
        if (!controlsEnabled) Box(Modifier.fillMaxSize().pointerInput(Unit) {
            awaitPointerEventScope { while (true) { awaitPointerEvent().changes.forEach { it.consume() } } }
        })
        }
    }
}

@Composable
private fun MainNavigation(selected: AppPage, enabled: Boolean, onSelect: (AppPage) -> Unit) {
    Surface(color = Paper, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        shadowElevation = 10.dp) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 7.dp, bottom = 3.dp),
            horizontalArrangement = Arrangement.SpaceEvenly) {
            NavigationItem("◉", "今天", selected == AppPage.TODAY, enabled) { onSelect(AppPage.TODAY) }
            NavigationItem("▤", "计划", selected == AppPage.PLAN, enabled) { onSelect(AppPage.PLAN) }
            NavigationItem("⌁", "复盘", selected == AppPage.RECAP, enabled) { onSelect(AppPage.RECAP) }
        }
    }
}

@Composable
private fun RowScope.NavigationItem(icon: String, label: String, active: Boolean, enabled: Boolean,
    onClick: () -> Unit) {
    val background by animateColorAsState(if(active) Forest else Paper, tween(220), label="navigationSurface")
    val foreground by animateColorAsState(if(active) Leaf else Muted, tween(220), label="navigationLabel")
    PressButton(label = "$icon  $label", modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
        height = 44.dp, onClick = { if(enabled) onClick() }, enabled = true,
        background = background, foreground = foreground)
}
