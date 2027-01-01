package com.fksoftwares.focaai.adapter.`in`.ui.tela

import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.AjustesViewModel
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.AjustesViewModel.Restauracao
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.estoque.AvisoDeEstoque
import com.fksoftwares.focaai.domain.preferencia.Preferencias
import com.fksoftwares.focaai.domain.preferencia.Preferencias.Tema
import com.fksoftwares.focaai.domain.shared.Ritmo
import java.time.LocalTime

/** Cada assunto em um lugar, com o valor de agora à vista. */
enum class Assunto {
    AVISOS,
    DIA,
    FOCO,
    APARENCIA,
    PRIVACIDADE,
    AJUDA,
}

/** @param assunto nulo para a lista de assuntos */
@Composable
fun AjustesTela(ambiente: Ambiente, navegador: Navegador, assunto: String?) {
    val ajustes = ambiente.ajustes
    val preferencias = ajustes.preferencias().observar() ?: ajustes.atuais()
    val aberto = assunto?.let { Assunto.valueOf(it) }
    PaginaInterna(aberto?.nome() ?: t(R.string.ajustes), navegador::voltar) {
        when (aberto) {
            null -> Assuntos(preferencias, navegador)
            Assunto.AVISOS -> Avisos(ajustes, preferencias)
            Assunto.DIA -> MeuDia(ajustes, preferencias)
            Assunto.FOCO -> TecnicaPadrao(ajustes, preferencias)
            Assunto.APARENCIA -> Aparencia(ajustes, preferencias)
            Assunto.PRIVACIDADE -> Privacidade(ajustes, preferencias, navegador)
            Assunto.AJUDA -> Ajuda(navegador)
        }
    }
}

@Composable
private fun Assuntos(preferencias: Preferencias, navegador: Navegador) {
    GrupoDeLinhas(Assunto.entries) { assunto ->
        Linha(
            assunto.nome(),
            detalhe = assunto.valor(preferencias),
            aoTocar = { navegador.ir("ajustes/$assunto") },
            inicio = {
                Icon(assunto.icone(), null, tint = MaterialTheme.colorScheme.primary)
            },
            fim = { Seta() },
        )
    }
}

@Composable
private fun Assunto.nome(): String =
    when (this) {
        Assunto.AVISOS -> t(R.string.avisos_e_alarmes)
        Assunto.DIA -> t(R.string.meu_dia)
        Assunto.FOCO -> t(R.string.foco)
        Assunto.APARENCIA -> t(R.string.aparencia)
        Assunto.PRIVACIDADE -> t(R.string.privacidade_e_backup)
        Assunto.AJUDA -> t(R.string.ajuda)
    }

private fun Assunto.icone(): ImageVector =
    when (this) {
        Assunto.AVISOS -> Icons.Rounded.Notifications
        Assunto.DIA -> Icons.Rounded.WbSunny
        Assunto.FOCO -> Icons.Rounded.Timelapse
        Assunto.APARENCIA -> Icons.Rounded.Palette
        Assunto.PRIVACIDADE -> Icons.Rounded.Lock
        Assunto.AJUDA -> Icons.AutoMirrored.Rounded.HelpOutline
    }

@Composable
private fun Assunto.valor(preferencias: Preferencias): String {
    val contexto = LocalContext.current
    val ritmo = preferencias.ritmo()
    return when (this) {
        Assunto.AVISOS ->
            if (pendencias(contexto).isNotEmpty()) t(R.string.falta_permitir_uma_parte_dos_avisos)
            else t(R.string.pergunta_a_cada_x_min_ate, ritmo.intervalo(), ritmo.vezes())
        Assunto.DIA -> t(
            R.string.manha_as_x_noite_as_x,
            ritmo.manha().texto(),
            ritmo.noite().texto(),
        )
        Assunto.FOCO -> preferencias.metodo().nome()
        Assunto.APARENCIA -> preferencias.tema().nome()
        Assunto.PRIVACIDADE -> ultimoBackup(preferencias)
        Assunto.AJUDA -> t(R.string.manual_demonstracao_e_versao)
    }
}

@Composable
private fun Tema.nome(): String =
    when (this) {
        Tema.SISTEMA -> t(R.string.automatico)
        Tema.CLARO -> t(R.string.claro)
        Tema.ESCURO -> t(R.string.escuro)
    }

@Composable
private fun ultimoBackup(preferencias: Preferencias): String =
    preferencias.ultimoBackup().orElse(null)?.let {
        t(R.string.ultimo_backup_x, it.curto().lowercase())
    } ?: t(R.string.nenhum_backup_ainda)

@Composable
private fun Avisos(ajustes: AjustesViewModel, preferencias: Preferencias) {
    PermissoesDeAviso()
    SomDoAlarme(preferencias.som()) { som -> ajustes.mudar { it.comSom(som) } }
    EscolhaDeAntecedencia(preferencias.antecedencia()) { nova ->
        ajustes.mudar { it.comAntecedencia(nova) }
    }
    Apoio(t(R.string.vale_para_os_proximos_itens_os))
    val ritmo = preferencias.ritmo()
    fun insistir(intervalo: Int, vezes: Int) =
        ajustes.mudar { it.comRitmo(Ritmo(ritmo.manha(), ritmo.noite(), intervalo, vezes)) }
    Secao(t(R.string.enquanto_nao_houver_resposta))
    Text(t(R.string.perguntar_a_cada), style = MaterialTheme.typography.titleSmall)
    Segmentos(listOf(5, 10, 15, 30).map { it to duracao(it.toLong()) }, ritmo.intervalo()) {
        insistir(it, ritmo.vezes())
    }
    Text(t(R.string.quantas_vezes), style = MaterialTheme.typography.titleSmall)
    Segmentos((1..Ritmo.MAXIMO_DE_VEZES).map { it to it.toString() }, ritmo.vezes()) {
        insistir(ritmo.intervalo(), it)
    }
    Apoio(t(R.string.depois_disso_a_pergunta_fica_nas))
    RemedioAcabando(preferencias.avisoDeEstoque()) { novo ->
        ajustes.mudar { it.comAvisoDeEstoque(novo) }
    }
    val teste = t(R.string.teste_de_aviso)
    BotaoSuave(t(R.string.testar_um_aviso), Modifier.fillMaxWidth()) {
        ajustes.testarAviso(teste)
    }
}

/** Com quantos dias de sobra avisar, e em que horas o alarme toca até a pessoa comprar. */
@Composable
private fun RemedioAcabando(aviso: AvisoDeEstoque, aoMudar: (AvisoDeEstoque) -> Unit) {
    var escolhendo by remember { mutableStateOf(false) }
    Secao(t(R.string.remedio_acabando))
    Text(t(R.string.avisar_quantos_dias_antes), style = MaterialTheme.typography.titleSmall)
    Segmentos(listOf(3, 7, 10, 15, 30).map { it to it.toString() }, aviso.dias()) {
        aoMudar(AvisoDeEstoque(it, aviso.horarios()))
    }
    Text(t(R.string.horarios_do_alarme), style = MaterialTheme.typography.titleSmall)
    if (aviso.horarios().isEmpty()) Apoio(t(R.string.sem_alarme_o_aviso_fica_so))
    else
        GrupoDeLinhas(aviso.horarios()) { hora ->
            Linha(
                hora.texto(),
                fim = {
                    IconButton({ aoMudar(AvisoDeEstoque(aviso.dias(), aviso.horarios() - hora)) }) {
                        Icon(Icons.Rounded.Close, t(R.string.tirar_x, hora.texto()))
                    }
                },
            )
        }
    if (aviso.horarios().size < AvisoDeEstoque.MAXIMO_DE_HORARIOS)
        BotaoDeTexto(t(R.string.mais_um_horario)) { escolhendo = true }
    if (escolhendo)
        DialogoDeHora(t(R.string.mais_um_horario), LocalTime.NOON, { escolhendo = false }) {
            escolhendo = false
            aoMudar(AvisoDeEstoque(aviso.dias(), aviso.horarios() + it))
        }
}

/** A manhã e a noite da pessoa, para o que não tem hora exata. */
@Composable
private fun MeuDia(ajustes: AjustesViewModel, preferencias: Preferencias) {
    val ritmo = preferencias.ritmo()
    fun mudar(manha: LocalTime, noite: LocalTime) =
        ajustes.mudar { it.comRitmo(Ritmo(manha, noite, ritmo.intervalo(), ritmo.vezes())) }
    EscolhaDeHora(t(R.string.minha_manha_comeca_as), ritmo.manha()) {
        if (it != null) mudar(it, ritmo.noite())
    }
    EscolhaDeHora(t(R.string.minha_noite_comeca_as), ritmo.noite()) {
        if (it != null) mudar(ritmo.manha(), it)
    }
    Apoio(t(R.string.contas_chegam_de_manha_mais_tarde))
}

@Composable
private fun TecnicaPadrao(ajustes: AjustesViewModel, preferencias: Preferencias) {
    EscolhaDeMetodo(
        null,
        preferencias.metodo(),
        rotulo = t(R.string.tecnica_padrao),
    ) { metodo ->
        if (metodo != null) ajustes.mudar { it.comMetodo(metodo) }
    }
    Apoio(t(R.string.vale_para_a_tarefa_que_nao))
}

@Composable
private fun Aparencia(ajustes: AjustesViewModel, preferencias: Preferencias) {
    Segmentos(Tema.entries.map { it to it.nome() }, preferencias.tema()) { tema ->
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
}

@Composable
private fun Privacidade(
    ajustes: AjustesViewModel,
    preferencias: Preferencias,
    navegador: Navegador,
) {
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
            detalhe = ultimoBackup(preferencias),
            aoTocar = { navegador.ir("copia") },
            fim = { Seta() },
        )
    }
}

@Composable
private fun Ajuda(navegador: Navegador) {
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
    val contexto = LocalContext.current
    val versao =
        remember(contexto) {
            contexto.packageManager.getPackageInfo(contexto.packageName, 0).versionName.orEmpty()
        }
    Apoio(t(R.string.foca_ai_versao_x, versao))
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

/** A menor senha que o backup aceita. */
private const val TAMANHO_DA_SENHA = 10

@Composable
fun CopiaTela(ambiente: Ambiente, navegador: Navegador) {
    var senha by remember { mutableStateOf("") }
    val criar =
        rememberLauncherForActivityResult(CreateDocument("application/octet-stream")) {
            ambiente.ajustes.criarCopia(it?.toString())
        }
    val arquivo = t(R.string.arquivo_do_backup)
    PaginaInterna(t(R.string.backup), navegador::voltar) {
        Apoio(t(R.string.anote_a_senha_em_outro_lugar))
        CampoDeSenha(senha, t(R.string.senha_com_pelo_menos_10_caracteres)) { senha = it }
        BotaoPrincipal(
            t(R.string.criar_backup),
            Modifier.fillMaxWidth(),
            ativo = senha.length >= TAMANHO_DA_SENHA,
        ) {
            ambiente.ajustes.prepararCopia(senha)
            criar.launch(arquivo)
        }
        ambiente.ajustes.copiaConferida().observar()?.let { CopiaConferida(Uri.parse(it)) }
        Restaurar(ambiente, navegador, senha)
    }
}

/** Fica na tela, porque é disso que depende poder desinstalar sem perder nada. */
@Composable
private fun CopiaConferida(arquivo: Uri) {
    val contexto = LocalContext.current
    val nome = remember(arquivo) { nomeDoArquivo(contexto, arquivo) }
    Destaque {
        Text(t(R.string.backup_salvo_e_conferido), style = MaterialTheme.typography.titleMedium)
        Text(t(R.string.arquivo_x, nome))
        Text(t(R.string.antes_de_desinstalar_o_app_procure))
    }
}

private fun nomeDoArquivo(contexto: Context, arquivo: Uri): String =
    contexto.contentResolver
        .query(arquivo, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { if (it.moveToFirst()) it.getString(0) else null }
        ?: arquivo.lastPathSegment.orEmpty()

/** Primeiro o arquivo, depois a senha dele: o botão de escolher abre sempre. */
@Composable
private fun Restaurar(ambiente: Ambiente, navegador: Navegador, jaDigitada: String) {
    var arquivo by rememberSaveable { mutableStateOf<String?>(null) }
    var senha by remember { mutableStateOf("") }
    val escolher =
        rememberLauncherForActivityResult(OpenDocument()) {
            if (it != null) {
                ambiente.ajustes.esquecerRestauracao()
                arquivo = it.toString()
                senha = jaDigitada
            }
        }
    Secao(t(R.string.restaurar))
    Apoio(t(R.string.os_dados_de_agora_sao_trocados))
    BotaoSuave(t(R.string.escolher_um_backup), Modifier.fillMaxWidth()) {
        escolher.launch(arrayOf("*/*"))
    }
    val origem = arquivo ?: return
    Apoio(t(R.string.arquivo_escolhido_agora_digite_a_senha))
    CampoDeSenha(senha, t(R.string.senha_deste_backup)) { senha = it }
    val andamento = ambiente.ajustes.restauracao().observar()
    val restaurando = andamento == Restauracao.EM_ANDAMENTO
    BotaoPrincipal(
        if (restaurando) t(R.string.restaurando) else t(R.string.restaurar_este_backup),
        Modifier.fillMaxWidth(),
        ativo = senha.length >= TAMANHO_DA_SENHA && !restaurando,
    ) {
        ambiente.ajustes.restaurarCopia(origem, senha)
    }
    if (andamento == Restauracao.PRONTA)
        Destaque {
            Text(t(R.string.seus_dados_voltaram), style = MaterialTheme.typography.titleMedium)
            BotaoSuave(t(R.string.ver_hoje)) { navegador.aba("hoje") }
        }
    if (andamento == Restauracao.RECUSADA)
        Destaque {
            Text(t(R.string.nao_deu_para_restaurar), style = MaterialTheme.typography.titleMedium)
            Text(t(R.string.a_senha_nao_e_a_deste))
        }
}
