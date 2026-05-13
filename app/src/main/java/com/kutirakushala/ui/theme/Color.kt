package com.kutirakushala.ui.theme

import androidx.compose.ui.graphics.Color

// ── Forestry Green Theme ──────────────────────────────────────────────────────

// Core greens
val Forest          = Color(0xFF1B4332)   // deep forest — primary action
val ForestMid       = Color(0xFF2D6A4F)   // mid forest — containers / cards
val ForestLight     = Color(0xFF40916C)   // lighter forest — accents / icons
val Canopy          = Color(0xFF52B788)   // bright sage — highlights

// Backgrounds & surfaces
val MossBackground  = Color(0xFF0D2818)   // near-black forest — main background
val MossSurface     = Color(0xFF163D28)   // dark moss — card surface
val MossSurfaceVar  = Color(0xFF1F4D34)   // slightly lighter — variant surface

// Text
val CreamText       = Color(0xFFF0F4EF)   // off-white — primary text
val MintText        = Color(0xFFB7E4C7)   // soft mint — secondary text / hints

// Accents
val GoldenMoss      = Color(0xFFA7C957)   // yellow-green — tertiary accent
val BarkBrown       = Color(0xFF6B4226)   // warm bark — secondary accent (sparingly)

// Utility
val White           = Color(0xFFFFFFFF)
val ErrorRed        = Color(0xFFCF6679)

// Capacity indicators (green-scale)
val CapacityHigh    = Color(0xFF52B788)   // bright sage — high stock
val CapacityMedium  = Color(0xFFA7C957)   // golden moss — medium stock
val CapacityLow     = Color(0xFFCF6679)   // soft red — low stock

// Legacy aliases — remapped to light-theme readable values
val Parchment       = Color(0xFFF4F6F3)   // warm light gray — scaffold / page backgrounds
val ParchmentDark   = Color(0xFFE8ECE7)   // slightly darker light surface
val SurfaceGreen    = Color(0xFFE4F2EB)   // soft mint green — container / chip backgrounds
val Midnight        = Color(0xFF1C1C1E)   // near-black — primary text on light surfaces
val Terracotta      = Color(0xFF2D6A4F)   // mid forest green — accent labels / icons
val Khaki           = GoldenMoss          // yellow-green accent (unchanged)
