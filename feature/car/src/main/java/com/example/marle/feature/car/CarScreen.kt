package com.example.marle.feature.car

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.marle.data.CarRecord
import com.example.marle.data.CarRecordWork
import com.example.marle.data.DueItem
import com.example.marle.data.DueLevel
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.ui.components.AppHeaderH1
import com.example.marle.core.ui.components.AppTextField
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.BarOrientation
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonBar
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.EmptyState
import com.example.marle.core.ui.components.rememberVisualImageModel
import coil3.compose.AsyncImage
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Экран «Авто»: карточка машины с одометром, ближайшие сроки и журнал записей.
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
            CustomNavigationBar(
                title = stringResource(R.string.car_title),
                leftIcon = { BackIcon() },
                leftAction = onBack
            )
        },
        bottomBar = {
            val car = state.car
            if (car != null) {
                ButtonBar(
                    orientation = BarOrientation.VERTICAL,
                    primaryButton = {
                        Button(
                            onClick = { onAddRecord(car.id) },
                            size = ButtonSize.L,
                            variant = ButtonVariant.PRIMARY
                        ) {
                            Text(stringResource(R.string.car_add_record))
                        }
                    },
                    secondaryButton = {
                        TextButton(onClick = onOpenSpec) {
                            Text(
                                text = stringResource(R.string.car_spec),
                                style = FinanceTypography.label1,
                                color = FinanceTheme.colors.textSoft
                            )
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        if (state.car == null) {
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

        val car = state.car
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = Spacing.md,
                end = Spacing.md,
                top = Spacing.sm,
                bottom = Spacing.xl
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            item {
                AppHeaderH1(
                    title = "${car.model} · ${car.engineTitle}",
                    subtitle = "${stringResource(R.string.car_gearbox)}: ${car.gearbox}",
                    modifier = Modifier.padding(top = Spacing.sm)
                )
            }
            item {
                OdometerCard(odometerKm = car.odometerKm, onOdometerChange = onOdometerChange)
            }
            item {
                SectionTitle(stringResource(R.string.car_section_due))
            }
            val due = state.due.filter { it.level == DueLevel.SOON || it.level == DueLevel.OVERDUE }
            if (due.isEmpty()) {
                item { MutedText(stringResource(R.string.car_no_due)) }
            } else {
                items(due, key = { it.workKey }) { item ->
                    DueRow(item = item)
                }
            }
            item {
                SectionTitle(stringResource(R.string.car_section_journal))
            }
            if (state.records.isEmpty()) {
                item { MutedText(stringResource(R.string.car_no_records)) }
            } else {
                items(state.records, key = { it.id }) { record ->
                    JournalRow(record = record, works = state.worksByRecord[record.id].orEmpty())
                }
            }
        }
    }
}

@Composable
private fun OdometerCard(odometerKm: Int, onOdometerChange: (Int) -> Unit) {
    var isEditing by rememberSaveable { mutableStateOf(false) }
    var draft by remember(odometerKm) { mutableStateOf(odometerKm.toString()) }

    Surface(
        color = FinanceTheme.colors.backgroundElevated01,
        shape = RoundedCornerShape(Radius.lg),
        modifier = Modifier
            .fillMaxWidth()
            .figmaShadow(RoundedCornerShape(Radius.lg), FigmaShadowStyle.SHADOW_1)
    ) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Text(
                text = stringResource(R.string.car_odometer),
                style = FinanceTypography.label2,
                color = FinanceTheme.colors.textSoft
            )
            if (isEditing) {
                AppTextField(
                    value = draft,
                    onValueChange = { input -> draft = input.filter(Char::isDigit) },
                    label = stringResource(R.string.car_odometer),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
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
                        color = FinanceTheme.colors.brandDefault
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.car_odometer_value, formatKm(odometerKm)),
                    style = FinanceTypography.numberXL_strong,
                    color = FinanceTheme.colors.textDefault,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = { isEditing = true }) {
                    Text(
                        text = stringResource(R.string.car_odometer),
                        style = FinanceTypography.label2,
                        color = FinanceTheme.colors.brandDefault
                    )
                }
            }
        }
    }
}

@Composable
private fun DueRow(item: DueItem) {
    val subtitle = dueSubtitle(item)
    Surface(
        color = FinanceTheme.colors.backgroundElevated01,
        shape = RoundedCornerShape(Radius.lg),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(Spacing.md),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = FinanceTypography.label1,
                    color = FinanceTheme.colors.textDefault
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = FinanceTypography.label2,
                        color = if (item.level == DueLevel.OVERDUE) {
                            FinanceTheme.colors.errorDefault
                        } else {
                            FinanceTheme.colors.textSoft
                        }
                    )
                }
            }
            Text(
                text = stringResource(
                    if (item.level == DueLevel.OVERDUE) {
                        R.string.car_level_overdue
                    } else {
                        R.string.car_level_soon
                    }
                ),
                style = FinanceTypography.label2_strong,
                color = if (item.level == DueLevel.OVERDUE) {
                    FinanceTheme.colors.errorDefault
                } else {
                    FinanceTheme.colors.textSoft
                }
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

@Composable
private fun JournalRow(record: CarRecord, works: List<CarRecordWork>) {
    val date = remember(record.dateEpochDay) {
        LocalDate.ofEpochDay(record.dateEpochDay).format(DATE_FORMAT)
    }
    Surface(
        color = FinanceTheme.colors.backgroundElevated01,
        shape = RoundedCornerShape(Radius.lg),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    text = date,
                    style = FinanceTypography.label1,
                    color = FinanceTheme.colors.textDefault
                )
                Text(
                    text = "· ${formatKm(record.odometerKm)} ${stringResource(R.string.car_odometer).lowercase()}",
                    style = FinanceTypography.label1,
                    color = FinanceTheme.colors.textSoft
                )
            }
            if (works.isNotEmpty()) {
                Text(
                    text = works.joinToString(", ") { it.title },
                    style = FinanceTypography.label2,
                    color = FinanceTheme.colors.textSoft
                )
            }
            record.note?.takeIf(String::isNotBlank)?.let { note ->
                Text(
                    text = note,
                    style = FinanceTypography.body2,
                    color = FinanceTheme.colors.textDefault
                )
            }
            record.photoPath?.takeIf(String::isNotBlank)?.let { photoPath ->
                AsyncImage(
                    model = rememberVisualImageModel(photoPath),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(Radius.lg))
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = FinanceTypography.h4,
        color = FinanceTheme.colors.textDefault
    )
}

@Composable
private fun MutedText(text: String) {
    Text(
        text = text,
        style = FinanceTypography.label2,
        color = FinanceTheme.colors.textMuted
    )
}

private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")


