package com.fksoftwares.focaai.adapter.`in`.ui.componente

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/** Na demonstração nada pede permissão nem abre outra tela do sistema. */
val LocalDemonstracao = staticCompositionLocalOf { false }

/** Pede para notificar só quando a pessoa acabou de criar algo que avisa. */
@Composable
fun pedidoDeNotificacao(): () -> Unit {
    if (Build.VERSION.SDK_INT < 33 || LocalDemonstracao.current) return {}
    val contexto = LocalContext.current
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    return {
        val permitido =
            contexto.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        if (!permitido) pedir.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
