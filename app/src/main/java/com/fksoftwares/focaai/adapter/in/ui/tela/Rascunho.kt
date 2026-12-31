package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Cadastro
import com.fksoftwares.focaai.domain.item.*
import com.fksoftwares.focaai.domain.shared.Dinheiro
import com.fksoftwares.focaai.domain.shared.Id
import com.fksoftwares.focaai.domain.shared.ModoDeAviso
import com.fksoftwares.focaai.domain.shared.Prioridade
import com.fksoftwares.focaai.domain.shared.Recorrencia
import com.fksoftwares.focaai.domain.shared.Titulo
import com.fksoftwares.focaai.domain.shared.Virada
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

const val DEPOIS_DE = "depois:"
const val HOJE_QUANDO_DER = "hoje"
const val AMANHA = "amanha"
const val SEM_DATA = "sem-data"
const val ESCOLHER = "escolher"

/** O formulário de anotar enquanto está aberto. Nulo quer dizer "a pessoa ainda não mexeu". */
@Stable
class Rascunho {
    var texto by mutableStateOf("")
    var tipo by mutableStateOf<TipoDeItem?>(null)
    var quando by mutableStateOf<String?>(null)
    var dia by mutableStateOf<LocalDate?>(null)
    var hora by mutableStateOf<LocalTime?>(null)
    var maisHoras by mutableStateOf(listOf<LocalTime>())
    var repeticao by mutableStateOf("NENHUMA")
    var minutos by mutableStateOf<Int?>(null)
    var preparo by mutableIntStateOf(0)
    var trajeto by mutableIntStateOf(0)
    var levar by mutableStateOf("")
    var prazo by mutableStateOf<LocalDate?>(null)
    var essencial by mutableStateOf(false)
    var centavos by mutableLongStateOf(0)
    var quantidade by mutableIntStateOf(0)
    var esperar by mutableIntStateOf(1)
    var etapas by mutableStateOf<List<String>?>(null)
    var rotina by mutableStateOf<String?>(null)
    var todaVez by mutableStateOf(false)
    var aviso by mutableStateOf<ModoDeAviso?>(null)
    var firme by mutableStateOf<Boolean?>(null)

    fun entendido(): Interpretacao = InterpretacaoService().entender(texto, LocalDate.now())

    fun tipoAtual() = tipo ?: entendido().tipo()

    fun etapasAtuais(): List<String> = etapas ?: entendido().itens()

    fun diaAtual(): LocalDate = dia ?: entendido().data().orElse(LocalDate.now())

    fun horaAtual(): LocalTime? = hora ?: entendido().hora().orElse(null)

    fun avisoAtual() = aviso ?: modelo().aviso()

    fun firmeAtual() = firme ?: modelo().naoPodeFaltar()

    fun minutosAtuais() =
        minutos ?: if (tipoAtual() == TipoDeItem.COMPROMISSO) 60 else 0

    /** Sem escolha, um lembrete vai para depois do próximo marco; uma tarefa, para quando der. */
    fun quandoAtual(cadastro: Cadastro): String {
        quando?.let { return it }
        val lido = entendido()
        val marco = cadastro.marcos.firstOrNull()
        return when {
            lido.hora().isPresent || lido.data().isPresent -> ESCOLHER
            tipoAtual() == TipoDeItem.LEMBRETE && marco != null -> DEPOIS_DE + marco.id()
            tipoAtual() == TipoDeItem.LEMBRETE -> ESCOLHER
            else -> HOJE_QUANDO_DER
        }
    }

    /** Sem hora, o item espera em Hoje e o app não chama. */
    fun temHora(cadastro: Cadastro): Boolean {
        val tipo = tipoAtual()
        if (tipo != TipoDeItem.TAREFA && tipo != TipoDeItem.LEMBRETE) return true
        if (rotina != null && todaVez) return horaAtual() != null
        val escolha = quandoAtual(cadastro)
        return escolha.startsWith(DEPOIS_DE) || (escolha == ESCOLHER && horaAtual() != null)
    }

    private fun modelo() = PlanoDeItem.de(tipoAtual(), Titulo("modelo"))

    /** Um horário por dose; nos outros tipos, um plano só. */
    fun planos(cadastro: Cadastro): List<PlanoDeItem> {
        val tipo = tipoAtual()
        val editando = cadastro.item != null && tipo != TipoDeItem.LISTA
        val nome = if (editando) texto.trim() else entendido().titulo()
        val base =
            PlanoDeItem.de(tipo, Titulo(nome))
                .avisando(avisoAtual(), firmeAtual())
                .com(detalhes(tipo))
                .comEtapas(etapasAtuais())
        val horas = listOf(horaAtual()) + if (tipo == TipoDeItem.REMEDIO) maisHoras else listOf()
        return horas.map { naRotina(base.quando(momento(tipo, it, cadastro))) }
    }

    private fun naRotina(plano: PlanoDeItem): PlanoDeItem {
        val id = rotina?.let(Id::de)
        return if (id != null && todaVez) plano.sempreEm(id) else plano.juntoDe(id)
    }

    private fun detalhes(tipo: TipoDeItem): Detalhes {
        val nenhum = Detalhes.nenhum()
        return when (tipo) {
            TipoDeItem.TAREFA ->
                nenhum
                    .durando(minutosAtuais())
                    .ate(prazo)
                    .com(if (essencial) Prioridade.ESSENCIAL else Prioridade.NORMAL)
            TipoDeItem.COMPROMISSO ->
                nenhum.durando(minutosAtuais()).saindo(preparo, trajeto).levando(levar)
            TipoDeItem.MARCO -> nenhum.durando(minutosAtuais())
            TipoDeItem.CONTA ->
                nenhum.custando(Dinheiro.centavos(centavos)).ate(if (repete()) null else diaAtual())
            TipoDeItem.REMEDIO -> nenhum.restando(quantidade)
            TipoDeItem.DESEJO -> nenhum.custando(Dinheiro.centavos(centavos))
            else -> nenhum
        }
    }

    private fun repete() = repeticao != "NENHUMA"

    private fun momento(tipo: TipoDeItem, hora: LocalTime?, cadastro: Cadastro): Quando {
        val hoje = Virada.dia(LocalDateTime.now())
        if (rotina != null && todaVez) return naProximaVez(hoje, hora)
        val repeticao = Recorrencia.de(repeticao)
        return when (tipo) {
            TipoDeItem.LISTA -> Quando.semData()
            TipoDeItem.DESEJO ->
                if (esperar == 0) Quando.em(diaAtual(), hora ?: LocalTime.of(19, 0))
                else Quando.em(LocalDate.now().plusDays(esperar.toLong()), LocalTime.of(19, 0))
            TipoDeItem.CONTA ->
                Quando.em(diaAtual(), LocalTime.of(9, 0)).repetindo(repeticao)
            TipoDeItem.COMPROMISSO,
            TipoDeItem.MARCO ->
                Quando.em(diaAtual(), hora ?: LocalTime.of(9, 0)).repetindo(repeticao)
            TipoDeItem.REMEDIO -> {
                val horario = hora ?: LocalTime.of(9, 0)
                val passou = diaAtual().atTime(horario).isBefore(LocalDateTime.now())
                val comeca =
                    if (passou && cadastro.item == null) LocalDate.now().plusDays(1)
                    else diaAtual()
                Quando.em(comeca, horario).repetindo(repeticao)
            }
            else -> flexivel(quandoAtual(cadastro), hora, cadastro, hoje).repetindoSe(repeticao)
        }
    }

    private fun Quando.repetindoSe(repeticao: Recorrencia) =
        if (repeticao.repete() && dia().isPresent) repetindo(repeticao) else this

    private fun flexivel(
        escolha: String,
        hora: LocalTime?,
        cadastro: Cadastro,
        hoje: LocalDate,
    ): Quando {
        if (escolha.startsWith(DEPOIS_DE)) {
            val marco = cadastro.marcos.firstOrNull { DEPOIS_DE + it.id() == escolha }
            if (marco == null && hora != null)
                return Quando.em(diaAtual(), hora).depoisDe(Id.de(escolha.removePrefix(DEPOIS_DE)))
            if (marco != null) {
                val prevista =
                    marco.comeca().get().plusMinutes(Item.MINUTOS_DEPOIS_DO_MARCO.toLong())
                return Quando.em(prevista.toLocalDate(), prevista.toLocalTime())
                    .depoisDe(marco.id())
            }
        }
        return when (escolha) {
            HOJE_QUANDO_DER -> Quando.noDia(hoje)
            AMANHA -> Quando.noDia(hoje.plusDays(1))
            SEM_DATA -> Quando.semData()
            else -> if (hora == null) Quando.noDia(diaAtual()) else Quando.em(diaAtual(), hora)
        }
    }

    /** O que já passou hoje começa a valer amanhã, para não nascer atrasado. */
    private fun naProximaVez(hoje: LocalDate, hora: LocalTime?): Quando {
        if (hora == null) return Quando.noDia(hoje)
        val agora = LocalDateTime.now()
        val dia = if (Virada.momento(hoje, hora).isBefore(agora)) hoje.plusDays(1) else hoje
        return Quando.em(Virada.momento(dia, hora).toLocalDate(), hora)
    }

    companion object {
        fun de(item: Item) =
            Rascunho().apply {
                val plano = item.plano()
                val campos = plano.detalhes()
                texto = item.titulo()
                tipo = item.tipo()
                dia = plano.quando().data().orElse(null)
                hora = plano.quando().hora().orElse(null)
                esperar = 0
                quando =
                    plano.quando().depoisDe().map { DEPOIS_DE + it }.orElse(null)
                        ?: if (plano.quando().dia().isPresent) ESCOLHER else SEM_DATA
                repeticao = plano.quando().recorrencia().codigo()
                minutos = campos.minutos()
                preparo = campos.preparo()
                trajeto = campos.trajeto()
                levar = campos.levar()
                prazo = campos.prazo().orElse(null)
                if (item.tipo() == TipoDeItem.CONTA && prazo != null) dia = prazo
                essencial = campos.prioridade() == Prioridade.ESSENCIAL
                centavos = campos.valor().emCentavos()
                quantidade = campos.quantidade()
                etapas = plano.etapas()
                rotina = plano.rotina().map { it.valor() }.orElse(null)
                todaVez = plano.todaVez()
                aviso = plano.aviso()
                firme = plano.naoPodeFaltar()
            }

        /** Sobrevive a girar a tela e a trocar de aplicativo. */
        val Guardador =
            listSaver<Rascunho, Any?>(
                save = {
                    listOf(
                        it.texto,
                        it.tipo?.name,
                        it.quando,
                        it.dia?.toString(),
                        it.hora?.toString(),
                        ArrayList(it.maisHoras.map(LocalTime::toString)),
                        it.repeticao,
                        it.minutos,
                        it.preparo,
                        it.trajeto,
                        it.levar,
                        it.prazo?.toString(),
                        it.essencial,
                        it.centavos,
                        it.quantidade,
                        it.esperar,
                        it.etapas?.let { etapas -> ArrayList(etapas) },
                        it.rotina,
                        it.todaVez,
                        it.aviso?.name,
                        it.firme,
                    )
                },
                restore = { v ->
                    Rascunho().apply {
                        texto = v[0] as String
                        tipo = (v[1] as String?)?.let(TipoDeItem::valueOf)
                        quando = v[2] as String?
                        dia = (v[3] as String?)?.let(LocalDate::parse)
                        hora = (v[4] as String?)?.let(LocalTime::parse)
                        maisHoras = textos(v[5]).map(LocalTime::parse)
                        repeticao = v[6] as String
                        minutos = v[7] as Int?
                        preparo = v[8] as Int
                        trajeto = v[9] as Int
                        levar = v[10] as String
                        prazo = (v[11] as String?)?.let(LocalDate::parse)
                        essencial = v[12] as Boolean
                        centavos = v[13] as Long
                        quantidade = v[14] as Int
                        esperar = v[15] as Int
                        etapas = v[16]?.let { textos(it) }
                        rotina = v[17] as String?
                        todaVez = v[18] as Boolean
                        aviso = (v[19] as String?)?.let(ModoDeAviso::valueOf)
                        firme = v[20] as Boolean?
                    }
                },
            )

        private fun textos(guardado: Any?): List<String> =
            (guardado as List<*>).filterIsInstance<String>()
    }
}
