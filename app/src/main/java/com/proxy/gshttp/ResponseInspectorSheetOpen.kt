package com.proxy.gshttp

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResponseInspectorSheet(
    version: String,
    sheetState: SheetState,
    isDark: Boolean,
    isMaterialYou: Boolean,
    bgColor: Color,
    textColorPrimary: Color,
    textColorSecondary: Color,
    lineColor: Color,
    monochromeAccent: Color,
    monochromeOnAccent: Color,
    lastValidUrl: String,
    responseBodyText: String,
    responseHeadersText: String,
    responseCookiesText: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var activeSearchTab by remember { mutableStateOf("Body") }
    var searchQuery by remember { mutableStateOf("") }
    var isCopied by remember { mutableStateOf(false) }
    var isPrettyJson by remember(responseBodyText) { mutableStateOf(false) }

    val buttonShape = if (isMaterialYou) CircleShape else RoundedCornerShape(12.dp)
    val containerShape = if (isMaterialYou) RoundedCornerShape(24.dp) else RoundedCornerShape(16.dp)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = bgColor,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.inspector_title),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = textColorPrimary
            )
            if (lastValidUrl.isNotEmpty()) {
                Text(
                    text = lastValidUrl,
                    fontSize = 12.sp,
                    color = textColorSecondary,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            val isBrowserEnabled = lastValidUrl.isNotBlank()
            Button(
                onClick = {
                    if (isBrowserEnabled) {
                        try {
                            val browserIntent = Intent(Intent.ACTION_VIEW, lastValidUrl.toUri())
                            context.startActivity(browserIntent)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                },
                enabled = isBrowserEnabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = monochromeAccent,
                    contentColor = monochromeOnAccent
                ),
                shape = buttonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text(
                    text = stringResource(R.string.btn_open_browser_emoji),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Вкладки Body / Headers / Cookies
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isMaterialYou) MaterialTheme.colorScheme.surface else lineColor.copy(alpha = 0.25f),
                        if (isMaterialYou) CircleShape else RoundedCornerShape(10.dp)
                    )
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf("Body", "Headers", "Cookies").forEach { tab ->
                    val isSelected = activeSearchTab == tab
                    TextButton(
                        onClick = { activeSearchTab = tab },
                        shape = if (isMaterialYou) CircleShape else RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                when {
                                    isSelected && isMaterialYou -> MaterialTheme.colorScheme.secondaryContainer
                                    isSelected -> monochromeAccent
                                    else -> Color.Transparent
                                },
                                if (isMaterialYou) CircleShape else RoundedCornerShape(8.dp)
                            ),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = when {
                                isSelected && isMaterialYou -> MaterialTheme.colorScheme.onSecondaryContainer
                                isSelected -> monochromeOnAccent
                                else -> textColorSecondary
                            }
                        )
                    ) {
                        Text(
                            text = tab,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.search_log_placeholder), fontSize = 13.sp) },
                modifier = Modifier.fillMaxWidth(),
                shape = if (isMaterialYou) CircleShape else RoundedCornerShape(12.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = monochromeAccent,
                    unfocusedBorderColor = lineColor,
                    focusedTextColor = textColorPrimary,
                    unfocusedTextColor = textColorPrimary
                )
            )

            val currentTextData = when (activeSearchTab) {
                "Body" -> if (isPrettyJson) formatJsonPretty(responseBodyText) else responseBodyText
                "Headers" -> responseHeadersText
                "Cookies" -> responseCookiesText
                else -> ""
            }

            val filteredText: String = if (searchQuery.isEmpty()) {
                currentTextData
            } else {
                try {
                    if (currentTextData.length > 500_000) {
                        "ERROR_TOO_BIG"
                    } else {
                        currentTextData.lines()
                            .filter { it.contains(searchQuery, ignoreCase = true) }
                            .joinToString("\n")
                    }
                } catch (_: Exception) {
                    "ERROR_SEARCH_FAILED"
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Кнопки "Форматировать JSON" и "Скопировать" (как на ПК)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (activeSearchTab == "Body" &&
                    (responseBodyText.trim().startsWith("{") || responseBodyText.trim().startsWith("["))
                ) {
                    OutlinedButton(
                        onClick = { isPrettyJson = !isPrettyJson },
                        shape = buttonShape,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DataObject,
                            contentDescription = stringResource(R.string.btn_format_json),
                            tint = monochromeAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_format_json),
                            fontSize = 12.sp,
                            color = monochromeAccent,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                OutlinedButton(
                    onClick = {

                        if (filteredText.isNotEmpty() &&
                            filteredText != "ERROR_TOO_BIG" &&
                            filteredText != "ERROR_SEARCH_FAILED"
                        ) {
                            clipboardManager.setText(AnnotatedString(filteredText))
                            isCopied = true
                            scope.launch {
                                delay(2000)
                                isCopied = false
                            }
                        }
                    },
                    shape = buttonShape
                ) {
                    Icon(
                        imageVector = if (isCopied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                        contentDescription = stringResource(R.string.btn_copy),
                        tint = monochromeAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isCopied) stringResource(R.string.btn_copied) else stringResource(R.string.btn_copy),
                        fontSize = 12.sp,
                        color = monochromeAccent,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(
                        if (isDark) Color(0xFF121215) else Color(0xFFF4F4F6),
                        containerShape
                    )
                    .border(1.dp, lineColor, containerShape)
                    .padding(14.dp)
            ) {
                SelectionContainer {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        item {
                            val displayText = when {
                                filteredText == "ERROR_TOO_BIG" -> stringResource(R.string.search_too_big)
                                filteredText == "ERROR_SEARCH_FAILED" -> stringResource(R.string.search_error)
                                filteredText.trim().isEmpty() -> when {
                                    searchQuery.isNotEmpty() -> stringResource(R.string.not_found)
                                    activeSearchTab == "Cookies" -> stringResource(R.string.cookies_empty)
                                    activeSearchTab == "Body" -> stringResource(R.string.body_empty)
                                    else -> stringResource(R.string.no_data)
                                }
                                else -> filteredText
                            }
                            Text(
                                text = displayText,
                                color = textColorPrimary,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
private fun formatJsonPretty(raw: String): String {
    val trimmed = raw.trim()
    if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) return raw
    val sb = StringBuilder()
    var indent = 0
    var inQuotes = false
    var escape = false

    for (ch in trimmed) {
        if (escape) {
            sb.append(ch)
            escape = false
            continue
        }
        if (ch == '\\' && inQuotes) {
            sb.append(ch)
            escape = true
            continue
        }
        if (ch == '"') {
            inQuotes = !inQuotes
            sb.append(ch)
            continue
        }
        if (!inQuotes) {
            when (ch) {
                '{', '[' -> {
                    sb.append(ch).append('\n')
                    indent += 2
                    sb.append(" ".repeat(indent))
                }
                '}', ']' -> {
                    sb.append('\n')
                    indent = (indent - 2).coerceAtLeast(0)
                    sb.append(" ".repeat(indent)).append(ch)
                }
                ',' -> sb.append(ch).append('\n').append(" ".repeat(indent))
                ':' -> sb.append(": ")
                else -> if (!ch.isWhitespace()) sb.append(ch)
            }
        } else {
            sb.append(ch)
        }
    }
    return sb.toString()
}
