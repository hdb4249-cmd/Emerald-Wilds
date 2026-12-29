package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Carved Jungle Tabletop Palette
val DeepCanopyNight = Color(0xFF0A1F18)
val ForestShadow = Color(0xFF102A22)
val MahoganyDark = Color(0xFF2D180F)
val MahoganyMid = Color(0xFF4B2B1B)
val MahoganyLight = Color(0xFF6B4128)
val CarvedBronze = Color(0xFF9C7644)
val AntiqueGold = Color(0xFFE6B655)
val BrightGold = Color(0xFFFFD97D)
val ParchmentLight = Color(0xFFF3E4C1)
val ParchmentMid = Color(0xFFE1C896)
val ParchmentInk = Color(0xFF332114)
val FeltGreen = Color(0xFF1B4F32)
val FeltGreenLight = Color(0xFF276E46)

// Jewel Accents
val EmeraldGlow = Color(0xFF2CE68B)
val EmeraldPrimary = Color(0xFF17B96F)
val EmeraldDeep = Color(0xFF0C6842)
val RubyHazard = Color(0xFFD93B3B)
val RubyDeep = Color(0xFF7A1A1A)
val SapphireWild = Color(0xFF2E95E0)
val SapphireDeep = Color(0xFF144A75)
val IvoryBone = Color(0xFFF5ECD7)
val IvoryShadow = Color(0xFFCBBBA0)
val AmberTorch = Color(0xFFFFA938)

// Status & Social Action Colors
val HelpEmerald = Color(0xFF38D487)
val BackstabCrimson = Color(0xFFE04848)
val ObstructSlate = Color(0xFF8C7A6B)
val TrapViolet = Color(0xFFB566F2)

// High-Contrast Forest Emerald Roll Button Tokens
val ForestBtnTop = Color(0xFF0E6238)
val ForestBtnBottom = Color(0xFF073B20)
val CreamGoldText = Color(0xFFFFF4C7)

// Distinct P1–P6 Player Identity Colors for Pedestals, Chevrons & Mini-Map Pins
val PlayerColors = listOf(
    Color(0xFF2CE68B), // P1 Emerald
    Color(0xFF36D1FF), // P2 Cyan
    Color(0xFFFFB238), // P3 Amber
    Color(0xFFFF4D5A), // P4 Crimson
    Color(0xFFB46BFF), // P5 Violet
    Color(0xFFFF7A59)  // P6 Coral
)

fun playerIdentityColor(playerId: Int): Color =
    PlayerColors[playerId.mod(PlayerColors.size)]

