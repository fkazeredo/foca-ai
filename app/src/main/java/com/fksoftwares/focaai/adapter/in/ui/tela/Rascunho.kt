package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Cadastro
import com.fksoftwares.focaai.domain.item.*
import com.fksoftwares.focaai.domain.shared.Dinheiro
import com.fksoftwares.focaai.domain.shared.Id
import com.fksoftwares.focaai.domain.shared.Madrugada
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco
import com.fksoftwares.focaai.domain.shared.Prioridade
import com.fksoftwares.focaai.domain.shared.Recorrencia
import com.fksoftwares.focaai.domain.shared.Titulo
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime

const val DEPOIS_DE = "depois:"
const val HOJE_SEM_HORA = "hoje"
const val AMANHA = "amanha"
const val SEM_DATA = "sem-data"
const val ESCOLHER = "escolher"

/** Marca o que está sendo montado dentro de uma rotina que ainda não tem identificador. */
const val NESTA_ROTINA = "nesta-rotina"

private const val NAO_REPETE = "NENHUMA"

/** Até aqui, Hora de dormir costuma ser o fim do dia anterior. */
private val MANHA_CEDO = LocalTime.of(6, 0)

/** Em uma rotina sem Acordar, a madrugada vai até aqui. */
private val FIM_DA_NOITE = LocalTime.of(4, 0)

/** O que a pessoa já decidiu sobre uma hora destas não muda sozinho. */
private fun cedo(hora: LocalTime?) = hora != null && hora < MANHA_CEDO

/** Sem um fim, um compromisso não ocupa a agenda e um lazer não avisa a hora de parar. */
private val COM_DURACAO_INICIAL = setOf(TipoDeItem.COMPROMISSO, TipoDeItem.LAZER)

/** Cada horário sabe se é a madrugada que fecha o dia. */
data class Horario(val hora: LocalTime, val madrugada: Boolean)

/** @param tenho nulo enquanto a pessoa não mexe: vale o que o app já sabe */
data class PorcaoEmEdicao(val miligramas: BigDecimal, val unidades: Int, val tenho: Int?)

/** O formulário de anotar enquanto está aberto. Nulo quer dizer "a pessoa ainda não mexeu". */
@Stable
class Rascunho(private val vocabulario: Vocabulario) {
    /** Nulo enquanto o item não existe. */
    var id by mutableStateOf<String?>(null)
    var texto by mutableStateOf("")
    var descricao by mutableStateOf("")
    var tipo by mutableStateOf<TipoDeItem?>(null)
    var quando by mutableStateOf<String?>(null)
    var dia by mutableStateOf<LocalDate?>(null)
    var hora by mutableStateOf<LocalTime?>(null)
    /** Nulo enquanto vale a sugestão do app. */
    var madrugada by mutableStateOf<Boolean?>(null)
    var maisHoras by mutableStateOf(listOf<Horario>())

    /** A hora de Acordar da rotina que está sendo montada, para sugerir o que é madrugada. */
    var acordar: LocalTime? = null
    var repeticao by mutableStateOf<String?>(null)
    var minutos by mutableStateOf<Int?>(null)
    var preparo by mutableIntStateOf(0)
    var trajeto by mutableIntStateOf(0)
    var nota by mutableStateOf("")
    var prazo by mutableStateOf<LocalDate?>(null)
    var prioridade by mutableStateOf(Prioridade.NORMAL)
    var metodo by mutableStateOf<String?>(null)
    var centavos by mutableLongStateOf(0)
    var porcoes by mutableStateOf<List<PorcaoEmEdicao>?>(null)

    /** O nome de antes de editar, em que o estoque ainda está. */
    private var nomeGuardado = ""
    var esperar by mutableIntStateOf(1)
    var etapas by mutableStateOf<List<String>?>(null)
    var rotina by mutableStateOf<String?>(null)
    var antecedencia by mutableStateOf<Antecedencia?>(null)

    /** Veio de outro item: é novo, mas o título já está pronto e não se interpreta de novo. */
    private var duplicado = false

    private fun entendido(): Interpretacao =
        InterpretacaoService(vocabulario).entender(texto, LocalDate.now())

    /** Em uma rotina, o que não foi reconhecido vira lembrete, e não tarefa. */
    fun tipoAtual(): TipoDeItem {
        tipo?.let { return it }
        val lido = entendido()
        val serve = lido.reconheceu() && lido.tipo().cabeEmRotina()
        return if (rotina != null && !serve) TipoDeItem.LEMBRETE else lido.tipo()
    }

    /** Ao editar ou duplicar, o título fica como está; ao anotar, dia e hora saem dele. */
    fun titulo(): String =
        if ((id != null || duplicado) && tipoAtual() != TipoDeItem.LISTA) texto.trim()
        else entendido().titulo()

    fun etapasAtuais(): List<String> = etapas ?: entendido().itens()

    fun diaAtual(): LocalDate =
        dia
            ?: entendido()
                .data()
                .orElse(
                    if (tipoAtual() == TipoDeItem.ESPERANDO) LocalDate.now().plusDays(2)
                    else LocalDate.now()
                )

    fun horaAtual(): LocalTime? = hora ?: entendido().hora().orElse(null)

    /** O app sugere, a pessoa decide: a caixa aparece para qualquer hora. */
    fun madrugadaAtual(): Boolean =
        Madrugada.pode(horaAtual()) && (madrugada ?: sugereMadrugada(horaAtual()))

    fun sugereMadrugada(hora: LocalTime?): Boolean {
        val tipo = tipoAtual()
        if (hora == null || tipo == TipoDeItem.ACORDAR) return false
        if (tipo == TipoDeItem.SONO) return hora < MANHA_CEDO
        return rotina != null && hora < MANHA_CEDO && hora < (acordar ?: FIM_DA_NOITE)
    }

    /** Sem uma dose própria, a do remédio de mesmo nome que já existe. */
    fun porcoesAtuais(cadastro: Cadastro): List<PorcaoEmEdicao> =
        porcoes
            ?: cadastro.doseDe(titulo()).porcoes().map {
                PorcaoEmEdicao(it.miligramas(), it.unidades(), null)
            }

    /** Nulo quando ninguém contou ainda. */
    fun tenho(porcao: PorcaoEmEdicao, cadastro: Cadastro): Int? =
        porcao.tenho
            ?: cadastro.resta(titulo(), porcao.miligramas)
            ?: cadastro.resta(nomeGuardado, porcao.miligramas)

    /** Só o que a pessoa contou agora. */
    fun contagem(): Map<BigDecimal, Int> =
        if (tipoAtual() != TipoDeItem.REMEDIO) emptyMap()
        else porcoes.orEmpty().mapNotNull { p -> p.tenho?.let { p.miligramas to it } }.toMap()

    fun faltaHora() = tipoAtual().exigeHora() && horaAtual() == null

    fun usaMaisOpcoes() =
        minutosAtuais() > 0 ||
            metodo != null ||
            etapasAtuais().isNotEmpty() ||
            prazo != null ||
            prioridade != Prioridade.NORMAL ||
            (rotina != null && rotina != NESTA_ROTINA)

    fun antecedenciaAtual(cadastro: Cadastro): Antecedencia =
        antecedencia ?: tipoAtual().antecedenciaInicial(cadastro.antecedenciaPadrao)

    fun minutosAtuais() =
        minutos?.takeIf { it > 0 || !tipoAtual().temHoraDeParar() }
            ?: entendido().minutos().takeIf { it > 0 }
            ?: if (tipoAtual() in COM_DURACAO_INICIAL) 60 else 0

    fun repeticaoAtual() =
        repeticao
            ?: when (tipoAtual()) {
                TipoDeItem.HABITO,
                TipoDeItem.REMEDIO,
                TipoDeItem.CUIDADO,
                TipoDeItem.ACORDAR,
                TipoDeItem.SONO -> Recorrencia.diaria().codigo()
                TipoDeItem.DATA_ESPECIAL -> Recorrencia.anual().codigo()
                else -> NAO_REPETE
            }

    /** Sem escolha, um lembrete vai para depois do próximo marco; uma tarefa fica sem hora. */
    fun quandoAtual(cadastro: Cadastro): String {
        quando?.let { return it }
        val lido = entendido()
        val marco = cadastro.marcos.firstOrNull()
        return when {
            lido.hora().isPresent || lido.data().isPresent -> ESCOLHER
            tipoAtual() == TipoDeItem.LEMBRETE && marco != null -> DEPOIS_DE + marco.id()
            tipoAtual() == TipoDeItem.LEMBRETE -> ESCOLHER
            else -> HOJE_SEM_HORA
        }
    }

    /** Sem hora, o item espera em Hoje e o app não chama. */
    fun temHora(cadastro: Cadastro): Boolean {
        val tipo = tipoAtual()
        val flexivel = tipo == TipoDeItem.TAREFA || tipo == TipoDeItem.LEMBRETE
        if (!flexivel && tipo != TipoDeItem.HABITO) return true
        if (rotina != null || !flexivel) return horaAtual() != null
        val escolha = quandoAtual(cadastro)
        return escolha.startsWith(DEPOIS_DE) || (escolha == ESCOLHER && horaAtual() != null)
    }

    /** Um plano por horário nos tipos que aceitam vários; nos outros, um só. */
    fun planos(cadastro: Cadastro): List<PlanoDeItem> {
        val tipo = tipoAtual()
        val base =
            PlanoDeItem.de(tipo, Titulo(titulo()))
                .avisando(antecedenciaAtual(cadastro))
                .com(detalhes(tipo, cadastro).descrevendo(descricao))
                .comEtapas(etapasAtuais())
        val horas = listOf(null) + if (tipo.variosHorarios()) maisHoras else listOf()
        val daRotina = rotina?.takeIf { it != NESTA_ROTINA }?.let { Id.de(it) }
        return horas.map {
            val quando =
                momento(tipo, it?.hora ?: horaAtual(), cadastro)
                    .deMadrugada(it?.madrugada ?: madrugadaAtual())
            base.quando(quando).naRotina(daRotina)
        }
    }

    private fun detalhes(tipo: TipoDeItem, cadastro: Cadastro): Detalhes {
        val nenhum = Detalhes.nenhum()
        return when (tipo) {
            TipoDeItem.TAREFA ->
                nenhum
                    .durando(minutosAtuais())
                    .ate(prazo)
                    .com(prioridade)
                    .focando(metodo?.let { MetodoDeFoco.de(it) })
            TipoDeItem.COMPROMISSO ->
                nenhum.durando(minutosAtuais()).saindo(preparo, trajeto).anotando(nota)
            TipoDeItem.MARCO,
            TipoDeItem.LAZER -> nenhum.durando(minutosAtuais())
            TipoDeItem.CONTA ->
                nenhum
                    .custando(Dinheiro.centavos(centavos))
                    .ate(if (repeticaoAtual() != NAO_REPETE) null else diaAtual())
            TipoDeItem.REMEDIO ->
                nenhum.tomando(
                    Dose.de(porcoesAtuais(cadastro).map { Porcao(it.miligramas, it.unidades) })
                )
            TipoDeItem.DESEJO -> nenhum.custando(Dinheiro.centavos(centavos))
            TipoDeItem.HABITO -> nenhum.durando(minutosAtuais()).anotando(nota)
            TipoDeItem.ESPERANDO -> nenhum.anotando(nota)
            else -> nenhum
        }
    }

    private fun momento(tipo: TipoDeItem, hora: LocalTime?, cadastro: Cadastro): Quando {
        val hoje = LocalDate.now()
        if (rotina != null) return noDiaCom(hoje, hora)
        val repeticao = Recorrencia.de(repeticaoAtual())
        val manha = cadastro.ritmo.manha()
        val noite = cadastro.ritmo.noite()
        return when (tipo) {
            TipoDeItem.LISTA,
            TipoDeItem.IDEIA -> Quando.semData()
            TipoDeItem.DESEJO ->
                if (esperar == 0) Quando.em(diaAtual(), hora ?: noite)
                else Quando.em(LocalDate.now().plusDays(esperar.toLong()), noite)
            TipoDeItem.CONTA,
            TipoDeItem.COMPROMISSO,
            TipoDeItem.MARCO,
            TipoDeItem.DATA_ESPECIAL,
            TipoDeItem.ESPERANDO -> Quando.em(diaAtual(), hora ?: manha).repetindo(repeticao)
            TipoDeItem.TAREFA,
            TipoDeItem.LEMBRETE ->
                flexivel(quandoAtual(cadastro), hora, cadastro, hoje).repetindoSe(repeticao)
            else -> noDiaCom(diaAtual(), hora).repetindo(repeticao)
        }
    }

    private fun noDiaCom(dia: LocalDate, hora: LocalTime?): Quando =
        if (hora == null) Quando.noDia(dia) else Quando.em(dia, hora)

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
            HOJE_SEM_HORA -> Quando.noDia(hoje)
            AMANHA -> Quando.noDia(hoje.plusDays(1))
            SEM_DATA -> Quando.semData()
            else -> noDiaCom(diaAtual(), hora)
        }
    }

    /** Uma cópia para mexer sem compromisso: voltar descarta. */
    fun copia(): Rascunho =
        restaurar(valores(), vocabulario).also { it.acordar = acordar }

    /** Os mesmos dados em um item novo. O original fica como está. */
    fun duplicar(): Rascunho =
        copia().apply {
            id = null
            duplicado = true
        }

    fun valores(): ArrayList<Any?> =
        arrayListOf(
            id,
            texto,
            tipo?.name,
            quando,
            dia?.toString(),
            hora?.toString(),
            ArrayList(maisHoras.map { "${it.hora}|${it.madrugada}" }),
            repeticao,
            minutos,
            preparo,
            trajeto,
            nota,
            prazo?.toString(),
            prioridade.name,
            metodo,
            centavos,
            porcoes?.let { lista ->
                ArrayList(lista.map { "${it.miligramas}|${it.unidades}|${it.tenho ?: ""}" })
            },
            esperar,
            etapas?.let { ArrayList(it) },
            rotina,
            antecedencia?.notificacao(),
            antecedencia?.alarme(),
            descricao,
            duplicado,
            madrugada,
            nomeGuardado,
        )

    companion object {
        fun de(item: Item, vocabulario: Vocabulario) =
            Rascunho(vocabulario).apply {
                val plano = item.plano()
                val campos = plano.detalhes()
                id = item.id().valor()
                texto = item.titulo()
                tipo = item.tipo()
                dia = plano.quando().dia().orElse(null)
                hora = plano.quando().hora().orElse(null)
                madrugada = plano.quando().madrugada().takeIf { it || cedo(hora) }
                esperar = 0
                quando =
                    plano.quando().depoisDe().map { DEPOIS_DE + it }.orElse(null)
                        ?: if (plano.quando().dia().isPresent) ESCOLHER else SEM_DATA
                repeticao = plano.quando().recorrencia().codigo()
                minutos = campos.minutos()
                preparo = campos.preparo()
                trajeto = campos.trajeto()
                nota = campos.nota()
                descricao = campos.descricao()
                prazo = campos.prazo().orElse(null)
                if (item.tipo() == TipoDeItem.CONTA && prazo != null) dia = prazo
                prioridade = campos.prioridade()
                metodo = campos.metodo().map { it.codigo() }.orElse(null)
                centavos = campos.valor().emCentavos()
                nomeGuardado = item.titulo()
                if (campos.dose().informada())
                    porcoes =
                        campos.dose().porcoes().map {
                            PorcaoEmEdicao(it.miligramas(), it.unidades(), null)
                        }
                etapas = plano.etapas()
                rotina = plano.rotina().map { it.valor() }.orElse(null)
                if (item.tipo().tocaNaHora()) antecedencia = plano.antecedencia()
            }

        fun restaurar(v: List<Any?>, vocabulario: Vocabulario) =
            Rascunho(vocabulario).apply {
                id = v[0] as String?
                texto = v[1] as String
                tipo = (v[2] as String?)?.let { TipoDeItem.valueOf(it) }
                quando = v[3] as String?
                dia = (v[4] as String?)?.let { LocalDate.parse(it) }
                hora = (v[5] as String?)?.let { LocalTime.parse(it) }
                maisHoras =
                    textos(v[6]).map {
                        Horario(
                            LocalTime.parse(it.substringBefore('|')),
                            it.substringAfter('|').toBoolean(),
                        )
                    }
                repeticao = v[7] as String?
                minutos = v[8] as Int?
                preparo = v[9] as Int
                trajeto = v[10] as Int
                nota = v[11] as String
                prazo = (v[12] as String?)?.let { LocalDate.parse(it) }
                prioridade = Prioridade.valueOf(v[13] as String)
                metodo = v[14] as String?
                centavos = v[15] as Long
                porcoes = v[16]?.let { lista -> textos(lista).map(::porcao) }
                esperar = v[17] as Int
                etapas = v[18]?.let { textos(it) }
                rotina = v[19] as String?
                antecedencia = (v[20] as Int?)?.let { Antecedencia.de(it, v[21] as Int) }
                descricao = v[22] as String
                duplicado = v[23] as Boolean
                madrugada = v[24] as Boolean?
                nomeGuardado = v[25] as String
            }

        private fun porcao(salva: String): PorcaoEmEdicao {
            val (miligramas, unidades, tenho) = salva.split('|')
            return PorcaoEmEdicao(BigDecimal(miligramas), unidades.toInt(), tenho.toIntOrNull())
        }

        private fun textos(salvo: Any?): List<String> =
            (salvo as List<*>).filterIsInstance<String>()

        /** Sobrevive a girar a tela e a trocar de aplicativo. */
        fun salvo(vocabulario: Vocabulario): Saver<Rascunho, Any> =
            listSaver(save = { it.valores() }, restore = { restaurar(it, vocabulario) })

        fun listaSalva(vocabulario: Vocabulario): Saver<MutableState<List<Rascunho>>, Any> =
            listSaver(
                save = { estado -> estado.value.map { it.valores() } },
                restore = { lista -> mutableStateOf(lista.map { restaurar(it, vocabulario) }) },
            )
    }
}

/** Remédio e cuidados costumam ter mais de um horário no mesmo dia. */
fun TipoDeItem.variosHorarios() = this == TipoDeItem.REMEDIO || this == TipoDeItem.CUIDADO
