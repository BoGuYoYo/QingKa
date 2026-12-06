package com.huang.qingka.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huang.qingka.domain.ActivityLevel
import com.huang.qingka.domain.GoalType
import com.huang.qingka.domain.NutritionCalculator
import com.huang.qingka.domain.Sex
import com.huang.qingka.domain.UserProfile
import com.huang.qingka.domain.formatFixed1
import com.huang.qingka.domain.toInputDoubleOrNull
import com.huang.qingka.ui.components.PillButton
import com.huang.qingka.ui.components.RoundCard
import com.huang.qingka.ui.theme.QingKaColors
import com.huang.qingka.ui.theme.QingKaShapes
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Serves both as the 3-step first-launch Onboarding wizard and as the Profile/Goal editor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSetupScreen(
  isOnboarding: Boolean,
  onCompleted: () -> Unit,
  onCompletedAndConfigureAi: (() -> Unit)? = null,
  onBack: (() -> Unit)? = null,
  viewModel: ProfileViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  var initialized by rememberSaveable { mutableStateOf(false) }
  var step by rememberSaveable { mutableIntStateOf(0) }
  var isSaving by remember { mutableStateOf(false) }

  var nickname by rememberSaveable { mutableStateOf("轻卡用户") }
  var sex by rememberSaveable { mutableStateOf(Sex.FEMALE) }
  var birthYearText by rememberSaveable { mutableStateOf("2000") }
  var heightText by rememberSaveable { mutableStateOf("165") }
  var initialWeightText by rememberSaveable { mutableStateOf("55.0") }
  var targetWeightText by rememberSaveable { mutableStateOf("50.0") }
  var activity by rememberSaveable { mutableStateOf(ActivityLevel.LIGHT) }
  var goalType by rememberSaveable { mutableStateOf(GoalType.LOSE) }
  var planDaysText by rememberSaveable { mutableStateOf("60") }
  var manualTargetText by rememberSaveable { mutableStateOf("") }

  LaunchedEffect(uiState.loaded) {
    if (uiState.loaded && !initialized) {
      val p = uiState.profile
      nickname = p.nickname
      sex = p.sex
      birthYearText = p.birthYear.toString()
      heightText = p.heightCm.roundToInt().toString()
      initialWeightText = p.initialWeightKg.formatFixed1()
      targetWeightText = p.targetWeightKg.formatFixed1()
      activity = p.activityLevel
      goalType = p.goalType
      planDaysText = p.planDays.toString()
      manualTargetText = p.manualTargetKcal?.roundToInt()?.toString().orEmpty()
      initialized = true
    }
  }

  fun buildProfile(): UserProfile {
    val birthYear = (birthYearText.trim().toIntOrNull() ?: 2000).coerceIn(1930, LocalDate.now().year - 10)
    val height = (heightText.toInputDoubleOrNull() ?: 165.0).coerceIn(100.0, 240.0)
    val initKg = (initialWeightText.toInputDoubleOrNull() ?: 55.0).coerceIn(25.0, 250.0)
    val targetKg = (targetWeightText.toInputDoubleOrNull() ?: 50.0).coerceIn(25.0, 250.0)
    val days = (planDaysText.trim().toIntOrNull() ?: 60).coerceIn(7, 365)
    val manual = manualTargetText.toInputDoubleOrNull()?.takeIf { it >= 500.0 }

    return uiState.profile.copy(
      nickname = nickname.trim().ifBlank { "轻卡用户" },
      sex = sex,
      birthYear = birthYear,
      heightCm = height,
      initialWeightKg = initKg,
      targetWeightKg = targetKg,
      activityLevel = activity,
      goalType = goalType,
      planStartEpochDay = if (isOnboarding) LocalDate.now().toEpochDay() else uiState.profile.planStartEpochDay,
      planDays = days,
      manualTargetKcal = manual,
      onboardingDone = true,
    )
  }

  val previewProfile = buildProfile()
  val previewBmr = NutritionCalculator.bmr(
    previewProfile.sex,
    previewProfile.initialWeightKg,
    previewProfile.heightCm,
    previewProfile.ageAt(),
  )
  val previewTdee = NutritionCalculator.tdee(previewBmr, previewProfile.activityLevel)
  val previewTarget = NutritionCalculator.dailyTargetForProfile(previewProfile)
  val previewMacros = NutritionCalculator.macroTargets(previewTarget)

  Scaffold(
    containerColor = QingKaColors.Background,
    topBar = {
      if (!isOnboarding && onBack != null) {
        TopAppBar(
          title = { Text("身体资料与热量目标", style = MaterialTheme.typography.titleLarge) },
          navigationIcon = {
            IconButton(onClick = onBack) {
              Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = QingKaColors.Background),
        )
      }
    },
    bottomBar = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(QingKaColors.Background)
          .navigationBarsPadding()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (isOnboarding) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (step > 0) {
              PillButton(
                text = "上一步",
                onClick = { step -= 1 },
                modifier = Modifier.weight(0.42f),
                containerColor = Color.White,
                contentColor = QingKaColors.TextPrimary,
              )
            }
            PillButton(
              text = if (step < 2) "下一步" else if (isSaving) "正在保存…" else "开始使用轻卡",
              onClick = {
                if (step < 2) {
                  step += 1
                } else if (!isSaving) {
                  isSaving = true
                  viewModel.saveProfile(buildProfile(), seedInitialWeightIfEmpty = true, onDone = onCompleted)
                }
              },
              modifier = Modifier.weight(1f),
              icon = if (step == 2) Icons.Rounded.Check else null,
              enabled = !isSaving,
              loading = isSaving,
            )
          }
          if (step == 2 && onCompletedAndConfigureAi != null) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
              TextButton(
                enabled = !isSaving,
                onClick = {
                  if (!isSaving) {
                    isSaving = true
                    viewModel.saveProfile(
                      buildProfile(),
                      seedInitialWeightIfEmpty = true,
                      onDone = onCompletedAndConfigureAi,
                    )
                  }
                },
              ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = QingKaColors.MintDark, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("保存并立即配置大模型 API", color = QingKaColors.MintDark)
              }
            }
          }
        } else {
          PillButton(
            text = if (isSaving) "正在保存…" else "保存修改",
            onClick = {
              if (!isSaving) {
                isSaving = true
                viewModel.saveProfile(buildProfile(), seedInitialWeightIfEmpty = false, onDone = onCompleted)
              }
            },
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Rounded.Check,
            enabled = !isSaving,
            loading = isSaving,
          )
        }
      }
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .let { if (isOnboarding) it.statusBarsPadding() else it }
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      if (isOnboarding) {
        OnboardingHeader(step = step)
      }

      // Section 1: Basic Body Info
      if (!isOnboarding || step == 0) {
        RoundCard {
          Text("基本身体信息", style = MaterialTheme.typography.titleMedium)
          Spacer(Modifier.height(12.dp))

          OutlinedTextField(
            value = nickname,
            onValueChange = { nickname = it },
            label = { Text("昵称") },
            singleLine = true,
            shape = QingKaShapes.Input,
            modifier = Modifier.fillMaxWidth(),
            colors = qingKaInputColors(),
          )
          Spacer(Modifier.height(12.dp))

          Text("性别", style = MaterialTheme.typography.labelMedium)
          Spacer(Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Sex.entries.forEach { s ->
              SelectablePillTile(
                title = s.label,
                selected = sex == s,
                onClick = { sex = s },
                modifier = Modifier.weight(1f),
              )
            }
          }

          Spacer(Modifier.height(12.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = birthYearText,
              onValueChange = { birthYearText = it },
              label = { Text("出生年份") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              shape = QingKaShapes.Input,
              modifier = Modifier.weight(1f),
              colors = qingKaInputColors(),
            )
            OutlinedTextField(
              value = heightText,
              onValueChange = { heightText = it },
              label = { Text("身高 (cm)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              shape = QingKaShapes.Input,
              modifier = Modifier.weight(1f),
              colors = qingKaInputColors(),
            )
          }

          Spacer(Modifier.height(12.dp))
          OutlinedTextField(
            value = initialWeightText,
            onValueChange = { initialWeightText = it },
            label = { Text(if (isOnboarding) "当前体重 (公斤)" else "初始体重 (公斤)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = QingKaShapes.Input,
            modifier = Modifier.fillMaxWidth(),
            colors = qingKaInputColors(),
          )
        }
      }

      // Section 2: Activity & Goal
      if (!isOnboarding || step == 1) {
        RoundCard {
          Text("目标与活动水平", style = MaterialTheme.typography.titleMedium)
          Spacer(Modifier.height(12.dp))

          Text("你的健康目标", style = MaterialTheme.typography.labelMedium)
          Spacer(Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GoalType.entries.forEach { g ->
              SelectablePillTile(
                title = g.label,
                selected = goalType == g,
                onClick = { goalType = g },
                modifier = Modifier.weight(1f),
              )
            }
          }
          Spacer(Modifier.height(6.dp))
          Text(goalType.desc, style = MaterialTheme.typography.labelSmall)

          Spacer(Modifier.height(14.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = targetWeightText,
              onValueChange = { targetWeightText = it },
              label = { Text("目标体重 (公斤)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              shape = QingKaShapes.Input,
              modifier = Modifier.weight(1f),
              colors = qingKaInputColors(),
            )
            OutlinedTextField(
              value = planDaysText,
              onValueChange = { planDaysText = it },
              label = { Text("本轮计划 (天)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              shape = QingKaShapes.Input,
              modifier = Modifier.weight(1f),
              colors = qingKaInputColors(),
            )
          }

          Spacer(Modifier.height(14.dp))
          Text("日常活动强度", style = MaterialTheme.typography.labelMedium)
          Spacer(Modifier.height(8.dp))
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ActivityLevel.entries.forEach { lvl ->
              val selected = activity == lvl
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(QingKaShapes.InnerTile)
                  .background(if (selected) QingKaColors.MintContainer else QingKaColors.SurfaceSubtle)
                  .border(
                    width = if (selected) 1.5.dp else 0.dp,
                    color = if (selected) QingKaColors.Mint else Color.Transparent,
                    shape = QingKaShapes.InnerTile,
                  )
                  .clickable { activity = lvl }
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text(
                    lvl.label,
                    style = MaterialTheme.typography.titleSmall.copy(
                      color = if (selected) QingKaColors.MintDark else QingKaColors.TextPrimary,
                      fontWeight = FontWeight.SemiBold,
                    ),
                  )
                  Text(lvl.desc, style = MaterialTheme.typography.labelSmall)
                }
                if (selected) {
                  Icon(Icons.Rounded.Check, contentDescription = null, tint = QingKaColors.MintDark, modifier = Modifier.size(18.dp))
                }
              }
            }
          }
        }
      }

      // Section 3: Computed Plan & Optional Manual Target
      if (!isOnboarding || step == 2) {
        RoundCard(containerColor = QingKaColors.MintContainer) {
          Text("专属每日热量方案", style = MaterialTheme.typography.titleMedium.copy(color = QingKaColors.MintDark))
          Spacer(Modifier.height(12.dp))
          Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "${previewTarget.roundToInt()}",
              style = MaterialTheme.typography.displayMedium.copy(color = QingKaColors.MintDark, fontSize = 38.sp),
            )
            Text(
              text = "千卡 / 天",
              style = MaterialTheme.typography.titleMedium.copy(color = QingKaColors.MintDark),
              modifier = Modifier.padding(bottom = 6.dp),
            )
          }
          Text(
            text = "折合 ${NutritionCalculator.kcalToKj(previewTarget).roundToInt()} 千焦 · 基础代谢 ${previewBmr.roundToInt()} · TDEE ${previewTdee.roundToInt()}",
            style = MaterialTheme.typography.bodyMedium.copy(color = QingKaColors.TextPrimary),
          )
          Spacer(Modifier.height(10.dp))
          Text(
            text = "推荐营养分配：碳水 ${previewMacros.carbsGrams.roundToInt()}g (50%) · 蛋白 ${previewMacros.proteinGrams.roundToInt()}g (20%) · 脂肪 ${previewMacros.fatGrams.roundToInt()}g (30%)",
            style = MaterialTheme.typography.labelMedium.copy(color = QingKaColors.TextPrimary),
          )
        }

        RoundCard {
          Text("手动覆盖每日热量目标（可选）", style = MaterialTheme.typography.titleSmall)
          Spacer(Modifier.height(6.dp))
          Text("留空则根据上面的身体数据自动按 Mifflin-St Jeor 公式计算。", style = MaterialTheme.typography.labelSmall)
          Spacer(Modifier.height(10.dp))
          OutlinedTextField(
            value = manualTargetText,
            onValueChange = { manualTargetText = it },
            label = { Text("自定义每日千卡（留空自动）") },
            placeholder = { Text("自动计算：${previewTarget.roundToInt()} 千卡") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = QingKaShapes.Input,
            modifier = Modifier.fillMaxWidth(),
            colors = qingKaInputColors(),
          )
        }
      }

      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
private fun OnboardingHeader(step: Int) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Box(
        modifier = Modifier.size(42.dp).clip(CircleShape).background(QingKaColors.Mint),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Rounded.Eco, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
      }
      Column {
        Text("欢迎来到轻卡", style = MaterialTheme.typography.headlineSmall)
        Text("第 ${step + 1} / 3 步 · 定制你的每日热量目标", style = MaterialTheme.typography.bodyMedium)
      }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      repeat(3) { idx ->
        Box(
          modifier = Modifier
            .weight(1f)
            .height(5.dp)
            .clip(QingKaShapes.Pill)
            .background(if (idx <= step) QingKaColors.Mint else QingKaColors.TrackGray),
        )
      }
    }
  }
}

@Composable
private fun SelectablePillTile(
  title: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .clip(QingKaShapes.Pill)
      .background(if (selected) QingKaColors.Mint else QingKaColors.SurfaceSubtle)
      .clickable(onClick = onClick)
      .padding(vertical = 12.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall.copy(
        color = if (selected) Color.White else QingKaColors.TextPrimary,
        fontWeight = FontWeight.SemiBold,
      ),
    )
  }
}
