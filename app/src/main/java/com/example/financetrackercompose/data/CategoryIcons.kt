package com.example.financetrackercompose.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector

@Stable
data class IconOption(
    val name: String,
    val icon: ImageVector
)

val availableIcons = listOf(
    IconOption("ShoppingCart", Icons.Default.ShoppingCart),
    IconOption("DirectionsCar", Icons.Default.DirectionsCar),
    IconOption("LocalCafe", Icons.Default.LocalCafe),
    IconOption("Movie", Icons.Default.Movie),
    IconOption("LocalPharmacy", Icons.Default.LocalPharmacy),
    IconOption("Phone", Icons.Default.Phone),
    IconOption("Work", Icons.Default.Work),
    IconOption("CardGiftcard", Icons.Default.CardGiftcard),
    IconOption("Restaurant", Icons.Default.Restaurant),
    IconOption("FitnessCenter", Icons.Default.FitnessCenter),
    IconOption("School", Icons.Default.School),
    IconOption("Home", Icons.Default.Home),
    IconOption("Category", Icons.Default.Category),
    IconOption("Fastfood", Icons.Default.Fastfood),
    IconOption("LunchDining", Icons.Default.LunchDining),
    IconOption("Icecream", Icons.Default.Icecream),
    IconOption("SetMeal", Icons.Default.SetMeal),
    IconOption("LocalGasStation", Icons.Default.LocalGasStation),
    IconOption("Train", Icons.Default.Train),
    IconOption("PedalBike", Icons.Default.PedalBike),
    IconOption("Build", Icons.Default.Build),
    IconOption("Power", Icons.Default.Power),
    IconOption("Wifi", Icons.Default.Wifi),
    IconOption("ShoppingBag", Icons.Default.ShoppingBag),
    IconOption("ShoppingBasket", Icons.Default.ShoppingBasket),
    IconOption("Store", Icons.Default.Store),
    IconOption("MusicNote", Icons.Default.MusicNote),
    IconOption("SportsSoccer", Icons.Default.SportsSoccer),
    IconOption("Celebration", Icons.Default.Celebration),
    IconOption("LocalHospital", Icons.Default.LocalHospital),
    IconOption("Favorite", Icons.Default.Favorite),
    IconOption("Checkroom", Icons.Default.Checkroom),
    IconOption("Pets", Icons.Default.Pets),
    IconOption("Spa", Icons.Default.Spa),
    IconOption("Luggage", Icons.Default.Luggage),
    IconOption("LocalOffer", Icons.Default.LocalOffer),
    IconOption("ChildFriendly", Icons.Default.ChildFriendly),
    IconOption("Toys", Icons.Default.Toys),
    IconOption("Savings", Icons.Default.Savings),
    IconOption("Star", Icons.Default.Star),
    IconOption("FamilyRestroom", Icons.Default.FamilyRestroom),
    IconOption("Payments", Icons.Default.Payments),
    IconOption("AccountBalanceWallet", Icons.Default.AccountBalanceWallet),
    IconOption("SportsEsports", Icons.Default.SportsEsports),
    IconOption("ReceiptLong", Icons.AutoMirrored.Filled.ReceiptLong)
)

val availableIconsByName: Map<String, IconOption> = availableIcons.associateBy { it.name }

val availableColors = listOf(
    Color(0xFFEF4444),  // Red 500
    Color(0xFFF97316),  // Orange 500
    Color(0xFFF59E0B),  // Amber 500
    Color(0xFFEAB308),  // Yellow 500
    Color(0xFF84CC16),  // Lime 500
    Color(0xFF22C55E),  // Green 500
    Color(0xFF10B981),  // Emerald 500
    Color(0xFF14B8A6),  // Teal 500
    Color(0xFF06B6D4),  // Cyan 500
    Color(0xFF0EA5E9),  // Sky 500
    Color(0xFF3B82F6),  // Blue 500
    Color(0xFF6366F1),  // Indigo 500
    Color(0xFF8B5CF6),  // Violet 500
    Color(0xFFA855F7),  // Purple 500
    Color(0xFFD946EF),  // Fuchsia 500
    Color(0xFFEC4899),  // Pink 500
    Color(0xFFF43F5E),  // Rose 500
    Color(0xFF64748B),  // Slate 500
    Color(0xFF78716C),  // Stone 500
    Color(0xFF71717A),  // Zinc 500
    Color(0xFFA3A3A3),  // Neutral
    Color(0xFF52525B)   // Zinc 600
)

val availableColorLongs: List<Long> = availableColors.map { it.toArgb().toLong() }

fun getCategoryIcon(name: String): ImageVector = when (name.lowercase()) {
    "продукты", "еда" -> Icons.Default.Restaurant
    "транспорт" -> Icons.Default.DirectionsCar
    "доход" -> Icons.Default.Savings
    "кафе", "ресторан" -> Icons.Default.Restaurant
    "кино", "развлечения" -> Icons.Default.Movie
    "аптека", "здоровье" -> Icons.Default.Favorite
    "стар", "инвестиции" -> Icons.AutoMirrored.Filled.TrendingUp
    "другое" -> Icons.Default.Category
    else -> Icons.Default.Circle
}
