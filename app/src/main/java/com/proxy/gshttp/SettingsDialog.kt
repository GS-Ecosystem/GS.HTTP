package com.proxy.gshttp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(
    isDark: Boolean,
    isMaterialYou: Boolean,
    onMaterialYouChange: (Boolean) -> Unit,
    cardBgColor: Color,
    textColorPrimary: Color,
    monochromeAccent: Color,
    monochromeSecondary: Color,
    followRedirectsSetting: Boolean,
    onFollowRedirectsChange: (Boolean) -> Unit,
    requestTimeoutSetting: Int,
    onRequestTimeoutChange: (Int) -> Unit,
    verifySslSetting: Boolean,
    onVerifySslChange: (Boolean) -> Unit,
    ignoreSslErrorsSetting: Boolean,
    onIgnoreSslChange: (Boolean) -> Unit,
    customUserAgentSetting: String,
    defaultUserAgent: String,
    onUserAgentChange: (String) -> Unit,
    onOpenThemeScreen: () -> Unit,
    onOpenLanguageScreen: () -> Unit,
    onClearData: () -> Unit
) {
    val scrollState = rememberScrollState()

    val screenBg = if (isMaterialYou) MaterialTheme.colorScheme.background else if (isDark) Color(0xFF0A0A0A) else Color(0xFFFAFAFA)
    val effectiveOnAccent = if (isMaterialYou) MaterialTheme.colorScheme.onPrimary else if (isDark) Color.Black else Color.White
    val cardShape = if (isMaterialYou) RoundedCornerShape(24.dp) else RoundedCornerShape(16.dp)
    val buttonShape = if (isMaterialYou) CircleShape else RoundedCornerShape(12.dp)
    val fieldShape = if (isMaterialYou) RoundedCornerShape(18.dp) else RoundedCornerShape(12.dp)

    val actionButtonBg = if (isMaterialYou) {
        MaterialTheme.colorScheme.secondaryContainer
    } else if (isDark) {
        Color(0xFF2C2C2C)
    } else {
        Color(0xFFD6D6D6)
    }
    val actionButtonContent = if (isMaterialYou) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        textColorPrimary
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg),
        contentAlignment = Alignment.TopCenter
    ) {
        // Прокручиваемый список с ограничением ширины для планшетов
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(scrollState)
                .statusBarsPadding()
                .padding(top = 64.dp, start = 20.dp, end = 20.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Карточка 1: Сеть и подключение
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = cardBgColor)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.network_section),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isMaterialYou) monochromeAccent else monochromeSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(text = stringResource(R.string.auto_redirect), color = textColorPrimary, fontSize = 15.sp)
                            Text(text = stringResource(R.string.auto_redirect_sub), color = Color.Gray, fontSize = 12.sp)
                        }
                        Switch(
                            checked = followRedirectsSetting,
                            onCheckedChange = onFollowRedirectsChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = effectiveOnAccent,
                                checkedTrackColor = monochromeAccent
                            )
                        )
                    }

                    Text(
                        text = "${stringResource(R.string.timeout_label)}: ${requestTimeoutSetting}с",
                        color = textColorPrimary,
                        fontSize = 15.sp
                    )
                    Slider(
                        value = requestTimeoutSetting.toFloat(),
                        onValueChange = { onRequestTimeoutChange(it.toInt()) },
                        valueRange = 2f..30f,
                        steps = 27,
                        colors = SliderDefaults.colors(
                            thumbColor = monochromeAccent,
                            activeTrackColor = monochromeAccent
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = stringResource(R.string.user_agent), color = textColorPrimary, fontSize = 15.sp)
                        TextButton(
                            onClick = { onUserAgentChange(defaultUserAgent) },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(text = stringResource(R.string.default_user), fontSize = 12.sp, color = monochromeAccent)
                        }
                    }
                    OutlinedTextField(
                        value = customUserAgentSetting,
                        onValueChange = onUserAgentChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = fieldShape,
                        textStyle = TextStyle(fontSize = 14.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = monochromeAccent,
                            unfocusedBorderColor = monochromeSecondary.copy(alpha = 0.5f),
                            focusedTextColor = textColorPrimary,
                            unfocusedTextColor = textColorPrimary
                        )
                    )
                }
            }

            // Карточка 2: Безопасность и SSL
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = cardBgColor)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.ssl_section),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isMaterialYou) monochromeAccent else monochromeSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(text = stringResource(R.string.verify_ssl), color = textColorPrimary, fontSize = 15.sp)
                            Text(text = stringResource(R.string.verify_ssl_sub), color = Color.Gray, fontSize = 12.sp)
                        }
                        Switch(
                            checked = verifySslSetting,
                            onCheckedChange = onVerifySslChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = effectiveOnAccent,
                                checkedTrackColor = monochromeAccent
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(text = stringResource(R.string.ignore_ssl), color = textColorPrimary, fontSize = 15.sp)
                            Text(text = stringResource(R.string.ignore_ssl_sub), color = Color.Gray, fontSize = 12.sp)
                        }
                        Switch(
                            checked = ignoreSslErrorsSetting,
                            onCheckedChange = onIgnoreSslChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = effectiveOnAccent,
                                checkedTrackColor = monochromeAccent
                            )
                        )
                    }
                }
            }

// Карточка 3: Оформление и язык (Тема, Язык и Очистить друг под другом в едином стиле)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = cardBgColor)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.appearance_section),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isMaterialYou) monochromeAccent else monochromeSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(text = stringResource(R.string.material_you_title), color = textColorPrimary, fontSize = 15.sp)
                            Text(text = stringResource(R.string.material_you_desc), color = Color.Gray, fontSize = 12.sp)
                        }
                        Switch(
                            checked = isMaterialYou,
                            onCheckedChange = onMaterialYouChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = effectiveOnAccent,
                                checkedTrackColor = monochromeAccent
                            )
                        )
                    }
// 1. Кнопка: Тема оформления
                    Button(
                        onClick = onOpenThemeScreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = actionButtonBg,
                            contentColor = actionButtonContent
                        ),
                        shape = buttonShape
                    ) {
                        Text(
                            text = stringResource(R.string.theme_btn),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
// 2. Кнопка: Язык
                    Button(
                        onClick = onOpenLanguageScreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = actionButtonBg,
                            contentColor = actionButtonContent
                        ),
                        shape = buttonShape
                    ) {
                        Text(
                            text = stringResource(R.string.lang_btn),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
// 3. Кнопка: Очистить историю и ввод
                    Button(
                        onClick = onClearData,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = actionButtonBg,
                            contentColor = actionButtonContent
                        ),
                        shape = buttonShape
                    ) {
                        Text(
                            text = stringResource(R.string.clear_history),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
// Закреплённый заголовок на фоне экрана (с поддержкой ширины планшета)
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(),
            color = screenBg
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = textColorPrimary
                    )
                }
            }
        }
    }
}