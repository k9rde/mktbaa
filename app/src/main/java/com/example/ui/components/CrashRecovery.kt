package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.MainActivity
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

object CrashRecoveryHandler {
    private const val PREF_NAME = "mktbaa_crash_recovery"
    private const val KEY_LAST_CRASH = "last_crash_summary"

    @Volatile
    private var installed: Boolean = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                Log.e("CrashRecovery", "Uncaught exception on ${thread.name}", throwable)
                appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_LAST_CRASH, throwable.localizedMessage ?: throwable.javaClass.simpleName)
                    .commit()
            } catch (_: Exception) {
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun consumeLastCrash(context: Context): String? {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val msg = prefs.getString(KEY_LAST_CRASH, null)
        if (msg != null) {
            prefs.edit().remove(KEY_LAST_CRASH).apply()
        }
        return msg
    }

    fun restartApp(context: Context) {
        try {
            val intent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }
}

@Composable
fun CrashRecoveryScreen(
    errorSummary: String,
    onRestart: () -> Unit,
    onDismiss: () -> Unit
) {
    DarkLiquidGlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = DangerCoral
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = DangerCoral,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "تم استعادة التطبيق بأمان",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "حدث خطأ غير متوقع في الجلسة السابقة: $errorSummary",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    CyanGlowButton(
                        text = "إعادة تشغيل التطبيق",
                        icon = Icons.Rounded.Refresh,
                        onClick = onRestart,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "crash_restart_button"
                    )
                    Spacer(Modifier.height(10.dp))
                    GlassPillChip(
                        text = "المتابعة الآن",
                        selected = false,
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
