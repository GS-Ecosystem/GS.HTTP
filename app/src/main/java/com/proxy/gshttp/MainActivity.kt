package com.proxy.gshttp

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val savedLang = prefs.getString("app_lang", "ru") ?: "ru"

        val locale = Locale(savedLang)
        Locale.setDefault(locale)
        val config = resources.configuration
        config.setLocale(locale)
        @Suppress("DEPRECATION")
        resources.updateConfiguration(config, resources.displayMetrics)

        setContent {
            var appThemeSetting by remember {
                mutableStateOf(prefs.getString("theme_setting", "system") ?: "system")
            }
            var isMaterialYou by remember {
                mutableStateOf(prefs.getBoolean("material_you", false))
            }

            val isDarkTheme = when (appThemeSetting) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            val targetScheme = if (isMaterialYou) {
                if (isDarkTheme) {
                    darkColorScheme(
                        primary = Color(0xFFE6E6E6),
                        onPrimary = Color(0xFF141414),
                        secondary = Color(0xFFB3B3B3),
                        secondaryContainer = Color(0xFF2B2B2E),
                        onSecondaryContainer = Color(0xFFF2F2F2),
                        background = Color(0xFF0E0E10),
                        surface = Color(0xFF121214),
                        surfaceContainer = Color(0xFF1C1C1F)
                    )
                } else {
                    lightColorScheme(
                        primary = Color(0xFF1C1C1F),
                        onPrimary = Color.White,
                        secondary = Color(0xFF525257),
                        secondaryContainer = Color(0xFFE2E2E6),
                        onSecondaryContainer = Color(0xFF141416),
                        background = Color(0xFFF6F6F8),
                        surface = Color(0xFFF6F6F8),
                        surfaceContainer = Color(0xFFEBEBEF)
                    )
                }
            } else {
                if (isDarkTheme) darkColorScheme() else lightColorScheme()
            }

            val colorAnimSpec = spring<Color>(stiffness = Spring.StiffnessMediumLow)
            val animatedScheme = targetScheme.copy(
                primary = animateColorAsState(targetScheme.primary, colorAnimSpec, label = "primary").value,
                onPrimary = animateColorAsState(targetScheme.onPrimary, colorAnimSpec, label = "onPrimary").value,
                secondaryContainer = animateColorAsState(targetScheme.secondaryContainer, colorAnimSpec, label = "secCont").value,
                onSecondaryContainer = animateColorAsState(targetScheme.onSecondaryContainer, colorAnimSpec, label = "onSecCont").value,
                background = animateColorAsState(targetScheme.background, colorAnimSpec, label = "bg").value,
                surface = animateColorAsState(targetScheme.surface, colorAnimSpec, label = "surface").value,
                surfaceContainer = animateColorAsState(targetScheme.surfaceContainer, colorAnimSpec, label = "surfCont").value
            )

            MaterialTheme(colorScheme = animatedScheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainAppScreen(
                        themeSetting = appThemeSetting,
                        onThemeChange = {
                            appThemeSetting = it
                            prefs.edit { putString("theme_setting", it) }
                        },
                        isMaterialYou = isMaterialYou,
                        onMaterialYouChange = {
                            isMaterialYou = it
                            prefs.edit { putBoolean("material_you", it) }
                        }
                    )
                }
            }
        }
    }
}

fun trackEvent(context: Context, scope: CoroutineScope, eventName: String) {
    scope.launch(Dispatchers.IO) {
        val sharedPref = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        var lvid = sharedPref.getString("user_lvid", null)

        if (lvid == null) {
            lvid = UUID.randomUUID().toString()
            sharedPref.edit { putString("user_lvid", lvid) }
        }

        val url = "https://my.com"
        val client = OkHttpClient.Builder().connectTimeout(5, TimeUnit.SECONDS).build()

        val jsonArray = JSONArray().apply {
            put(JSONObject().apply {
                put("idApp", "gs_http_android")
                put("customEventName", eventName)
                put("lvid", lvid)
                put("ts", System.currentTimeMillis() / 1000)
            })
        }

        val rootJson = JSONObject().apply { put("obj", jsonArray) }
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val body = rootJson.toString().toRequestBody(mediaType)

        val request = Request.Builder().url(url).post(body).build()
        try {
            client.newCall(request).execute().close()
        } catch (_: Exception) {
        }
    }
}
