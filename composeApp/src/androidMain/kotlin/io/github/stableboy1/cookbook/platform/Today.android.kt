package io.github.stableboy1.cookbook.platform

actual fun todayEpochDay(): Int = java.time.LocalDate.now().toEpochDay().toInt()
