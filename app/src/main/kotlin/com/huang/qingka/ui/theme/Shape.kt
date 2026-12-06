package com.huang.qingka.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object QingKaShapes {
  val Card = RoundedCornerShape(24.dp)
  val CardMedium = RoundedCornerShape(18.dp)
  val InnerTile = RoundedCornerShape(16.dp)
  val Input = RoundedCornerShape(16.dp)
  val Pill = RoundedCornerShape(50)
  val Sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
}

val AppShapes = Shapes(
  extraSmall = RoundedCornerShape(10.dp),
  small = RoundedCornerShape(14.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
)
