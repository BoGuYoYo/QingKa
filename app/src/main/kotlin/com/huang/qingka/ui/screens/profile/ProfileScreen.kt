package com.huang.qingka.ui.screens.profile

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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huang.qingka.BuildConfig
import com.huang.qingka.domain.NutritionCalculator
import com.huang.qingka.ui.components.RoundCard
import com.huang.qingka.ui.theme.QingKaColors
import com.huang.qingka.ui.theme.QingKaShapes
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(
  onOpenAiSettings: () -> Unit,
  onOpenProfileEdit: () -> Unit,
  viewModel: ProfileViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  var showAboutDialog by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(QingKaColors.Background)
      .verticalScroll(rememberScrollState())
      .statusBarsPadding()
      .padding(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text("我的", style = MaterialTheme.typography.headlineSmall)

    // User header card
    RoundCard(onClick = onOpenProfileEdit) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier = Modifier
            .size(58.dp)
            .clip(CircleShape)
            .background(QingKaColors.MintContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Eco,
            contentDescription = null,
            tint = QingKaColors.Mint,
            modifier = Modifier.size(30.dp),
          )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(state.profile.nickname, style = MaterialTheme.typography.titleLarge)
          Text(
            text = "${state.profile.sex.label} · ${state.profile.ageAt()}岁 · ${state.profile.heightCm.roundToInt()}cm · BMI ${String.format("%.1f", state.bmi)}",
            style = MaterialTheme.typography.bodyMedium,
          )
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = QingKaColors.TextTertiary)
      }
    }

    // BMR / TDEE / Daily Target Card
    RoundCard {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("我的代谢与热量目标", style = MaterialTheme.typography.titleMedium)
        Text(
          text = state.profile.goalType.label,
          style = MaterialTheme.typography.labelMedium.copy(color = QingKaColors.MintDark, fontWeight = FontWeight.SemiBold),
          modifier = Modifier
            .clip(QingKaShapes.Pill)
            .background(QingKaColors.MintContainer)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        )
      }

      Spacer(Modifier.height(14.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        MetabolismTile(
          label = "基础代谢 BMR",
          value = "${state.bmr.roundToInt()}",
          unit = "千卡",
          bg = QingKaColors.SurfaceSubtle,
          valueColor = QingKaColors.TextPrimary,
          modifier = Modifier.weight(1f),
        )
        MetabolismTile(
          label = "每日消耗 TDEE",
          value = "${state.tdee.roundToInt()}",
          unit = "千卡",
          bg = QingKaColors.SurfaceSubtle,
          valueColor = QingKaColors.TextPrimary,
          modifier = Modifier.weight(1f),
        )
        MetabolismTile(
          label = "每日目标",
          value = "${state.dailyTargetKcal.roundToInt()}",
          unit = "千卡",
          bg = QingKaColors.MintContainer,
          valueColor = QingKaColors.MintDark,
          modifier = Modifier.weight(1f),
        )
      }

      Spacer(Modifier.height(10.dp))
      Text(
        text = "约 ${NutritionCalculator.kcalToKj(state.dailyTargetKcal).roundToInt()} 千焦 · 碳水 ${state.macroTargets.carbsGrams.roundToInt()}g / 蛋白 ${state.macroTargets.proteinGrams.roundToInt()}g / 脂肪 ${state.macroTargets.fatGrams.roundToInt()}g",
        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
      )
    }

    // Highlighted AI API card
    RoundCard(
      onClick = onOpenAiSettings,
      containerColor = if (state.aiConfig.isConfigured) Color.White else QingKaColors.MintContainer,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (state.aiConfig.isConfigured) QingKaColors.MintContainer else Color.White),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = QingKaColors.MintDark,
            modifier = Modifier.size(22.dp),
          )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Text("大模型 API 设置", style = MaterialTheme.typography.titleMedium)
          Text(
            text = if (state.aiConfig.isConfigured) {
              "已接入：${state.aiConfig.model}"
            } else {
              "未配置 · 点击填入你自己的 OpenAI 兼容 API"
            },
            style = MaterialTheme.typography.bodyMedium.copy(
              color = if (state.aiConfig.isConfigured) QingKaColors.MintDark else QingKaColors.TextSecondary,
            ),
          )
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = QingKaColors.TextTertiary)
      }
    }

    // Settings list card
    RoundCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
      ProfileMenuRow(
        icon = Icons.Rounded.Tune,
        iconBg = QingKaColors.SkyBlueContainer,
        iconTint = QingKaColors.SkyBlue,
        title = "身体资料与热量目标",
        subtitle = "修改身高、目标体重、活动强度或手动目标",
        onClick = onOpenProfileEdit,
      )
      HorizontalDivider(color = QingKaColors.Divider)
      ProfileMenuRow(
        icon = Icons.Rounded.Lock,
        iconBg = QingKaColors.MintContainer,
        iconTint = QingKaColors.MintDark,
        title = "隐私与数据存储",
        subtitle = "全本机 SQLite 存储，API Key 经 Keystore 加密",
        onClick = { showAboutDialog = true },
      )
      HorizontalDivider(color = QingKaColors.Divider)
      ProfileMenuRow(
        icon = Icons.Rounded.Info,
        iconBg = QingKaColors.OrangeContainer,
        iconTint = QingKaColors.Orange,
        title = "关于「轻卡」",
        subtitle = "版本 v${BuildConfig.VERSION_NAME}",
        onClick = { showAboutDialog = true },
      )
    }

    Spacer(Modifier.height(20.dp))
  }

  if (showAboutDialog) {
    AlertDialog(
      onDismissRequest = { showAboutDialog = false },
      shape = QingKaShapes.Card,
      containerColor = Color.White,
      title = { Text("关于轻卡", style = MaterialTheme.typography.titleLarge) },
      text = {
        Text(
          text = "轻卡是一款简洁圆润的本地饮食热量记录工具。\n\n• 数据隐私：所有饮食、体重与运动记录均仅存于本机 SQLite 数据库，无自建云端服务器。\n• 自带大模型：拍照识别直接通过你填写的 OpenAI 兼容接口发送给所选服务商，API Key 经 Android Keystore AES-256 加密保存。\n• 提示：AI 估算的克数与热量仅供参考，可在识别结果页随时微调。",
          style = MaterialTheme.typography.bodyMedium.copy(color = QingKaColors.TextPrimary),
        )
      },
      confirmButton = {
        TextButton(onClick = { showAboutDialog = false }) {
          Text("知道了", color = QingKaColors.MintDark)
        }
      },
    )
  }
}

@Composable
private fun MetabolismTile(
  label: String,
  value: String,
  unit: String,
  bg: Color,
  valueColor: Color,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clip(QingKaShapes.InnerTile)
      .background(bg)
      .padding(vertical = 12.dp, horizontal = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(label, style = MaterialTheme.typography.labelSmall)
    Spacer(Modifier.height(4.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.titleLarge.copy(
        fontSize = 19.sp,
        fontWeight = FontWeight.Bold,
        color = valueColor,
        fontFeatureSettings = "tnum",
      ),
    )
    Text(unit, style = MaterialTheme.typography.labelSmall)
  }
}

@Composable
private fun ProfileMenuRow(
  icon: ImageVector,
  iconBg: Color,
  iconTint: Color,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier.size(38.dp).clip(CircleShape).background(iconBg),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
    }
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
      Text(subtitle, style = MaterialTheme.typography.labelSmall)
    }
    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = QingKaColors.TextTertiary)
  }
}
