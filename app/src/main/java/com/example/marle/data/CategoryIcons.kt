package com.example.marle.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.*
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
    IconOption("ShoppingCart", Icons.Rounded.ShoppingCart),
    IconOption("DirectionsCar", Icons.Rounded.DirectionsCar),
    IconOption("LocalCafe", Icons.Rounded.LocalCafe),
    IconOption("Movie", Icons.Rounded.Movie),
    IconOption("LocalPharmacy", Icons.Rounded.LocalPharmacy),
    IconOption("Phone", Icons.Rounded.Phone),
    IconOption("Work", Icons.Rounded.Work),
    IconOption("CardGiftcard", Icons.Rounded.CardGiftcard),
    IconOption("Restaurant", Icons.Rounded.Restaurant),
    IconOption("FitnessCenter", Icons.Rounded.FitnessCenter),
    IconOption("School", Icons.Rounded.School),
    IconOption("Home", Icons.Rounded.Home),
    IconOption("Category", Icons.Rounded.Category),
    IconOption("Fastfood", Icons.Rounded.Fastfood),
    IconOption("LunchDining", Icons.Rounded.LunchDining),
    IconOption("Icecream", Icons.Rounded.Icecream),
    IconOption("SetMeal", Icons.Rounded.SetMeal),
    IconOption("LocalGasStation", Icons.Rounded.LocalGasStation),
    IconOption("Train", Icons.Rounded.Train),
    IconOption("PedalBike", Icons.Rounded.PedalBike),
    IconOption("Build", Icons.Rounded.Build),
    IconOption("Power", Icons.Rounded.Power),
    IconOption("Wifi", Icons.Rounded.Wifi),
    IconOption("ShoppingBag", Icons.Rounded.ShoppingBag),
    IconOption("ShoppingBasket", Icons.Rounded.ShoppingBasket),
    IconOption("Store", Icons.Rounded.Store),
    IconOption("MusicNote", Icons.Rounded.MusicNote),
    IconOption("SportsSoccer", Icons.Rounded.SportsSoccer),
    IconOption("Celebration", Icons.Rounded.Celebration),
    IconOption("LocalHospital", Icons.Rounded.LocalHospital),
    IconOption("Favorite", Icons.Rounded.Favorite),
    IconOption("Checkroom", Icons.Rounded.Checkroom),
    IconOption("Pets", Icons.Rounded.Pets),
    IconOption("Spa", Icons.Rounded.Spa),
    IconOption("Luggage", Icons.Rounded.Luggage),
    IconOption("LocalOffer", Icons.Rounded.LocalOffer),
    IconOption("ChildFriendly", Icons.Rounded.ChildFriendly),
    IconOption("Toys", Icons.Rounded.Toys),
    IconOption("Savings", Icons.Rounded.Savings),
    IconOption("Star", Icons.Rounded.Star),
    IconOption("FamilyRestroom", Icons.Rounded.FamilyRestroom),
    IconOption("Payments", Icons.Rounded.Payments),
    IconOption("AccountBalanceWallet", Icons.Rounded.AccountBalanceWallet),
    IconOption("SportsEsports", Icons.Rounded.SportsEsports),
    IconOption("ReceiptLong", Icons.AutoMirrored.Rounded.ReceiptLong)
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
    "продукты", "еда" -> Icons.Rounded.Restaurant
    "транспорт" -> Icons.Rounded.DirectionsCar
    "доход" -> Icons.Rounded.Savings
    "кафе", "ресторан" -> Icons.Rounded.Restaurant
    "кино", "развлечения" -> Icons.Rounded.Movie
    "аптека", "здоровье" -> Icons.Rounded.Favorite
    "стар", "инвестиции" -> Icons.AutoMirrored.Rounded.TrendingUp
    "другое" -> Icons.Rounded.Category
    else -> Icons.Rounded.Circle
}
