@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package com.example.marle.feature.tasks

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.presentation.TasksViewModel
import com.example.marle.core.ui.components.AddIcon
import com.example.marle.core.ui.components.AppHeaderH1
import com.example.marle.core.ui.components.AppTextField
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.components.Checkbox
import com.example.marle.core.ui.components.CustomNavigationBar
import com.example.marle.core.ui.components.EmptyState
import com.example.marle.core.ui.components.Segment
import com.example.marle.core.ui.components.SegmentedControl
import com.example.marle.core.ui.components.Tag
import com.example.marle.core.ui.components.TagColorScheme
import com.example.marle.core.ui.components.UniversalBottomSheet
import com.example.marle.data.Task
import com.example.marle.data.TaskStatus

internal val taskStatusOrder = listOf(TaskStatus.IN_PROGRESS, TaskStatus.TODO, TaskStatus.IDEA)

@Composable
fun TasksScreen(tasksViewModel: TasksViewModel, navController: NavController) {
    val tasks by tasksViewModel.tasks.collectAsStateWithLifecycle()
    TasksScreenContent(
        tasks = tasks,
        onBack = { navController.popBackStack() },
        onToggleDone = { task -> tasksViewModel.toggleDone(task) },
        onAddTask = { title, status, description, tag, informerTitle, informerDescription ->
            tasksViewModel.addTask(title, status, description, tag, informerTitle, informerDescription)
        },
        onUpdateTask = { id, title, status, description, tag, informerTitle, informerDescription ->
            tasksViewModel.updateTask(id, title, status, description, tag, informerTitle, informerDescription)
        },
        onDeleteTasks = { ids -> tasksViewModel.deleteTasks(ids) },
        onMoveTasks = { ids, status -> tasksViewModel.moveTasks(ids, status) }
    )
}

@Composable
private fun statusLabel(status: TaskStatus): String = when (status) {
    TaskStatus.TODO -> stringResource(R.string.tasks_status_todo)
    TaskStatus.IN_PROGRESS -> stringResource(R.string.tasks_status_in_progress)
    TaskStatus.IDEA -> stringResource(R.string.tasks_status_idea)
}

@Composable
private fun TasksScreenContent(
    tasks: List<Task>?,
    onBack: () -> Unit,
    onToggleDone: (Task) -> Unit,
    onAddTask: (String, TaskStatus, String?, String?, String?, String?) -> Unit,
    onUpdateTask: (Long, String, TaskStatus, String?, String?, String?, String?) -> Unit,
    onDeleteTasks: (List<Long>) -> Unit,
    onMoveTasks: (List<Long>, TaskStatus) -> Unit
) {
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    var selectedIds by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    var showForm by rememberSaveable { mutableStateOf(false) }
    var formTaskId by rememberSaveable { mutableStateOf<Long?>(null) }
    var formTitle by rememberSaveable { mutableStateOf("") }
    var formDescription by rememberSaveable { mutableStateOf("") }
    var formTag by rememberSaveable { mutableStateOf("") }
    var formInformerTitle by rememberSaveable { mutableStateOf("") }
    var formInformerDescription by rememberSaveable { mutableStateOf("") }
    var formStatusIndex by rememberSaveable { mutableIntStateOf(0) }
    var showMoveSheet by rememberSaveable { mutableStateOf(false) }

    val selectionMode = selectedIds.isNotEmpty()
    val visibleTasks = tasks.orEmpty().filter { it.status == taskStatusOrder[selectedIndex] }

    fun clearSelection() {
        selectedIds = emptyList()
    }

    fun toggleSelection(id: Long) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    fun openForm(task: Task?) {
        formTaskId = task?.id
        formTitle = task?.title.orEmpty()
        formDescription = task?.description.orEmpty()
        formTag = task?.tag.orEmpty()
        formInformerTitle = task?.informerTitle.orEmpty()
        formInformerDescription = task?.informerDescription.orEmpty()
        formStatusIndex = task
            ?.let { taskStatusOrder.indexOf(it.status).coerceIn(taskStatusOrder.indices) }
            ?: selectedIndex
        showForm = true
    }

    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = null,
                leftIcon = { BackIcon() },
                leftAction = onBack
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            AppHeaderH1(
                title = stringResource(R.string.tasks_title),
                trailingIcon = { AddIcon() },
                onTrailingClick = { openForm(null) },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
            )
            SegmentedControl(
                segments = taskStatusOrder.map { Segment(label = statusLabel(it)) },
                selectedIndex = selectedIndex,
                onSelect = {
                    selectedIndex = it
                    clearSelection()
                },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)
            )
            if (selectionMode) {
                Text(
                    text = pluralStringResource(
                        R.plurals.tasks_selected_count,
                        selectedIds.size,
                        selectedIds.size
                    ),
                    style = FinanceTypography.label1,
                    color = FinanceTheme.colors.textSoft,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)
                )
            }
            if (visibleTasks.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.tasks_empty),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(visibleTasks, key = { it.id }) { task ->
                        TaskRow(
                            task = task,
                            selected = task.id in selectedIds,
                            selectionMode = selectionMode,
                            onClick = {
                                if (selectionMode) toggleSelection(task.id) else openForm(task)
                            },
                            onLongClick = { toggleSelection(task.id) },
                            onCheckboxClick = {
                                if (selectionMode) toggleSelection(task.id) else onToggleDone(task)
                            }
                        )
                    }
                }
            }
            if (selectionMode) {
                BulkActions(
                    onDelete = {
                        onDeleteTasks(selectedIds)
                        clearSelection()
                    },
                    onMove = { showMoveSheet = true },
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                )
            }
        }
    }

    TaskFormSheet(
        isOpen = showForm,
        titleRes = if (formTaskId == null) R.string.tasks_add_title else R.string.tasks_edit_title,
        title = formTitle,
        description = formDescription,
        tag = formTag,
        informerTitle = formInformerTitle,
        informerDescription = formInformerDescription,
        statusIndex = formStatusIndex,
        onTitleChange = { formTitle = it },
        onDescriptionChange = { formDescription = it },
        onTagChange = { formTag = it },
        onInformerTitleChange = { formInformerTitle = it },
        onInformerDescriptionChange = { formInformerDescription = it },
        onStatusSelect = { formStatusIndex = it },
        onSave = {
            val status = taskStatusOrder[formStatusIndex]
            val id = formTaskId
            if (id == null) {
                onAddTask(
                    formTitle, status, formDescription, formTag, formInformerTitle, formInformerDescription
                )
            } else {
                onUpdateTask(
                    id, formTitle, status, formDescription, formTag, formInformerTitle, formInformerDescription
                )
            }
            showForm = false
        },
        onDismiss = { showForm = false }
    )

    TaskMoveSheet(
        isOpen = showMoveSheet,
        onDismiss = { showMoveSheet = false },
        onSelect = { status ->
            onMoveTasks(selectedIds, status)
            clearSelection()
            showMoveSheet = false
        }
    )
}

@Composable
private fun TaskRow(
    task: Task,
    selected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onCheckboxClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (selected && selectionMode) {
                    Modifier.border(
                        width = 2.dp,
                        color = FinanceTheme.colors.brandDefault,
                        shape = RoundedCornerShape(Radius.md)
                    )
                } else {
                    Modifier
                }
            )
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        ) {
            Text(
                text = task.title,
                style = FinanceTypography.label1,
                color = FinanceTheme.colors.textDefault,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            task.description?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(4.dp))
                Text(text = it, style = FinanceTypography.body2, color = FinanceTheme.colors.textSoft)
            }
            task.tag?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(8.dp))
                Tag(text = it, scheme = TagColorScheme.INFO)
            }
            val informerTitle = task.informerTitle?.takeIf { it.isNotBlank() }
            val informerDescription = task.informerDescription?.takeIf { it.isNotBlank() }
            if (informerTitle != null || informerDescription != null) {
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.md))
                        .background(FinanceTheme.colors.infoSoft)
                        .padding(Spacing.sm)
                ) {
                    informerTitle?.let {
                        Text(text = it, style = FinanceTypography.label1, color = FinanceTheme.colors.textDefault)
                    }
                    if (informerTitle != null && informerDescription != null) {
                        Spacer(Modifier.height(4.dp))
                    }
                    informerDescription?.let {
                        Text(text = it, style = FinanceTypography.body2, color = FinanceTheme.colors.textSoft)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Checkbox(
            selected = if (selectionMode) selected else task.isDone,
            onClick = onCheckboxClick
        )
    }
}

@Composable
private fun BulkActions(
    onDelete: () -> Unit,
    onMove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onDelete,
            size = ButtonSize.S,
            modifier = Modifier.weight(1f)
        ) { Text(stringResource(R.string.tasks_delete_button)) }
        Button(
            onClick = onMove,
            size = ButtonSize.S,
            modifier = Modifier.weight(1f)
        ) { Text(stringResource(R.string.tasks_move_button)) }
    }
}

@Composable
private fun TaskFormSheet(
    isOpen: Boolean,
    titleRes: Int,
    title: String,
    description: String,
    tag: String,
    informerTitle: String,
    informerDescription: String,
    statusIndex: Int,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onTagChange: (String) -> Unit,
    onInformerTitleChange: (String) -> Unit,
    onInformerDescriptionChange: (String) -> Unit,
    onStatusSelect: (Int) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    UniversalBottomSheet(
        isOpen = isOpen,
        onDismiss = onDismiss,
        title = stringResource(titleRes)
    ) {
        AppTextField(
            value = title,
            onValueChange = onTitleChange,
            label = stringResource(R.string.tasks_title_label)
        )
        Spacer(modifier = Modifier.height(16.dp))
        AppTextField(
            value = description,
            onValueChange = onDescriptionChange,
            label = stringResource(R.string.tasks_description_label)
        )
        Spacer(modifier = Modifier.height(16.dp))
        AppTextField(
            value = tag,
            onValueChange = onTagChange,
            label = stringResource(R.string.tasks_tag_label)
        )
        Spacer(modifier = Modifier.height(16.dp))
        AppTextField(
            value = informerTitle,
            onValueChange = onInformerTitleChange,
            label = stringResource(R.string.tasks_informer_title_label)
        )
        Spacer(modifier = Modifier.height(16.dp))
        AppTextField(
            value = informerDescription,
            onValueChange = onInformerDescriptionChange,
            label = stringResource(R.string.tasks_informer_description_label)
        )
        Spacer(modifier = Modifier.height(16.dp))
        SegmentedControl(
            segments = taskStatusOrder.map { Segment(label = statusLabel(it)) },
            selectedIndex = statusIndex,
            onSelect = onStatusSelect
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onDismiss,
                size = ButtonSize.M,
                variant = ButtonVariant.SECONDARY,
                modifier = Modifier.weight(1f)
            ) { Text(stringResource(R.string.tasks_cancel_button)) }
            Button(
                onClick = onSave,
                size = ButtonSize.M,
                enabled = title.isNotBlank(),
                modifier = Modifier.weight(1f)
            ) { Text(stringResource(R.string.tasks_save_button)) }
        }
    }
}

@Composable
private fun TaskMoveSheet(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    onSelect: (TaskStatus) -> Unit
) {
    UniversalBottomSheet(
        isOpen = isOpen,
        onDismiss = onDismiss,
        title = stringResource(R.string.tasks_move_title)
    ) {
        taskStatusOrder.forEach { status ->
            Button(
                onClick = { onSelect(status) },
                size = ButtonSize.M,
                variant = ButtonVariant.SECONDARY
            ) { Text(statusLabel(status)) }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
