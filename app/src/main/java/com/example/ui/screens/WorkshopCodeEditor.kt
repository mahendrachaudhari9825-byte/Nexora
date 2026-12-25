package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.KeyboardTab
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.highlightSourceCode
import com.example.ui.theme.GoogleBlue
import com.example.ui.theme.GoogleGreen
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.RefHairlineDark
import com.example.ui.theme.RefHairlineLight
import com.example.ui.theme.SpaceGroteskFontFamily

/**
 * Live syntax-highlighted multi-file code editor powered by [VisualTransformation]
 * so the user edits directly inside the highlighted buffer without stacked preview fields.
 */
@Composable
fun WorkshopCodeEditor(
    openTabs: List<String>,
    activeFilePath: String,
    textFieldValue: TextFieldValue,
    dirty: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onValueChange: (TextFieldValue) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onFormat: () -> Unit,
    onCopy: () -> Unit,
    onSave: () -> Unit,
    onReplaceAll: (find: String, replace: String) -> Int,
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    val hairline = if (colors.isDark) RefHairlineDark else RefHairlineLight
    val gutterBg = if (colors.isDark) Color(0xFF141418) else Color(0xFFF3F4F7)
    val codeSurfaceBg = if (colors.isDark) Color(0xFF0F0F13) else Color(0xFFFCFCFE)

    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var replaceHint by remember { mutableStateOf<String?>(null) }

    val extension = activeFilePath.substringAfterLast('.', "kt")
    val highlightTransformation = remember(extension, colors.isDark) {
        VisualTransformation { text ->
            TransformedText(
                highlightSourceCode(text.text, extension, colors.isDark),
                OffsetMapping.Identity
            )
        }
    }

    val lines = remember(textFieldValue.text) { textFieldValue.text.split('\n') }
    val lineCount = lines.size.coerceAtLeast(1)
    val matchCount = remember(textFieldValue.text, findQuery) {
        if (findQuery.isBlank()) 0
        else Regex(Regex.escape(findQuery), RegexOption.IGNORE_CASE)
            .findAll(textFieldValue.text)
            .count()
    }
    val cursorLine = remember(textFieldValue.text, textFieldValue.selection.start) {
        val pos = textFieldValue.selection.start.coerceIn(0, textFieldValue.text.length)
        textFieldValue.text.substring(0, pos).count { it == '\n' } + 1
    }
    val cursorCol = remember(textFieldValue.text, textFieldValue.selection.start) {
        val pos = textFieldValue.selection.start.coerceIn(0, textFieldValue.text.length)
        val lastNewline = textFieldValue.text.lastIndexOf('\n', startIndex = (pos - 1).coerceAtLeast(0))
        if (lastNewline < 0) pos + 1 else pos - lastNewline
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.card)
            .border(1.dp, hairline, RoundedCornerShape(18.dp))
    ) {
        // Scrollable editor tabs
        if (openTabs.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(gutterBg)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                openTabs.forEach { tabPath ->
                    val isSelected = tabPath == activeFilePath
                    val fileName = tabPath.substringAfterLast('/')
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) colors.card else Color.Transparent)
                            .border(
                                1.dp,
                                if (isSelected) hairline else Color.Transparent,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectTab(tabPath) }
                            .padding(start = 12.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isSelected && dirty) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(GoogleBlue)
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = fileName,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) colors.ink else colors.mute,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable { onCloseTab(tabPath) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close $fileName",
                                tint = colors.mute,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = hairline)
        }

        // Minimal editor action toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = activeFilePath.ifBlank { "No file open" },
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = colors.mute,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            )
            IconButton(
                onClick = onUndo,
                enabled = canUndo,
                modifier = Modifier.testTag("editor_undo_button")
            ) {
                Icon(
                    Icons.Outlined.Undo,
                    contentDescription = "Undo",
                    tint = if (canUndo) colors.ink else colors.mute.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onRedo,
                enabled = canRedo,
                modifier = Modifier.testTag("editor_redo_button")
            ) {
                Icon(
                    Icons.Rounded.Redo,
                    contentDescription = "Redo",
                    tint = if (canRedo) colors.ink else colors.mute.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = {
                    val pos = textFieldValue.selection.start.coerceIn(0, textFieldValue.text.length)
                    val end = textFieldValue.selection.end.coerceIn(pos, textFieldValue.text.length)
                    val updated = textFieldValue.text.replaceRange(pos, end, "    ")
                    onValueChange(TextFieldValue(updated, TextRange(pos + 4)))
                },
                modifier = Modifier.testTag("editor_indent_button")
            ) {
                Icon(
                    Icons.Rounded.KeyboardTab,
                    contentDescription = "Insert 4 spaces",
                    tint = colors.ink,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onFormat,
                modifier = Modifier.testTag("editor_format_button")
            ) {
                Icon(
                    Icons.Rounded.FormatAlignLeft,
                    contentDescription = "Format code",
                    tint = colors.ink,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = {
                    showFindBar = !showFindBar
                    replaceHint = null
                },
                modifier = Modifier.testTag("editor_find_toggle")
            ) {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = "Find and replace",
                    tint = if (showFindBar) GoogleBlue else colors.ink,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onCopy,
                modifier = Modifier.testTag("editor_copy_button")
            ) {
                Icon(
                    Icons.Outlined.ContentCopy,
                    contentDescription = "Copy file",
                    tint = colors.ink,
                    modifier = Modifier.size(17.dp)
                )
            }
            IconButton(
                onClick = onSave,
                enabled = activeFilePath.isNotBlank(),
                modifier = Modifier.testTag("editor_save_button")
            ) {
                Icon(
                    Icons.Outlined.Save,
                    contentDescription = "Save file",
                    tint = if (dirty) GoogleGreen else colors.ink,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Expandable Find & Replace strip
        AnimatedVisibility(visible = showFindBar) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(gutterBg)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = findQuery,
                        onValueChange = {
                            findQuery = it
                            replaceHint = null
                        },
                        placeholder = { Text("Find", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_find_input")
                    )
                    OutlinedTextField(
                        value = replaceQuery,
                        onValueChange = { replaceQuery = it },
                        placeholder = { Text("Replace", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_replace_input")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = replaceHint ?: if (findQuery.isBlank()) "Type to search" else "$matchCount match${if (matchCount == 1) "" else "es"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mute
                    )
                    TextButton(
                        onClick = {
                            if (findQuery.isNotBlank()) {
                                val count = onReplaceAll(findQuery, replaceQuery)
                                replaceHint = "Replaced $count occurrence${if (count == 1) "" else "s"}"
                            }
                        },
                        enabled = findQuery.isNotBlank(),
                        modifier = Modifier.testTag("editor_replace_all_button")
                    ) {
                        Icon(Icons.Rounded.FindReplace, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Replace All")
                    }
                }
            }
        }

        HorizontalDivider(color = hairline)

        // Live syntax-highlighted code surface with synchronized line-number gutter
        val verticalScroll = rememberScrollState()
        val horizontalScroll = rememberScrollState()
        val lineHeight = 19.sp

        if (activeFilePath.isBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(codeSurfaceBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Select a file from the Explorer to edit.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mute
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 280.dp, max = 460.dp)
                    .background(codeSurfaceBg)
                    .verticalScroll(verticalScroll)
            ) {
                // Line number gutter
                Column(
                    modifier = Modifier
                        .widthIn(min = 38.dp)
                        .background(gutterBg)
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    for (lineNum in 1..lineCount) {
                        Text(
                            text = lineNum.toString(),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = lineHeight,
                            textAlign = TextAlign.End,
                            color = if (lineNum == cursorLine) colors.ink else colors.mute.copy(alpha = 0.55f),
                            fontWeight = if (lineNum == cursorLine) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .heightIn(min = 280.dp)
                        .background(hairline)
                )
                // Editable syntax-highlighted text buffer
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(horizontalScroll)
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    BasicTextField(
                        value = textFieldValue,
                        onValueChange = onValueChange,
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = lineHeight,
                            color = colors.ink
                        ),
                        cursorBrush = SolidColor(GoogleBlue),
                        visualTransformation = highlightTransformation,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(min = 300.dp)
                            .testTag("workshop_code_editor_input")
                    )
                }
            }
        }

        // Minimal IDE status footer
        HorizontalDivider(color = hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(gutterBg)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (dirty) "Unsaved changes" else "Saved",
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (dirty) GoogleBlue else GoogleGreen
                )
                Text(
                    text = "Ln $cursorLine, Col $cursorCol",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = colors.mute
                )
            }
            Text(
                text = "${extension.uppercase()} · UTF-8 · $lineCount lines",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = colors.mute
            )
        }
    }
}
