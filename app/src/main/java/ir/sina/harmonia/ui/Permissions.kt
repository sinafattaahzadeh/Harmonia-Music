package ir.sina.harmonia.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import ir.sina.harmonia.designsystem.component.Glyph
import ir.sina.harmonia.designsystem.component.HarmoniaIcon
import ir.sina.harmonia.designsystem.component.LocalFloatingInset
import ir.sina.harmonia.designsystem.component.brandBrush
import ir.sina.harmonia.designsystem.component.entrance
import ir.sina.harmonia.designsystem.component.softSurface

internal fun Context.isGranted(permission: String): Boolean =
    checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

internal fun audioPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

private class Entry(
    val glyph: Glyph,
    val title: String,
    val why: String,
    val permission: String?
)

/** Shows every permission Harmonia uses, why it is needed, and lets the person grant or review it. */
@Composable
fun PermissionsScreen(onChanged: () -> Unit = {}) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        tick++
        onPauseOrDispose { }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        tick++
        onChanged()
    }

    val entries = remember {
        buildList {
            add(Entry(Glyph.Note, "Music and audio", "Needed to find and play the songs stored on your device.", audioPermission()))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Entry(Glyph.Bell, "Notifications", "Shows playback controls in the notification shade and on the lock screen.", Manifest.permission.POST_NOTIFICATIONS))
            }
            add(Entry(Glyph.Mic, "Microphone", "Only used for the live sound visualizer. Harmonia never records or stores audio.", Manifest.permission.RECORD_AUDIO))
            add(Entry(Glyph.Globe, "Internet", "Used for Spotify. Granted automatically at install; no prompt is needed.", null))
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Privacy & permissions", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Harmonia asks only for what each feature needs, and only when it needs it.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        entries.forEachIndexed { index, entry ->
            val granted = remember(tick) { entry.permission == null || context.isGranted(entry.permission) }
            Row(
                Modifier
                    .fillMaxWidth()
                    .entrance(index)
                    .softSurface(RoundedCornerShape(22.dp), 2.dp)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HarmoniaIcon(entry.glyph, null, size = 28.dp, brush = brandBrush())
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(entry.title, style = MaterialTheme.typography.titleMedium)
                    Text(entry.why, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                AnimatedContent(
                    targetState = granted,
                    transitionSpec = { (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut()) },
                    label = "granted"
                ) { ok ->
                    if (ok) {
                        HarmoniaIcon(Glyph.Check, "Allowed", brush = brandBrush())
                    } else {
                        TextButton(onClick = {
                            val permission = entry.permission ?: return@TextButton
                            val activity = context as? android.app.Activity
                            val blocked = activity != null && !activity.shouldShowRequestPermissionRationale(permission) &&
                                tickWasAsked(context, permission)
                            if (blocked) context.openAppSettings() else {
                                markAsked(context, permission)
                                launcher.launch(permission)
                            }
                        }) { Text("Allow") }
                    }
                }
            }
        }
        TextButton(onClick = { context.openAppSettings() }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Open system settings")
        }
        Spacer(Modifier.size(LocalFloatingInset.current))
    }
}

private fun markAsked(context: Context, permission: String) {
    context.getSharedPreferences("permissions", Context.MODE_PRIVATE).edit().putBoolean(permission, true).apply()
}

private fun tickWasAsked(context: Context, permission: String): Boolean =
    context.getSharedPreferences("permissions", Context.MODE_PRIVATE).getBoolean(permission, false)

internal fun Context.openAppSettings() {
    startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}
