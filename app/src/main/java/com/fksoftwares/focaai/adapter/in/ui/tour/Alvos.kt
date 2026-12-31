package com.fksoftwares.focaai.adapter.`in`.ui.tour

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned

/** Onde estão, na tela, as peças que o tour aponta. Fora do tour é nulo e não custa nada. */
val LocalAlvos = compositionLocalOf<SnapshotStateMap<String, Rect>?> { null }

fun Modifier.alvo(nome: String): Modifier = composed {
    val alvos = LocalAlvos.current ?: return@composed Modifier
    Modifier.onGloballyPositioned { alvos[nome] = it.boundsInRoot() }
}
