package com.fksoftwares.focaai.adapter.`in`.ui.tela

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Cadastro
import com.fksoftwares.focaai.domain.item.Grupo
import com.fksoftwares.focaai.domain.item.TipoDeItem
import com.fksoftwares.focaai.domain.shared.Id
import java.time.LocalTime

/**
 * Anotar qualquer coisa. Escrever já basta: o app sugere o tipo e mostra só os campos dele.
 *
 * @param argumentos vazio, "editar/ID", "rotina/ID" ou "tipo/NOME"
 */
@Composable
fun AnotarTela(
    ambiente: Ambiente,
    navegador: Navegador,
    argumentos: List<String>,
    textoDoTour: String?,
) {
    val valor = argumentos.getOrNull(1)
    val editando = valor.takeIf { argumentos.firstOrNull() == "editar" }
    LaunchedEffect(valor) { ambiente.item.prepararCadastro(editando?.let(Id::de)) }
    DisposableEffect(valor) { onDispose { ambiente.item.fecharCadastro() } }
    val cadastro = ambiente.item.cadastro().observar() ?: return
    if (cadastro.item?.id()?.valor() != editando) return
    val rascunho =
        rememberSaveable(saver = Rascunho.Guardador) {
            cadastro.item?.let { Rascunho.de(it) }
                ?: Rascunho().apply {
                    if (argumentos.firstOrNull() == "tipo") tipo = TipoDeItem.valueOf(valor!!)
                    if (argumentos.firstOrNull() == "rotina") {
                        rotina = valor
                        todaVez = true
                    }
                }
        }
    LaunchedEffect(textoDoTour) { if (textoDoTour != null) rascunho.texto = textoDoTour }
    Campos(ambiente, navegador, cadastro, rascunho)
}

@Composable
private fun Campos(
    ambiente: Ambiente,
    navegador: Navegador,
    cadastro: Cadastro,
    rascunho: Rascunho,
) {
    var trocando by rememberSaveable { mutableStateOf(false) }
    val pedirNotificacao = pedidoDeNotificacao()
    val tipo = rascunho.tipoAtual()
    val escreveu = rascunho.texto.isNotBlank()
    val escolhendo = trocando || (!escreveu && rascunho.tipo == null)
    fun voltar() {
        if (trocando) trocando = false else navegador.voltar()
    }
    BackHandler(trocando) { trocando = false }
    PaginaInterna(
        if (cadastro.item == null) "Anotar" else "Editar",
        ::voltar,
        rodape = {
            if (!escolhendo)
                Guardar(cadastro, rascunho) {
                    if (rascunho.avisoAtual().avisa()) pedirNotificacao()
                    ambiente.item.salvar(
                        cadastro.item?.id(),
                        rascunho.planos(cadastro),
                        "${tipo.nome()}: guardado",
                        navegador::voltar,
                    )
                }
        },
    ) {
        Text("Qual seu próximo objetivo?", style = MaterialTheme.typography.headlineSmall)
        CampoDeTexto(
            rascunho.texto,
            "Escreva do seu jeito",
            Modifier.alvo("texto"),
            ditado = true,
        ) {
            rascunho.texto = it
        }
        if (escolhendo) {
            if (!trocando) Apoio("Escreva e o tipo aparece sozinho, ou escolha um:")
            Tipos(rascunho.tipo ?: tipo.takeIf { escreveu }) {
                rascunho.tipo = it
                trocando = false
            }
            return@PaginaInterna
        }
        TipoEscolhido(tipo) { trocando = true }
        CamposDoTipo(tipo, rascunho, cadastro)
        ComoChamar(tipo, rascunho, cadastro)
        NaRotina(tipo, rascunho, cadastro)
    }
}

@Composable
private fun Guardar(cadastro: Cadastro, rascunho: Rascunho, aoGuardar: () -> Unit) {
    val falta = faltaHora(rascunho.tipoAtual(), rascunho)
    BotaoPrincipal(
        if (falta) "Escolha a hora" else if (cadastro.item == null) "Guardar" else "Guardar mudanças",
        Modifier.fillMaxWidth().alvo("guardar"),
        ativo = rascunho.texto.isNotBlank() && !falta,
        aoTocar = aoGuardar,
    )
}

private fun faltaHora(tipo: TipoDeItem, rascunho: Rascunho) =
    (tipo.ocupaTempo() || tipo == TipoDeItem.REMEDIO) && rascunho.horaAtual() == null

@Composable
private fun Tipos(escolhido: TipoDeItem?, aoEscolher: (TipoDeItem) -> Unit) {
    Grupo.entries.forEach { grupo ->
        Text(grupo.nome(), style = MaterialTheme.typography.titleSmall)
        GrupoDeLinhas(grupo.tipos()) { tipo ->
            Linha(
                tipo.nome(),
                detalhe = tipo.explicacao(),
                aoTocar = { aoEscolher(tipo) },
                inicio = { Selo(tipo.icone(), tipo.par()) },
                fim = { if (tipo == escolhido) RadioButton(true, null) },
            )
        }
    }
}

@Composable
private fun TipoEscolhido(tipo: TipoDeItem, aoTrocar: () -> Unit) {
    Cartao(Modifier.alvo("tipo"), aoTocar = aoTrocar) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Selo(tipo.icone(), tipo.par())
            Column(Modifier.weight(1f)) {
                Text(tipo.nome(), style = MaterialTheme.typography.titleMedium)
                Apoio(tipo.explicacao())
            }
            Icon(Icons.Rounded.ExpandMore, "Trocar o tipo")
        }
    }
}

@Composable
private fun CamposDoTipo(tipo: TipoDeItem, rascunho: Rascunho, cadastro: Cadastro) {
    val fixoNaRotina = rascunho.rotina != null && rascunho.todaVez
    when (tipo) {
        TipoDeItem.TAREFA -> {
            Momento(rascunho, cadastro, fixoNaRotina)
            Duracao("Leva quanto tempo?", rascunho)
            Text("Etapas", style = MaterialTheme.typography.titleSmall)
            ListaDeEtapas(rascunho, "Adicionar etapa")
            if (!fixoNaRotina)
                EscolhaDeDia(rascunho.prazo, "Prazo", opcional = true) { rascunho.prazo = it }
            GrupoDeLinhas(listOf(Unit)) {
                Interruptor(
                    "É o mais importante",
                    "Aparece primeiro em Hoje",
                    rascunho.essencial,
                ) {
                    rascunho.essencial = it
                }
            }
        }
        TipoDeItem.COMPROMISSO -> {
            DiaEHora(rascunho, "Começa às", fixoNaRotina)
            Duracao("Dura quanto?", rascunho)
            EscolhaDeDuracao(
                "Tempo para se arrumar",
                rascunho.preparo,
                listOf(10, 15, 30, 45),
                vazio = "Nenhum",
            ) {
                rascunho.preparo = it
            }
            EscolhaDeDuracao(
                "Tempo até lá",
                rascunho.trajeto,
                listOf(10, 20, 40, 60),
                vazio = "É aqui",
            ) {
                rascunho.trajeto = it
            }
            Ida(rascunho)
            CampoDeTexto(rascunho.levar, "O que levar (opcional)") { rascunho.levar = it }
        }
        TipoDeItem.MARCO -> {
            DiaEHora(rascunho, "A que horas?", fixoNaRotina)
            Duracao("Dura quanto?", rascunho)
        }
        TipoDeItem.LEMBRETE -> Momento(rascunho, cadastro, fixoNaRotina)
        TipoDeItem.CONTA -> {
            EscolhaDeValor("Valor", rascunho.centavos, "Não sei") { rascunho.centavos = it }
            EscolhaDeDia(rascunho.diaAtual(), "Vence em") { if (it != null) rascunho.dia = it }
            GrupoDeLinhas(listOf(Unit)) {
                Interruptor("Todo mês", null, rascunho.repeticao == "MENSAL") {
                    rascunho.repeticao = if (it) "MENSAL" else "NENHUMA"
                }
            }
        }
        TipoDeItem.REMEDIO -> {
            DiaEHora(rascunho, "Horário", fixoNaRotina, podeRepetir = true)
            if (cadastro.item == null) MaisHorarios(rascunho)
            Quantidade(rascunho)
        }
        TipoDeItem.LISTA -> {
            Text("Itens", style = MaterialTheme.typography.titleSmall)
            ListaDeEtapas(rascunho, "Adicionar item")
        }
        TipoDeItem.DESEJO -> {
            EscolhaDeValor("Quanto custa?", rascunho.centavos, "Não sei") {
                rascunho.centavos = it
            }
            Text("Volto a perguntar", style = MaterialTheme.typography.titleSmall)
            Opcoes(
                listOf(1 to "Amanhã", 3 to "Em 3 dias", 7 to "Em 1 semana", 30 to "Em 1 mês"),
                rascunho.esperar,
            ) {
                rascunho.esperar = it
            }
        }
    }
}

/** Para o que é flexível: depois de um marco, quando der, sem data ou com hora escolhida. */
@Composable
private fun Momento(rascunho: Rascunho, cadastro: Cadastro, fixoNaRotina: Boolean) {
    if (fixoNaRotina) {
        EscolhaDeHora("Hora", rascunho.horaAtual(), opcional = true, vazio = "Quando der") {
            rascunho.hora = it
        }
        return
    }
    val escolha = rascunho.quandoAtual(cadastro)
    Text("Quando?", style = MaterialTheme.typography.titleSmall)
    Opcoes(
        cadastro.marcos.map { DEPOIS_DE + it.id() to "Depois de ${it.titulo().lowercase()}" } +
            listOf(
                HOJE_QUANDO_DER to "Hoje, quando der",
                AMANHA to "Amanhã",
                SEM_DATA to "Sem data",
                ESCOLHER to "Escolher",
            ),
        escolha,
    ) {
        rascunho.quando = it
    }
    if (escolha == ESCOLHER) DiaEHora(rascunho, "Hora", false, horaOpcional = true)
}

@Composable
private fun DiaEHora(
    rascunho: Rascunho,
    rotulo: String,
    fixoNaRotina: Boolean,
    horaOpcional: Boolean = false,
    podeRepetir: Boolean = true,
) {
    if (!fixoNaRotina)
        EscolhaDeDia(rascunho.diaAtual()) { if (it != null) rascunho.dia = it }
    EscolhaDeHora(rotulo, rascunho.horaAtual(), opcional = horaOpcional, vazio = "Escolher") {
        rascunho.hora = it
        if (rascunho.dia == null) rascunho.dia = rascunho.diaAtual()
    }
    if (podeRepetir && !fixoNaRotina)
        EscolhaDeRepeticao(rascunho.repeticao, rascunho.diaAtual()) { rascunho.repeticao = it }
}

@Composable
private fun Duracao(rotulo: String, rascunho: Rascunho) =
    EscolhaDeDuracao(rotulo, rascunho.minutosAtuais(), listOf(15, 30, 60, 90, 120)) {
        rascunho.minutos = it
    }

@Composable
private fun Ida(rascunho: Rascunho) {
    val hora = rascunho.horaAtual() ?: return
    if (rascunho.preparo + rascunho.trajeto == 0) return
    val sair = hora.minusMinutes(rascunho.trajeto.toLong())
    val partes =
        listOfNotNull(
            if (rascunho.preparo > 0)
                "se arrumar às ${sair.minusMinutes(rascunho.preparo.toLong()).texto()}"
            else null,
            if (rascunho.trajeto > 0) "sair às ${sair.texto()}" else null,
        )
    Apoio("O app avisa: ${partes.joinToString(" e ")}.")
}

@Composable
private fun MaisHorarios(rascunho: Rascunho) {
    var escolhendo by remember { mutableStateOf(false) }
    if (rascunho.maisHoras.isNotEmpty())
        GrupoDeLinhas(rascunho.maisHoras) { hora ->
            Linha(
                hora.texto(),
                fim = {
                    IconButton({ rascunho.maisHoras = rascunho.maisHoras - hora }) {
                        Icon(Icons.Rounded.Close, "Tirar ${hora.texto()}")
                    }
                },
            )
        }
    BotaoDeTexto("Mais um horário") { escolhendo = true }
    if (escolhendo)
        DialogoDeHora("Mais um horário", LocalTime.of(20, 0), { escolhendo = false }) {
            rascunho.maisHoras = (rascunho.maisHoras + it).distinct().sorted()
            escolhendo = false
        }
}

@Composable
private fun Quantidade(rascunho: Rascunho) {
    Text("Quantos restam na caixa?", style = MaterialTheme.typography.titleSmall)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BotaoSuave("−1") { rascunho.quantidade = maxOf(0, rascunho.quantidade - 1) }
        Text(
            if (rascunho.quantidade == 0) "Não contar" else rascunho.quantidade.toString(),
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        BotaoSuave("+1") { rascunho.quantidade++ }
        BotaoSuave("+10") { rascunho.quantidade += 10 }
    }
}

@Composable
private fun ListaDeEtapas(rascunho: Rascunho, rotulo: String) {
    var nova by rememberSaveable { mutableStateOf("") }
    val etapas = rascunho.etapasAtuais()
    fun incluir() {
        if (nova.isNotBlank()) rascunho.etapas = etapas + nova.trim()
        nova = ""
    }
    if (etapas.isNotEmpty())
        GrupoDeLinhas(etapas.withIndex().toList()) { (indice, etapa) ->
            Linha(
                etapa,
                fim = {
                    IconButton({
                        rascunho.etapas = etapas.filterIndexed { outro, _ -> outro != indice }
                    }) {
                        Icon(Icons.Rounded.Close, "Tirar $etapa")
                    }
                },
            )
        }
    CampoDeTexto(
        nova,
        rotulo,
        aoTerminar = ::incluir,
        fim = { IconButton(::incluir) { Icon(Icons.Rounded.Add, "Incluir") } },
    ) {
        nova = it
    }
}

@Composable
private fun ComoChamar(tipo: TipoDeItem, rascunho: Rascunho, cadastro: Cadastro) {
    if (tipo == TipoDeItem.LISTA || tipo == TipoDeItem.DESEJO) return
    if (!rascunho.temHora(cadastro)) {
        Apoio("Sem hora, o app não chama. Para receber um aviso, escolha uma.")
        return
    }
    EscolhaDeAviso(rascunho.avisoAtual()) { rascunho.aviso = it }
    if (!rascunho.avisoAtual().avisa() || tipo == TipoDeItem.CONTA) return
    GrupoDeLinhas(listOf(Unit)) {
        Interruptor(
            "Não pode faltar",
            "Volta a perguntar e abre um cartão na tela até você responder",
            rascunho.firmeAtual(),
        ) {
            rascunho.firme = it
        }
    }
    if (rascunho.firmeAtual()) PermissaoDoCartao()
}

/** O cartão por cima de outros apps precisa de uma permissão que só a pessoa pode dar. */
@Composable
fun PermissaoDoCartao() {
    val contexto = LocalContext.current
    if (LocalDemonstracao.current || Settings.canDrawOverlays(contexto)) return
    Cartao {
        Apoio("Para o cartão aparecer por cima de outros apps, o Android pede sua permissão. Sem ela, vai como notificação.")
        BotaoSuave("Permitir") { contexto.startActivity(permitirCartao(contexto)) }
    }
}

fun permitirCartao(contexto: Context) =
    Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${contexto.packageName}"),
    )

@Composable
private fun NaRotina(tipo: TipoDeItem, rascunho: Rascunho, cadastro: Cadastro) {
    val cabe = tipo != TipoDeItem.LISTA && tipo != TipoDeItem.DESEJO && tipo != TipoDeItem.CONTA
    if (!cabe || cadastro.rotinas.isEmpty()) return
    Text("Faz parte de uma rotina?", style = MaterialTheme.typography.titleSmall)
    Opcoes(
        listOf<Pair<String?, String>>(null to "Não") +
            cadastro.rotinas.map { it.id().valor() to it.nome().texto() },
        rascunho.rotina,
    ) {
        rascunho.rotina = it
        if (it == null) rascunho.todaVez = false
    }
    if (rascunho.rotina == null) return
    Segmentos(listOf(false to "Só dessa vez", true to "Toda vez"), rascunho.todaVez) {
        rascunho.todaVez = it
        if (it) rascunho.repeticao = "NENHUMA"
    }
}
