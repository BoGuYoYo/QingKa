package com.huang.qingka.ui.screens.profile

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huang.qingka.data.ai.Endpoint
import com.huang.qingka.data.ai.ProviderPresets
import com.huang.qingka.ui.components.NumberStepper
import com.huang.qingka.ui.components.PillButton
import com.huang.qingka.ui.components.RoundCard
import com.huang.qingka.ui.theme.QingKaColors
import com.huang.qingka.ui.theme.QingKaShapes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSettingsScreen(
  onBack: () -> Unit,
  viewModel: AiSettingsViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  if (!state.loaded) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(QingKaColors.Background),
      contentAlignment = Alignment.Center,
    ) {
      CircularProgressIndicator(color = QingKaColors.Mint)
    }
    return
  }
  val cfg = state.config
  val currentPreset = ProviderPresets.all.find { it.id == cfg.presetId }
  val normalizedEndpoint = runCatching { Endpoint.chatCompletions(cfg.baseUrl) }.getOrNull()

  Scaffold(
    containerColor = QingKaColors.Background,
    topBar = {
      TopAppBar(
        title = { Text("大模型 API 设置", style = MaterialTheme.typography.titleLarge) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = QingKaColors.Background,
          titleContentColor = QingKaColors.TextPrimary,
        ),
      )
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Info Banner
      RoundCard(
        containerColor = QingKaColors.MintContainer,
        contentPadding = PaddingValues(16.dp),
      ) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = QingKaColors.MintDark,
            modifier = Modifier.size(22.dp),
          )
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "自带大模型，隐私直连",
              style = MaterialTheme.typography.titleSmall.copy(color = QingKaColors.MintDark, fontWeight = FontWeight.Bold),
            )
            Text(
              text = "支持任何兼容 OpenAI 格式的视觉大模型（通义千问、豆包、硅基流动、OpenRouter、中转站等）。图片仅从手机直接发送到你配置的服务商。",
              style = MaterialTheme.typography.bodyMedium.copy(color = QingKaColors.TextPrimary),
            )
          }
        }
      }

      // Provider presets
      RoundCard {
        Text("快速选择服务商预设", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ProviderPresets.all.forEach { preset ->
            val selected = cfg.presetId == preset.id
            FilterChip(
              selected = selected,
              onClick = { viewModel.selectPreset(preset) },
              label = { Text(preset.name) },
              shape = QingKaShapes.Pill,
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = QingKaColors.Mint,
                selectedLabelColor = Color.White,
                containerColor = QingKaColors.SurfaceSubtle,
                labelColor = QingKaColors.TextPrimary,
              ),
              border = null,
            )
          }
        }
        if (currentPreset != null) {
          Spacer(Modifier.height(8.dp))
          Text(
            text = currentPreset.hint,
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }

      // Main API form
      RoundCard {
        Text("接口配置", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(14.dp))

        OutlinedTextField(
          value = cfg.baseUrl,
          onValueChange = viewModel::updateBaseUrl,
          label = { Text("Base URL") },
          placeholder = { Text("https://dashscope.aliyuncs.com/compatible-mode/v1") },
          singleLine = true,
          shape = QingKaShapes.Input,
          modifier = Modifier.fillMaxWidth(),
          colors = qingKaInputColors(),
        )
        if (normalizedEndpoint != null) {
          Spacer(Modifier.height(4.dp))
          Text(
            text = "请求端点：$normalizedEndpoint",
            style = MaterialTheme.typography.labelSmall.copy(color = QingKaColors.MintDark),
          )
        }

        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
          value = cfg.apiKey,
          onValueChange = viewModel::updateApiKey,
          label = { Text("API Key") },
          placeholder = { Text("sk-...") },
          singleLine = true,
          shape = QingKaShapes.Input,
          modifier = Modifier.fillMaxWidth(),
          visualTransformation = if (state.showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
          trailingIcon = {
            IconButton(onClick = viewModel::toggleShowApiKey) {
              Icon(
                imageVector = if (state.showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = if (state.showApiKey) "隐藏密钥" else "显示密钥",
              )
            }
          },
          colors = qingKaInputColors(),
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          Icon(Icons.Rounded.Lock, contentDescription = null, tint = QingKaColors.TextSecondary, modifier = Modifier.size(14.dp))
          Text(
            text = "密钥通过 Android Keystore AES-256 加密存储于本机，不参与云备份",
            style = MaterialTheme.typography.labelSmall,
          )
        }

        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
          value = cfg.model,
          onValueChange = viewModel::updateModel,
          label = { Text("视觉模型名称") },
          placeholder = { Text("例如 qwen-vl-max / gpt-4o-mini") },
          singleLine = true,
          shape = QingKaShapes.Input,
          modifier = Modifier.fillMaxWidth(),
          colors = qingKaInputColors(),
        )
      }

      // Advanced collapsible options
      RoundCard(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(QingKaShapes.InnerTile)
            .clickable(onClick = viewModel::toggleShowAdvanced)
            .padding(vertical = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text("高级选项", style = MaterialTheme.typography.titleMedium)
            Text("温度、JSON 模式、超时与自定义提示词", style = MaterialTheme.typography.labelMedium)
          }
          Icon(
            imageVector = if (state.showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = null,
            tint = QingKaColors.TextSecondary,
          )
        }

        AnimatedVisibility(visible = state.showAdvanced) {
          Column(
            modifier = Modifier.padding(top = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Column {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Temperature（创造度）", style = MaterialTheme.typography.titleSmall)
                Text(
                  text = String.format("%.1f", cfg.temperature),
                  style = MaterialTheme.typography.titleSmall.copy(color = QingKaColors.MintDark, fontWeight = FontWeight.Bold),
                )
              }
              Slider(
                value = cfg.temperature.toFloat(),
                onValueChange = { viewModel.updateTemperature(it.toDouble()) },
                valueRange = 0f..1f,
                steps = 9,
                colors = SliderDefaults.colors(
                  thumbColor = QingKaColors.Mint,
                  activeTrackColor = QingKaColors.Mint,
                  inactiveTrackColor = QingKaColors.TrackGray,
                ),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("强制 JSON 模式", style = MaterialTheme.typography.titleSmall)
                Text("部分中转或视觉模型不支持 response_format，遇到 400 错误请关闭", style = MaterialTheme.typography.labelSmall)
              }
              Switch(
                checked = cfg.jsonMode,
                onCheckedChange = viewModel::updateJsonMode,
                colors = SwitchDefaults.colors(
                  checkedThumbColor = Color.White,
                  checkedTrackColor = QingKaColors.Mint,
                ),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text("请求超时时间", style = MaterialTheme.typography.titleSmall)
                Text("图片识图建议 45~90 秒", style = MaterialTheme.typography.labelSmall)
              }
              NumberStepper(
                value = cfg.timeoutSec.toDouble(),
                onValueChange = { viewModel.updateTimeout(it.toInt()) },
                step = 15.0,
                min = 15.0,
                max = 180.0,
                unit = "秒",
              )
            }

            Column {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("自定义系统提示词（可选）", style = MaterialTheme.typography.titleSmall)
                if (cfg.customPrompt.isNotBlank()) {
                  TextButton(onClick = viewModel::resetDefaultPrompt) {
                    Text("恢复默认", color = QingKaColors.MintDark)
                  }
                }
              }
              OutlinedTextField(
                value = cfg.customPrompt,
                onValueChange = viewModel::updateCustomPrompt,
                placeholder = { Text("留空则使用内置营养师提示词：\n${viewModel.defaultPromptPreview().take(90)}…") },
                minLines = 4,
                maxLines = 8,
                shape = QingKaShapes.Input,
                modifier = Modifier.fillMaxWidth(),
                colors = qingKaInputColors(),
              )
            }
          }
        }
      }

      // Test connection result card
      when (val ts = state.testState) {
        is ConnectionTestState.Success -> {
          RoundCard(containerColor = QingKaColors.MintContainer, contentPadding = PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = QingKaColors.MintDark)
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = "连接成功 · 耗时 ${String.format("%.1f", ts.elapsedMs / 1000.0)} 秒",
                  style = MaterialTheme.typography.titleSmall.copy(color = QingKaColors.MintDark, fontWeight = FontWeight.Bold),
                )
                Text(
                  text = "测试样图识别结果：${ts.summary}",
                  style = MaterialTheme.typography.bodyMedium.copy(color = QingKaColors.TextPrimary),
                )
              }
            }
          }
        }
        is ConnectionTestState.Failure -> {
          RoundCard(containerColor = QingKaColors.CoralContainer, contentPadding = PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = QingKaColors.Coral)
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = "测试失败",
                  style = MaterialTheme.typography.titleSmall.copy(color = QingKaColors.Coral, fontWeight = FontWeight.Bold),
                )
                Text(ts.message, style = MaterialTheme.typography.bodyMedium.copy(color = QingKaColors.TextPrimary))
                if (!ts.detail.isNullOrBlank()) {
                  Text(ts.detail.take(180), style = MaterialTheme.typography.labelSmall)
                }
              }
            }
          }
        }
        else -> {}
      }

      state.saveError?.let { errText ->
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(QingKaShapes.Pill)
            .background(QingKaColors.CoralContainer)
            .padding(vertical = 10.dp, horizontal = 16.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(errText, style = MaterialTheme.typography.labelLarge.copy(color = QingKaColors.Coral))
        }
      }

      state.savedNotice?.let { notice ->
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(QingKaShapes.Pill)
            .background(QingKaColors.MintContainer)
            .padding(vertical = 10.dp, horizontal = 16.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(notice, style = MaterialTheme.typography.labelLarge.copy(color = QingKaColors.MintDark))
        }
      }

      // Action buttons
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        PillButton(
          text = if (state.testState is ConnectionTestState.Running) "测试中…" else "测试连接",
          onClick = viewModel::testConnection,
          modifier = Modifier.weight(1f),
          containerColor = QingKaColors.MintContainer,
          contentColor = QingKaColors.MintDark,
          icon = Icons.Rounded.NetworkCheck,
          loading = state.testState is ConnectionTestState.Running,
        )
        PillButton(
          text = "保存配置",
          onClick = { viewModel.save() },
          modifier = Modifier.weight(1f),
          containerColor = QingKaColors.Mint,
          contentColor = Color.White,
          icon = Icons.Rounded.Save,
        )
      }

      Spacer(Modifier.height(24.dp))
    }
  }
}

@Composable
fun qingKaInputColors() = OutlinedTextFieldDefaults.colors(
  focusedBorderColor = QingKaColors.Mint,
  unfocusedBorderColor = QingKaColors.TrackGray,
  focusedLabelColor = QingKaColors.MintDark,
  cursorColor = QingKaColors.Mint,
  focusedContainerColor = Color.White,
  unfocusedContainerColor = QingKaColors.SurfaceSubtle,
)
