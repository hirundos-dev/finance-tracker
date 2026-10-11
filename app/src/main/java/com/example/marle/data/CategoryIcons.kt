package com.example.marle.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.marle.R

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

/**
 * Локализованная подпись иконки для a11y (contentDescription пикеров).
 * Ключи строк: icon_* в файлах res/values и res/values-en (strings.xml).
 */
fun iconLabelRes(name: String): Int = when (name) {
    "ShoppingCart" -> R.string.icon_shopping_cart
    "DirectionsCar" -> R.string.icon_directions_car
    "LocalCafe" -> R.string.icon_local_cafe
    "Movie" -> R.string.icon_movie
    "LocalPharmacy" -> R.string.icon_local_pharmacy
    "Phone" -> R.string.icon_phone
    "Work" -> R.string.icon_work
    "CardGiftcard" -> R.string.icon_card_giftcard
    "Restaurant" -> R.string.icon_restaurant
    "FitnessCenter" -> R.string.icon_fitness_center
    "School" -> R.string.icon_school
    "Home" -> R.string.icon_home
    "Category" -> R.string.icon_category
    "Fastfood" -> R.string.icon_fastfood
    "LunchDining" -> R.string.icon_lunch_dining
    "Icecream" -> R.string.icon_icecream
    "SetMeal" -> R.string.icon_set_meal
    "LocalGasStation" -> R.string.icon_local_gas_station
    "Train" -> R.string.icon_train
    "PedalBike" -> R.string.icon_pedal_bike
    "Build" -> R.string.icon_build
    "Power" -> R.string.icon_power
    "Wifi" -> R.string.icon_wifi
    "ShoppingBag" -> R.string.icon_shopping_bag
    "ShoppingBasket" -> R.string.icon_shopping_basket
    "Store" -> R.string.icon_store
    "MusicNote" -> R.string.icon_music_note
    "SportsSoccer" -> R.string.icon_sports_soccer
    "Celebration" -> R.string.icon_celebration
    "LocalHospital" -> R.string.icon_local_hospital
    "Favorite" -> R.string.icon_favorite
    "Checkroom" -> R.string.icon_checkroom
    "Pets" -> R.string.icon_pets
    "Spa" -> R.string.icon_spa
    "Luggage" -> R.string.icon_luggage
    "LocalOffer" -> R.string.icon_local_offer
    "ChildFriendly" -> R.string.icon_child_friendly
    "Toys" -> R.string.icon_toys
    "Savings" -> R.string.icon_savings
    "Star" -> R.string.icon_star
    "FamilyRestroom" -> R.string.icon_family_restroom
    "Payments" -> R.string.icon_payments
    "AccountBalanceWallet" -> R.string.icon_account_balance_wallet
    "SportsEsports" -> R.string.icon_sports_esports
    "ReceiptLong" -> R.string.icon_receipt_long
    else -> R.string.icon_category
}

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
