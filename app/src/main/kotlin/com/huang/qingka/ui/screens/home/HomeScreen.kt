package com.huang.qingka.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.huang.qingka.data.db.ExerciseEntry
import com.huang.qingka.data.db.FoodEntry
import com.huang.qingka.data.db.MealSubItem
import com.huang.qingka.data.db.MealSubItemsCodec
import com.huang.qingka.data.db.WeightEntry
import com.huang.qingka.domain.FoodSource
import com.huang.qingka.domain.MealType
import com.huang.qingka.domain.NutritionCalculator
import com.huang.qingka.domain.formatFixed1
import com.huang.qingka.domain.toInputDoubleOrNull
import com.huang.qingka.ui.components.CalorieProgressBar
import com.huang.qingka.ui.components.EditFoodDialog
import com.huang.qingka.ui.components.EmptyStateCard
import com.huang.qingka.ui.components.FoodDraft
import com.huang.qingka.ui.components.MacroPillRow
import com.huang.qingka.ui.components.MealIconRow
import com.huang.qingka.ui.components.MiniWeightDotLine
import com.huang.qingka.ui.components.NumberStepper
import com.huang.qingka.ui.components.PillButton
import com.huang.qingka.ui.components.RoundCard
import com.huang.qingka.ui.components.SemiRingProgress
import com.huang.qingka.ui.screens.profile.qingKaInputColors
import com.huang.qingka.ui.screens.scan.MealSelectorRow
import com.huang.qingka.ui.theme.QingKaColors
import com.huang.qingka.ui.theme.QingKaShapes
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  onOpenScan: (meal: MealType, epochDay: Long, autoLaunch: String?) -> Unit,
  onOpenAiSettings: () -> Unit,
  onOpenGoalSettings: () -> Unit,
  viewModel: HomeViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    viewModel.syncToday()
  }

  var showFabSheet by rememberSaveable { mutableStateOf(false) }
  var addFoodMeal by rememberSaveable { mutableStateOf<MealType?>(null) }
  var editingSingleFoodId by rememberSaveable { mutableStateOf<Long?>(null) }
  var inspectingMealEntryId by rememberSaveable { mutableStateOf<Long?>(null) }
  var showExerciseDialog by rememberSaveable { mutableStateOf(false) }
  var showWeightDialog by rememberSaveable { mutableStateOf(false) }
  var showWeightHistorySheet by rememberSaveable { mutableStateOf(false) }

  val editingSingleFood = editingSingleFoodId?.let { id -> state.foods.find { it.id == id } }
  val inspectingMealEntry = inspectingMealEntryId?.let { id -> state.foods.find { it.id == id } }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(QingKaColors.Background),
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Top header: date selector + AI model badge
      item(key = "top_header") {
        HomeTopHeader(
          epochDay = state.selectedEpochDay,
          isToday = state.isToday,
          modelLabel = if (state.aiConfig.isConfigured) state.aiConfig.model else "配置大模型",
          isAiConfigured = state.aiConfig.isConfigured,
          onPrevDay = viewModel::previousDay,
          onNextDay = viewModel::nextDay,
          onTodayClick = viewModel::jumpToToday,
          onAiBadgeClick = onOpenAiSettings,
        )
      }

      // Card 1: Weight Progress Card
      item(key = "weight_progress") {
        WeightProgressCard(
          state = state,
          onToggleHide = viewModel::toggleHideWeight,
          onOpenGoal = onOpenGoalSettings,
        )
      }

      // Card 2: Diet Calorie Card
      item(key = "diet_card") {
        DietSummaryCard(
          state = state,
          onMealClick = { meal -> onOpenScan(meal, state.selectedEpochDay, null) },
          onExerciseClick = { showExerciseDialog = true },
          onPhotoScanClick = {
            onOpenScan(defaultMealForHour(), state.selectedEpochDay, null)
          },
        )
      }

      // Card 3: Weight Record Quick Card
      item(key = "weight_record_card") {
        WeightRecordCard(
          state = state,
          onQuickAdd = { showWeightDialog = true },
          onOpenHistory = { showWeightHistorySheet = true },
        )
      }

      // Card 4: Today's Meal Groups
      val grouped = state.foodsByMeal
      val hasAnyMeal = state.foods.isNotEmpty() || state.exercises.isNotEmpty()
      if (!hasAnyMeal) {
        item(key = "empty_diary") {
          RoundCard {
            EmptyStateCard(
              icon = Icons.Rounded.CameraAlt,
              title = if (state.isToday) "今天还没有记录饮食" else "当天暂无饮食记录",
              subtitle = "点击上方「拍照识别」，让 AI 帮你估算每餐热量",
            )
          }
        }
      } else {
        MealType.entries.forEach { meal ->
          val mealItems = grouped[meal].orEmpty()
          if (mealItems.isNotEmpty()) {
            item(key = "meal_${meal.name}") {
              MealGroupCard(
                meal = meal,
                items = mealItems,
                onAddMore = { onOpenScan(meal, state.selectedEpochDay, null) },
                onClickItem = { entry ->
                  val subs = entry.decodedSubItems()
                  if (subs.size > 1 || entry.aiNote.isNotBlank() || !entry.photoPath.isNullOrBlank()) {
                    inspectingMealEntryId = entry.id
                  } else {
                    editingSingleFoodId = entry.id
                  }
                },
                onDeleteItem = { viewModel.deleteFood(it.id) },
              )
            }
          }
        }

        if (state.exercises.isNotEmpty()) {
          item(key = "exercise_list") {
            ExerciseGroupCard(
              items = state.exercises,
              onAdd = { showExerciseDialog = true },
              onDelete = { viewModel.deleteExercise(it.id) },
            )
          }
        }
      }
    }

    // Floating mint '+' FAB
    FloatingActionButton(
      onClick = { showFabSheet = true },
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 20.dp, bottom = 20.dp)
        .size(58.dp),
      shape = CircleShape,
      containerColor = QingKaColors.Mint,
      contentColor = Color.White,
      elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
    ) {
      Icon(Icons.Rounded.Add, contentDescription = "快捷记录", modifier = Modifier.size(30.dp))
    }
  }

  // FAB quick action sheet
  if (showFabSheet) {
    ModalBottomSheet(
      onDismissRequest = { showFabSheet = false },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      shape = QingKaShapes.Sheet,
      containerColor = Color.White,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 8.dp)
          .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("快速记录", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          QuickActionTile(
            title = "拍照识热量",
            subtitle = "AI 自动算大卡",
            icon = Icons.Rounded.CameraAlt,
            tint = QingKaColors.MintDark,
            bg = QingKaColors.MintContainer,
            modifier = Modifier.weight(1f),
            onClick = {
              showFabSheet = false
              onOpenScan(defaultMealForHour(), state.selectedEpochDay, "camera")
            },
          )
          QuickActionTile(
            title = "相册选图",
            subtitle = "从相册识别",
            icon = Icons.Rounded.PhotoLibrary,
            tint = QingKaColors.SkyBlue,
            bg = QingKaColors.SkyBlueContainer,
            modifier = Modifier.weight(1f),
            onClick = {
              showFabSheet = false
              onOpenScan(defaultMealForHour(), state.selectedEpochDay, "gallery")
            },
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          QuickActionTile(
            title = "手动记饮食",
            subtitle = "自定义名称热量",
            icon = Icons.Rounded.EditNote,
            tint = QingKaColors.Orange,
            bg = QingKaColors.OrangeContainer,
            modifier = Modifier.weight(1f),
            onClick = {
              showFabSheet = false
              addFoodMeal = defaultMealForHour()
            },
          )
          QuickActionTile(
            title = "记录体重",
            subtitle = "更新今日体重",
            icon = Icons.Rounded.MonitorWeight,
            tint = QingKaColors.Purple,
            bg = QingKaColors.PurpleContainer,
            modifier = Modifier.weight(1f),
            onClick = {
              showFabSheet = false
              showWeightDialog = true
            },
          )
        }
      }
    }
  }

  // Unified meal detail & editor bottom sheet (for photo/multi-dish meals)
  inspectingMealEntry?.let { entry ->
    MealDetailBottomSheet(
      entry = entry,
      onDismiss = { inspectingMealEntryId = null },
      onDeleteEntireMeal = {
        viewModel.deleteFood(entry.id)
        inspectingMealEntryId = null
      },
      onSave = { meal, updatedSubItems ->
        viewModel.updateMealEntrySubItems(entry, meal, updatedSubItems)
        inspectingMealEntryId = null
      },
    )
  }

  // Manual add food dialog
  addFoodMeal?.let { meal ->
    EditFoodDialog(
      title = "手动记录食物",
      initial = FoodDraft(meal = meal),
      showMealSelector = true,
      onDismiss = { addFoodMeal = null },
      onConfirm = { draft ->
        viewModel.addManualFood(draft)
        addFoodMeal = null
      },
    )
  }

  // Edit single food dialog
  editingSingleFood?.let { existing ->
    EditFoodDialog(
      title = "修改食物记录",
      initial = FoodDraft(
        name = existing.name,
        meal = existing.meal,
        grams = existing.grams,
        kcal = existing.kcal,
        protein = existing.protein,
        fat = existing.fat,
        carbs = existing.carbs,
      ),
      showMealSelector = true,
      onDelete = {
        viewModel.deleteFood(existing.id)
        editingSingleFoodId = null
      },
      onDismiss = { editingSingleFoodId = null },
      onConfirm = { draft ->
        viewModel.updateFood(existing, draft)
        editingSingleFoodId = null
      },
    )
  }

  // Simple exercise dialog
  if (showExerciseDialog) {
    AddExerciseDialog(
      onDismiss = { showExerciseDialog = false },
      onConfirm = { name, kcal ->
        viewModel.addExercise(name, kcal)
        showExerciseDialog = false
      },
    )
  }

  // Add weight dialog
  if (showWeightDialog) {
    AddWeightDialog(
      initialKg = state.latestWeight?.kg ?: state.profile.initialWeightKg,
      onDismiss = { showWeightDialog = false },
      onConfirm = { kg ->
        viewModel.addWeight(kg)
        showWeightDialog = false
      },
    )
  }

  // Weight history sheet
  if (showWeightHistorySheet) {
    ModalBottomSheet(
      onDismissRequest = { showWeightHistorySheet = false },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      shape = QingKaShapes.Sheet,
      containerColor = Color.White,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("体重历史记录", style = MaterialTheme.typography.titleLarge)
          TextButton(onClick = { showWeightHistorySheet = false; showWeightDialog = true }) {
            Text("记一笔", color = QingKaColors.MintDark)
          }
        }
        Spacer(Modifier.height(8.dp))
        if (state.weightsDesc.isEmpty()) {
          EmptyStateCard(
            icon = Icons.Rounded.MonitorWeight,
            title = "还没有体重记录",
            subtitle = "记录你的第一次体重，首页半环会自动计算进度",
          )
        } else {
          LazyColumn(
            modifier = Modifier.height(300.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(state.weightsDesc, key = { it.id }) { entry ->
              WeightHistoryRow(entry = entry, onDelete = { viewModel.deleteWeight(entry.id) })
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MealDetailBottomSheet(
  entry: FoodEntry,
  onDismiss: () -> Unit,
  onDeleteEntireMeal: () -> Unit,
  onSave: (MealType, List<MealSubItem>) -> Unit,
) {
  var selectedMeal by rememberSaveable(entry.id) { mutableStateOf(entry.meal) }
  var subItemsJson by rememberSaveable(entry.id) {
    val decoded = entry.decodedSubItems()
    val initialList = if (decoded.isNotEmpty()) {
      decoded
    } else {
      listOf(
        MealSubItem(
          name = entry.name,
          grams = entry.grams,
          kcal = entry.kcal,
          protein = entry.protein,
          fat = entry.fat,
          carbs = entry.carbs,
        ),
      )
    }
    mutableStateOf(MealSubItemsCodec.encode(initialList))
  }
  val subItems = MealSubItemsCodec.decode(subItemsJson)
  fun updateSubItems(next: List<MealSubItem>) {
    subItemsJson = MealSubItemsCodec.encode(next)
  }
  var editingSubId by rememberSaveable(entry.id) { mutableStateOf<String?>(null) }
  var showAddSub by rememberSaveable(entry.id) { mutableStateOf(false) }

  val totalKcal = subItems.sumOf { it.kcal }
  val totalCarbs = subItems.sumOf { it.carbs }
  val totalProtein = subItems.sumOf { it.protein }
  val totalFat = subItems.sumOf { it.fat }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    shape = QingKaShapes.Sheet,
    containerColor = QingKaColors.Background,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("餐食明细", style = MaterialTheme.typography.titleLarge)
        Text(
          text = "${totalKcal.roundToInt()} 千卡 · ${NutritionCalculator.kcalToKj(totalKcal).roundToInt()} 千焦",
          style = MaterialTheme.typography.titleSmall.copy(color = QingKaColors.MintDark, fontWeight = FontWeight.Bold),
        )
      }

      val photoFile = entry.photoPath?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
      if (photoFile != null) {
        AsyncImage(
          model = photoFile,
          contentDescription = entry.name,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .clip(QingKaShapes.Card),
        )
      }

      RoundCard(contentPadding = PaddingValues(14.dp)) {
        Text("所属餐次", style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(8.dp))
        MealSelectorRow(selectedMeal = selectedMeal, onSelectMeal = { selectedMeal = it })
        Spacer(Modifier.height(10.dp))
        MacroPillRow(carbs = totalCarbs, protein = totalProtein, fat = totalFat)
        if (entry.aiNote.isNotBlank()) {
          Spacer(Modifier.height(10.dp))
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(QingKaShapes.InnerTile)
              .background(QingKaColors.MintContainer)
              .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = QingKaColors.MintDark, modifier = Modifier.size(16.dp))
            Text(entry.aiNote, style = MaterialTheme.typography.bodyMedium.copy(color = QingKaColors.TextPrimary))
          }
        }
      }

      subItems.forEach { sub ->
        key(sub.id) {
          val step = if (sub.grams >= 100.0) 20.0 else 10.0
          RoundCard(contentPadding = PaddingValues(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(sub.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                Text(
                  text = "${sub.kcal.roundToInt()} 千卡 · 碳${sub.carbs.roundToInt()} 蛋${sub.protein.roundToInt()} 脂${sub.fat.roundToInt()}",
                  style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                  modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(QingKaColors.SurfaceSubtle)
                    .clickable { editingSubId = sub.id },
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Rounded.Edit, contentDescription = "编辑", tint = QingKaColors.TextSecondary, modifier = Modifier.size(17.dp))
                }
                Box(
                  modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(QingKaColors.CoralContainer)
                    .clickable { updateSubItems(subItems.filterNot { it.id == sub.id }) },
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = QingKaColors.Coral, modifier = Modifier.size(17.dp))
                }
              }
            }
            Spacer(Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End,
            ) {
              NumberStepper(
                value = sub.grams,
                onValueChange = { newGrams ->
                  updateSubItems(
                    subItems.map { item ->
                      if (item.id == sub.id) {
                        val scaled = NutritionCalculator.scaleByGrams(
                          oldGrams = item.grams,
                          newGrams = newGrams,
                          kcal = item.kcal,
                          protein = item.protein,
                          fat = item.fat,
                          carbs = item.carbs,
                        )
                        item.copy(
                          grams = scaled.grams,
                          kcal = scaled.kcal,
                          protein = scaled.protein,
                          fat = scaled.fat,
                          carbs = scaled.carbs,
                        )
                      } else {
                        item
                      }
                    },
                  )
                },
                step = step,
                min = 5.0,
                max = 3000.0,
              )
            }
          }
        }
      }

      PillButton(
        text = "向本餐添加一项食物",
        onClick = { showAddSub = true },
        modifier = Modifier.fillMaxWidth(),
        containerColor = Color.White,
        contentColor = QingKaColors.MintDark,
        icon = Icons.Rounded.Add,
        height = 44.dp,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        PillButton(
          text = "删除整条",
          onClick = onDeleteEntireMeal,
          modifier = Modifier.weight(0.42f),
          containerColor = QingKaColors.CoralContainer,
          contentColor = QingKaColors.Coral,
          icon = Icons.Rounded.DeleteOutline,
          height = 48.dp,
        )
        PillButton(
          text = if (subItems.isEmpty()) "确认删除" else "保存修改",
          onClick = { onSave(selectedMeal, subItems) },
          modifier = Modifier.weight(0.58f),
          icon = Icons.Rounded.Check,
          height = 48.dp,
        )
      }
    }
  }

  val editingSub = editingSubId?.let { id -> subItems.find { it.id == id } }
  editingSub?.let { sub ->
    EditFoodDialog(
      title = "编辑菜品",
      initial = FoodDraft(
        name = sub.name,
        meal = selectedMeal,
        grams = sub.grams,
        kcal = sub.kcal,
        protein = sub.protein,
        fat = sub.fat,
        carbs = sub.carbs,
      ),
      onDismiss = { editingSubId = null },
      onConfirm = { draft ->
        updateSubItems(
          subItems.map { item ->
            if (item.id == sub.id) {
              item.copy(
                name = draft.name,
                grams = draft.grams,
                kcal = draft.kcal,
                protein = draft.protein,
                fat = draft.fat,
                carbs = draft.carbs,
              )
            } else {
              item
            }
          },
        )
        editingSubId = null
      },
    )
  }

  if (showAddSub) {
    EditFoodDialog(
      title = "添加菜品",
      initial = FoodDraft(meal = selectedMeal),
      onDismiss = { showAddSub = false },
      onConfirm = { draft ->
        updateSubItems(
          subItems + MealSubItem(
            name = draft.name,
            grams = draft.grams,
            kcal = draft.kcal,
            protein = draft.protein,
            fat = draft.fat,
            carbs = draft.carbs,
          ),
        )
        showAddSub = false
      },
    )
  }
}

@Composable
private fun HomeTopHeader(
  epochDay: Long,
  isToday: Boolean,
  modelLabel: String,
  isAiConfigured: Boolean,
  onPrevDay: () -> Unit,
  onNextDay: () -> Unit,
  onTodayClick: () -> Unit,
  onAiBadgeClick: () -> Unit,
) {
  val date = LocalDate.ofEpochDay(epochDay)
  val formatted = if (isToday) {
    "今天 · ${date.monthValue}月${date.dayOfMonth}日"
  } else {
    "${date.monthValue}月${date.dayOfMonth}日"
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier
        .clip(QingKaShapes.Pill)
        .background(Color.White)
        .padding(horizontal = 4.dp, vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onPrevDay, modifier = Modifier.size(32.dp)) {
        Icon(Icons.Rounded.ChevronLeft, contentDescription = "前一天", modifier = Modifier.size(20.dp))
      }
      Text(
        text = formatted,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        modifier = Modifier
          .clip(QingKaShapes.Pill)
          .clickable(onClick = onTodayClick)
          .padding(horizontal = 6.dp, vertical = 4.dp),
      )
      IconButton(onClick = onNextDay, enabled = !isToday, modifier = Modifier.size(32.dp)) {
        Icon(
          Icons.Rounded.ChevronRight,
          contentDescription = "后一天",
          tint = if (isToday) QingKaColors.TextTertiary else QingKaColors.TextPrimary,
          modifier = Modifier.size(20.dp),
        )
      }
    }

    Row(
      modifier = Modifier
        .clip(QingKaShapes.Pill)
        .background(if (isAiConfigured) QingKaColors.MintContainer else QingKaColors.OrangeContainer)
        .clickable(onClick = onAiBadgeClick)
        .padding(horizontal = 12.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.AutoAwesome,
        contentDescription = null,
        tint = if (isAiConfigured) QingKaColors.MintDark else QingKaColors.Orange,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = modelLabel,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.labelMedium.copy(
          color = if (isAiConfigured) QingKaColors.MintDark else Color(0xFFB45309),
          fontWeight = FontWeight.SemiBold,
        ),
        modifier = Modifier.width(86.dp),
      )
    }
  }
}

@Composable
private fun WeightProgressCard(
  state: HomeUiState,
  onToggleHide: () -> Unit,
  onOpenGoal: () -> Unit,
) {
  val wp = state.weightProgress
  val masked = state.hideWeightNumbers

  RoundCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text("体重进度", style = MaterialTheme.typography.titleLarge)
        Box(
          modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .clickable(onClick = onToggleHide),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (masked) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
            contentDescription = "隐私隐藏",
            tint = QingKaColors.Mint,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Row(
        modifier = Modifier
          .clip(QingKaShapes.Pill)
          .clickable(onClick = onOpenGoal)
          .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "本轮剩余${state.remainingPlanDays}天",
          style = MaterialTheme.typography.bodyMedium,
        )
        Icon(
          Icons.Rounded.ChevronRight,
          contentDescription = null,
          tint = QingKaColors.TextTertiary,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    Spacer(Modifier.height(6.dp))

    SemiRingProgress(
      progress = wp.progressFraction,
      initialValue = if (masked) "****" else String.format("%.2f", wp.initialKg),
      centerValue = if (masked) "****" else String.format("%.2f", wp.deltaKg),
      centerSubtitle = wp.subtitle,
      targetValue = if (masked) "****" else String.format("%.2f", wp.targetKg),
    )
  }
}

@Composable
private fun DietSummaryCard(
  state: HomeUiState,
  onMealClick: (MealType) -> Unit,
  onExerciseClick: () -> Unit,
  onPhotoScanClick: () -> Unit,
) {
  val isOver = state.remainingKcal < 0
  val displayRemain = abs(state.remainingKcal).roundToInt()

  RoundCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("饮食热量", style = MaterialTheme.typography.titleLarge)
      Text(
        text = "每日目标 ${state.targetKcal.roundToInt()} 千卡",
        style = MaterialTheme.typography.labelMedium,
      )
    }

    Spacer(Modifier.height(16.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Column(modifier = Modifier.weight(1.15f)) {
        Text(
          text = if (isOver) "已超出" else "还可吃",
          style = MaterialTheme.typography.bodyMedium.copy(
            color = if (isOver) QingKaColors.Coral else QingKaColors.TextSecondary,
          ),
        )
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
          Text(
            text = "$displayRemain",
            style = MaterialTheme.typography.displayMedium.copy(
              fontSize = 30.sp,
              color = if (isOver) QingKaColors.Coral else QingKaColors.TextPrimary,
            ),
          )
          Text(
            text = "千卡",
            style = MaterialTheme.typography.bodyMedium.copy(color = QingKaColors.TextPrimary),
            modifier = Modifier.padding(bottom = 4.dp),
          )
        }
      }

      Column(
        modifier = Modifier
          .weight(0.92f)
          .clip(QingKaShapes.InnerTile)
          .background(QingKaColors.MintContainer)
          .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "${state.foodKcal.roundToInt()}",
          style = MaterialTheme.typography.headlineSmall.copy(
            color = QingKaColors.MintDark,
            fontSize = 20.sp,
          ),
        )
        Spacer(Modifier.height(2.dp))
        Text("饮食", style = MaterialTheme.typography.labelMedium)
      }

      Column(
        modifier = Modifier
          .weight(0.92f)
          .clip(QingKaShapes.InnerTile)
          .background(QingKaColors.OrangeContainer)
          .clickable(onClick = onExerciseClick)
          .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "${state.exerciseKcal.roundToInt()}",
          style = MaterialTheme.typography.headlineSmall.copy(
            color = QingKaColors.Orange,
            fontSize = 20.sp,
          ),
        )
        Spacer(Modifier.height(2.dp))
        Text("运动", style = MaterialTheme.typography.labelMedium)
      }
    }

    Spacer(Modifier.height(14.dp))
    CalorieProgressBar(
      consumed = state.foodKcal,
      target = (state.targetKcal + state.exerciseKcal).coerceAtLeast(1.0),
    )

    Spacer(Modifier.height(10.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      MacroMiniProgress("碳水", state.carbsGrams, state.macroTargets.carbsGrams, QingKaColors.Carbs)
      MacroMiniProgress("蛋白", state.proteinGrams, state.macroTargets.proteinGrams, QingKaColors.Protein)
      MacroMiniProgress("脂肪", state.fatGrams, state.macroTargets.fatGrams, QingKaColors.Fat)
    }

    Spacer(Modifier.height(16.dp))
    MealIconRow(
      onBreakfastClick = { onMealClick(MealType.BREAKFAST) },
      onLunchClick = { onMealClick(MealType.LUNCH) },
      onDinnerClick = { onMealClick(MealType.DINNER) },
      onSnackClick = { onMealClick(MealType.SNACK) },
      onTreatsClick = { onMealClick(MealType.TREATS) },
      onExerciseClick = onExerciseClick,
    )

    Spacer(Modifier.height(16.dp))
    PillButton(
      text = "拍照识别",
      onClick = onPhotoScanClick,
      modifier = Modifier.fillMaxWidth(),
      containerColor = QingKaColors.MintContainer,
      contentColor = QingKaColors.MintDark,
      icon = Icons.Rounded.CameraAlt,
      height = 50.dp,
    )
  }
}

@Composable
private fun MacroMiniProgress(label: String, current: Double, target: Double, dotColor: Color) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
    Text(
      text = "$label ${current.roundToInt()}/${target.roundToInt()}g",
      style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
    )
  }
}

@Composable
private fun WeightRecordCard(
  state: HomeUiState,
  onQuickAdd: () -> Unit,
  onOpenHistory: () -> Unit,
) {
  val latest = state.latestWeight
  val displayKg = latest?.kg ?: state.profile.initialWeightKg
  val updateLabel = if (latest != null) {
    val timeStr = Instant.ofEpochMilli(latest.createdAt)
      .atZone(ZoneId.systemDefault())
      .format(DateTimeFormatter.ofPattern("MM-dd HH:mm"))
    "$timeStr 更新"
  } else {
    "点击右侧「+」记录今日体重"
  }

  RoundCard(onClick = onOpenHistory) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text("体重记录", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(2.dp))
        Text(updateLabel, style = MaterialTheme.typography.labelMedium)
      }
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(CircleShape)
          .background(QingKaColors.MintContainer)
          .clickable(onClick = onQuickAdd),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Rounded.Add, contentDescription = "记体重", tint = QingKaColors.MintDark, modifier = Modifier.size(22.dp))
      }
    }

    Spacer(Modifier.height(16.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Bottom,
    ) {
      Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = if (state.hideWeightNumbers) "****" else String.format("%.2f", displayKg),
          style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp),
        )
        Text(
          text = "公斤",
          style = MaterialTheme.typography.bodyMedium.copy(color = QingKaColors.TextPrimary),
          modifier = Modifier.padding(bottom = 3.dp),
        )
      }
      MiniWeightDotLine(values = state.weightsDesc.reversed().map { it.kg })
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MealGroupCard(
  meal: MealType,
  items: List<FoodEntry>,
  onAddMore: () -> Unit,
  onClickItem: (FoodEntry) -> Unit,
  onDeleteItem: (FoodEntry) -> Unit,
) {
  val totalKcal = items.sumOf { it.kcal }.roundToInt()
  RoundCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(meal.label, style = MaterialTheme.typography.titleMedium)
        Text(
          text = "$totalKcal 千卡",
          style = MaterialTheme.typography.labelMedium.copy(color = QingKaColors.MintDark, fontWeight = FontWeight.SemiBold),
        )
      }
      Box(
        modifier = Modifier
          .size(28.dp)
          .clip(CircleShape)
          .background(QingKaColors.MintContainer)
          .clickable(onClick = onAddMore),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Rounded.Add, contentDescription = "添加${meal.label}", tint = QingKaColors.MintDark, modifier = Modifier.size(16.dp))
      }
    }

    Spacer(Modifier.height(10.dp))
    items.forEachIndexed { idx, entry ->
      key(entry.id) {
        if (idx > 0) {
          HorizontalDivider(color = QingKaColors.Divider, modifier = Modifier.padding(vertical = 8.dp))
        }
        val dismissState = rememberSwipeToDismissBoxState(
          positionalThreshold = { totalDistance -> totalDistance * 0.28f },
        )
        SwipeToDismissBox(
          state = dismissState,
          enableDismissFromStartToEnd = false,
          onDismiss = { direction ->
            if (direction == SwipeToDismissBoxValue.EndToStart) {
              onDeleteItem(entry)
            }
          },
          backgroundContent = {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .clip(QingKaShapes.InnerTile)
                .background(QingKaColors.CoralContainer)
                .padding(horizontal = 18.dp),
              contentAlignment = Alignment.CenterEnd,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = QingKaColors.Coral, modifier = Modifier.size(20.dp))
                Text("删除", style = MaterialTheme.typography.labelMedium.copy(color = QingKaColors.Coral))
              }
            }
          },
        ) {
          FoodEntryRow(
            entry = entry,
            onClick = { onClickItem(entry) },
          )
        }
      }
    }
  }
}

@Composable
private fun FoodEntryRow(
  entry: FoodEntry,
  onClick: () -> Unit,
) {
  val subCount = entry.decodedSubItems().size
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(Color.White)
      .clip(QingKaShapes.InnerTile)
      .clickable(onClick = onClick)
      .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    val photoFile = entry.photoPath?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
    if (photoFile != null) {
      AsyncImage(
        model = photoFile,
        contentDescription = entry.name,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(48.dp)
          .clip(QingKaShapes.InnerTile),
      )
    } else {
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(QingKaShapes.InnerTile)
          .background(QingKaColors.MintContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = QingKaColors.MintDark, modifier = Modifier.size(22.dp))
      }
    }

    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
          text = entry.name,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false),
        )
        if (subCount > 1) {
          Text(
            text = "${subCount}样",
            style = MaterialTheme.typography.labelSmall.copy(color = QingKaColors.TextSecondary, fontSize = 10.sp),
            modifier = Modifier
              .clip(QingKaShapes.Pill)
              .background(QingKaColors.SurfaceSubtle)
              .padding(horizontal = 6.dp, vertical = 1.dp),
          )
        }
        if (entry.source == FoodSource.AI) {
          Text(
            text = "AI",
            style = MaterialTheme.typography.labelSmall.copy(color = QingKaColors.MintDark, fontSize = 10.sp),
            modifier = Modifier
              .clip(QingKaShapes.Pill)
              .background(QingKaColors.MintContainer)
              .padding(horizontal = 6.dp, vertical = 1.dp),
          )
        }
      }
      Text(
        text = "${entry.grams.roundToInt()}g · 碳${entry.carbs.roundToInt()} 蛋${entry.protein.roundToInt()} 脂${entry.fat.roundToInt()}",
        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
      )
    }

    Column(horizontalAlignment = Alignment.End) {
      Text(
        text = "${entry.kcal.roundToInt()} 千卡",
        style = MaterialTheme.typography.titleSmall.copy(
          fontWeight = FontWeight.Bold,
          fontFeatureSettings = "tnum",
        ),
      )
      Text(
        text = "${NutritionCalculator.kcalToKj(entry.kcal).roundToInt()} 千焦",
        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
      )
    }
  }
}

@Composable
private fun ExerciseGroupCard(
  items: List<ExerciseEntry>,
  onAdd: () -> Unit,
  onDelete: (ExerciseEntry) -> Unit,
) {
  RoundCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("运动消耗", style = MaterialTheme.typography.titleMedium)
        Text(
          text = "${items.sumOf { it.kcal }.roundToInt()} 千卡",
          style = MaterialTheme.typography.labelMedium.copy(color = QingKaColors.Orange, fontWeight = FontWeight.SemiBold),
        )
      }
      Box(
        modifier = Modifier
          .size(28.dp)
          .clip(CircleShape)
          .background(QingKaColors.OrangeContainer)
          .clickable(onClick = onAdd),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Rounded.Add, contentDescription = "添加运动", tint = QingKaColors.Orange, modifier = Modifier.size(16.dp))
      }
    }
    Spacer(Modifier.height(10.dp))
    items.forEachIndexed { idx, ex ->
      key(ex.id) {
        if (idx > 0) HorizontalDivider(color = QingKaColors.Divider, modifier = Modifier.padding(vertical = 6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
              modifier = Modifier.size(36.dp).clip(CircleShape).background(QingKaColors.OrangeContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.AutoMirrored.Rounded.DirectionsRun, contentDescription = null, tint = QingKaColors.Orange, modifier = Modifier.size(18.dp))
            }
            Text(ex.name, style = MaterialTheme.typography.titleSmall)
          }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "-${ex.kcal.roundToInt()} 千卡",
              style = MaterialTheme.typography.titleSmall.copy(color = QingKaColors.Orange, fontWeight = FontWeight.Bold),
            )
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(QingKaColors.SurfaceSubtle)
                .clickable { onDelete(ex) },
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = QingKaColors.Coral, modifier = Modifier.size(17.dp))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun QuickActionTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  tint: Color,
  bg: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .clip(QingKaShapes.CardMedium)
      .background(bg)
      .clickable(onClick = onClick)
      .padding(14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier = Modifier.size(40.dp).clip(CircleShape).background(Color.White),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
    Column {
      Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
      Text(subtitle, style = MaterialTheme.typography.labelSmall)
    }
  }
}

@Composable
private fun AddExerciseDialog(
  onDismiss: () -> Unit,
  onConfirm: (String, Double) -> Unit,
) {
  var name by rememberSaveable { mutableStateOf("快走 / 慢跑") }
  var kcalText by rememberSaveable { mutableStateOf("") }
  var error by rememberSaveable { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = QingKaShapes.Card,
    containerColor = Color.White,
    title = { Text("记录运动消耗", style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("运动名称") },
          singleLine = true,
          shape = QingKaShapes.Input,
          modifier = Modifier.fillMaxWidth(),
          colors = qingKaInputColors(),
        )
        OutlinedTextField(
          value = kcalText,
          onValueChange = { kcalText = it; error = null },
          label = { Text("消耗热量（千卡）") },
          placeholder = { Text("例如：220") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = QingKaShapes.Input,
          modifier = Modifier.fillMaxWidth(),
          colors = qingKaInputColors(),
        )
        error?.let { Text(it, style = MaterialTheme.typography.labelMedium.copy(color = QingKaColors.Coral)) }
      }
    },
    confirmButton = {
      TextButton(onClick = {
        val k = kcalText.toInputDoubleOrNull()
        if (k == null || k <= 0) {
          error = "请输入大于 0 的消耗千卡数"
        } else {
          onConfirm(name, k)
        }
      }) {
        Text("保存", color = QingKaColors.MintDark)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("取消", color = QingKaColors.TextSecondary) }
    },
  )
}

@Composable
private fun AddWeightDialog(
  initialKg: Double,
  onDismiss: () -> Unit,
  onConfirm: (Double) -> Unit,
) {
  var kgText by rememberSaveable(initialKg) { mutableStateOf(initialKg.formatFixed1()) }
  var error by rememberSaveable { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = QingKaShapes.Card,
    containerColor = Color.White,
    title = { Text("记录体重", style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = kgText,
          onValueChange = { kgText = it; error = null },
          label = { Text("体重（公斤 / kg）") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = QingKaShapes.Input,
          modifier = Modifier.fillMaxWidth(),
          colors = qingKaInputColors(),
        )
        error?.let { Text(it, style = MaterialTheme.typography.labelMedium.copy(color = QingKaColors.Coral)) }
      }
    },
    confirmButton = {
      TextButton(onClick = {
        val kg = kgText.toInputDoubleOrNull()
        if (kg == null || kg !in 20.0..300.0) {
          error = "请输入 20 ~ 300 之间的合理体重"
        } else {
          onConfirm(kg)
        }
      }) {
        Text("保存", color = QingKaColors.MintDark)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("取消", color = QingKaColors.TextSecondary) }
    },
  )
}

@Composable
private fun WeightHistoryRow(
  entry: WeightEntry,
  onDelete: () -> Unit,
) {
  val dateStr = LocalDate.ofEpochDay(entry.epochDay)
    .format(DateTimeFormatter.ofPattern("yyyy年M月d日"))
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(QingKaShapes.InnerTile)
      .background(QingKaColors.SurfaceSubtle)
      .padding(horizontal = 14.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column {
      Text(
        text = "${String.format("%.2f", entry.kg)} 公斤",
        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
      )
      Text(dateStr, style = MaterialTheme.typography.labelSmall)
    }
    Box(
      modifier = Modifier
        .size(34.dp)
        .clip(CircleShape)
        .background(QingKaColors.CoralContainer)
        .clickable(onClick = onDelete),
      contentAlignment = Alignment.Center,
    ) {
      Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = QingKaColors.Coral, modifier = Modifier.size(17.dp))
    }
  }
}

private fun defaultMealForHour(): MealType {
  val h = java.time.LocalTime.now().hour
  return when {
    h < 10 -> MealType.BREAKFAST
    h < 15 -> MealType.LUNCH
    h < 21 -> MealType.DINNER
    else -> MealType.SNACK
  }
}
