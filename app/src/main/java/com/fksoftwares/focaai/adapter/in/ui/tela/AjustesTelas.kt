package com.fksoftwares.focaai.adapter.`in`.ui.tela

import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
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
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.preferencia.Preferencias.Tema

@Composable
fun AjustesTela(ambiente: Ambiente, navegador: Navegador) {
    val ajustes = ambiente.ajustes
    val preferencias = ajustes.preferencias().observar() ?: ajustes.atuais()
    PaginaInterna(t(R.string.ajustes), navegador::voltar) {
        Secao(t(R.string.ajuda))
        GrupoDeLinhas(
            listOf(
                Triple(t(R.string.manual), t(R.string.como_cada_parte_funciona), "manual"),
                Triple(t(R.string.demonstracao), t(R.string.um_passeio_pelas_telas_no_seu), "tour"),
            )
        ) { (nome, explicacao, rota) ->
            Linha(
                nome,
                detalhe = explicacao,
                aoTocar = { navegador.ir(rota) },
                fim = { Seta() },
            )
        }
        Secao(t(R.string.aparencia))
        Segmentos(
            listOf(
                Tema.SISTEMA to t(R.string.automatico),
                Tema.CLARO to t(R.string.claro),
                Tema.ESCURO to t(R.string.escuro),
            ),
            preferencias.tema(),
        ) { tema ->
            ajustes.mudar { it.comTema(tema) }
        }
        Cartoes {
            Interruptor(
                t(R.string.usar_as_cores_do_papel_de),
                null,
                preferencias.coresDoAparelho(),
            ) { sim ->
                ajustes.mudar { it.comCoresDoAparelho(sim) }
            }
        }
        Cartoes {
            Interruptor(
                t(R.string.modo_essencial),
                t(R.string.a_tela_hoje_mostra_so_o),
                preferencias.essencial(),
            ) { sim ->
                ajustes.mudar { it.comEssencial(sim) }
            }
        }
        Secao(t(R.string.foco))
        EscolhaDeMetodo(
            null,
            preferencias.metodo(),
            rotulo = t(R.string.tecnica_padrao),
        ) { metodo ->
            if (metodo != null) ajustes.mudar { it.comMetodo(metodo) }
        }
        Apoio(t(R.string.vale_para_a_tarefa_que_nao))
        Secao(t(R.string.avisos))
        PermissoesDeAviso()
        SomDoAlarme(preferencias.som()) { som -> ajustes.mudar { it.comSom(som) } }
        Cartoes {
            Interruptor(
                t(R.string.mostrar_o_nome_nos_avisos),
                t(R.string.desligado_a_notificacao_nao_diz_do),
                preferencias.titulosNosAvisos(),
            ) { sim ->
                ajustes.mudar { it.comTitulosNosAvisos(sim) }
            }
        }
        Cartoes {
            Interruptor(
                t(R.string.dicas_ao_longo_do_dia),
                t(R.string.dicas_explicadas),
                preferencias.dicas(),
            ) { sim ->
                ajustes.mudar { it.comDicas(sim) }
            }
        }
        val teste = t(R.string.teste_de_aviso)
        BotaoSuave(t(R.string.testar_um_aviso), Modifier.fillMaxWidth()) {
            ajustes.testarAviso(teste)
        }
        Secao(t(R.string.seus_dados))
        Cartoes {
            Interruptor(
                t(R.string.proteger_a_tela),
                t(R.string.esconde_o_app_na_lista_de),
                preferencias.telaProtegida(),
            ) { sim ->
                ajustes.mudar { it.comTelaProtegida(sim) }
            }
        }
        Cartoes {
            Linha(
                t(R.string.backup),
                detalhe = t(R.string.salvar_ou_restaurar_com_senha),
                aoTocar = { navegador.ir("copia") },
                fim = { Seta() },
            )
        }
    }
}

@Composable
private fun Cartoes(conteudo: @Composable () -> Unit) =
    GrupoDeLinhas(listOf(Unit)) { conteudo() }

/** Abre o seletor de sons do aparelho, com os toques que a pessoa já tem. */
@Composable
private fun SomDoAlarme(som: String, aoEscolher: (String) -> Unit) {
    val contexto = LocalContext.current
    val padrao = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
    val escolhido = if (som.isEmpty()) padrao else Uri.parse(som)
    val titulo = t(R.string.som_do_alarme)
    val nome =
        remember(som) {
            runCatching { RingtoneManager.getRingtone(contexto, escolhido).getTitle(contexto) }
                .getOrNull()
        }
    val seletor =
        rememberLauncherForActivityResult(StartActivityForResult()) { resultado ->
            val uri =
                resultado.data?.getParcelableExtra(
                    RingtoneManager.EXTRA_RINGTONE_PICKED_URI,
                    Uri::class.java,
                )
            if (resultado.resultCode == Activity.RESULT_OK && uri != null)
                aoEscolher(if (uri == padrao) "" else uri.toString())
        }
    LinhaDeEscolha(
        Icons.Rounded.MusicNote,
        titulo,
        if (som.isEmpty()) t(R.string.padrao_do_celular) else nome ?: t(R.string.escolhido),
        aoLimpar = if (som.isEmpty()) null else ({ aoEscolher("") }),
    ) {
        seletor.launch(
            Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, titulo)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, padrao)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, escolhido)
        )
    }
}

private class Pendencia(
    @StringRes val titulo: Int,
    @StringRes val explicacao: Int,
    val abrir: Intent,
)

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
        Apoio(t(R.string.tudo_certo_os_avisos_e_alarmes))
        return
    }
    pendencias.forEach { pendencia ->
        Destaque {
            Text(t(pendencia.titulo), style = MaterialTheme.typography.titleMedium)
            Text(t(pendencia.explicacao), style = MaterialTheme.typography.bodyMedium)
            BotaoSuave(t(R.string.permitir)) { contexto.startActivity(pendencia.abrir) }
        }
    }
}

private fun pendencias(contexto: Context): List<Pendencia> {
    val notificacoes = contexto.getSystemService(NotificationManager::class.java)
    val pacote = Uri.parse("package:${contexto.packageName}")
    return buildList {
        if (!notificacoes.areNotificationsEnabled())
            add(
                Pendencia(
                    R.string.notificacoes_desligadas,
                    R.string.sem_elas_nenhum_aviso_aparece,
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, contexto.packageName),
                )
            )
        if (Build.VERSION.SDK_INT >= 34 && !notificacoes.canUseFullScreenIntent())
            add(
                Pendencia(
                    R.string.alarme_em_tela_cheia_desligado,
                    R.string.com_o_celular_bloqueado_o_alarme,
                    Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pacote),
                )
            )
        if (!Settings.canDrawOverlays(contexto))
            add(
                Pendencia(
                    R.string.pergunta_por_cima_dos_apps_desligada,
                    R.string.aviso_na_tela_explicado,
                    permitirAvisoNaTela(contexto),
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
    PaginaInterna(t(R.string.backup), navegador::voltar) {
        Apoio(t(R.string.anote_a_senha_em_outro_lugar))
        TextField(
            senha,
            { senha = it },
            Modifier.fillMaxWidth(),
            label = { Text(t(R.string.senha_com_pelo_menos_10_caracteres)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )
        val pronta = senha.length >= 10
        BotaoPrincipal(t(R.string.criar_backup), Modifier.fillMaxWidth(), ativo = pronta) {
            criar.launch("foca_ai_backup.foca")
        }
        Secao(t(R.string.restaurar))
        Apoio(t(R.string.os_dados_de_agora_sao_trocados))
        BotaoSuave(t(R.string.escolher_um_backup), Modifier.fillMaxWidth()) {
            if (pronta) restaurar.launch(arrayOf("*/*"))
        }
    }
}
