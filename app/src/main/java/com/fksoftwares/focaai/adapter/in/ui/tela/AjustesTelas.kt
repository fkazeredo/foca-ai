package com.fksoftwares.focaai.adapter.`in`.ui.tela

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.preferencia.Preferencias.Tema

@Composable
fun AjustesTela(ambiente: Ambiente, navegador: Navegador) {
    val ajustes = ambiente.ajustes
    val preferencias = ajustes.preferencias().observar() ?: ajustes.atuais()
    PaginaInterna("Ajustes", navegador::voltar) {
        Secao("Aparência")
        Segmentos(
            listOf(Tema.SISTEMA to "Automático", Tema.CLARO to "Claro", Tema.ESCURO to "Escuro"),
            preferencias.tema(),
        ) { tema ->
            ajustes.mudar { it.comTema(tema) }
        }
        if (Build.VERSION.SDK_INT >= 31)
            Cartoes {
                Interruptor(
                    "Usar as cores do papel de parede",
                    null,
                    preferencias.coresDoAparelho(),
                ) { sim ->
                    ajustes.mudar { it.comCoresDoAparelho(sim) }
                }
            }
        Cartoes {
            Interruptor(
                "Modo Essencial",
                "A tela Hoje mostra só o que não pode esperar",
                preferencias.essencial(),
            ) { sim ->
                ajustes.mudar { it.comEssencial(sim) }
            }
        }
        Secao("Avisos")
        PermissoesDeAviso()
        Cartoes {
            Interruptor(
                "Mostrar o nome nos avisos",
                "Desligado, a notificação não diz do que se trata",
                preferencias.titulosNosAvisos(),
            ) { sim ->
                ajustes.mudar { it.comTitulosNosAvisos(sim) }
            }
        }
        Cartoes {
            Interruptor(
                "Dicas ao longo do dia",
                "Às 9h, 14h e 19h, sem som",
                preferencias.dicas(),
            ) { sim ->
                ajustes.mudar { it.comDicas(sim) }
            }
        }
        BotaoSuave("Testar um alarme", Modifier.fillMaxWidth()) { ajustes.testarAlarme() }
        Secao("Seus dados")
        Cartoes {
            Interruptor(
                "Proteger a tela",
                "Esconde o app na lista de recentes e bloqueia prints",
                preferencias.telaProtegida(),
            ) { sim ->
                ajustes.mudar { it.comTelaProtegida(sim) }
            }
        }
        Cartoes {
            Linha(
                "Cópia de segurança",
                detalhe = "Guardar ou restaurar com senha",
                aoTocar = { navegador.ir("copia") },
                fim = { Seta() },
            )
        }
        Secao("Ajuda")
        Cartoes {
            Linha("Ver o tour de novo", aoTocar = { navegador.ir("tour") }, fim = { Seta() })
        }
    }
}

@Composable
private fun Cartoes(conteudo: @Composable () -> Unit) =
    GrupoDeLinhas(listOf(Unit)) { conteudo() }

private class Pendencia(val titulo: String, val explicacao: String, val abrir: Intent)

/** Só mostra o que falta permitir. Com tudo certo, diz isso em uma linha. */
@Composable
private fun PermissoesDeAviso() {
    val contexto = LocalContext.current
    var visita by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        visita++
        onPauseOrDispose {}
    }
    val pendencias = remember(visita) { pendencias(contexto) }
    if (pendencias.isEmpty()) {
        Apoio("Tudo certo: os avisos e alarmes estão permitidos.")
        return
    }
    pendencias.forEach { pendencia ->
        Destaque {
            Text(pendencia.titulo, style = MaterialTheme.typography.titleMedium)
            Text(pendencia.explicacao, style = MaterialTheme.typography.bodyMedium)
            BotaoSuave("Permitir") { contexto.startActivity(pendencia.abrir) }
        }
    }
}

private fun pendencias(contexto: Context): List<Pendencia> {
    val notificacoes = contexto.getSystemService(NotificationManager::class.java)
    val alarmes = contexto.getSystemService(AlarmManager::class.java)
    val pacote = Uri.parse("package:${contexto.packageName}")
    return buildList {
        if (!notificacoes.areNotificationsEnabled())
            add(
                Pendencia(
                    "Notificações desligadas",
                    "Sem elas, nenhum aviso aparece.",
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, contexto.packageName),
                )
            )
        if (Build.VERSION.SDK_INT >= 31 && !alarmes.canScheduleExactAlarms())
            add(
                Pendencia(
                    "Horário exato desligado",
                    "Os avisos podem atrasar alguns minutos.",
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pacote),
                )
            )
        if (Build.VERSION.SDK_INT >= 34 && !notificacoes.canUseFullScreenIntent())
            add(
                Pendencia(
                    "Alarme em tela cheia desligado",
                    "Com o celular bloqueado, o alarme aparece só como notificação.",
                    Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pacote),
                )
            )
    }
}

@Composable
fun CopiaTela(ambiente: Ambiente, navegador: Navegador) {
    var senha by remember { mutableStateOf("") }
    val criar =
        rememberLauncherForActivityResult(CreateDocument("application/octet-stream")) {
            if (it != null) ambiente.ajustes.criarCopia(it.toString(), senha)
        }
    val restaurar =
        rememberLauncherForActivityResult(OpenDocument()) {
            if (it != null) ambiente.ajustes.restaurarCopia(it.toString(), senha)
        }
    PaginaInterna("Cópia de segurança", navegador::voltar) {
        Apoio("Anote a senha em outro lugar. Sem ela, ninguém consegue abrir a cópia.")
        TextField(
            senha,
            { senha = it },
            Modifier.fillMaxWidth(),
            label = { Text("Senha com pelo menos 10 caracteres") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )
        val pronta = senha.length >= 10
        BotaoPrincipal("Criar cópia", Modifier.fillMaxWidth(), ativo = pronta) {
            criar.launch("foca_ai_copia.foca")
        }
        Secao("Restaurar")
        Apoio("Os dados atuais são trocados pelos da cópia.")
        BotaoSuave("Escolher uma cópia", Modifier.fillMaxWidth()) {
            if (pronta) restaurar.launch(arrayOf("*/*"))
        }
    }
}
