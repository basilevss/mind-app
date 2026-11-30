package com.basilevss.mind.ui.editor

import android.text.format.DateUtils
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FormatColorReset
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.basilevss.mind.data.Board
import com.basilevss.mind.ui.components.transparentTextFieldColors
import com.basilevss.mind.ui.theme.NoteColors
import com.basilevss.mind.ui.theme.noteContainerColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    vm: NoteEditorViewModel,
    onBack: () -> Unit,
    onDeleted: (String) -> Unit,
) {
    val boards by vm.boards.collectAsStateWithLifecycle()
    val background by animateColorAsState(
        targetValue = noteContainerColor(vm.color, default = MaterialTheme.colorScheme.surface),
        label = "noteBackground",
    )
    var showColors by remember { mutableStateOf(false) }
    var showMove by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val editedText = remember(vm.updatedAt) {
        val flags = if (DateUtils.isToday(vm.updatedAt)) {
            DateUtils.FORMAT_SHOW_TIME
        } else {
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH
        }
        "Изменено " + DateUtils.formatDateTime(context, vm.updatedAt, flags)
    }

    Scaffold(
        containerColor = background,
        contentColor = MaterialTheme.colorScheme.onSurface,
        topBar = {
            TopAppBar(
                title = {},
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = background,
                    scrolledContainerColor = background,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = vm::togglePin) {
                        Icon(
                            imageVector = if (vm.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (vm.isPinned) "Открепить" else "Закрепить",
                        )
                    }
                    IconButton(onClick = { showColors = true }) {
                        Icon(Icons.Outlined.Palette, contentDescription = "Цвет")
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Ещё")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Переместить в доску…") },
                                leadingIcon = { Icon(Icons.Outlined.Dashboard, null) },
                                enabled = boards.size > 1,
                                onClick = { menuOpen = false; showMove = true },
                            )
                            DropdownMenuItem(
                                text = { Text("Удалить") },
                                leadingIcon = { Icon(Icons.Outlined.Delete, null) },
                                onClick = {
                                    menuOpen = false
                                    val id = vm.delete()
                                    if (id != null) onDeleted(id) else onBack()
                                },
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            Text(
                text = editedText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(vertical = 10.dp),
            )
        },
    ) { padding ->
        if (!vm.loaded) return@Scaffold

        val contentFocus = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            if (vm.isNew) contentFocus.requestFocus()
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
        ) {
            TextField(
                value = vm.title,
                onValueChange = vm::updateTitle,
                placeholder = { Text("Заголовок", style = MaterialTheme.typography.headlineSmall) },
                textStyle = MaterialTheme.typography.headlineSmall,
                colors = transparentTextFieldColors(),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
                keyboardActions = KeyboardActions(onNext = { contentFocus.requestFocus() }),
                modifier = Modifier.fillMaxWidth(),
            )
            TextField(
                value = vm.content,
                onValueChange = vm::updateContent,
                placeholder = { Text("Заметка") },
                textStyle = MaterialTheme.typography.bodyLarge,
                colors = transparentTextFieldColors(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 320.dp)
                    .focusRequester(contentFocus),
            )
        }
    }

    if (showColors) {
        ModalBottomSheet(onDismissRequest = { showColors = false }) {
            Text(
                text = "Цвет заметки",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
            ) {
                NoteColors.indices.forEach { index ->
                    ColorSwatch(
                        index = index,
                        selected = vm.color == index,
                        onClick = { vm.updateColor(index) },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showMove) {
        MoveToBoardDialog(
            boards = boards,
            currentBoardId = vm.boardId,
            onSelect = { vm.moveToBoard(it); showMove = false },
            onDismiss = { showMove = false },
        )
    }
}

@Composable
private fun ColorSwatch(index: Int, selected: Boolean, onClick: () -> Unit) {
    val color = noteContainerColor(index, default = MaterialTheme.colorScheme.surface)
    val border = if (selected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(color)
            .border(border, CircleShape)
            .clickable(onClick = onClick),
    ) {
        when {
            selected -> Icon(Icons.Default.Check, contentDescription = "Выбран", tint = MaterialTheme.colorScheme.onSurface)
            index == 0 -> Icon(
                Icons.Outlined.FormatColorReset,
                contentDescription = "Без цвета",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MoveToBoardDialog(
    boards: List<Board>,
    currentBoardId: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Переместить в доску") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                boards.forEach { board ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onSelect(board.id) }
                            .padding(vertical = 10.dp),
                    ) {
                        RadioButton(selected = board.id == currentBoardId, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(board.name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}
