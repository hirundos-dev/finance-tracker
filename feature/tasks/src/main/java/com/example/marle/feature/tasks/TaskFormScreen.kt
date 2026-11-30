package com.example.marle.feature.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.presentation.TasksViewModel
import com.example.marle.core.ui.components.AppHeaderH4
import com.example.marle.core.ui.components.AppIcon24
import com.example.marle.core.ui.components.AppTextField
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.BarBackground
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonBar
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.Chip
import com.example.marle.core.ui.components.ChipsBar
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.R as CoreUiR
import com.example.marle.data.TaskStatus

private val suggestedTaskTags = listOf("Важно")

internal fun taskFormTagOptions(
    importantLabel: String,
    currentTag: String = ""
): List<String> {
    val current = currentTag.trim()
    val legacy = current.takeIf { it.isNotBlank() && it != importantLabel }
    return listOfNotNull(importantLabel, legacy)
}

@Composable
fun TaskFormScreen(
    taskId: Long?,
    tasksViewModel: TasksViewModel,
    navController: NavController
) {
    var loaded by rememberSaveable { mutableStateOf(taskId == null) }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var tag by rememberSaveable { mutableStateOf("") }
    var isAddingTag by rememberSaveable { mutableStateOf(false) }
    var statusIndex by rememberSaveable { mutableIntStateOf(taskStatusOrder.indexOf(TaskStatus.TODO)) }

    val availableTags = taskFormTagOptions(suggestedTaskTags.first(), tag)

    LaunchedEffect(taskId) {
        val id = taskId ?: return@LaunchedEffect
        if (loaded) return@LaunchedEffect
        val task = tasksViewModel.getTaskById(id) ?: run {
            loaded = true
            return@LaunchedEffect
        }
        title = task.title
        description = task.description.orEmpty()
        tag = task.tag?.trim().orEmpty()
        statusIndex = taskStatusOrder.indexOf(task.status).coerceIn(taskStatusOrder.indices)
        loaded = true
    }

    val isNew = taskId == null
    val canSave = title.isNotBlank()

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(if (isNew) R.string.tasks_add_title else R.string.tasks_edit_title),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() }
            )
        },
        bottomBar = {
            ButtonBar(
                background = BarBackground.SEMI_TRANSPARENT,
                primaryButton = {
                    Button(
                        onClick = {
                            val status = taskStatusOrder[statusIndex]
                            val desc = description.trim().takeIf { it.isNotEmpty() }
                            val taskTag = tag.trim().takeIf { it.isNotEmpty() }
                            if (isNew) {
                                tasksViewModel.addTask(title, status, desc, taskTag)
                            } else {
                                tasksViewModel.updateTask(taskId, title, status, desc, taskTag)
                            }
                            navController.popBackStack()
                        },
                        size = ButtonSize.L,
                        variant = ButtonVariant.PRIMARY,
                        enabled = canSave
                    ) {
                        Text(stringResource(R.string.tasks_save_button))
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(start = 16.dp, end = 16.dp, top = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = stringResource(R.string.tasks_title_label),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isClearable = true
                )
                AppTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = stringResource(R.string.tasks_description_label),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isClearable = true
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                AppHeaderH4(title = stringResource(R.string.tasks_tag_label))
                ChipsBar(scrollable = false) {
                    availableTags.forEach { availableTag ->
                        val selected = tag == availableTag
                        Chip(
                            text = availableTag,
                            selected = selected,
                            onClick = { tag = if (selected) "" else availableTag }
                        )
                    }
                    if (isAddingTag) {
                        AppTextField(
                            value = tag,
                            onValueChange = { tag = it },
                            label = stringResource(R.string.tasks_new_tag_label),
                            modifier = Modifier.width(200.dp),
                            singleLine = true,
                            isClearable = true
                        )
                    }
                    AddTagChip(onClick = { isAddingTag = !isAddingTag })
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                AppHeaderH4(title = stringResource(R.string.tasks_status_label))
                ChipsBar(scrollable = false) {
                    taskStatusOrder.forEachIndexed { index, status ->
                        Chip(
                            text = statusLabel(status),
                            selected = statusIndex == index,
                            onClick = { statusIndex = index }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AddTagChip(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(Radius.md))
            .background(FinanceTheme.colors.neutralMuted)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        AppIcon24(
            imageVector = Icons.Rounded.Add,
            contentDescription = stringResource(CoreUiR.string.add),
            tint = FinanceTheme.colors.textDefault
        )
    }
}
