package ir.vandad.upgrade.ui.notes

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.vandad.upgrade.data.local.entity.AttachmentEntity
import ir.vandad.upgrade.data.model.AttachmentType
import ir.vandad.upgrade.ui.components.AttachmentsSection
import ir.vandad.upgrade.ui.components.ChoiceChip
import ir.vandad.upgrade.ui.dashboard.DashboardCard
import ir.vandad.upgrade.ui.theme.UpgradeColors
import ir.vandad.upgrade.util.toPersianDayTitle
import ir.vandad.upgrade.util.toPersianDigits
import java.time.Instant
import java.time.ZoneId

enum class EditorMode { WRITE, PREVIEW }

@Composable
fun NoteEditorRoute(
    epochDay: Long,
    onBack: () -> Unit,
) {
    val viewModel: NoteEditorViewModel = viewModel(
        key = "note_$epochDay",
        factory = NoteEditorViewModel.factory(epochDay),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    NoteEditorScreen(
        state = state,
        onBack = onBack,
        onTextChange = viewModel::onTextChange,
        onSave = viewModel::save,
        onSaveOnExit = viewModel::saveOnExit,
        onAddImage = { uri -> viewModel.addAttachment(uri, AttachmentType.IMAGE) },
        onAddFile = { uri -> viewModel.addAttachment(uri, AttachmentType.FILE) },
        onDeleteAttachment = viewModel::deleteAttachment,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    state: NoteEditorUiState,
    onBack: () -> Unit,
    onTextChange: (String) -> Unit,
    onSave: () -> Unit,
    onSaveOnExit: () -> Unit = {},
    onAddImage: (Uri) -> Unit = {},
    onAddFile: (Uri) -> Unit = {},
    onDeleteAttachment: (AttachmentEntity) -> Unit = {},
    modifier: Modifier = Modifier,
    initialMode: EditorMode = EditorMode.WRITE,
) {
    val context = LocalContext.current
    val filesDir = context.filesDir
    var mode by remember(state.date) { mutableStateOf(initialMode) }
    // Null until the user edits; before that the editor shows the loaded note text.
    var editorValue by remember(state.date) { mutableStateOf<TextFieldValue?>(null) }
    val value = editorValue ?: TextFieldValue(state.text, TextRange(state.text.length))

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onAddImage(uri)
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onAddFile(uri)
    }

    // Autosave when leaving the screen (back button, system back, or switching tab).
    DisposableEffect(state.date) {
        onDispose { onSaveOnExit() }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = UpgradeColors.Background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = {
                            onSave()
                            onBack()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = UpgradeColors.Text,
                        )
                    }
                },
                title = {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = UpgradeColors.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    TextButton(onClick = onSave) {
                        Text(
                            text = "ذخیره",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = UpgradeColors.Blue,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = UpgradeColors.Background,
                    titleContentColor = UpgradeColors.Text,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Mode switch: writing or preview.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip(
                    label = "نوشتن",
                    selected = mode == EditorMode.WRITE,
                    onClick = { mode = EditorMode.WRITE },
                )
                ChoiceChip(
                    label = "پیش‌نمایش",
                    selected = mode == EditorMode.PREVIEW,
                    onClick = { mode = EditorMode.PREVIEW },
                )
            }

            Crossfade(targetState = mode, label = "noteMode") { currentMode ->
                if (currentMode == EditorMode.WRITE) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MarkdownToolbar(
                            onAction = { action ->
                                val updated = applyMarkup(value, action)
                                editorValue = updated
                                onTextChange(updated.text)
                            },
                        )
                        DashboardCard {
                            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                ObsidianEditor(
                                    value = value,
                                    onValueChange = { newValue ->
                                        editorValue = newValue
                                        onTextChange(newValue.text)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                } else {
                    DashboardCard {
                        Box(modifier = Modifier.padding(16.dp)) {
                            MarkdownPreview(
                                markdown = value.text,
                                modifier = Modifier.fillMaxWidth(),
                                onToggleCheckbox = { lineIndex ->
                                    val toggled = toggleCheckboxLine(value.text, lineIndex)
                                    if (toggled != null) {
                                        val updated = TextFieldValue(toggled, TextRange(toggled.length))
                                        editorValue = updated
                                        onTextChange(toggled)
                                    }
                                },
                            )
                        }
                    }
                }
            }

            Text(
                text = state.note?.let { note ->
                    "آخرین ویرایش: ${formatNoteUpdatedAt(note.updatedAt)}"
                } ?: "این نوت هنوز ذخیره نشده است",
                style = MaterialTheme.typography.labelSmall,
                color = UpgradeColors.TextMuted,
            )

            DashboardCard {
                Box(modifier = Modifier.padding(14.dp)) {
                    AttachmentsSection(
                        attachments = state.attachments,
                        filesDir = filesDir,
                        onAddImage = { imagePicker.launch("image/*") },
                        onAddFile = { filePicker.launch("*/*") },
                        onDelete = onDeleteAttachment,
                    )
                }
            }
        }
    }
}

@Composable
private fun MarkdownToolbar(onAction: (MarkupAction) -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = UpgradeColors.Surface,
        border = BorderStroke(1.dp, UpgradeColors.Border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToolbarButton("تیتر", Icons.Rounded.Title) { onAction(MarkupAction.HEADING) }
            ToolbarButton("بولد", Icons.Rounded.FormatBold) { onAction(MarkupAction.BOLD) }
            ToolbarButton("ایتالیک", Icons.Rounded.FormatItalic) { onAction(MarkupAction.ITALIC) }
            ToolbarButton("لیست", Icons.Rounded.FormatListBulleted) { onAction(MarkupAction.LIST) }
            ToolbarButton("تیک‌باکس", Icons.Rounded.CheckBoxOutlineBlank) { onAction(MarkupAction.CHECKBOX) }
            ToolbarButton("کد", Icons.Rounded.Code) { onAction(MarkupAction.CODE) }
            ToolbarButton("لینک", Icons.Rounded.Link) { onAction(MarkupAction.LINK) }
        }
    }
}

@Composable
private fun ToolbarButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = UpgradeColors.Blue,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(3.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = UpgradeColors.Text)
    }
}

/** Last edit time with Persian date and time, for example «پنجشنبه ۳ دی ۱۴۰۵، ساعت ۰۹:۳۰». */
fun formatNoteUpdatedAt(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val dateTime = Instant.ofEpochMilli(millis).atZone(zone).toLocalDateTime()
    val date = dateTime.toLocalDate().toPersianDayTitle()
    val time = toPersianDigits("%02d:%02d".format(dateTime.hour, dateTime.minute))
    return "$date، ساعت $time"
}
