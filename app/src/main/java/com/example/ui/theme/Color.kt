package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// EasyDesign Brand Colors (sampled directly from isometric store-layout app logo)
val LogoCoral = Color(0xFFE77961)             // Display table, pedestal & hero garment
val LogoCoralDeep = Color(0xFFCC573F)         // Accessible warm coral primary for light surfaces
val LogoCoralSoft = Color(0xFFF08A72)         // Luminous warm coral primary for dark surfaces
val LogoSageTeal = Color(0xFF74A9A7)          // Checkout counter & wall shelving
val LogoSageDeep = Color(0xFF3E7D7B)          // High-contrast sage teal for light-mode secondary
val LogoMintTint = Color(0xFFA7D3D0)          // Soft mint shelf highlight
val LogoArrowBlue = Color(0xFF2B9BCF)         // Clearance & floor-flow drafting arrows
val LogoArrowBlueDark = Color(0xFF55BBE8)     // Bright arrow blue for dark surfaces
val LogoInkNavy = Color(0xFF1F2938)           // Isometric wall & structural ink outline
val LogoWallNavy = Color(0xFF243246)          // Interior cutaway deep navy wall
val LogoSlateCharcoal = Color(0xFF4B535D)     // Architectural charcoal slate
val LogoGlassIce = Color(0xFFD3E2EA)          // Storefront glass ice tint
val LogoMistBorder = Color(0xFFC8D3DA)        // Hairline drafting grid & border

// Backward-compatible semantic aliases mapped to the new logo palette
val BrandBlueLight = LogoCoralDeep
val BrandBlueDark = LogoCoralSoft
val BrandCyanDark = LogoSageTeal

// Architectural Studio Light Palette (Default)
val StudioLightCanvas = Color(0xFFF7F9FA)        // Crisp cool studio paper backdrop
val StudioLightSurface = Color(0xFFFFFFFF)       // Pure white floating cards/pills
val StudioLightSurfaceSubtle = Color(0xFFEDF3F6) // Pale glass-ice pill tracks
val StudioLightBorder = LogoMistBorder           // Hairline logo mist border
val StudioLightText = LogoInkNavy                // Deep logo ink text
val StudioLightMuted = Color(0xFF566471)         // Balanced slate secondary labels

// Architectural Studio Dark Palette (rooted in the logo's deep cutaway wall navy)
val StudioDarkCanvas = Color(0xFF121922)         // Deep navy-charcoal drafting canvas
val StudioDarkSurface = Color(0xFF1B2431)        // Elevated slate-navy panels/pills
val StudioDarkSurfaceElevated = LogoWallNavy     // Exact logo interior wall tone for controls
val StudioDarkBorder = Color.Transparent         // Borderless dark surfaces (no white hairline)
val StudioDarkGridMinor = Color(0xFF1F2B3A)      // Subtle 2D minor grid in dark theme
val StudioDarkGridMajor = Color(0xFF2A3A4F)      // Subtle 2D major grid in dark theme
val StudioDarkText = Color(0xFFE9EFF3)           // Crisp cool off-white text
val StudioDarkMuted = Color(0xFF93A4AC)          // Logo slate-mist secondary text

// Shared brand accent token (harmonized warm coral for light & dark surfaces)
val BrandAccent = LogoCoralDeep
val BrandContainerLight = Color(0xFFFCEAE6)
val BrandContainerDark = Color(0xFF3E2420)
val SecondaryContainerDark = Color(0xFF1E3738)

// Legacy aliases kept for seamless compatibility across screens; mapped to logo coral
val VermilionAccent = BrandAccent
val VermilionContainerLight = BrandContainerLight
val VermilionContainerDark = BrandContainerDark

// Semantic Clearance Colors (harmonized emerald, amber, distinct crimson warning)
val ClearanceGreen = Color(0xFF1F8A70)
val ClearanceAmber = Color(0xFFD97706)
val ClearanceRed = Color(0xFFC8282B)
val ShutterAmber = Color(0xFFD97706)
