package com.proxy.gshttp

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSelectionScreen(
    isDark: Boolean,
    isMaterialYou: Boolean,
    cardBgColor: Color,
    textColorPrimary: Color,
    monochromeAccent: Color,
    containerColor: Color,
    currentLanguage: String,
    onLanguageSelected: (String) -> Unit,
    onBackClick: () -> Unit
) {
    val sidePadding = if (LocalConfiguration.current.screenWidthDp < 380) 14.dp else 20.dp
    val cardShape = if (isMaterialYou) RoundedCornerShape(24.dp) else RoundedCornerShape(16.dp)
    val rowShape = if (isMaterialYou) CircleShape else RoundedCornerShape(12.dp)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = containerColor,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.lang_title),
                        fontWeight = FontWeight.Bold,
                        color = textColorPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = textColorPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = containerColor)
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = sidePadding, vertical = 8.dp)
            ) {
                val languages = listOf("ru" to "Русский", "en" to "English")

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
                    colors = CardDefaults.cardColors(containerColor = cardBgColor)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        languages.forEach { (langCode, langName) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(rowShape)
                                    .clickable { onLanguageSelected(langCode) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                RadioButton(
                                    selected = currentLanguage == langCode,
                                    onClick = { onLanguageSelected(langCode) },
                                    colors = RadioButtonDefaults.colors(selectedColor = monochromeAccent)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = langName, color = textColorPrimary, fontSize = 15.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
