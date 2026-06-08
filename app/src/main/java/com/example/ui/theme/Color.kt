package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Bento Grid Warm Theme Palette
val BentoBg = Color(0xFFFDF8F6)          // Warm cream floor background
val BentoCardBg = Color(0xFFFFFBFF)      // Pristine card background color
val BentoPrimaryAccent = Color(0xFF9C4146) // Terracotta/crimson accent highlight
val BentoSecondary = Color(0xFFF5E7E7)    // Soft pink contrast spacer background
val BentoHighlightBg = Color(0xFFFFDADA)  // Soft indicator highlight background
val BentoVerifyBg = Color(0xFFFFDAD9)     // Highlight contrast badge background
val BentoVerifyText = Color(0xFF41000A)   // Ultra contrast dark brown/red for text
val BentoContrastDark = Color(0xFF201A1A) // Charcoal primary text color
val BentoSecondaryText = Color(0xFF534343) // Medium brown secondary text color
val BentoMutedText = Color(0xFF735656)     // Muted brown for details
val BentoBorder = Color(0xFFD8C2C2)        // Soft rose-cream hair borders

// Map legacy color variables cleanly so all views transition immediately
val SlateDarkBg = BentoBg
val SlateCardBg = BentoCardBg
val CobaltPrimary = BentoContrastDark     // Dark charcoal buttons
val CobaltPrimaryLight = BentoPrimaryAccent
val CobaltSecondary = BentoSecondary       // Soft secondary indicators
val CobaltAccent = BentoPrimaryAccent      // Red accent highlight
val CyanAccent = BentoPrimaryAccent
val TextPrimaryDark = BentoContrastDark    // Charcoal title and text
val TextSecondaryDark = BentoSecondaryText  // Secondary text
val BorderColorDark = BentoBorder          // Lightweight borders

// Legacy compatibility values (unchanged names)
val Purple80 = Color(0xFF9C4146)
val PurpleGrey80 = Color(0xFFF5E7E7)
val Pink80 = Color(0xFF41000A)

val Purple40 = Color(0xFF9C4146)
val PurpleGrey40 = Color(0xFF2B4E8C)
val Pink40 = Color(0xFF00297A)

