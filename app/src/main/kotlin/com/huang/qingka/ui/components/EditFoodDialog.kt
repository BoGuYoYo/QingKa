package com.huang.qingka.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.huang.qingka.domain.MealType
import com.huang.qingka.domain.NutritionCalculator
import com.huang.qingka.ui.screens.profile.qingKaInputColors
import com.huang.qingka.ui.theme.QingKaColors
import com.huang.qingka.ui.theme.QingKaShapes
import kotlin.math.roundToInt

data class FoodDraft(
  val name: String = "",
  val meal: MealType = MealType.LUNCH,
  val grams: Double = 100.0,
  val kcal: Double = 0.0,
  val protein: Double = 0.0,
  val fat: Double = 0.0,
  val carbs: Double = 0.0,
)

@Composable
fun EditFoodDialog(
  title: String,
  initial: FoodDraft,
  showMealSelector: Boolean = false,
  onDismiss: () -> Unit,
  onConfirm: (FoodDraft) -> Unit,
) {
  var name by remember { mutableStateOf(initial.name) }
  var meal by remember { mutableStateOf(initial.meal) }
  var gramsText by remember { mutableStateOf(if (initial.grams > 0) initial.grams.roundToInt().toString() else "100") }
  var kcalText by remember { mutableStateOf(if (initial.kcal > 0) initial.kcal.roundToInt().toString() else "") }
  var carbsText by remember { mutableStateOf(if (initial.carbs > 0) String.format("%.1f", initial.carbs) else "") }
  var proteinText by remember { mutableStateOf(if (initial.protein > 0) String.format("%.1f", initial.protein) else "") }
  var fatText by remember { mutableStateOf(if (initial.fat > 0) String.format("%.1f", initial.fat) else "") }
  var errorText by remember { mutableStateOf<String?>(null) }

  val previewKcal = kcalText.toDoubleOrNull() ?: 0.0

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = QingKaShapes.Card,
    containerColor = Color.White,
    title = { Text(title, style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (showMealSelector) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            MealType.entries.forEach { m ->
              FilterChip(
                selected = meal == m,
                onClick = { meal = m },
                label = { Text(m.label) },
                shape = QingKaShapes.Pill,
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = QingKaColors.Mint,
                  selectedLabelColor = Color.White,
                  containerColor = QingKaColors.SurfaceSubtle,
                ),
                border = null,
              )
            }
          }
        }

        OutlinedTextField(
          value = name,
          onValueChange = { name = it; errorText = null },
          label = { Text("食物名称") },
          placeholder = { Text("例如：鸡胸肉、白米饭") },
          singleLine = true,
          shape = QingKaShapes.Input,
          modifier = Modifier.fillMaxWidth(),
          colors = qingKaInputColors(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = gramsText,
            onValueChange = { gramsText = it },
            label = { Text("重量 (g)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = QingKaShapes.Input,
            modifier = Modifier.weight(1f),
            colors = qingKaInputColors(),
          )
          OutlinedTextField(
            value = kcalText,
            onValueChange = { kcalText = it; errorText = null },
            label = { Text("热量 (千卡)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = QingKaShapes.Input,
            modifier = Modifier.weight(1f),
            colors = qingKaInputColors(),
          )
        }

        if (previewKcal > 0) {
          Text(
            text = "折合 ${NutritionCalculator.kcalToKj(previewKcal).roundToInt()} 千焦 (kJ)",
            style = MaterialTheme.typography.labelSmall.copy(color = QingKaColors.MintDark),
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = carbsText,
            onValueChange = { carbsText = it },
            label = { Text("碳水 g") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = QingKaShapes.Input,
            modifier = Modifier.weight(1f),
            colors = qingKaInputColors(),
          )
          OutlinedTextField(
            value = proteinText,
            onValueChange = { proteinText = it },
            label = { Text("蛋白 g") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = QingKaShapes.Input,
            modifier = Modifier.weight(1f),
            colors = qingKaInputColors(),
          )
          OutlinedTextField(
            value = fatText,
            onValueChange = { fatText = it },
            label = { Text("脂肪 g") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = QingKaShapes.Input,
            modifier = Modifier.weight(1f),
            colors = qingKaInputColors(),
          )
        }

        if (errorText != null) {
          Spacer(Modifier.height(2.dp))
          Text(
            text = errorText!!,
            style = MaterialTheme.typography.labelMedium.copy(color = QingKaColors.Coral),
            modifier = Modifier.padding(horizontal = 4.dp),
          )
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          val trimmed = name.trim()
          val kcal = kcalText.toDoubleOrNull()
          if (trimmed.isEmpty()) {
            errorText = "请输入食物名称"
            return@TextButton
          }
          if (kcal == null || kcal < 0.0) {
            errorText = "请输入正确的热量数值"
            return@TextButton
          }
          onConfirm(
            FoodDraft(
              name = trimmed,
              meal = meal,
              grams = (gramsText.toDoubleOrNull() ?: 100.0).coerceAtLeast(1.0),
              kcal = kcal,
              carbs = (carbsText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
              protein = (proteinText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
              fat = (fatText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
            ),
          )
        },
      ) {
        Text("确定", color = QingKaColors.MintDark)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("取消", color = QingKaColors.TextSecondary)
      }
    },
  )
}
