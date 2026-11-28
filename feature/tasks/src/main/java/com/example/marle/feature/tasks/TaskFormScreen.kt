package com.example.marle.feature.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.presentation.TasksViewModel
import com.example.marle.core.ui.components.AppHeaderH4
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
import com.example.marle.data.TaskStatus

private val suggestedTaskTags = listOf("Важно")

@Composable
fun TaskFormScreen(
    taskId: Long?,
    tasksViewModel: TasksViewModel,
    navController: NavController
) {
    val tasks by tasksViewModel.tasks.collectAsStateWithLifecycle()
    var loaded by rememberSaveable { mutableStateOf(taskId == null) }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var tag by rememberSaveable { mutableStateOf("") }
    var statusIndex by rememberSaveable { mutableIntStateOf(0) }
    var showCustomTagField by rememberSaveable { mutableStateOf(false) }

    val availableTags = remember(tasks) {
        val used = tasks.orEmpty()
            .mapNotNull { it.tag?.trim()?.takeIf(String::isNotBlank) }
            .distinct()
        (suggestedTaskTags + used).distinct()
    }

    LaunchedEffect(taskId) {
        val id = taskId ?: return@LaunchedEffect
        if (loaded) return@LaunchedEffect
        val task = tasksViewModel.getTaskById(id) ?: run {
            loaded = true
            return@LaunchedEffect
        }
        title = task.title
        description = task.description.orEmpty()
        tag = task.tag.orEmpty()
        statusIndex = taskStatusOrder.indexOf(task.status).coerceIn(taskStatusOrder.indices)
        showCustomTagField = tag.isNotBlank() && tag !in availableTags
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
                            onClick = {
                                tag = if (selected) "" else availableTag
                                showCustomTagField = false
                            }
                        )
                    }
                    if (tag.isNotBlank() && tag !in availableTags) {
                        Chip(
                            text = tag,
                            selected = true,
                            onClick = { showCustomTagField = !showCustomTagField }
                        )
                    }
                    Chip(
                        text = "",
                        selected = false,
                        onClick = { showCustomTagField = !showCustomTagField },
                        leadingIcon = Icons.Rounded.Add
                    )
                }
                if (showCustomTagField) {
                    AppTextField(
                        value = tag,
                        onValueChange = { tag = it },
                        label = stringResource(R.string.tasks_tag_label),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isClearable = true
                    )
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
