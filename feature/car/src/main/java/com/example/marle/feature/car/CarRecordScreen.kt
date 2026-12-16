package com.example.marle.feature.car

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.components.AppDateField
import com.example.marle.core.ui.components.AppHeaderH4
import com.example.marle.core.ui.components.AppTextField
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.BarOrientation
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonBar
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.Checkbox
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.rememberVisualImageModel

/**
 * Форма новой записи: дата, пробег, выполненные работы и заметка.
 *
 * Работы берутся из каталога Golf V; «своя работа» сохраняется с типом `CUSTOM`
 * и без интервалов — напоминаний по ней не будет.
 */
@Composable
fun CarRecordScreen(
    carId: Long,
    navController: NavController,
    carRecordViewModel: CarRecordViewModel = hiltViewModel()
) {
    val state by carRecordViewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) navController.popBackStack()
    }

    CarRecordScreenContent(
        state = state,
        onBack = { navController.popBackStack() },
        onToggleWork = carRecordViewModel::toggleWork,
        onCustomTitleChange = carRecordViewModel::setCustomTitle,
        onDateChange = carRecordViewModel::setDate,
        onOdometerChange = carRecordViewModel::setOdometer,
        onNoteChange = carRecordViewModel::setNote,
        onPhotoPicked = carRecordViewModel::attachPhoto,
        onPhotoRemove = carRecordViewModel::removePhoto,
        onSave = { carRecordViewModel.save(carId) }
    )
}

@Composable
private fun CarRecordScreenContent(
    state: CarRecordUiState,
    onBack: () -> Unit,
    onToggleWork: (String) -> Unit,
    onCustomTitleChange: (String) -> Unit,
    onDateChange: (String) -> Unit,
    onOdometerChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onPhotoPicked: (Uri) -> Unit,
    onPhotoRemove: () -> Unit,
    onSave: () -> Unit
) {
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(onPhotoPicked) }
    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.car_record_title),
                leftIcon = { BackIcon() },
                leftAction = onBack
            )
        },
        bottomBar = {
            ButtonBar(
                orientation = BarOrientation.VERTICAL,
                primaryButton = {
                    Button(
                        onClick = onSave,
                        size = ButtonSize.L,
                        variant = ButtonVariant.PRIMARY
                    ) {
                        Text(stringResource(R.string.car_record_save))
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            AppDateField(
                value = state.dateText,
                onValueChange = onDateChange,
                label = stringResource(R.string.car_record_date),
                modifier = Modifier.fillMaxWidth(),
                isError = state.dateError,
                supportingText = if (state.dateError) {
                    stringResource(R.string.car_record_error_date)
                } else {
                    null
                },
                onCalendarClick = {}
            )

            AppTextField(
                value = state.odometerText,
                onValueChange = onOdometerChange,
                label = stringResource(R.string.car_record_odometer),
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.car_record_odometer),
                isError = state.odometerError,
                supportingText = if (state.odometerError) {
                    stringResource(R.string.car_record_error_odometer)
                } else {
                    null
                },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = KeyboardType.Number
                )
            )

            AppHeaderH4(title = stringResource(R.string.car_record_works))
            if (state.worksError) {
                Text(
                    text = stringResource(R.string.car_record_error_works),
                    style = FinanceTypography.label2,
                    color = FinanceTheme.colors.errorDefault
                )
            }
            state.works.forEach { work ->
                Checkbox(
                    selected = work.key in state.selectedKeys,
                    onClick = { onToggleWork(work.key) },
                    label = work.title,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            AppTextField(
                value = state.customTitle,
                onValueChange = onCustomTitleChange,
                label = stringResource(R.string.car_record_custom),
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.car_record_custom)
            )

            AppTextField(
                value = state.note,
                onValueChange = onNoteChange,
                label = stringResource(R.string.car_record_note),
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.car_record_note)
            )

            AppHeaderH4(title = stringResource(R.string.car_record_photo))
            val photoModel = rememberVisualImageModel(state.photoPath)
            if (photoModel == null) {
                TextButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    Text(
                        text = stringResource(R.string.car_record_photo_add),
                        style = FinanceTypography.label1,
                        color = FinanceTheme.colors.brandDefault
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    AsyncImage(
                        model = photoModel,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(120.dp)
                            .clip(RoundedCornerShape(Radius.lg))
                    )
                    Column {
                        TextButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Text(
                                text = stringResource(R.string.car_record_photo_change),
                                style = FinanceTypography.label1,
                                color = FinanceTheme.colors.brandDefault
                            )
                        }
                        TextButton(onClick = onPhotoRemove) {
                            Text(
                                text = stringResource(R.string.car_record_photo_remove),
                                style = FinanceTypography.label1,
                                color = FinanceTheme.colors.errorDefault
                            )
                        }
                    }
                }
            }
        }
    }
}

