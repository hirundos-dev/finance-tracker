package com.example.marle.feature.car

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.components.AppHeaderH1
import com.example.marle.core.ui.components.AppHeaderH3
import com.example.marle.core.ui.components.AppIcon24
import com.example.marle.core.ui.components.AppSearchField
import com.example.marle.core.ui.components.AppTextField
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.ChipSelect
import com.example.marle.core.ui.components.ChipsBar
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.EmptyState
import com.example.marle.core.ui.components.rememberVisualImageModel
import com.example.marle.data.Car
import com.example.marle.data.CarRecord
import com.example.marle.data.CarRecordWork
import com.example.marle.data.CarWorkKind
import com.example.marle.data.DueItem
import com.example.marle.data.DueLevel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Экран «Машина» по макету Figma `7394:88449`: карточка авто с одометром,
 * жёлтый информер о ближайшем сроке, фильтры и журнал записей.
 *
 * Пустое состояние предлагает добавить пилотную машину — Golf V 1.4 BCA.
 */
@Composable
fun CarScreen(
    navController: NavController,
    carViewModel: CarViewModel = hiltViewModel()
) {
    val state by carViewModel.state.collectAsStateWithLifecycle()
    CarScreenContent(
        state = state,
        onBack = { navController.popBackStack() },
        onCreateCar = carViewModel::createDefaultCar,
        onOdometerChange = carViewModel::setOdometer,
        onAddRecord = { carId -> navController.navigate("add_car_record/$carId") },
        onOpenSpec = { navController.navigate("car_spec") }
    )
}

@Composable
private fun CarScreenContent(
    state: CarUiState,
    onBack: () -> Unit,
    onCreateCar: () -> Unit,
    onOdometerChange: (Int) -> Unit,
    onAddRecord: (Long) -> Unit,
    onOpenSpec: () -> Unit
) {
    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            val carId = state.car?.id
            CustomNavigationBar(
                title = null,
                leftIcon = { BackIcon() },
                leftAction = onBack,
                rightIcon1 = if (carId != null) {
                    {
                        AppIcon24(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.car_add_record)
                        )
                    }
                } else {
                    null
                },
                rightAction1 = { carId?.let(onAddRecord) }
            )
        }
    ) { paddingValues ->
        val car = state.car
        if (car == null) {
            EmptyState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                title = stringResource(R.string.car_empty_title),
                description = stringResource(R.string.car_empty_description),
                buttonText = stringResource(R.string.car_add_car),
                onButtonClick = onCreateCar
            )
            return@Scaffold
        }

        var query by rememberSaveable { mutableStateOf("") }
        var filter by rememberSaveable { mutableStateOf(WorkFilter.ALL) }
        val urgent = state.due.filter { it.level == DueLevel.SOON || it.level == DueLevel.OVERDUE }
        val informerItem = urgent.minByOrNull { item ->
            minOf(
                item.remainingKm?.toLong() ?: Long.MAX_VALUE,
                item.remainingDays ?: Long.MAX_VALUE
            )
        }
        val visibleRecords = remember(state.records, state.worksByRecord, query, filter) {
            filterRecords(state.records, state.worksByRecord, query, filter)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(
                start = Spacing.md,
                end = Spacing.md,
                top = Spacing.sm,
                bottom = Spacing.xl
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            item {
                AppHeaderH1(
                    title = stringResource(R.string.car_title),
                    subtitle = "${car.engineTitle} · ${stringResource(R.string.car_gearbox)} ${car.gearbox}"
                )
            }
            item {
                CarCard(
                    car = car,
                    onOdometerChange = onOdometerChange,
                    onOpenSpec = onOpenSpec
                )
            }
            if (informerItem != null) {
                item {
                    DueInformer(
                        item = informerItem,
                        onAddRecord = { onAddRecord(car.id) }
                    )
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    ChipsBar(modifier = Modifier.fillMaxWidth()) {
                        WorkFilter.entries.forEach { option ->
                            ChipSelect(
                                text = stringResource(option.labelRes),
                                selected = filter == option,
                                onClick = { filter = option }
                            )
                        }
                    }
                    AppSearchField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = stringResource(R.string.car_search_placeholder)
                    )
                }
            }
            item {
                JournalCard(
                    records = visibleRecords,
                    worksByRecord = state.worksByRecord,
                    isJournalEmpty = state.records.isEmpty()
                )
            }
        }
    }
}

@Composable
private fun CarCard(
    car: Car,
    onOdometerChange: (Int) -> Unit,
    onOpenSpec: () -> Unit
) {
    val shape = RoundedCornerShape(Radius.btn)
    var isEditing by rememberSaveable { mutableStateOf(false) }
    var draft by remember(car.odometerKm) { mutableStateOf(car.odometerKm.toString()) }

    Surface(
        color = FinanceTheme.colors.backgroundElevated01,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .figmaShadow(shape, FigmaShadowStyle.SHADOW_2)
    ) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            AppHeaderH3(
                title = car.model,
                subtitle = car.brand,
                trailingIcon = {
                    AppIcon24(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = stringResource(R.string.car_spec),
                        tint = FinanceTheme.colors.textDefault
                    )
                },
                onTrailingClick = onOpenSpec
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(Radius.lg))
                    .background(FinanceTheme.colors.neutralMuted)
                    .then(
                        if (isEditing) {
                            Modifier
                        } else {
                            Modifier.clickable { isEditing = true }
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsCar,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = FinanceTheme.colors.textSoft
                    )
                    Text(
                        text = "${stringResource(R.string.car_odometer)} · ${
                            stringResource(R.string.car_odometer_value, formatKm(car.odometerKm))
                        }",
                        style = FinanceTypography.h6,
                        color = FinanceTheme.colors.textDefault
                    )
                }
            }
            if (isEditing) {
                AppTextField(
                    value = draft,
                    onValueChange = { input -> draft = input.filter(Char::isDigit) },
                    label = stringResource(R.string.car_odometer),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            draft = car.odometerKm.toString()
                            isEditing = false
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.car_odometer_cancel),
                            style = FinanceTypography.label1,
                            color = FinanceTheme.colors.textSoft
                        )
                    }
                    TextButton(
                        onClick = {
                            val km = draft.toIntOrNull()
                            if (km != null) {
                                onOdometerChange(km)
                                isEditing = false
                            }
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.car_odometer_save),
                            style = FinanceTypography.label1,
                            color = FinanceTheme.colors.brandHard
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DueInformer(item: DueItem, onAddRecord: () -> Unit) {
    val summary = dueSubtitle(item)?.replaceFirstChar { char ->
        if (char.isLowerCase()) char.titlecase() else char.toString()
    }
    Surface(
        color = FinanceTheme.colors.warningMuted,
        shape = RoundedCornerShape(Radius.btn),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.ms)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = FinanceTheme.colors.warningDefault
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Text(
                    text = item.title,
                    style = FinanceTypography.h5,
                    color = FinanceTheme.colors.textDefault
                )
                if (summary != null) {
                    Text(
                        text = summary,
                        style = FinanceTypography.body2,
                        color = FinanceTheme.colors.textDefault
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radius.lg))
                        .background(FinanceTheme.colors.backgroundElevated01)
                        .clickable(onClick = onAddRecord)
                        .padding(
                            start = Spacing.sm,
                            end = Spacing.xs,
                            top = Spacing.xs,
                            bottom = Spacing.xs
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.car_add_record),
                        style = FinanceTypography.caption_strong,
                        color = FinanceTheme.colors.textDefault
                    )
                    AppIcon24(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = FinanceTheme.colors.textDefault
                    )
                }
            }
        }
    }
}

@Composable
private fun JournalCard(
    records: List<CarRecord>,
    worksByRecord: Map<Long, List<CarRecordWork>>,
    isJournalEmpty: Boolean
) {
    val shape = RoundedCornerShape(Radius.xl)
    Surface(
        color = FinanceTheme.colors.backgroundElevated01,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .figmaShadow(shape, FigmaShadowStyle.SHADOW_1)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
        ) {
            if (records.isEmpty()) {
                Text(
                    text = stringResource(
                        if (isJournalEmpty) R.string.car_no_records else R.string.car_no_results
                    ),
                    style = FinanceTypography.label2,
                    color = FinanceTheme.colors.textMuted,
                    modifier = Modifier.padding(vertical = Spacing.ms)
                )
            } else {
                records.forEach { record ->
                    JournalRow(
                        record = record,
                        works = worksByRecord[record.id].orEmpty()
                    )
                }
            }
        }
    }
}

@Composable
private fun JournalRow(record: CarRecord, works: List<CarRecordWork>) {
    val date = remember(record.dateEpochDay) {
        LocalDate.ofEpochDay(record.dateEpochDay).format(DATE_FORMAT)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.ms),
        verticalAlignment = Alignment.Top
    ) {
        val photoPath = record.photoPath?.takeIf(String::isNotBlank)
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(Radius.lg))
                .background(FinanceTheme.colors.neutralMuted),
            contentAlignment = Alignment.Center
        ) {
            if (photoPath != null) {
                AsyncImage(
                    model = rememberVisualImageModel(photoPath),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AppIcon24(
                    imageVector = Icons.Rounded.DirectionsCar,
                    contentDescription = null,
                    tint = FinanceTheme.colors.textSoft
                )
            }
        }
        Spacer(modifier = Modifier.width(Spacing.ms))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = works.joinToString(", ") { it.title }
                    .ifBlank { stringResource(R.string.car_record_title) },
                style = FinanceTypography.h5,
                color = FinanceTheme.colors.textDefault,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            record.note?.takeIf(String::isNotBlank)?.let { note ->
                Text(
                    text = note,
                    style = FinanceTypography.label2,
                    color = FinanceTheme.colors.textSoft,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(Spacing.sm))
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Text(
                text = stringResource(R.string.car_odometer_value, formatKm(record.odometerKm)),
                style = FinanceTypography.label1_strong,
                color = FinanceTheme.colors.textDefault
            )
            Text(
                text = date,
                style = FinanceTypography.label2,
                color = FinanceTheme.colors.textSoft
            )
        }
    }
}

@Composable
private fun dueSubtitle(item: DueItem): String? {
    val remainingKm = item.remainingKm
    val remainingDays = item.remainingDays
    return when {
        remainingKm != null && remainingKm < 0 ->
            stringResource(R.string.car_km_overdue, -remainingKm)
        remainingDays != null && remainingDays < 0 ->
            stringResource(R.string.car_days_overdue, -remainingDays)
        remainingKm != null ->
            stringResource(R.string.car_km_left, remainingKm)
        remainingDays != null ->
            stringResource(R.string.car_days_left, remainingDays)
        else -> null
    }
}

private enum class WorkFilter(val labelRes: Int, val kind: CarWorkKind?) {
    ALL(R.string.car_filter_all, null),
    REPLACE(R.string.car_filter_replace, CarWorkKind.REPLACE),
    CHECK(R.string.car_filter_check, CarWorkKind.CHECK),
    CUSTOM(R.string.car_filter_custom, CarWorkKind.CUSTOM)
}

private fun filterRecords(
    records: List<CarRecord>,
    worksByRecord: Map<Long, List<CarRecordWork>>,
    query: String,
    filter: WorkFilter
): List<CarRecord> {
    val needle = query.trim().lowercase()
    return records.filter { record ->
        val works = worksByRecord[record.id].orEmpty()
        val matchesFilter = filter.kind == null || works.any { it.kind == filter.kind }
        val matchesQuery = needle.isEmpty() || listOfNotNull(
            LocalDate.ofEpochDay(record.dateEpochDay).format(DATE_FORMAT),
            record.odometerKm.toString(),
            formatKm(record.odometerKm),
            record.note,
            works.joinToString(" ") { it.title }
        ).any { it.lowercase().contains(needle) }
        matchesFilter && matchesQuery
    }
}

private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")
