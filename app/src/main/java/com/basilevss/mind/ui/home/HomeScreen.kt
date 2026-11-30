package com.basilevss.mind.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.basilevss.mind.data.Note
import com.basilevss.mind.ui.components.transparentTextFieldColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    vm: HomeViewModel,
    onOpenNote: (String) -> Unit,
    onNewNote: (boardId: String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val boards by vm.boards.collectAsStateWithLifecycle()
    val currentBoard by vm.currentBoard.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var dialog by remember { mutableStateOf<BoardDialog?>(null) }

    // Снекбар «Заметка удалена — Отменить»
    LaunchedEffect(Unit) {
        vm.deletedNotes.collect { id ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "Заметка удалена",
                actionLabel = "Отменить",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) vm.restoreNote(id)
        }
    }

    BackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.close() } }
    BackHandler(enabled = vm.isSearching && !drawerState.isOpen) { vm.closeSearch() }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "Mind",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 20.dp),
                    )
                    Text(
                        text = "Доски",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp),
                    )
                    boards.forEach { board ->
                        NavigationDrawerItem(
                            label = { Text(board.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            icon = { Icon(Icons.Outlined.Dashboard, null) },
                            selected = board.id == currentBoard?.id,
                            onClick = {
                                vm.closeSearch()
                                vm.selectBoard(board.id)
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        )
                    }
                    NavigationDrawerItem(
                        label = { Text("Новая доска") },
                        icon = { Icon(Icons.Default.Add, null) },
                        selected = false,
                        onClick = {
                            dialog = BoardDialog.Create
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                    )
                    HorizontalDivider(Modifier.padding(horizontal = 28.dp, vertical = 8.dp))
                    NavigationDrawerItem(
                        label = { Text("Настройки") },
                        icon = { Icon(Icons.Outlined.Settings, null) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onOpenSettings()
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }
        },
    ) {
        Scaffold(
            topBar = {
                if (vm.isSearching) {
                    SearchTopBar(
                        query = vm.query,
                        onQueryChange = vm::onQueryChange,
                        onClose = vm::closeSearch,
                    )
                } else {
                    TopAppBar(
                        title = {
                            Text(currentBoard?.name ?: "Mind", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Default.Menu, contentDescription = "Доски")
                            }
                        },
                        actions = {
                            IconButton(onClick = vm::openSearch) {
                                Icon(Icons.Default.Search, contentDescription = "Поиск")
                            }
                            currentBoard?.let { board ->
                                BoardMenu(
                                    canDelete = boards.size > 1,
                                    onRename = { dialog = BoardDialog.Rename(board) },
                                    onDelete = { dialog = BoardDialog.Delete(board) },
                                )
                            }
                        },
                    )
                }
            },
            floatingActionButton = {
                val board = currentBoard
                if (!vm.isSearching && board != null) {
                    FloatingActionButton(onClick = { onNewNote(board.id) }) {
                        Icon(Icons.Default.Add, contentDescription = "Новая заметка")
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { padding ->
            NotesGrid(
                notes = notes,
                searching = vm.isSearching && vm.query.isNotBlank(),
                padding = padding,
                onOpen = { onOpenNote(it.id) },
                onTogglePin = vm::togglePin,
                onDelete = vm::deleteNote,
            )
        }
    }

    when (val d = dialog) {
        BoardDialog.Create -> BoardNameDialog(
            title = "Новая доска",
            initial = "",
            confirmLabel = "Создать",
            onConfirm = { vm.addBoard(it); dialog = null },
            onDismiss = { dialog = null },
        )
        is BoardDialog.Rename -> BoardNameDialog(
            title = "Переименовать доску",
            initial = d.board.name,
            confirmLabel = "Сохранить",
            onConfirm = { vm.renameBoard(d.board.id, it); dialog = null },
            onDismiss = { dialog = null },
        )
        is BoardDialog.Delete -> DeleteBoardDialog(
            board = d.board,
            onConfirm = { vm.deleteBoard(d.board.id); dialog = null },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }
}

@Composable
private fun BoardMenu(canDelete: Boolean, onRename: () -> Unit, onDelete: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = "Ещё")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("Переименовать доску") },
                leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                onClick = { open = false; onRename() },
            )
            DropdownMenuItem(
                text = { Text("Удалить доску") },
                leadingIcon = { Icon(Icons.Outlined.Delete, null) },
                enabled = canDelete,
                onClick = { open = false; onDelete() },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchTopBar(query: String, onQueryChange: (String) -> Unit, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    TopAppBar(
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Закрыть поиск")
            }
        },
        title = {
            TextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Поиск по всем доскам") },
                singleLine = true,
                colors = transparentTextFieldColors(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus),
            )
        },
        actions = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Default.Close, contentDescription = "Очистить")
                }
            }
        },
    )
}

@Composable
private fun NotesGrid(
    notes: List<Note>?,
    searching: Boolean,
    padding: PaddingValues,
    onOpen: (Note) -> Unit,
    onTogglePin: (Note) -> Unit,
    onDelete: (Note) -> Unit,
) {
    when {
        notes == null -> Box(Modifier.fillMaxSize().padding(padding))
        notes.isEmpty() -> EmptyState(searching = searching, modifier = Modifier.padding(padding))
        else -> {
            val pinned = notes.filter { it.isPinned }
            val others = notes.filterNot { it.isPinned }

            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Adaptive(160.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = padding.calculateTopPadding() + 4.dp,
                    bottom = padding.calculateBottomPadding() + 96.dp,
                ),
                verticalItemSpacing = 10.dp,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (pinned.isNotEmpty()) {
                    item(key = "header_pinned", span = StaggeredGridItemSpan.FullLine) {
                        SectionHeader("Закреплённые")
                    }
                    items(pinned, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            onClick = { onOpen(note) },
                            onTogglePin = { onTogglePin(note) },
                            onDelete = { onDelete(note) },
                        )
                    }
                    if (others.isNotEmpty()) {
                        item(key = "header_others", span = StaggeredGridItemSpan.FullLine) {
                            SectionHeader("Другие")
                        }
                    }
                }
                items(others, key = { it.id }) { note ->
                    NoteCard(
                        note = note,
                        onClick = { onOpen(note) },
                        onTogglePin = { onTogglePin(note) },
                        onDelete = { onDelete(note) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp),
    )
}

@Composable
private fun EmptyState(searching: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = if (searching) Icons.Outlined.SearchOff else Icons.Outlined.Lightbulb,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
            modifier = Modifier.size(96.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (searching) "Ничего не найдено" else "Здесь пока пусто",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        if (!searching) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Нажми +, чтобы добавить заметку",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
