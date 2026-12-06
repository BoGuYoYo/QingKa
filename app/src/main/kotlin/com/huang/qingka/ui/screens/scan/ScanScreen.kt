package com.huang.qingka.ui.screens.scan

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.huang.qingka.data.ai.AnalyzedFood
import com.huang.qingka.domain.MealType
import com.huang.qingka.domain.NutritionCalculator
import com.huang.qingka.ui.components.EditFoodDialog
import com.huang.qingka.ui.components.FoodDraft
import com.huang.qingka.ui.components.MacroDonut
import com.huang.qingka.ui.components.MacroPillRow
import com.huang.qingka.ui.components.NumberStepper
import com.huang.qingka.ui.components.PillButton
import com.huang.qingka.ui.components.RoundCard
import com.huang.qingka.ui.screens.profile.qingKaInputColors
import com.huang.qingka.ui.theme.QingKaColors
import com.huang.qingka.ui.theme.QingKaShapes
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(
  autoLaunch: String? = null,
  onBack: () -> Unit,
  onOpenAiSettings: () -> Unit,
  viewModel: ScanViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  var pendingCameraUriStr by rememberSaveable { mutableStateOf<String?>(null) }
  var editingItemId by rememberSaveable { mutableStateOf<String?>(null) }
  var showAddManualDialog by rememberSaveable { mutableStateOf(false) }
  var autoLaunchedOnce by rememberSaveable { mutableStateOf(false) }

  val cameraLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicture(),
  ) { success ->
    val uri = pendingCameraUriStr?.let(Uri::parse)
    pendingCameraUriStr = null
    if (success && uri != null) {
      viewModel.onImagePicked(uri)
    }
  }

  val galleryLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      viewModel.onImagePicked(uri)
    }
  }

  fun launchCamera() {
    if (!state.isAiConfigured) {
      onOpenAiSettings()
      return
    }
    val uri = viewModel.createTempCameraUri()
    pendingCameraUriStr = uri.toString()
    cameraLauncher.launch(uri)
  }

  fun launchGallery() {
    if (!state.isAiConfigured) {
      onOpenAiSettings()
      return
    }
    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
  }

  LaunchedEffect(state.phase) {
    if (state.phase is ScanPhase.Saved) {
      onBack()
    }
  }

  LaunchedEffect(autoLaunch, state.isAiConfigured) {
    if (!autoLaunchedOnce && autoLaunch != null && state.isAiConfigured && state.phase is ScanPhase.Idle) {
      autoLaunchedOnce = true
      when (autoLaunch) {
        "camera" -> launchCamera()
        "gallery" -> launchGallery()
      }
    }
  }

  Scaffold(
    containerColor = QingKaColors.Background,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = when (state.phase) {
              is ScanPhase.Analyzing -> "AI 识图中"
              is ScanPhase.Result -> "识别结果"
              else -> "拍照识热量"
            },
            style = MaterialTheme.typography.titleLarge,
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
          }
        },
        actions = {
          IconButton(onClick = onOpenAiSettings) {
            Icon(Icons.Rounded.Settings, contentDescription = "AI 设置", tint = QingKaColors.TextSecondary)
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = QingKaColors.Background),
      )
    },
    bottomBar = {
      val res = state.phase as? ScanPhase.Result
      if (res != null && res.items.isNotEmpty()) {
        val totalKcal = res.items.sumOf { it.kcal }.roundToInt()
        Surface(
          color = Color.White,
          shadowElevation = 8.dp,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .navigationBarsPadding()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            state.saveError?.let { err ->
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(QingKaShapes.InnerTile)
                  .background(QingKaColors.CoralContainer)
                  .padding(horizontal = 12.dp, vertical = 8.dp),
              ) {
                Text(
                  text = err,
                  style = MaterialTheme.typography.labelMedium.copy(color = QingKaColors.Coral),
                )
              }
            }
            PillButton(
              text = if (state.isSaving) "正在保存…" else "保存为一条${state.selectedMeal.label}（共 $totalKcal 千卡）",
              onClick = viewModel::saveAllToDiary,
              modifier = Modifier.fillMaxWidth(),
              icon = Icons.Rounded.Check,
              enabled = !state.isSaving,
              loading = state.isSaving,
              height = 52.dp,
            )
          }
        }
      }
    },
  ) { innerPadding ->
    when (val phase = state.phase) {
      is ScanPhase.Idle -> {
        ScanIdleContent(
          state = state,
          onSelectMeal = viewModel::selectMeal,
          onHintChange = viewModel::updateExtraHint,
          onTakePhoto = ::launchCamera,
          onPickGallery = ::launchGallery,
          onOpenAiSettings = onOpenAiSettings,
          onManualFallback = { showAddManualDialog = true },
          modifier = Modifier.padding(innerPadding),
        )
      }

      is ScanPhase.Analyzing -> {
        ScanAnalyzingContent(
          photoPath = phase.photoPath,
          modelName = phase.modelName,
          onCancel = viewModel::cancelAnalysis,
          modifier = Modifier.padding(innerPadding),
        )
      }

      is ScanPhase.Result -> {
        ScanResultContent(
          phase = phase,
          selectedMeal = state.selectedMeal,
          onSelectMeal = viewModel::selectMeal,
          onRetake = ::launchCamera,
          onPickGallery = ::launchGallery,
          onChangeGrams = viewModel::updateItemGrams,
          onEditItem = { editingItemId = it.localId },
          onDeleteItem = viewModel::removeItem,
          onAddManualItem = { showAddManualDialog = true },
          contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = innerPadding.calculateTopPadding() + 8.dp,
            bottom = innerPadding.calculateBottomPadding() + 24.dp,
          ),
        )
      }

      is ScanPhase.Error -> {
        ScanErrorContent(
          phase = phase,
          onRetry = viewModel::retryAnalysis,
          onRetake = ::launchCamera,
          onOpenAiSettings = onOpenAiSettings,
          onManualFallback = { showAddManualDialog = true },
          modifier = Modifier.padding(innerPadding),
        )
      }

      is ScanPhase.Saved -> {}
    }
  }

  val editingItem = (state.phase as? ScanPhase.Result)?.items?.find { it.localId == editingItemId }
  editingItem?.let { item ->
    EditFoodDialog(
      title = "编辑食物信息",
      initial = FoodDraft(
        name = item.name,
        meal = state.selectedMeal,
        grams = item.grams,
        kcal = item.kcal,
        protein = item.protein,
        fat = item.fat,
        carbs = item.carbs,
      ),
      onDismiss = { editingItemId = null },
      onConfirm = { draft ->
        viewModel.updateItemFull(item.localId, draft)
        editingItemId = null
      },
    )
  }

  if (showAddManualDialog) {
    EditFoodDialog(
      title = "手动添加一项食物",
      initial = FoodDraft(meal = state.selectedMeal),
      onDismiss = { showAddManualDialog = false },
      onConfirm = { draft ->
        viewModel.addManualItem(draft)
        showAddManualDialog = false
      },
    )
  }
}

@Composable
private fun ScanIdleContent(
  state: ScanUiState,
  onSelectMeal: (MealType) -> Unit,
  onHintChange: (String) -> Unit,
  onTakePhoto: () -> Unit,
  onPickGallery: () -> Unit,
  onOpenAiSettings: () -> Unit,
  onManualFallback: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    if (!state.isAiConfigured) {
      RoundCard(
        containerColor = QingKaColors.OrangeContainer,
        contentPadding = PaddingValues(18.dp),
      ) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = QingKaColors.Orange)
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "尚未配置大模型 API",
              style = MaterialTheme.typography.titleMedium.copy(color = Color(0xFFB45309)),
            )
            Text(
              text = "填写你自己的 API Key（如通义千问、豆包、硅基流动或 OpenRouter）即可开启拍照自动估算大卡。",
              style = MaterialTheme.typography.bodyMedium.copy(color = QingKaColors.TextPrimary),
            )
            PillButton(
              text = "立即去配置 AI 接口",
              onClick = onOpenAiSettings,
              containerColor = QingKaColors.Orange,
              contentColor = Color.White,
              height = 42.dp,
            )
          }
        }
      }
    } else {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(QingKaShapes.Pill)
          .background(QingKaColors.MintContainer)
          .clickable(onClick = onOpenAiSettings)
          .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = QingKaColors.MintDark, modifier = Modifier.size(18.dp))
          Text(
            text = "当前模型：${state.aiConfig.model}",
            style = MaterialTheme.typography.labelLarge.copy(color = QingKaColors.MintDark),
          )
        }
        Text("切换", style = MaterialTheme.typography.labelMedium.copy(color = QingKaColors.MintDark))
      }
    }

    RoundCard {
      Text("记录到哪一餐？", style = MaterialTheme.typography.titleMedium)
      Spacer(Modifier.height(10.dp))
      MealSelectorRow(selectedMeal = state.selectedMeal, onSelectMeal = onSelectMeal)
    }

    RoundCard {
      Text("拍摄或上传餐食照片", style = MaterialTheme.typography.titleMedium)
      Spacer(Modifier.height(6.dp))
      Text(
        text = "尽量俯拍清晰展示食物分量，AI 会自动拆解每道菜的克数、大卡和三大营养素，保存时会合并为一整条餐食记录。",
        style = MaterialTheme.typography.bodyMedium,
      )
      Spacer(Modifier.height(16.dp))
      OutlinedTextField(
        value = state.extraHint,
        onValueChange = onHintChange,
        label = { Text("补充说明（可选）") },
        placeholder = { Text("如：去皮鸡腿、无糖拿铁、少油炒菜") },
        singleLine = true,
        shape = QingKaShapes.Input,
        modifier = Modifier.fillMaxWidth(),
        colors = qingKaInputColors(),
      )
      Spacer(Modifier.height(18.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PillButton(
          text = "拍照识别",
          onClick = onTakePhoto,
          modifier = Modifier.weight(1f),
          icon = Icons.Rounded.CameraAlt,
          height = 52.dp,
        )
        PillButton(
          text = "从相册选",
          onClick = onPickGallery,
          modifier = Modifier.weight(1f),
          containerColor = QingKaColors.MintContainer,
          contentColor = QingKaColors.MintDark,
          icon = Icons.Rounded.PhotoLibrary,
          height = 52.dp,
        )
      }
      Spacer(Modifier.height(10.dp))
      Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        TextButton(onClick = onManualFallback) {
          Text("不想拍照？直接手动添加食物", color = QingKaColors.TextSecondary)
        }
      }
    }
  }
}

@Composable
private fun ScanAnalyzingContent(
  photoPath: String,
  modelName: String,
  onCancel: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "scan_beam")
  val scanProgress by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1650, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "scan_line",
  )

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 20.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(320.dp)
        .clip(QingKaShapes.Card)
        .background(Color.Black),
    ) {
      AsyncImage(
        model = File(photoPath),
        contentDescription = "待识别食物照片",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )

      Canvas(modifier = Modifier.fillMaxSize()) {
        val y = size.height * scanProgress
        val bandHeight = 76.dp.toPx()
        drawRect(
          brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, QingKaColors.Mint.copy(alpha = 0.35f), QingKaColors.Mint.copy(alpha = 0.05f)),
            startY = (y - bandHeight).coerceAtLeast(0f),
            endY = y,
          ),
          topLeft = Offset(0f, (y - bandHeight).coerceAtLeast(0f)),
          size = Size(size.width, bandHeight.coerceAtMost(y)),
        )
        drawLine(
          color = QingKaColors.MintLight,
          start = Offset(0f, y),
          end = Offset(size.width, y),
          strokeWidth = 3.dp.toPx(),
        )
      }
    }

    RoundCard {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "AI 营养师正在分析食物与分量…",
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text = "调用模型：$modelName",
          style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = onCancel) {
          Text("取消", color = QingKaColors.TextSecondary)
        }
      }
    }
  }
}

@Composable
private fun ScanResultContent(
  phase: ScanPhase.Result,
  selectedMeal: MealType,
  onSelectMeal: (MealType) -> Unit,
  onRetake: () -> Unit,
  onPickGallery: () -> Unit,
  onChangeGrams: (String, Double) -> Unit,
  onEditItem: (AnalyzedFood) -> Unit,
  onDeleteItem: (String) -> Unit,
  onAddManualItem: () -> Unit,
  contentPadding: PaddingValues,
) {
  val totalKcal = phase.items.sumOf { it.kcal }
  val totalKj = NutritionCalculator.kcalToKj(totalKcal)
  val totalCarbs = phase.items.sumOf { it.carbs }
  val totalProtein = phase.items.sumOf { it.protein }
  val totalFat = phase.items.sumOf { it.fat }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = contentPadding,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Photo header if present
    if (phase.photoPath.isNotBlank() && File(phase.photoPath).exists()) {
      item(key = "photo_header") {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(QingKaShapes.Card),
        ) {
          AsyncImage(
            model = File(phase.photoPath),
            contentDescription = "餐食照片",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Row(
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              onClick = onRetake,
              shape = QingKaShapes.Pill,
              color = Color.Black.copy(alpha = 0.55f),
            ) {
              Text(
                text = "重拍",
                style = MaterialTheme.typography.labelMedium.copy(color = Color.White),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              )
            }
            Surface(
              onClick = onPickGallery,
              shape = QingKaShapes.Pill,
              color = Color.Black.copy(alpha = 0.55f),
            ) {
              Text(
                text = "换图",
                style = MaterialTheme.typography.labelMedium.copy(color = Color.White),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              )
            }
          }
        }
      }
    }

    // Total calorie & macro overview
    item(key = "summary_card") {
      RoundCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("本餐估算总热量", style = MaterialTheme.typography.labelMedium)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "${totalKcal.roundToInt()}",
                style = MaterialTheme.typography.displayMedium.copy(color = QingKaColors.MintDark, fontSize = 36.sp),
              )
              Text(
                text = "千卡",
                style = MaterialTheme.typography.titleMedium.copy(color = QingKaColors.TextSecondary),
                modifier = Modifier.padding(bottom = 5.dp),
              )
            }
            Text(
              text = "≈ ${totalKj.roundToInt()} 千焦 (kJ)",
              style = MaterialTheme.typography.labelMedium,
            )
            if (phase.elapsedMs > 0) {
              Text(
                text = "AI 识别耗时 ${String.format("%.1f", phase.elapsedMs / 1000.0)} 秒",
                style = MaterialTheme.typography.labelSmall,
              )
            }
          }

          MacroDonut(
            carbsGrams = totalCarbs,
            proteinGrams = totalProtein,
            fatGrams = totalFat,
            size = 96.dp,
            strokeWidth = 11.dp,
            centerTop = "${phase.items.size}项",
            centerBottom = "食物",
          )
        }

        Spacer(Modifier.height(14.dp))
        MacroPillRow(carbs = totalCarbs, protein = totalProtein, fat = totalFat)

        if (phase.aiNote.isNotBlank()) {
          Spacer(Modifier.height(12.dp))
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(QingKaShapes.InnerTile)
              .background(QingKaColors.MintContainer)
              .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = QingKaColors.MintDark, modifier = Modifier.size(16.dp))
            Text(
              text = phase.aiNote,
              style = MaterialTheme.typography.bodyMedium.copy(color = QingKaColors.TextPrimary),
            )
          }
        }
      }
    }

    // Meal selector
    item(key = "meal_selector") {
      RoundCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)) {
        Text("保存至餐次", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        MealSelectorRow(selectedMeal = selectedMeal, onSelectMeal = onSelectMeal)
      }
    }

    // Recognized food items — keyed by localId for exact hit-testing & smooth removal
    if (phase.items.isEmpty()) {
      item(key = "empty_items") {
        RoundCard {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text("图片中未识别出明确食物", style = MaterialTheme.typography.titleMedium)
            Text("可以重新拍一张更清晰的照片，或点击下方手动添加食物", style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
    } else {
      items(phase.items, key = { it.localId }) { item ->
        RecognizedFoodCard(
          item = item,
          onChangeGrams = { grams -> onChangeGrams(item.localId, grams) },
          onEdit = { onEditItem(item) },
          onDelete = { onDeleteItem(item.localId) },
        )
      }
    }

    item(key = "add_manual_btn") {
      PillButton(
        text = "手动添加一项食物",
        onClick = onAddManualItem,
        modifier = Modifier.fillMaxWidth(),
        containerColor = Color.White,
        contentColor = QingKaColors.MintDark,
        icon = Icons.Rounded.Add,
        height = 46.dp,
      )
    }
  }
}

@Composable
private fun RecognizedFoodCard(
  item: AnalyzedFood,
  onChangeGrams: (Double) -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val step = if (item.grams >= 100.0) 20.0 else 10.0
  RoundCard(contentPadding = PaddingValues(16.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(item.name, style = MaterialTheme.typography.titleMedium)
          if (item.confidence < 0.7) {
            Text(
              text = "可微调",
              style = MaterialTheme.typography.labelSmall.copy(color = QingKaColors.Orange),
              modifier = Modifier
                .clip(QingKaShapes.Pill)
                .background(QingKaColors.OrangeContainer)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
        Spacer(Modifier.height(2.dp))
        Text(
          text = "${item.kcal.roundToInt()} 千卡 · ${NutritionCalculator.kcalToKj(item.kcal).roundToInt()} 千焦",
          style = MaterialTheme.typography.bodyMedium.copy(
            color = QingKaColors.MintDark,
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum",
          ),
        )
      }

      // Explicit non-overlapping circular buttons (avoids Material3 IconButton 48dp hit-box overlap)
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(QingKaColors.SurfaceSubtle)
            .clickable(onClick = onEdit),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = "编辑",
            tint = QingKaColors.TextSecondary,
            modifier = Modifier.size(18.dp),
          )
        }
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(QingKaColors.CoralContainer)
            .clickable(onClick = onDelete),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = "删除",
            tint = QingKaColors.Coral,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }

    Spacer(Modifier.height(14.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "碳 ${String.format("%.1f", item.carbs)}g · 蛋 ${String.format("%.1f", item.protein)}g · 脂 ${String.format("%.1f", item.fat)}g",
        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
      )
      NumberStepper(
        value = item.grams,
        onValueChange = onChangeGrams,
        step = step,
        min = 5.0,
        max = 3000.0,
        unit = "g",
      )
    }
  }
}

@Composable
private fun ScanErrorContent(
  phase: ScanPhase.Error,
  onRetry: () -> Unit,
  onRetake: () -> Unit,
  onOpenAiSettings: () -> Unit,
  onManualFallback: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showDetail by remember { mutableStateOf(false) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    if (!phase.photoPath.isNullOrBlank() && File(phase.photoPath).exists()) {
      AsyncImage(
        model = File(phase.photoPath),
        contentDescription = "食物照片",
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxWidth()
          .height(180.dp)
          .clip(QingKaShapes.Card),
      )
    }

    RoundCard {
      Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
          modifier = Modifier.size(40.dp).clip(CircleShape).background(QingKaColors.CoralContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = QingKaColors.Coral)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("识别未完成", style = MaterialTheme.typography.titleMedium)
          Text(phase.message, style = MaterialTheme.typography.bodyLarge)
          if (!phase.detail.isNullOrBlank()) {
            Text(
              text = if (showDetail) "收起详情" else "查看原始错误信息",
              style = MaterialTheme.typography.labelMedium.copy(color = QingKaColors.MintDark),
              modifier = Modifier.clickable { showDetail = !showDetail },
            )
            AnimatedVisibility(visible = showDetail) {
              Text(
                text = phase.detail,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(QingKaShapes.InnerTile)
                  .background(QingKaColors.SurfaceSubtle)
                  .padding(10.dp),
              )
            }
          }
        }
      }

      Spacer(Modifier.height(18.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PillButton(
          text = "重新识别",
          onClick = onRetry,
          modifier = Modifier.weight(1f),
          icon = Icons.Rounded.Refresh,
        )
        PillButton(
          text = "AI 设置",
          onClick = onOpenAiSettings,
          modifier = Modifier.weight(1f),
          containerColor = QingKaColors.MintContainer,
          contentColor = QingKaColors.MintDark,
          icon = Icons.Rounded.Settings,
        )
      }
      Spacer(Modifier.height(8.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        TextButton(onClick = onRetake) { Text("重新拍照", color = QingKaColors.TextSecondary) }
        TextButton(onClick = onManualFallback) { Text("转为手动记录", color = QingKaColors.MintDark) }
      }
    }
  }
}

@Composable
fun MealSelectorRow(
  selectedMeal: MealType,
  onSelectMeal: (MealType) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    MealType.entries.forEach { meal ->
      val selected = selectedMeal == meal
      Box(
        modifier = Modifier
          .weight(1f)
          .clip(QingKaShapes.Pill)
          .background(if (selected) QingKaColors.Mint else QingKaColors.SurfaceSubtle)
          .clickable { onSelectMeal(meal) }
          .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = meal.label,
          style = MaterialTheme.typography.labelMedium.copy(
            color = if (selected) Color.White else QingKaColors.TextPrimary,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
          ),
        )
      }
    }
  }
}
