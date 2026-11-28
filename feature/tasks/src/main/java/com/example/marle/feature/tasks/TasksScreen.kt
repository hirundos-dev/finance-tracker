@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package com.example.marle.feature.tasks

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.presentation.TasksViewModel
import com.example.marle.core.ui.components.AddIcon
import com.example.marle.core.ui.components.AppHeaderH1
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
import com.example.marle.core.ui.navigation.Screen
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
        onAddTask = { navController.navigate(Screen.AddTask.route) },
        onEditTask = { id -> navController.navigate(Screen.EditTask(id).route) },
        onDeleteTasks = { ids -> tasksViewModel.deleteTasks(ids) },
        onMoveTasks = { ids, status -> tasksViewModel.moveTasks(ids, status) }
    )
}

@Composable
internal fun statusLabel(status: TaskStatus): String = when (status) {
    TaskStatus.TODO -> stringResource(R.string.tasks_status_todo)
    TaskStatus.IN_PROGRESS -> stringResource(R.string.tasks_status_in_progress)
    TaskStatus.IDEA -> stringResource(R.string.tasks_status_idea)
}

@Composable
private fun TasksScreenContent(
    tasks: List<Task>?,
    onBack: () -> Unit,
    onToggleDone: (Task) -> Unit,
    onAddTask: () -> Unit,
    onEditTask: (Long) -> Unit,
    onDeleteTasks: (List<Long>) -> Unit,
    onMoveTasks: (List<Long>, TaskStatus) -> Unit
) {
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    var selectedIds by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    var showMoveSheet by rememberSaveable { mutableStateOf(false) }

    val selectionMode = selectedIds.isNotEmpty()
    val visibleTasks = tasks.orEmpty().filter { it.status == taskStatusOrder[selectedIndex] }

    fun clearSelection() {
        selectedIds = emptyList()
    }

    fun toggleSelection(id: Long) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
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
                onTrailingClick = onAddTask,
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
                                if (selectionMode) toggleSelection(task.id) else onEditTask(task.id)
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
    val shape = RoundedCornerShape(24.dp)
    val informer = taskInformer(task)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .figmaShadow(shape = shape, radius = 40.dp, offsetY = 8.dp, alpha = 0.1f)
            .clip(shape)
            .background(FinanceTheme.colors.backgroundElevated01)
            .then(
                if (selected && selectionMode) {
                    Modifier.border(
                        width = 2.dp,
                        color = FinanceTheme.colors.brandDefault,
                        shape = shape
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(if (informer != null) 10.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp)
                    .combinedClickable(onClick = onClick, onLongClick = onLongClick),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = task.title,
                        style = FinanceTypography.label1,
                        color = FinanceTheme.colors.textDefault,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    task.description?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            text = it,
                            style = FinanceTypography.body2,
                            color = FinanceTheme.colors.textSoft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                task.tag?.takeIf { it.isNotBlank() }?.let {
                    Tag(text = it, scheme = TagColorScheme.INFO)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier.padding(vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Checkbox(
                    selected = if (selectionMode) selected else task.isDone,
                    onClick = onCheckboxClick
                )
            }
        }
        informer?.let {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(Radius.btn))
                    .background(FinanceTheme.colors.warningSoft)
                    .padding(Spacing.md)
            ) {
                Text(
                    text = stringResource(it.titleRes),
                    style = FinanceTypography.label1,
                    color = FinanceTheme.colors.textDefault
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(it.descriptionRes),
                    style = FinanceTypography.body2,
                    color = FinanceTheme.colors.textSoft
                )
            }
        }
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
