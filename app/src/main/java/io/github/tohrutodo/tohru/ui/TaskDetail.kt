package io.github.tohrutodo.tohru.ui

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.mikepenz.markdown.compose.components.MarkdownComponents
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.model.MarkdownColors
import com.mikepenz.markdown.model.MarkdownTypography
import com.mikepenz.markdown.model.State
import com.mikepenz.markdown.model.rememberMarkdownState
import kotlinx.coroutines.launch
import org.intellij.markdown.ast.ASTNode
import io.github.tohrutodo.tohru.R
import io.github.tohrutodo.tohru.md.MarkdownDocument
import io.github.tohrutodo.tohru.md.MarkdownHeading
import io.github.tohrutodo.tohru.md.MarkdownSection
import io.github.tohrutodo.tohru.search.SearchMode
import io.github.tohrutodo.tohru.search.SearchOptions
import io.github.tohrutodo.tohru.search.TextSearch
import io.github.tohrutodo.tohru.task.ParsedTitle
import io.github.tohrutodo.tohru.task.Task
import io.github.tohrutodo.tohru.task.TaskEditor
import io.github.tohrutodo.tohru.task.TaskFile
import io.github.tohrutodo.tohru.task.TaskLinkIndex
import io.github.tohrutodo.tohru.task.TaskLinks
import io.github.tohrutodo.tohru.task.TaskOrder
import io.github.tohrutodo.tohru.task.TaskParser
import io.github.tohrutodo.tohru.task.TaskTree
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private const val DETAIL_EDIT = 0
private const val DETAIL_PREVIEW = 1
private const val DETAIL_CHIPS_KEY = "detail-chips"

private val TreeIndent = 16.dp
private val TreeBulletWidth = 16.dp

private data class DetailDraft(val title: String, val body: TextFieldValue)

private data class OutlineEntry(
    val depth: Int,
    val label: String,
    // Null targets the title; otherwise the index in the section list.
    val sectionIndex: Int?,
    val headingLine: Int,
    // Markdown level of a heading, null for the title entry.
    val level: Int?,
)

// One layout for both sides of the swipe: the same chips, title, meta and
// body. Editing shows the raw title and raw markdown in place; reading shows
// the parsed title and rendered markdown, split per heading so the outline can
// jump to any of them.
@Composable
fun TaskDetailScreen(
    taskId: String,
    task: Task?,
    tasks: List<Task>,
    prefixes: List<String> = emptyList(),
    topicsByGroup: Map<String, List<String>> = emptyMap(),
    taskLinks: TaskLinkIndex,
    onSave: (Task) -> Unit,
    onArchive: (id: String, draft: Task?) -> Unit,
    onOpenTaskLink: (String) -> Unit,
    onExit: () -> Unit,
    screenTitle: String? = null,
    documentChips: List<String> = emptyList(),
    documentRoot: Boolean = false,
    showArchive: Boolean = true,
    showMeta: Boolean = true,
    showTitle: Boolean = true,
    titleEditable: Boolean = true,
    autoFocusTitle: Boolean = false,
    linkBasePath: String? = null,
) {
    var title by rememberSaveable(taskId) { mutableStateOf(task?.title) }
    var bodyValue by rememberSaveable(taskId, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(
            TextFieldValue(
                text = task?.body.orEmpty(),
                selection = TextRange(task?.body?.length ?: 0),
            ),
        )
    }
    var searchOpen by rememberSaveable(taskId) { mutableStateOf(false) }
    var searchQuery by rememberSaveable(taskId) { mutableStateOf("") }
    var searchMode by rememberSaveable(taskId) { mutableStateOf(SearchMode.EXACT) }
    var searchMatchCase by rememberSaveable(taskId) { mutableStateOf(false) }
    var searchWholeWord by rememberSaveable(taskId) { mutableStateOf(false) }
    var activeSearchMatch by rememberSaveable(taskId) { mutableIntStateOf(0) }
    val body = bodyValue.text
    val documentHeadings = remember(body) { MarkdownDocument.headings(body) }
    val documentAnchors = remember(documentHeadings) { MarkdownDocument.anchors(documentHeadings) }
    val searchOptions = remember(searchMode, searchMatchCase, searchWholeWord) {
        SearchOptions(searchMode, searchMatchCase, searchWholeWord)
    }
    val searchMatches = remember(body, searchQuery, searchOptions, searchOpen) {
        if (searchOpen) TextSearch.find(body, searchQuery, searchOptions) else emptyList()
    }
    val activeSearchIndex = if (searchMatches.isEmpty()) -1 else {
        activeSearchMatch.coerceIn(0, searchMatches.lastIndex)
    }
    val draftHistory = remember(taskId) { ValueHistory<DetailDraft>() }
    var canUndoDraft by remember(taskId) { mutableStateOf(false) }
    var canRedoDraft by remember(taskId) { mutableStateOf(false) }
    var showLinkPicker by remember { mutableStateOf(false) }
    var linkPickerForHeading by remember { mutableStateOf(false) }
    var showLinkOptions by remember { mutableStateOf(false) }
    var showCurrentHeadingPicker by remember { mutableStateOf(false) }
    var headingTask by remember { mutableStateOf<Task?>(null) }
    var showUrlLink by remember { mutableStateOf(false) }
    val pagerState = rememberPagerState(initialPage = DETAIL_EDIT) { 2 }
    val window = rememberWindowLayout()
    val editListState = rememberLazyListState()
    val previewListState = rememberLazyListState()
    var editBodyLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val scope = rememberCoroutineScope()
    var showOutline by remember { mutableStateOf(false) }
    var showMoreActions by remember { mutableStateOf(false) }
    val searchFocus = remember { FocusRequester() }
    val contentFocus = remember { FocusRequester() }
    val titleFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    var expandedGroup by rememberSaveable(taskId) {
        mutableStateOf(task?.parsed?.prefix?.takeIf { task.parsed.topic != null })
    }

    val taskExists: (String) -> Boolean = remember(taskLinks) {
        { target -> taskLinks.idFor(target) != null }
    }

    fun currentDraft() = DetailDraft(title.orEmpty(), bodyValue)

    fun syncDraftHistory() {
        canUndoDraft = draftHistory.canUndo
        canRedoDraft = draftHistory.canRedo
    }

    fun recordDraft() {
        draftHistory.record(currentDraft())
        syncDraftHistory()
    }

    fun applyDraft(snapshot: DetailDraft) {
        title = snapshot.title
        bodyValue = snapshot.body
    }

    fun undoDraft() {
        draftHistory.undo(currentDraft())?.let(::applyDraft)
        syncDraftHistory()
    }

    fun redoDraft() {
        draftHistory.redo(currentDraft())?.let(::applyDraft)
        syncDraftHistory()
    }

    fun clearDraftHistory() {
        draftHistory.clear()
        syncDraftHistory()
    }

    fun taskDestination(target: Task): String =
        taskLinks.linkFrom(taskId, target.id)
            ?: TaskFile.link(linkBasePath, TaskFile.relativePath(target))

    fun insertMarkdownLink(label: String, destination: String) {
        val text = bodyValue.text
        val start = bodyValue.selection.start.coerceIn(0, text.length)
        val end = bodyValue.selection.end.coerceIn(start, text.length)
        val cleanLabel = TaskLinks.escapeLabel(label.trim().ifBlank { destination })
        val target = if (destination.any(Char::isWhitespace)) "<$destination>" else destination
        val link = "[$cleanLabel]($target)"
        val separator = if (text.getOrNull(end)?.isWhitespace() == true) "" else " "
        val insertion = link + separator
        recordDraft()
        bodyValue = TextFieldValue(
            text = text.replaceRange(start, end, insertion),
            selection = TextRange(start + insertion.length),
        )
    }

    fun insertTaskLink(target: Task) {
        insertMarkdownLink(target.title, taskDestination(target))
        showLinkPicker = false
    }

    fun insertHeadingLink(destinationBase: String?, heading: MarkdownHeading, anchor: String) {
        val destination = if (destinationBase == null) "#$anchor" else "$destinationBase#$anchor"
        insertMarkdownLink(heading.text, destination)
    }

    // Reading has no cursor: drop the keyboard when the read page settles.
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { settled ->
            if (settled == DETAIL_PREVIEW) {
                keyboard?.hide()
                focus.clearFocus()
            }
        }
    }

    // The task list loads asynchronously, so the draft fills in once the
    // stored copy arrives. Undo, redo and sync can replace the stored copy
    // later; adopt that content while the draft is clean.
    var syncedTask by remember(taskId) { mutableStateOf(task) }
    LaunchedEffect(taskId, task) {
        val next = task ?: return@LaunchedEffect
        if (title == null) {
            title = next.title
            bodyValue = TextFieldValue(next.body, TextRange(next.body.length))
            expandedGroup = next.parsed.prefix.takeIf { next.parsed.topic != null }
            syncedTask = next
            return@LaunchedEffect
        }
        val previous = syncedTask
        if (TaskEditor.shouldAdoptExternal(previous, next, title.orEmpty(), bodyValue.text)) {
            title = next.title
            bodyValue = TextFieldValue(next.body, TextRange(next.body.length))
            clearDraftHistory()
        }
        syncedTask = next
    }

    val commit: () -> Unit = {
        val currentTitle = title
        val loaded = task
        if (loaded != null && currentTitle != null && currentTitle.isNotBlank()) {
            val currentBody = body.orEmpty()
            if (TaskEditor.needsSave(loaded, currentTitle, currentBody)) {
                onSave(TaskEditor.draft(loaded, currentTitle, currentBody))
            }
        }
    }
    val latestCommit by rememberUpdatedState(commit)

    fun archiveCurrent() {
        val loaded = task ?: return
        val currentTitle = title ?: return
        if (currentTitle.isBlank()) return
        val currentBody = body.orEmpty()
        val dirty = currentTitle.isNotBlank() &&
            TaskEditor.needsSave(loaded, currentTitle, currentBody)
        onArchive(
            loaded.id,
            if (dirty) TaskEditor.draft(loaded, currentTitle, currentBody) else null,
        )
        onExit()
    }

    // Parsed once per edit so typing does not rescan the document for the
    // outline and the sections stay in step with the draft. The renderer and
    // the task link index read the same AST.
    val draftBody = body.orEmpty()
    val parsed = remember(title) { TaskParser.parseDraft(title.orEmpty()).title }
    val currentParsed by rememberUpdatedState(parsed)

    fun applyScope(selection: GroupTopicSelection, haptic: Boolean = false) {
        val next = TaskParser.formatDraft(selection.group, selection.topic, currentParsed.body)
        if (next != title) {
            recordDraft()
            title = next
        }
        expandedGroup = selection.expandedGroup
        if (haptic) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun selectGroup(group: String) {
        applyScope(GroupTopicSelectionLogic.tapGroup(currentParsed.prefix, currentParsed.topic, group))
    }

    fun expandGroup(group: String) {
        val topics = topicsByGroup[group].orEmpty()
        expandedGroup = GroupTopicSelectionLogic.toggleExpandedGroup(
            current = expandedGroup,
            target = group,
            topics = topics,
        )
        if (topics.isNotEmpty()) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    fun selectTopic(topic: String) {
        applyScope(
            GroupTopicSelectionLogic.tapTopic(
                currentParsed.prefix,
                currentParsed.topic,
                expandedGroup,
                topic,
            ),
        )
    }

    fun closeTopicsOnFocus() {
        if (currentParsed.topic == null || expandedGroup != currentParsed.prefix) expandedGroup = null
    }

    fun exitTitleEditing() {
        contentFocus.requestFocus()
    }

    val markdownState = rememberMarkdownState(draftBody, retainState = true)
    val markdown by markdownState.state.collectAsState()
    val markdownContent = (markdown as? State.Success)?.content.orEmpty()
    val sections = remember(markdown) {
        (markdown as? State.Success)
            ?.let { MarkdownDocument.sections(it.node, it.content) }
            .orEmpty()
    }
    val editing = window.wide || pagerState.currentPage == DETAIL_EDIT
    val outline = remember(sections, markdownContent, editing, title, parsed) {
        buildOutline(
            sections = sections,
            content = markdownContent,
            editing = editing,
            rawTitle = title.orEmpty(),
            parsedTitle = parsed.body.ifEmpty { title.orEmpty() },
            includeTitle = showTitle,
        )
    }
    val hasHeadings = sections.any { it.heading != null }
    val hasChips = parsed.prefix != null || parsed.topic != null
    val scopeChips = titleEditable && showTitle
    val chipsOffset = if (scopeChips || hasChips || documentChips.isNotEmpty()) 1 else 0
    val bodyBase = chipsOffset + (if (showTitle) 1 else 0) + (if (showMeta) 1 else 0)

    fun closeSearch() {
        searchOpen = false
        searchQuery = ""
        activeSearchMatch = 0
        focus.clearFocus()
        keyboard?.hide()
    }

    fun revealSearchMatch(index: Int) {
        val range = searchMatches.getOrNull(index) ?: return
        val text = bodyValue.text
        val start = range.first.coerceIn(0, text.length)
        val end = (range.last + 1).coerceIn(start, text.length)
        bodyValue = bodyValue.copy(selection = TextRange(start, end))
        scope.launch {
            jumpToBodyOffset(start, bodyBase, editListState) { editBodyLayout }
        }
    }

    fun stepSearch(forward: Boolean) {
        if (searchMatches.isEmpty()) return
        val next = if (forward) {
            if (activeSearchIndex < 0) 0 else (activeSearchIndex + 1) % searchMatches.size
        } else {
            if (activeSearchIndex <= 0) searchMatches.lastIndex else activeSearchIndex - 1
        }
        activeSearchMatch = next
        revealSearchMatch(next)
    }

    LaunchedEffect(searchMatches) { activeSearchMatch = 0 }
    LaunchedEffect(searchOpen) {
        if (!searchOpen) return@LaunchedEffect
        withFrameNanos { }
        searchFocus.requestFocus()
        keyboard?.show()
    }
    LaunchedEffect(editing) {
        if (!editing) closeSearch()
    }
    LaunchedEffect(autoFocusTitle) {
        if (!autoFocusTitle) return@LaunchedEffect
        withFrameNanos { }
        titleFocus.requestFocus()
        keyboard?.show()
    }

    val markdownColors = tohruMarkdownColors()
    val markdownTypography = tohruMarkdownTypography()
    val latestBody by rememberUpdatedState(bodyValue.text)
    val toggleChecklist: (ASTNode, String) -> Unit = remember(draftHistory) {
        { node, content ->
            if (latestBody == content) {
                val current = bodyValue
                val toggled = MarkdownDocument.toggleCheckbox(content, node)
                recordDraft()
                bodyValue = current.copy(
                    text = toggled,
                    selection = TextRange(
                        current.selection.start.coerceAtMost(toggled.length),
                        current.selection.end.coerceAtMost(toggled.length),
                    ),
                )
            }
        }
    }
    val markdownComponents = rememberTohruMarkdownComponents(
        onTaskLink = onOpenTaskLink,
        taskExists = taskExists,
        onToggleChecklist = toggleChecklist,
    )

    BackHandler {
        if (searchOpen) {
            closeSearch()
        } else {
            latestCommit()
            onExit()
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { latestCommit() }

    if (showLinkPicker) {
        TaskLinkPickerScreen(
            tasks = tasks,
            onDismiss = {
                showLinkPicker = false
                linkPickerForHeading = false
            },
            onPick = { picked ->
                if (linkPickerForHeading) {
                    showLinkPicker = false
                    linkPickerForHeading = false
                    headingTask = picked
                } else {
                    insertTaskLink(picked)
                }
            },
        )
        return
    }

    val headingTarget = headingTask
    val headingTargetHeadings = remember(headingTarget?.id, headingTarget?.body) {
        headingTarget?.let { MarkdownDocument.headings(it.body) }.orEmpty()
    }
    val headingTargetAnchors = remember(headingTargetHeadings) {
        MarkdownDocument.anchors(headingTargetHeadings)
    }
    if (showLinkOptions) {
        LinkOptionsSheet(
            hasHeadings = documentHeadings.isNotEmpty(),
            onTask = {
                showLinkOptions = false
                linkPickerForHeading = false
                showLinkPicker = true
            },
            onHeading = {
                showLinkOptions = false
                showCurrentHeadingPicker = true
            },
            onTaskHeading = {
                showLinkOptions = false
                linkPickerForHeading = true
                showLinkPicker = true
            },
            onUrl = {
                showLinkOptions = false
                showUrlLink = true
            },
            onDismiss = { showLinkOptions = false },
        )
    }
    val currentHeadingEntries = remember(documentHeadings) { headingEntries(documentHeadings) }
    val currentAnchorsByLine = remember(documentHeadings, documentAnchors) {
        documentHeadings.map { it.line }.zip(documentAnchors).toMap()
    }
    if (showCurrentHeadingPicker) {
        OutlineSheet(
            entries = currentHeadingEntries,
            title = stringResource(R.string.git_link_heading_current),
            emptyText = stringResource(R.string.git_link_no_headings),
            onPick = { entry ->
                showCurrentHeadingPicker = false
                val heading = documentHeadings.firstOrNull { it.line == entry.headingLine }
                val anchor = currentAnchorsByLine[entry.headingLine]
                if (heading != null && anchor != null) insertHeadingLink(null, heading, anchor)
            },
            onDismiss = { showCurrentHeadingPicker = false },
        )
    }
    if (headingTarget != null) {
        val targetEntries = remember(headingTargetHeadings) { headingEntries(headingTargetHeadings) }
        val targetAnchorsByLine = remember(headingTargetHeadings, headingTargetAnchors) {
            headingTargetHeadings.map { it.line }.zip(headingTargetAnchors).toMap()
        }
        OutlineSheet(
            entries = targetEntries,
            title = headingTarget.title,
            emptyText = stringResource(R.string.git_link_no_headings),
            onPick = { entry ->
                headingTask = null
                val heading = headingTargetHeadings.firstOrNull { it.line == entry.headingLine }
                val anchor = targetAnchorsByLine[entry.headingLine]
                if (heading != null && anchor != null) {
                    insertHeadingLink(taskDestination(headingTarget), heading, anchor)
                }
            },
            onDismiss = { headingTask = null },
        )
    }
    if (showUrlLink) {
        UrlLinkDialog(
            onInsert = { label, url ->
                showUrlLink = false
                insertMarkdownLink(label, url)
            },
            onDismiss = { showUrlLink = false },
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Column {
                TohruTopBar(
                    title = screenTitle ?: stringResource(R.string.git_task_title),
                    onBack = {
                        commit()
                        onExit()
                    },
                    actions = {
                        if (canUndoDraft) {
                            TohruIconButton(
                                icon = R.drawable.ic_undo,
                                description = stringResource(R.string.app_undo),
                                onClick = ::undoDraft,
                            )
                        }
                        if (canRedoDraft) {
                            TohruIconButton(
                                icon = R.drawable.ic_redo,
                                description = stringResource(R.string.app_redo),
                                onClick = ::redoDraft,
                            )
                        }
                        if (!window.wide) {
                            TohruIconButton(
                                icon = if (editing) R.drawable.ic_preview else R.drawable.ic_edit,
                                description = stringResource(
                                    if (editing) R.string.ui_preview else R.string.ui_edit,
                                ),
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage(
                                            if (editing) DETAIL_PREVIEW else DETAIL_EDIT,
                                        )
                                    }
                                },
                            )
                        }
                        if (editing || hasHeadings || showArchive) {
                            Box {
                                TohruIconButton(
                                    icon = R.drawable.ic_more_vert,
                                    description = stringResource(R.string.ui_more_options),
                                    onClick = { showMoreActions = true },
                                )
                                DropdownMenu(
                                    expanded = showMoreActions,
                                    onDismissRequest = { showMoreActions = false },
                                ) {
                                    if (editing) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.ui_search_open)) },
                                            leadingIcon = {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_search),
                                                    contentDescription = null,
                                                )
                                            },
                                            onClick = {
                                                showMoreActions = false
                                                searchOpen = true
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.git_task_insert_link)) },
                                            leadingIcon = {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_link),
                                                    contentDescription = null,
                                                )
                                            },
                                            onClick = {
                                                showMoreActions = false
                                                showLinkOptions = true
                                            },
                                        )
                                    }
                                    if (hasHeadings) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.git_task_toc)) },
                                            leadingIcon = {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_toc),
                                                    contentDescription = null,
                                                )
                                            },
                                            onClick = {
                                                showMoreActions = false
                                                showOutline = true
                                            },
                                        )
                                    }
                                    if (showArchive) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.git_task_archive)) },
                                            enabled = title?.isNotBlank() == true,
                                            leadingIcon = {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_archive),
                                                    contentDescription = null,
                                                )
                                            },
                                            onClick = {
                                                showMoreActions = false
                                                archiveCurrent()
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    },
                )
                if (searchOpen && editing) {
                    FindBar(
                        query = searchQuery,
                        onQueryChange = {
                            searchQuery = it
                            activeSearchMatch = 0
                        },
                        mode = searchMode,
                        onModeChange = {
                            searchMode = it
                            activeSearchMatch = 0
                        },
                        matchCase = searchMatchCase,
                        onMatchCaseChange = {
                            searchMatchCase = it
                            activeSearchMatch = 0
                        },
                        wholeWord = searchWholeWord,
                        onWholeWordChange = {
                            searchWholeWord = it
                            activeSearchMatch = 0
                        },
                        matchCount = searchMatches.size,
                        activeMatch = activeSearchIndex,
                        onPrevious = { stepSearch(forward = false) },
                        onNext = { stepSearch(forward = true) },
                        onSearch = {
                            if (searchMatches.isNotEmpty()) {
                                activeSearchMatch = activeSearchIndex.coerceAtLeast(0)
                                revealSearchMatch(activeSearchMatch)
                            }
                        },
                        onClose = ::closeSearch,
                        focusRequester = searchFocus,
                    )
                }
            }
        },
    ) { padding ->
        val currentTitle = title
        if (task == null || currentTitle == null) {
            Box(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.git_task_loading), style = MaterialTheme.typography.bodyLarge)
            }
            return@Scaffold
        }
        val currentBody = bodyValue.text

        @Composable
        fun DetailContent(page: Int) {
            val pageEditable = page == DETAIL_EDIT
            DetailPage(
                listState = if (pageEditable) editListState else previewListState,
                task = task,
                parsed = parsed,
                title = currentTitle,
                body = currentBody,
                bodyValue = bodyValue,
                sections = sections,
                markdown = if (pageEditable) null else markdown as? State.Success,
                markdownColors = markdownColors,
                markdownTypography = markdownTypography,
                markdownComponents = markdownComponents,
                prefixes = prefixes,
                topicsByGroup = topicsByGroup,
                expandedGroup = expandedGroup,
                onSelectGroup = ::selectGroup,
                onExpandGroup = ::expandGroup,
                onSelectTopic = ::selectTopic,
                titleModifier = Modifier
                    .focusRequester(titleFocus)
                    .onFocusChanged {
                        if (it.isFocused) closeTopicsOnFocus()
                    }
                    .onPreviewKeyEvent { event ->
                        val enter = event.key == Key.Enter || event.key == Key.NumPadEnter
                        if (event.type == KeyEventType.KeyDown && enter) {
                            exitTitleEditing()
                            true
                        } else {
                            false
                        }
                    },
                onBodyFocus = ::closeTopicsOnFocus,
                onTitleDone = ::exitTitleEditing,
                hasChips = hasChips,
                documentChips = documentChips,
                documentRoot = documentRoot,
                editable = pageEditable,
                showMeta = showMeta,
                showTitle = showTitle,
                titleEditable = titleEditable,
                highlightRanges = if (pageEditable) searchMatches else emptyList(),
                activeHighlight = if (pageEditable) activeSearchIndex else -1,
                onTitleChange = { raw ->
                    val next = raw
                        .replace('\n', ' ')
                        .replace('\r', ' ')
                        .replace('\t', ' ')
                    if (next != title) {
                        recordDraft()
                        expandedGroup = GroupTopicSelectionLogic.nextExpandedGroup(
                            previous = TaskParser.parseDraft(title.orEmpty()),
                            next = TaskParser.parseDraft(next),
                            current = expandedGroup,
                        )
                        title = next
                    }
                },
                onBodyValueChange = { next ->
                    if (next.text != bodyValue.text) {
                        recordDraft()
                        bodyValue = next
                    } else {
                        bodyValue = next
                    }
                },
                onUndo = ::undoDraft,
                onRedo = ::redoDraft,
                onBodyTextLayout = { editBodyLayout = it },
                onOpenTaskLink = onOpenTaskLink,
                taskExists = taskExists,
            )
        }

        if (window.wide) {
            // Both pages fit side by side: edit on the left, rendered copy on
            // the right, with no page switch to hunt for.
            Row(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .focusRequester(contentFocus)
                        .focusable(),
                ) {
                    DetailContent(DETAIL_EDIT)
                }
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    DetailContent(DETAIL_PREVIEW)
                }
            }
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .focusRequester(contentFocus)
                    .focusable(),
                beyondViewportPageCount = 1,
            ) { page ->
                DetailContent(page)
            }
        }

        if (showOutline) {
            OutlineSheet(
                entries = outline,
                onPick = { entry ->
                    showOutline = false
                    scope.launch {
                        jumpToEntry(
                            entry = entry,
                            editing = editing,
                            body = currentBody,
                            bodyBase = bodyBase,
                            titleIndex = chipsOffset,
                            editListState = editListState,
                            previewListState = previewListState,
                            editBodyLayout = { editBodyLayout },
                        )
                    }
                },
                onDismiss = { showOutline = false },
            )
        }
    }
}

@Composable
private fun LinkOptionsSheet(
    hasHeadings: Boolean,
    onTask: () -> Unit,
    onHeading: () -> Unit,
    onTaskHeading: () -> Unit,
    onUrl: () -> Unit,
    onDismiss: () -> Unit,
) {
    InstantSheet(onDismissRequest = onDismiss) {
        Text(
            text = stringResource(R.string.git_link_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        LinkOptionRow(R.drawable.ic_task, stringResource(R.string.git_link_task), true, onTask)
        LinkOptionRow(
            R.drawable.ic_toc,
            stringResource(R.string.git_link_heading_current),
            hasHeadings,
            onHeading,
        )
        LinkOptionRow(
            R.drawable.ic_note,
            stringResource(R.string.git_link_heading_task),
            true,
            onTaskHeading,
        )
        LinkOptionRow(R.drawable.ic_link, stringResource(R.string.git_link_url), true, onUrl)
    }
}

@Composable
private fun LinkOptionRow(
    icon: Int,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val color = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = color)
    }
}

@Composable
private fun UrlLinkDialog(
    onInsert: (label: String, url: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var url by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.git_link_url)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(stringResource(R.string.git_link_url)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(stringResource(R.string.git_link_url_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = url.isNotBlank(),
                onClick = { onInsert(label.trim(), url.trim()) },
            ) {
                Text(stringResource(R.string.git_link_insert))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.git_cancel)) }
        },
    )
}

@Composable
private fun TaskLinkPickerScreen(
    tasks: List<Task>,
    onDismiss: () -> Unit,
    onPick: (Task) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var collapsed by remember { mutableStateOf(emptySet<String>()) }
    val active = remember(tasks, query) {
        val needle = query.trim().lowercase()
        tasks.filterNot { it.archived }
            .filter { task ->
                needle.isEmpty() ||
                    task.title.lowercase().contains(needle) ||
                    task.body.lowercase().contains(needle) ||
                    task.parsed.prefix?.lowercase()?.contains(needle) == true
            }
    }
    val rows = remember(active, collapsed) {
        TaskTree.rows(active, TaskOrder(), collapsed = collapsed)
    }
    val listState = rememberLazyListState()
    BackHandler(onBack = onDismiss)
    Scaffold(
        topBar = {
            TohruTopBar(title = stringResource(R.string.git_task_pick_title), onBack = onDismiss)
        },
    ) { padding ->
        TasksPage(
            rows = rows,
            tasks = active,
            selection = emptySet(),
            editMode = false,
            listState = listState,
            openRowKey = null,
            onOpenRow = {},
            onToggleCollapse = { key ->
                collapsed = if (key in collapsed) collapsed - key else collapsed + key
            },
            onToggleNode = {},
            onToggleDone = {},
            onEnterEdit = {},
            onEditTask = { id -> active.firstOrNull { it.id == id }?.let(onPick) },
            onOpenDetail = { id -> active.firstOrNull { it.id == id }?.let(onPick) },
            onMove = { _, _, _ -> },
            header = { _ ->
                SearchField(value = query, onValueChange = { query = it })
            },
            emptyTitle = stringResource(R.string.git_task_pick_empty),
            modifier = Modifier.padding(padding),
            showDragHandle = false,
            dragEnabled = false,
        )
    }
}

private fun headingEntries(headings: List<MarkdownHeading>): List<OutlineEntry> =
    headings.mapIndexed { index, heading ->
        OutlineEntry(
            depth = heading.depth,
            label = heading.text,
            sectionIndex = index,
            headingLine = heading.line,
            level = heading.level,
        )
    }

private fun buildOutline(
    sections: List<MarkdownSection>,
    content: String,
    editing: Boolean,
    rawTitle: String,
    parsedTitle: String,
    includeTitle: Boolean,
): List<OutlineEntry> = buildList {
    if (includeTitle) {
        add(
            OutlineEntry(
                depth = 0,
                label = if (editing) rawTitle else parsedTitle,
                sectionIndex = null,
                headingLine = 0,
                level = null,
            ),
        )
    }
    sections.forEachIndexed { index, section ->
        val heading = section.heading ?: return@forEachIndexed
        add(
            OutlineEntry(
                depth = heading.depth,
                label = if (editing) {
                    MarkdownDocument.lineText(content, heading.line).trim()
                } else {
                    heading.text
                },
                sectionIndex = index,
                headingLine = heading.line,
                level = heading.level,
            ),
        )
    }
}

private suspend fun jumpToEntry(
    entry: OutlineEntry,
    editing: Boolean,
    body: String,
    bodyBase: Int,
    titleIndex: Int,
    editListState: LazyListState,
    previewListState: LazyListState,
    editBodyLayout: () -> TextLayoutResult?,
) {
    val sectionIndex = entry.sectionIndex
    if (sectionIndex == null) {
        val listState = if (editing) editListState else previewListState
        listState.animateScrollToItem(titleIndex)
        return
    }
    if (!editing) {
        previewListState.animateScrollToItem(sectionIndex + bodyBase)
        return
    }
    // The raw editor is one text field. Scroll it into place, then run the
    // target line to the top in the same animation to avoid a double jump.
    jumpToBodyOffset(
        offset = lineStartOffset(body, entry.headingLine),
        bodyBase = bodyBase,
        editListState = editListState,
        editBodyLayout = editBodyLayout,
    )
}

private suspend fun jumpToBodyOffset(
    offset: Int,
    bodyBase: Int,
    editListState: LazyListState,
    editBodyLayout: () -> TextLayoutResult?,
) {
    if (editBodyLayout() == null) {
        editListState.scrollToItem(bodyBase)
        repeat(2) { withFrameNanos { } }
    }
    val resolved = editBodyLayout()
    if (resolved == null) {
        editListState.animateScrollToItem(bodyBase)
        return
    }
    val safeOffset = offset.coerceIn(0, resolved.layoutInput.text.length)
    val lineTop = resolved.getLineTop(resolved.getLineForOffset(safeOffset)).roundToInt()
    editListState.animateScrollToItem(bodyBase, scrollOffset = lineTop)
}

private fun lineStartOffset(text: String, line: Int): Int {
    if (line <= 0) return 0
    var seen = 0
    text.forEachIndexed { index, char ->
        if (char == '\n') {
            seen++
            if (seen == line) return index + 1
        }
    }
    return text.length
}

// The modifier targets the title field, not the page root.
@SuppressLint("ModifierParameter")
@Composable
private fun DetailPage(
    listState: LazyListState,
    task: Task,
    parsed: ParsedTitle,
    title: String,
    body: String,
    bodyValue: TextFieldValue,
    sections: List<MarkdownSection>,
    markdown: State.Success?,
    markdownColors: MarkdownColors,
    markdownTypography: MarkdownTypography,
    markdownComponents: MarkdownComponents,
    prefixes: List<String>,
    topicsByGroup: Map<String, List<String>>,
    expandedGroup: String?,
    onSelectGroup: (String) -> Unit,
    onExpandGroup: (String) -> Unit,
    onSelectTopic: (String) -> Unit,
    titleModifier: Modifier,
    onBodyFocus: () -> Unit,
    onTitleDone: () -> Unit,
    hasChips: Boolean,
    documentChips: List<String>,
    documentRoot: Boolean,
    editable: Boolean,
    showMeta: Boolean,
    showTitle: Boolean,
    titleEditable: Boolean,
    highlightRanges: List<IntRange>,
    activeHighlight: Int,
    onTitleChange: (String) -> Unit,
    onBodyValueChange: (TextFieldValue) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onBodyTextLayout: (TextLayoutResult) -> Unit,
    onOpenTaskLink: (String) -> Unit,
    taskExists: (String) -> Boolean,
) {
    if (!editable && markdown != null && body.isNotBlank()) {
        Markdown(
            state = markdown,
            colors = markdownColors,
            typography = markdownTypography,
            extendedSpans = tohruMarkdownExtendedSpans(),
            components = markdownComponents,
            modifier = Modifier.fillMaxSize(),
            success = { state, components, modifier ->
                PreviewPage(
                    modifier = modifier,
                    listState = listState,
                    state = state,
                    components = components,
                    task = task,
                    parsed = parsed,
                    title = title,
                    sections = sections,
                    hasChips = hasChips,
                    documentChips = documentChips,
                    documentRoot = documentRoot,
                    showMeta = showMeta,
                    showTitle = showTitle,
                )
            },
        )
        return
    }
    SnapChipsOnScroll(listState)
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (editable && titleEditable && showTitle) {
            item(key = DETAIL_CHIPS_KEY) {
                SquashedContent(listState) {
                    GroupTopicChips(
                        prefixes = prefixes,
                        topicsByGroup = topicsByGroup,
                        selectedGroup = parsed.prefix,
                        selectedTopic = parsed.topic,
                        expandedGroup = expandedGroup,
                        onGroupClick = onSelectGroup,
                        onGroupLongClick = onExpandGroup,
                        onTopicClick = onSelectTopic,
                    )
                }
            }
        } else if (hasChips) {
            item(key = DETAIL_CHIPS_KEY) {
                SquashedChips(state = listState, parsed = parsed)
            }
        } else if (documentChips.isNotEmpty()) {
            item(key = DETAIL_CHIPS_KEY) {
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    documentChips.forEachIndexed { index, label ->
                        DocumentChip(label, root = documentRoot && index == 0)
                    }
                }
            }
        }
        if (showTitle) item(key = "title") {
            if (editable && titleEditable) {
                PlainField(
                    value = title,
                    onValueChange = onTitleChange,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = titleModifier,
                    onUndo = onUndo,
                    onRedo = onRedo,
                    onDone = onTitleDone,
                )
            } else {
                Text(
                    text = parsed.body.ifEmpty { title },
                    style = MaterialTheme.typography.headlineMedium,
                )
            }
        }
        if (showMeta) {
            item(key = "meta") { DetailMeta(task = task, body = body) }
        }
        if (editable) {
            item(key = "body-edit") {
                MarkdownField(
                    value = bodyValue,
                    onValueChange = onBodyValueChange,
                    style = MaterialTheme.typography.bodyLarge,
                    minHeight = 240.dp,
                    modifier = Modifier.onFocusChanged {
                        if (it.isFocused) onBodyFocus()
                    },
                    onTextLayout = onBodyTextLayout,
                    onUndo = onUndo,
                    onRedo = onRedo,
                    highlightRanges = highlightRanges,
                    activeHighlight = activeHighlight,
                )
            }
        } else if (body.isBlank()) {
            item(key = "body-empty") { MarkdownPreview(body, onOpenTaskLink, taskExists) }
        }
    }
}

@Composable
private fun PreviewPage(
    modifier: Modifier,
    listState: LazyListState,
    state: State.Success,
    components: MarkdownComponents,
    task: Task,
    parsed: ParsedTitle,
    title: String,
    sections: List<MarkdownSection>,
    hasChips: Boolean,
    documentChips: List<String>,
    documentRoot: Boolean,
    showMeta: Boolean,
    showTitle: Boolean,
) {
    SnapChipsOnScroll(listState)
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (hasChips) {
            item(key = DETAIL_CHIPS_KEY) {
                SquashedChips(state = listState, parsed = parsed)
            }
        } else if (documentChips.isNotEmpty()) {
            item(key = DETAIL_CHIPS_KEY) {
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    documentChips.forEachIndexed { index, label ->
                        DocumentChip(label, root = documentRoot && index == 0)
                    }
                }
            }
        }
        if (showTitle) item(key = "title") {
            Text(
                text = parsed.body.ifEmpty { title },
                style = MaterialTheme.typography.headlineMedium,
            )
        }
        if (showMeta) {
            item(key = "meta") { DetailMeta(task = task, body = state.content) }
        }
        itemsIndexed(
            items = sections,
            key = { index, _ -> "section-$index" },
            contentType = { _, _ -> "markdown" },
        ) { _, section ->
            MarkdownSectionView(section, state.content, components)
        }
    }
}

// A text field stripped of its container, so editing and reading share the
// same typography.
@Composable
private fun PlainField(
    value: String,
    onValueChange: (String) -> Unit,
    style: TextStyle,
    modifier: Modifier = Modifier,
    minHeight: Dp = 0.dp,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onDone: (() -> Unit)? = null,
) {
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    LaunchedEffect(value) {
        if (field.text != value) {
            field = TextFieldValue(value, TextRange(value.length))
        }
    }
    BasicTextField(
        value = field,
        onValueChange = { next ->
            field = next
            onValueChange(next.text)
        },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .historyKeys(onUndo, onRedo),
        textStyle = style.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        onTextLayout = onTextLayout,
        keyboardOptions = KeyboardOptions(
            imeAction = if (onDone != null) ImeAction.Done else ImeAction.Default,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
    )
}

@Composable
private fun MarkdownField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    style: TextStyle,
    modifier: Modifier = Modifier,
    minHeight: Dp = 0.dp,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    highlightRanges: List<IntRange> = emptyList(),
    activeHighlight: Int = -1,
) {
    val matchColor = MaterialTheme.colorScheme.tertiaryContainer
    val activeColor = MaterialTheme.colorScheme.primaryContainer
    val transformation = remember(value.text, highlightRanges, activeHighlight, matchColor, activeColor) {
        if (highlightRanges.isEmpty()) {
            VisualTransformation.None
        } else {
            VisualTransformation { text ->
                val styled = AnnotatedString.Builder(text)
                highlightRanges.forEachIndexed { index, range ->
                    val start = range.first.coerceIn(0, text.length)
                    val end = (range.last + 1).coerceIn(start, text.length)
                    if (end > start) {
                        styled.addStyle(
                            SpanStyle(
                                background = if (index == activeHighlight) activeColor else matchColor,
                            ),
                            start,
                            end,
                        )
                    }
                }
                TransformedText(styled.toAnnotatedString(), OffsetMapping.Identity)
            }
        }
    }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .historyKeys(onUndo, onRedo),
        textStyle = style.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        onTextLayout = onTextLayout,
        visualTransformation = transformation,
    )
}

@Composable
private fun formatDay(millis: Long): String {
    val pattern = stringResource(R.string.ui_detail_date_pattern)
    return remember(pattern, millis) {
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern(pattern))
    }
}

@Composable
private fun DetailMeta(task: Task, body: String) {
    Text(
        text = pluralStringResource(
            R.plurals.git_task_meta,
            body.length,
            formatDay(maxOf(task.created, task.updated)),
            body.length,
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

// The chip row is the first item of each page. It squashes and fades while it
// is cut by the top edge, then snaps fully in or out when the list stops. At
// rest the transform is clamped to an endpoint so a partial scroll can never
// leave the text half-squashed.
@Composable
private fun SquashedChips(state: LazyListState, parsed: ParsedTitle) {
    SquashedContent(state) {
        TaskScopeChips(
            group = parsed.prefix,
            topic = parsed.topic,
            modifier = Modifier.padding(vertical = 4.dp),
        )
    }
}

@Composable
private fun SquashedContent(state: LazyListState, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val header = state.layoutInfo.visibleItemsInfo
                    .firstOrNull { it.key == DETAIL_CHIPS_KEY }
                val fraction = ChipSquash.fraction(
                    firstVisibleIndex = state.firstVisibleItemIndex,
                    scrollOffset = state.firstVisibleItemScrollOffset,
                    size = header?.size ?: 0,
                )
                transformOrigin = TransformOrigin(0.5f, 1f)
                scaleY = fraction
                alpha = fraction
            },
    ) {
        content()
    }
}

// A document label, not a task group/topic filter. It keeps a filled chip like
// the task tags but uses the document color and a note icon.
@Composable
private fun DocumentChip(label: String, root: Boolean) {
    LabelChip(
        label = label,
        container = if (root) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        contentColor = if (root) {
            MaterialTheme.colorScheme.onTertiaryContainer
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        },
        icon = R.drawable.ic_note,
    )
}

@Composable
private fun FindBar(
    query: String,
    onQueryChange: (String) -> Unit,
    mode: SearchMode,
    onModeChange: (SearchMode) -> Unit,
    matchCase: Boolean,
    onMatchCaseChange: (Boolean) -> Unit,
    wholeWord: Boolean,
    onWholeWordChange: (Boolean) -> Unit,
    matchCount: Int,
    activeMatch: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSearch: () -> Unit,
    onClose: () -> Unit,
    focusRequester: FocusRequester,
) {
    val countLabel = when {
        query.isEmpty() -> ""
        matchCount == 0 -> stringResource(R.string.ui_search_no_results)
        else -> stringResource(
            R.string.ui_search_count,
            activeMatch.coerceAtLeast(0) + 1,
            matchCount,
        )
    }
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    decorationBox = { inner ->
                        Box {
                            if (query.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.ui_search_hint),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            inner()
                        }
                    },
                )
                if (countLabel.isNotEmpty()) {
                    Text(
                        text = countLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onPrevious, enabled = matchCount > 0) {
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron),
                        contentDescription = stringResource(R.string.ui_search_previous),
                        modifier = Modifier.graphicsLayer { rotationZ = -90f },
                    )
                }
                IconButton(onClick = onNext, enabled = matchCount > 0) {
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron),
                        contentDescription = stringResource(R.string.ui_search_next),
                        modifier = Modifier.graphicsLayer { rotationZ = 90f },
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.ui_search_close),
                    )
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TohruFilterChip(
                    label = stringResource(R.string.ui_search_exact),
                    selected = mode == SearchMode.EXACT,
                    onClick = { onModeChange(SearchMode.EXACT) },
                )
                TohruFilterChip(
                    label = stringResource(R.string.ui_search_wildcard),
                    selected = mode == SearchMode.WILDCARD,
                    onClick = { onModeChange(SearchMode.WILDCARD) },
                )
                TohruFilterChip(
                    label = stringResource(R.string.ui_search_regex),
                    selected = mode == SearchMode.REGEX,
                    onClick = { onModeChange(SearchMode.REGEX) },
                )
                TohruFilterChip(
                    label = stringResource(R.string.ui_search_match_case),
                    selected = matchCase,
                    onClick = { onMatchCaseChange(!matchCase) },
                )
                TohruFilterChip(
                    label = stringResource(R.string.ui_search_whole_word),
                    selected = wholeWord,
                    onClick = { onWholeWordChange(!wholeWord) },
                )
            }
        }
    }
}

@Composable
private fun OutlineSheet(
    entries: List<OutlineEntry>,
    onPick: (OutlineEntry) -> Unit,
    onDismiss: () -> Unit,
    title: String? = null,
    emptyText: String? = null,
) {
    InstantSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            if (entries.isEmpty()) {
                if (emptyText != null) {
                    Text(
                        text = emptyText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
            } else {
                entries.forEach { entry ->
                    OutlineRow(entry = entry, onClick = { onPick(entry) })
                }
            }
        }
    }
}

// Tree guide lines are drawn instead of typed characters, so they run
// unbroken from row to row and stay a touch fainter than the text.
@Composable
private fun OutlineRow(entry: OutlineEntry, onClick: () -> Unit) {
    val lineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
    val bulletColor = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (entry.depth > 0) {
            Canvas(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(TreeIndent * entry.depth + TreeBulletWidth),
            ) {
                val step = TreeIndent.toPx()
                for (level in 0 until entry.depth) {
                    val x = level * step + step / 2f
                    drawLine(
                        color = lineColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                drawCircle(
                    color = bulletColor,
                    radius = 1.8.dp.toPx(),
                    center = Offset(entry.depth * step + step / 2f, size.height / 2f),
                )
            }
        }
        Text(
            text = entry.label,
            style = entry.level?.let { level ->
                TextStyle(
                    fontSize = MarkdownDocument.headingSize(level),
                    lineHeight = MarkdownDocument.headingLineHeight(level),
                    fontWeight = FontWeight.Bold,
                )
            } ?: MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = 0.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
        )
    }
}

@Composable
private fun SnapChipsOnScroll(state: LazyListState) {
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }.collect { scrolling ->
            if (scrolling) return@collect
            val info = state.layoutInfo
            val header = info.visibleItemsInfo.firstOrNull { it.key == DETAIL_CHIPS_KEY }
                ?: return@collect
            val delta = HeaderSnap.snapDelta(header.offset, header.size, info.beforeContentPadding)
                ?: return@collect
            state.animateScrollBy(delta, tween(Motion.NORMAL))
        }
    }
}
