package com.huang.qingka.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Icecream
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.RamenDining
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huang.qingka.ui.theme.QingKaColors
import com.huang.qingka.ui.theme.QingKaShapes
import kotlin.math.roundToInt

@Composable
fun RoundCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  containerColor: Color = QingKaColors.Card,
  contentPadding: PaddingValues = PaddingValues(20.dp),
  content: @Composable ColumnScope.() -> Unit,
) {
  if (onClick != null) {
    Surface(
      onClick = onClick,
      modifier = modifier.fillMaxWidth(),
      shape = QingKaShapes.Card,
      color = containerColor,
      shadowElevation = 0.5.dp,
    ) {
      Column(modifier = Modifier.padding(contentPadding), content = content)
    }
  } else {
    Surface(
      modifier = modifier.fillMaxWidth(),
      shape = QingKaShapes.Card,
      color = containerColor,
      shadowElevation = 0.5.dp,
    ) {
      Column(modifier = Modifier.padding(contentPadding), content = content)
    }
  }
}

@Composable
fun PillButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  containerColor: Color = QingKaColors.Mint,
  contentColor: Color = Color.White,
  icon: ImageVector? = null,
  enabled: Boolean = true,
  loading: Boolean = false,
  height: Dp = 50.dp,
) {
  Button(
    onClick = onClick,
    modifier = modifier.height(height),
    enabled = enabled && !loading,
    shape = QingKaShapes.Pill,
    colors = ButtonDefaults.buttonColors(
      containerColor = containerColor,
      contentColor = contentColor,
      disabledContainerColor = QingKaColors.TrackGray,
      disabledContentColor = QingKaColors.TextTertiary,
    ),
    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
  ) {
    if (loading) {
      CircularProgressIndicator(
        modifier = Modifier.size(18.dp),
        strokeWidth = 2.2.dp,
        color = contentColor,
      )
      Spacer(Modifier.width(8.dp))
    } else if (icon != null) {
      Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
      Spacer(Modifier.width(8.dp))
    }
    Text(
      text = text,
      style = MaterialTheme.typography.labelLarge.copy(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
      ),
    )
  }
}

@Composable
fun NumberStepper(
  value: Double,
  onValueChange: (Double) -> Unit,
  modifier: Modifier = Modifier,
  step: Double = 10.0,
  min: Double = 5.0,
  max: Double = 5000.0,
  unit: String = "g",
) {
  Row(
    modifier = modifier
      .clip(QingKaShapes.Pill)
      .background(QingKaColors.SurfaceSubtle)
      .padding(horizontal = 4.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(
      modifier = Modifier
        .size(32.dp)
        .clip(CircleShape)
        .background(Color.White)
        .clickable {
          val next = (value - step).coerceAtLeast(min)
          onValueChange(next)
        },
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.Remove,
        contentDescription = "减少",
        tint = QingKaColors.TextPrimary,
        modifier = Modifier.size(16.dp),
      )
    }
    Text(
      text = "${value.roundToInt()}$unit",
      style = MaterialTheme.typography.titleSmall.copy(
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum",
      ),
      modifier = Modifier.padding(horizontal = 2.dp),
    )
    Box(
      modifier = Modifier
        .size(32.dp)
        .clip(CircleShape)
        .background(QingKaColors.MintContainer)
        .clickable {
          val next = (value + step).coerceAtMost(max)
          onValueChange(next)
        },
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.Add,
        contentDescription = "增加",
        tint = QingKaColors.MintDark,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}

@Composable
fun MacroPillRow(
  carbs: Double,
  protein: Double,
  fat: Double,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    MacroChip(label = "碳水", grams = carbs, color = QingKaColors.Carbs, bg = QingKaColors.MintContainer)
    MacroChip(label = "蛋白", grams = protein, color = QingKaColors.Protein, bg = QingKaColors.SkyBlueContainer)
    MacroChip(label = "脂肪", grams = fat, color = QingKaColors.Fat, bg = QingKaColors.OrangeContainer)
  }
}

@Composable
private fun MacroChip(label: String, grams: Double, color: Color, bg: Color) {
  Row(
    modifier = Modifier
      .clip(QingKaShapes.Pill)
      .background(bg)
      .padding(horizontal = 10.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
    Text(
      text = "$label ${String.format("%.1f", grams)}g",
      style = MaterialTheme.typography.labelSmall.copy(
        color = QingKaColors.TextPrimary,
        fontFeatureSettings = "tnum",
      ),
    )
  }
}

@Composable
fun MealIconRow(
  onBreakfastClick: () -> Unit,
  onLunchClick: () -> Unit,
  onDinnerClick: () -> Unit,
  onSnackClick: () -> Unit,
  onTreatsClick: () -> Unit,
  onExerciseClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    MealQuickButton("早餐", Icons.Rounded.Coffee, QingKaColors.Mint, QingKaColors.MintContainer, onBreakfastClick)
    MealQuickButton("午餐", Icons.Rounded.LunchDining, Color(0xFF20B57F), QingKaColors.MintContainer, onLunchClick)
    MealQuickButton("晚餐", Icons.Rounded.RamenDining, QingKaColors.SkyBlue, QingKaColors.SkyBlueContainer, onDinnerClick)
    MealQuickButton("加餐", Icons.Rounded.Icecream, QingKaColors.Coral, QingKaColors.CoralContainer, onSnackClick)
    MealQuickButton("零食", Icons.Rounded.Cookie, QingKaColors.Purple, QingKaColors.PurpleContainer, onTreatsClick)
    MealQuickButton("运动", Icons.AutoMirrored.Rounded.DirectionsRun, QingKaColors.Orange, QingKaColors.OrangeContainer, onExerciseClick)
  }
}

@Composable
private fun MealQuickButton(
  label: String,
  icon: ImageVector,
  tint: Color,
  bg: Color,
  onClick: () -> Unit,
) {
  Column(
    modifier = Modifier
      .clip(QingKaShapes.InnerTile)
      .clickable(onClick = onClick)
      .padding(horizontal = 4.dp, vertical = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Box(
      modifier = Modifier
        .size(40.dp)
        .clip(CircleShape)
        .background(bg),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = tint,
        modifier = Modifier.size(20.dp),
      )
    }
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(color = QingKaColors.TextPrimary),
    )
  }
}

@Composable
fun EmptyStateCard(
  icon: ImageVector = Icons.Rounded.BakeryDining,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(vertical = 24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(
      modifier = Modifier
        .size(56.dp)
        .clip(CircleShape)
        .background(QingKaColors.MintContainer),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = null, tint = QingKaColors.Mint, modifier = Modifier.size(28.dp))
    }
    Text(title, style = MaterialTheme.typography.titleSmall)
    Text(subtitle, style = MaterialTheme.typography.bodyMedium)
  }
}
