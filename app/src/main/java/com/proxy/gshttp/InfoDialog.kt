package com.proxy.gshttp

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun InfoScreen(
    isDark: Boolean,
    isMaterialYou: Boolean,
    version: String,
    cardBgColor: Color,
    textColorPrimary: Color,
    monochromeAccent: Color,
    uriHandler: UriHandler
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val sidePadding = if (LocalConfiguration.current.screenWidthDp < 380) 14.dp else 16.dp

    val isRussian = remember(context) {
        val lang = context.resources.configuration.locales[0].language
        lang.equals("ru", ignoreCase = true)
    }
    val privacyUrl = if (isRussian) BuildConfig.URL_PRIVACY_RU else BuildConfig.URL_PRIVACY_EN

    val dynamicVersion = remember(context) {
        try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            pInfo.versionName ?: version
        } catch (_: Exception) {
            version
        }
    }

    val collapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / 320f).coerceIn(0f, 1f)
            }
        }
    }

    val topHeaderBg = if (isDark) Color.White else Color(0xFF0E0E10)
    val topTitleColor = if (isDark) Color(0xFF111111) else Color.White
    val topSubtitleColor = if (isDark) Color(0xFF5E5E62) else Color(0xFFA0A0A5)

    val bottomAreaBg = if (isDark) Color(0xFF0A0A0A) else Color(0xFFFAFAFA)
    val infoCardBg = if (isMaterialYou) {
        MaterialTheme.colorScheme.surfaceContainer
    } else if (isDark) {
        Color(0xFF161618)
    } else {
        Color(0xFFEEEEEE)
    }
    val bottomTextPrimary = if (isDark) Color.White else Color(0xFF141416)
    val bottomTextSecondary = if (isDark) Color(0xFF9E9EA4) else Color(0xFF5A5A60)

    val cardShape = if (isMaterialYou) RoundedCornerShape(26.dp) else RoundedCornerShape(22.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bottomAreaBg)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 140.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(topHeaderBg)
                            .statusBarsPadding()
                            .padding(top = 32.dp, bottom = 56.dp, start = 24.dp, end = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier.graphicsLayer {
                                alpha = (1f - collapseFraction * 1.4f).coerceIn(0f, 1f)
                                translationY = collapseFraction * 40f
                            },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(if (isDark) Color(0xFFEAEAEA) else Color(0xFF222225)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_gs_ht),
                                    contentDescription = "GS HTTP",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "GS HTTP",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = topTitleColor
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "${stringResource(R.string.version)} $dynamicVersion",
                                fontSize = 15.sp,
                                color = topSubtitleColor
                            )
                        }
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .offset(y = (-28).dp)
                            .padding(horizontal = sidePadding),
                        shape = cardShape,
                        colors = CardDefaults.cardColors(containerColor = infoCardBg)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.about_app_title),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = bottomTextPrimary
                            )
                            Text(
                                text = stringResource(R.string.about_app_desc),
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = bottomTextSecondary
                            )
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .offset(y = (-16).dp)
                        .padding(horizontal = sidePadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InfoActionCard(
                        title = stringResource(R.string.source_code),
                        subtitle = stringResource(R.string.source_code_sub),
                        painterIcon = painterResource(id = R.drawable.ic_github),
                        cardBg = infoCardBg,
                        titleColor = bottomTextPrimary,
                        subtitleColor = bottomTextSecondary,
                        shape = cardShape,
                        onClick = { uriHandler.openUri(BuildConfig.URL_GITHUB) }
                    )

                    InfoActionCard(
                        title = stringResource(R.string.privacy_policy),
                        subtitle = stringResource(R.string.privacy_policy_sub),
                        vectorIcon = Icons.Outlined.Description,
                        cardBg = infoCardBg,
                        titleColor = bottomTextPrimary,
                        subtitleColor = bottomTextSecondary,
                        shape = cardShape,
                        onClick = { uriHandler.openUri(privacyUrl) }
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.info_more_section),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = bottomTextSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    InfoActionCard(
                        title = stringResource(R.string.developer_site),
                        subtitle = stringResource(R.string.developer_site_sub),
                        vectorIcon = Icons.Outlined.Language,
                        cardBg = infoCardBg,
                        titleColor = bottomTextPrimary,
                        subtitleColor = bottomTextSecondary,
                        shape = cardShape,
                        onClick = { uriHandler.openUri(BuildConfig.URL_SITE) }
                    )
                }
            }
        }
        if (collapseFraction > 0.01f) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = ((collapseFraction - 0.3f) / 0.7f).coerceIn(0f, 1f)
                    },
                color = topHeaderBg,
                shadowElevation = (4f * collapseFraction).dp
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
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.info),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = topTitleColor
                        )
                    }
                }
            }
        }
    }
}
@Composable
private fun InfoActionCard(
    title: String,
    subtitle: String,
    painterIcon: Painter? = null,
    vectorIcon: ImageVector? = null,
    cardBg: Color,
    titleColor: Color,
    subtitleColor: Color,
    shape: RoundedCornerShape,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = cardBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (painterIcon != null) {
                Icon(
                    painter = painterIcon,
                    contentDescription = title,
                    tint = titleColor,
                    modifier = Modifier.size(24.dp)
                )
            } else if (vectorIcon != null) {
                Icon(
                    imageVector = vectorIcon,
                    contentDescription = title,
                    tint = titleColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = subtitleColor
                )
            }
        }
    }
}