package com.huang.qingka.domain

import java.util.Locale

fun String.toInputDoubleOrNull(): Double? =
  trim().replace(',', '.').toDoubleOrNull()

fun Double.formatFixed1(): String =
  String.format(Locale.ROOT, "%.1f", this)

fun Double.formatFixed2(): String =
  String.format(Locale.ROOT, "%.2f", this)
