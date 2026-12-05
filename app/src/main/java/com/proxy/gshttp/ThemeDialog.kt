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
fun ThemeSelectionScreen(
    themeSetting: String,
    isDark: Boolean,
    isMaterialYou: Boolean,
    cardBgColor: Color,
    textColorPrimary: Color,
    monochromeAccent: Color,
    containerColor: Color,
    onThemeSelected: (String) -> Unit,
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
                        text = stringResource(R.string.theme_btn),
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
                val themes = listOf(
                    "system" to stringResource(R.string.theme_system),
                    "light" to stringResource(R.string.theme_light),
                    "dark" to stringResource(R.string.theme_dark)
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
                    colors = CardDefaults.cardColors(containerColor = cardBgColor)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        themes.forEach { (themeCode, themeName) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(rowShape)
                                    .clickable { onThemeSelected(themeCode) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                RadioButton(
                                    selected = themeSetting == themeCode,
                                    onClick = { onThemeSelected(themeCode) },
                                    colors = RadioButtonDefaults.colors(selectedColor = monochromeAccent)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = themeName, color = textColorPrimary, fontSize = 15.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}