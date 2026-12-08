// SPDX-License-Identifier: Apache-2.0
package com.fersaiyan.cyanbridge.update

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.text.format.Formatter
import android.util.Log
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.fersaiyan.cyanbridge.ui.appearance.AppearancePreferences
import com.fersaiyan.cyanbridge.ui.appearance.rememberAppearanceSettings
import com.fersaiyan.cyanbridge.ui.theme.CyanBridgeTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Checks for a new Joaninha release when the app opens or comes back to the front, and offers it
 * in a dialog: changelog, then download with progress, then the system installer.
 * The family member doing the setup sees this, so the text is Portuguese.
 */
object SelfUpdateController {
    private const val TAG = "SelfUpdate"
    private var dialogShowing = false
    /** The versionCode dismissed with "Depois" in this process, so it isn't offered again until restart. */
    private var dismissedVersionCode = -1

    fun checkOnLaunch(activity: ComponentActivity, force: Boolean = false) {
        if (!UpdateChecker.isSupported() || dialogShowing) return
        // Never over her simple home: the family updates from the Família area (checkFromFamily).
        if (!force && com.fersaiyan.cyanbridge.simple.SimpleModeGate.hidesFamilyScreens(activity)) return
        activity.lifecycleScope.launch {
            when (val result = UpdateChecker.check(activity, force)) {
                is UpdateCheckResult.UpdateAvailable -> {
                    if (force || result.info.versionCode != dismissedVersionCode) show(activity, result.info)
                }
                is UpdateCheckResult.Failed -> Log.w(TAG, "Update check failed: ${result.reason}")
                else -> Unit
            }
        }
    }

    /** "Atualizar a Joaninha" in the Família area: always checks now and always answers. */
    fun checkFromFamily(activity: ComponentActivity, answer: (String) -> Unit) {
        if (!UpdateChecker.isSupported()) return answer(FamilyTexts.NOT_UPDATABLE)
        activity.lifecycleScope.launch {
            when (val result = UpdateChecker.check(activity, force = true)) {
                is UpdateCheckResult.UpdateAvailable -> show(activity, result.info)
                UpdateCheckResult.UpToDate -> answer(FamilyTexts.UP_TO_DATE)
                UpdateCheckResult.Skipped -> answer(FamilyTexts.NOT_UPDATABLE)
                is UpdateCheckResult.Failed -> {
                    Log.w(TAG, "Update check failed: ${result.reason}")
                    answer(FamilyTexts.CHECK_FAILED)
                }
            }
        }
    }

    private object FamilyTexts {
        const val UP_TO_DATE = "A Joaninha já está na versão mais nova."
        const val CHECK_FAILED = "Não consegui procurar agora. Confira a internet e tente de novo."
        const val NOT_UPDATABLE = "Esta versão não se atualiza sozinha."
    }

    fun show(activity: Activity, info: UpdateInfo) {
        if (activity.isFinishing || activity.isDestroyed || dialogShowing) return
        val dialog = ComponentDialog(activity)
        dialogShowing = true
        dialog.setOnDismissListener { dialogShowing = false }
        dialog.setContentView(
            ComposeView(activity).apply {
                setContent {
                    val appearance by rememberAppearanceSettings(AppearancePreferences(activity))
                    CyanBridgeTheme(appearance) {
                        UpdateCard(
                            info = info,
                            onLater = {
                                dismissedVersionCode = info.versionCode
                                dialog.dismiss()
                            },
                            onDone = { dialog.dismiss() },
                        )
                    }
                }
            },
        )
        dialog.setCanceledOnTouchOutside(false)
        dialog.show()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }
}

@Composable
private fun UpdateCard(info: UpdateInfo, onLater: () -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var job by remember { mutableStateOf<Job?>(null) }
    val downloading = job != null
    var progress by remember { mutableFloatStateOf(0f) }
    var error by remember { mutableStateOf<String?>(null) }
    val size = remember(info.apkSize) {
        if (info.apkSize > 0) Formatter.formatShortFileSize(context, info.apkSize) else null
    }

    Card(modifier = Modifier.padding(24.dp).fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Nova versão · ${info.versionName}", style = MaterialTheme.typography.titleLarge)
            if (downloading) {
                Text("Baixando… ${(progress * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            } else {
                Text(
                    info.changelog,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                )
            }
            error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (downloading) {
                    TextButton(onClick = { job?.cancel(); job = null }) { Text("Cancelar") }
                } else {
                    TextButton(onClick = onLater) { Text("Depois") }
                    Button(onClick = {
                        if (!ApkInstaller.canInstall(context)) {
                            error = "Permita instalar apps a partir deste app e toque em Atualizar de novo."
                            context.startActivity(ApkInstaller.installPermissionIntent(context))
                            return@Button
                        }
                        error = null
                        progress = 0f
                        job = scope.launch {
                            try {
                                when (val result = UpdateChecker.download(context, info) { progress = it }) {
                                    is DownloadResult.Ready -> {
                                        ApkInstaller.install(context, result.file)
                                        onDone()
                                    }
                                    DownloadResult.Failed -> error = "O download falhou. Tente de novo."
                                    DownloadResult.ChecksumMismatch -> error =
                                        "O arquivo baixado não confere com a versão publicada, então não foi instalado."
                                    DownloadResult.WrongSignature -> error =
                                        "O arquivo baixado não tem a assinatura deste app, então não foi instalado."
                                }
                            } finally {
                                job = null
                            }
                        }
                    }) { Text(if (size != null) "Atualizar · $size" else "Atualizar") }
                }
            }
        }
    }
}
