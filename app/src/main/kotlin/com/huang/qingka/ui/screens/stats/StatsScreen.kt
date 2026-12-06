package com.huang.qingka.ui.screens.stats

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huang.qingka.domain.NutritionCalculator
import com.huang.qingka.ui.components.CalorieBarChart
import com.huang.qingka.ui.components.EmptyStateCard
import com.huang.qingka.ui.components.MacroDonut
import com.huang.qingka.ui.components.RoundCard
import com.huang.qingka.ui.components.WeightLineChart
import com.huang.qingka.ui.theme.QingKaColors
import com.huang.qingka.ui.theme.QingKaShapes
import kotlin.math.roundToInt

@Composable
fun StatsScreen(
  viewModel: StatsViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    viewModel.syncToday()
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(QingKaColors.Background)
      .verticalScroll(rememberScrollState())
      .statusBarsPadding()
      .padding(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Header + segmented pill switch
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("趋势统计", style = MaterialTheme.typography.headlineSmall)
      PeriodPillSwitch(
        selected = state.period,
        onSelect = viewModel::selectPeriod,
      )
    }

    // 3 KPI overview tiles
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      KpiCard(
        title = "日均摄入",
        value = "${state.avgDailyKcal.roundToInt()}",
        unit = "千卡",
        accent = QingKaColors.MintDark,
        modifier = Modifier.weight(1f),
      )
      KpiCard(
        title = "达标天数",
        value = "${state.onTargetDays}/${state.recordedDays}",
        unit = "天",
        accent = QingKaColors.SkyBlue,
        modifier = Modifier.weight(1f),
      )
      val deltaText = state.weightDeltaKg?.let { d ->
        val sign = if (d > 0) "+" else ""
        "$sign${String.format("%.1f", d)}"
      } ?: "--"
      KpiCard(
        title = "体重变化",
        value = deltaText,
        unit = "公斤",
        accent = QingKaColors.Orange,
        modifier = Modifier.weight(1f),
      )
    }

    // Card 1: Daily Calories Bar Chart
    RoundCard {
      val selectedBar = state.dayBars.getOrNull(state.selectedBarIndex)
      val selectedDateTitle = state.dayFullLabels.getOrNull(state.selectedBarIndex).orEmpty()

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("每日热量摄入", style = MaterialTheme.typography.titleLarge)
          Text("绿色虚线为每日目标 ${state.targetKcal.roundToInt()} 千卡", style = MaterialTheme.typography.labelSmall)
        }
        if (selectedBar != null) {
          Column(horizontalAlignment = Alignment.End) {
            Text(
              text = "${selectedBar.kcal.roundToInt()} 千卡",
              style = MaterialTheme.typography.titleMedium.copy(
                color = if (selectedBar.kcal > state.targetKcal) QingKaColors.Orange else QingKaColors.MintDark,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
              ),
            )
            Text(
              text = "$selectedDateTitle · ${NutritionCalculator.kcalToKj(selectedBar.kcal).roundToInt()} kJ",
              style = MaterialTheme.typography.labelSmall,
            )
          }
        }
      }

      Spacer(Modifier.height(14.dp))
      CalorieBarChart(
        days = state.dayBars,
        targetKcal = state.targetKcal,
        selectedIndex = state.selectedBarIndex,
        onSelect = viewModel::selectBar,
      )
    }

    // Card 2: Average Macro Distribution
    RoundCard {
      Text("日均三大营养素占比", style = MaterialTheme.typography.titleLarge)
      Spacer(Modifier.height(14.dp))
      val totalKcal = state.avgCarbs * 4.0 + state.avgProtein * 4.0 + state.avgFat * 9.0
      val carbsPct = if (totalKcal > 0) (state.avgCarbs * 400.0 / totalKcal).roundToInt() else 0
      val proteinPct = if (totalKcal > 0) (state.avgProtein * 400.0 / totalKcal).roundToInt() else 0
      val fatPct = if (totalKcal > 0) (100 - carbsPct - proteinPct).coerceAtLeast(0) else 0

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
      ) {
        MacroDonut(
          carbsGrams = state.avgCarbs,
          proteinGrams = state.avgProtein,
          fatGrams = state.avgFat,
          size = 114.dp,
          strokeWidth = 14.dp,
          centerTop = "${state.avgDailyKcal.roundToInt()}",
          centerBottom = "千卡/天",
        )
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          MacroLegendRow("碳水化合物", state.avgCarbs, carbsPct, "推荐 50%", QingKaColors.Carbs)
          MacroLegendRow("蛋白质", state.avgProtein, proteinPct, "推荐 20%", QingKaColors.Protein)
          MacroLegendRow("脂肪", state.avgFat, fatPct, "推荐 30%", QingKaColors.Fat)
        }
      }
    }

    // Card 3: Weight Trend Line Chart
    RoundCard {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("体重变化曲线", style = MaterialTheme.typography.titleLarge)
          Text("橙色虚线为目标体重 ${String.format("%.1f", state.targetWeightKg)} 公斤", style = MaterialTheme.typography.labelSmall)
        }
        state.weightPoints.lastOrNull()?.let { latest ->
          Text(
            text = "${String.format("%.2f", latest.kg)} kg",
            style = MaterialTheme.typography.titleMedium.copy(color = QingKaColors.MintDark, fontWeight = FontWeight.Bold),
          )
        }
      }
      Spacer(Modifier.height(14.dp))
      if (state.weightPoints.isEmpty()) {
        EmptyStateCard(
          icon = Icons.Rounded.MonitorWeight,
          title = "该周期内暂无体重记录",
          subtitle = "在首页「体重记录」卡片记下体重，这里会自动绘制曲线",
        )
      } else {
        WeightLineChart(
          points = state.weightPoints,
          targetKg = state.targetWeightKg,
        )
      }
    }

    Spacer(Modifier.height(20.dp))
  }
}

@Composable
private fun PeriodPillSwitch(
  selected: StatsPeriod,
  onSelect: (StatsPeriod) -> Unit,
) {
  Row(
    modifier = Modifier
      .clip(QingKaShapes.Pill)
      .background(Color.White)
      .padding(3.dp),
  ) {
    StatsPeriod.entries.forEach { period ->
      val active = selected == period
      Box(
        modifier = Modifier
          .clip(QingKaShapes.Pill)
          .background(if (active) QingKaColors.Mint else Color.Transparent)
          .clickable { onSelect(period) }
          .padding(horizontal = 14.dp, vertical = 7.dp),
      ) {
        Text(
          text = period.label,
          style = MaterialTheme.typography.labelMedium.copy(
            color = if (active) Color.White else QingKaColors.TextSecondary,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
          ),
        )
      }
    }
  }
}

@Composable
private fun KpiCard(
  title: String,
  value: String,
  unit: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  RoundCard(
    modifier = modifier,
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
  ) {
    Text(title, style = MaterialTheme.typography.labelMedium)
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp, color = accent),
      )
      Text(
        text = unit,
        style = MaterialTheme.typography.labelSmall,
        modifier = Modifier.padding(bottom = 2.dp),
      )
    }
  }
}

@Composable
private fun MacroLegendRow(
  label: String,
  grams: Double,
  percent: Int,
  hint: String,
  color: Color,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
      Column {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Text(hint, style = MaterialTheme.typography.labelSmall)
      }
    }
    Column(horizontalAlignment = Alignment.End) {
      Text(
        text = "${String.format("%.1f", grams)} g",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
      )
      Text("$percent%", style = MaterialTheme.typography.labelSmall)
    }
  }
}
