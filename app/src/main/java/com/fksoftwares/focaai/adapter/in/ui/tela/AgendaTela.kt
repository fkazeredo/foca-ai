package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.dia.Dia
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import com.fksoftwares.focaai.domain.dia.Sobreposicao
import com.fksoftwares.focaai.domain.historico.Periodo
import com.fksoftwares.focaai.domain.historico.Periodo.Tamanho
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

private val AlturaDaHora = 60.dp
private val LarguraDaHora = 52.dp
private val AlturaMinima = 30.dp

/** Até as 4:00 do dia seguinte quando há algo de madrugada, ou mais, se ele for mais tarde. */
private const val FIM_DA_NOITE = 28

/** Para a frente, o que vem; para trás, o que já foi feito. */
@Composable
fun AgendaTela(ambiente: Ambiente, navegador: Navegador, inicio: String?) {
    var passado by rememberSaveable { mutableStateOf(inicio == "passado") }
    val escolha: LazyListScope.() -> Unit = {
        item(key = "periodo-da-agenda") {
            Segmentos(
                listOf(false to t(R.string.vem_ai), true to t(R.string.ja_foi)),
                passado,
                Modifier.alvo("ja-foi"),
            ) {
                passado = it
            }
        }
    }
    if (passado) HistoricoTela(ambiente, navegador, escolha)
    else VemAi(ambiente, navegador, escolha)
}

@Composable
private fun VemAi(
    ambiente: Ambiente,
    navegador: Navegador,
    escolha: LazyListScope.() -> Unit,
) {
    var dia by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var tamanho by rememberSaveable { mutableStateOf(Tamanho.DIA) }
    val carregado = if (tamanho == Tamanho.MES) mesInteiro(dia) else Periodo.semana(dia)
    LifecycleResumeEffect(ambiente, dia, tamanho) {
        ambiente.agenda.carregar(carregado)
        onPauseOrDispose {}
    }
    val dias = ambiente.agenda.dias().observar().orEmpty()
    val aberto = dias.firstOrNull { it.data() == dia }
    val sobreposicoes =
        ambiente.agenda.sobreposicoes().observar().orEmpty().filter {
            !it.acabou(LocalDateTime.now())
        }
    fun andar(passo: Long) {
        dia =
            when (tamanho) {
                Tamanho.DIA -> dia.plusDays(passo)
                Tamanho.SEMANA -> dia.plusWeeks(passo)
                else -> dia.plusMonths(passo)
            }
    }
    PaginaDeAba(t(R.string.agenda), navegador, acoes = { Lupa(navegador) }) {
        escolha()
        item(key = "modo") {
            Segmentos(
                listOf(
                    Tamanho.DIA to t(R.string.dia),
                    Tamanho.SEMANA to t(R.string.semana),
                    Tamanho.MES to t(R.string.mes),
                ),
                tamanho,
            ) {
                tamanho = it
            }
        }
        item(key = "periodo") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton({ andar(-1) }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, t(R.string.anterior))
                }
                Text(
                    dia.mes(),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center,
                )
                if (dia != LocalDate.now()) BotaoDeTexto(t(R.string.hoje)) { dia = LocalDate.now() }
                IconButton({ andar(1) }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, t(R.string.proximo))
                }
            }
        }
        if (tamanho == Tamanho.MES) item(key = "mes") { GradeDoMes(dias, dia) { dia = it } }
        else item(key = "semana") { FaixaDaSemana(dias, dia) { dia = it } }
        if (tamanho != Tamanho.SEMANA && aberto != null)
            item(key = "feriado") {
                LinhaDoFeriado(aberto.data(), aberto.feriado().orElse(null), navegador)
            }
        if (tamanho == Tamanho.SEMANA) semana(dias, navegador)
        else if (aberto != null)
            diaAberto(aberto, sobreposicoes.filter { it.dia() == dia }, tamanho, navegador)
    }
}

private val Dia.comHora
    get() = itens().filter { it.comeca().isPresent }

/** Semanas completas, para a grade do mês fechar em sete colunas. */
private fun mesInteiro(dia: LocalDate): Periodo = Periodo.mes(dia)

private fun LazyListScope.diaAberto(
    dia: Dia,
    sobreposicoes: List<Sobreposicao>,
    tamanho: Tamanho,
    navegador: Navegador,
) {
    val semHora = dia.itens().filter { it.comeca().isEmpty }
    if (sobreposicoes.isNotEmpty())
        item(key = "sobreposicoes") {
            LinhaDasSobreposicoes(sobreposicoes, "sobreposicoes/${dia.data()}", navegador)
        }
    if (semHora.isNotEmpty())
        item(key = "sem-hora") {
            GrupoDeLinhas(semHora) { item ->
                Linha(
                    item.titulo(),
                    detalhe = t(R.string.sem_hora_marcada),
                    riscado = !item.aberto(),
                    aoTocar = { navegador.ir(item.rota()) },
                    fim = { Seta() },
                )
            }
        }
    if (tamanho == Tamanho.MES) {
        if (dia.comHora.isNotEmpty())
            item(key = "lista") { ListaDoDia(dia, navegador) }
        else if (semHora.isEmpty())
            item(key = "livre") { Apoio(t(R.string.nada_marcado_em_x, dia.data().curto())) }
    } else item(key = "horas-${dia.data()}") { LinhaDoTempo(dia, navegador) }
}

private fun LazyListScope.semana(dias: List<Dia>, navegador: Navegador) {
    dias.filter { it.itens().isNotEmpty() || it.feriado().isPresent }.forEach { dia ->
        item(key = "titulo-${dia.data()}") {
            val data = dia.data().curto()
            Secao(dia.feriado().orElse(null)?.let { "$data, ${it.chamado()}" } ?: data)
        }
        if (dia.itens().isNotEmpty())
            item(key = "dia-${dia.data()}") { ListaDoDia(dia, navegador) }
    }
    if (dias.isNotEmpty() && dias.all { it.itens().isEmpty() })
        item(key = "semana-livre") { Apoio(t(R.string.nada_marcado_nesta_semana)) }
}

@Composable
private fun ListaDoDia(dia: Dia, navegador: Navegador) {
    GrupoDeLinhas(dia.itens()) { item ->
        Linha(
            item.titulo(),
            detalhe =
                horario(item),
            riscado = !item.aberto(),
            aoTocar = { navegador.ir(item.rota()) },
            inicio = {
                Surface(
                    Modifier.size(12.dp),
                    shape = CircleShape,
                    color = item.tipo().par().texto,
                ) {}
            },
            fim = { Seta() },
        )
    }
}

@Composable
fun horario(item: ItemDoDia): String {
    val comeca = item.comeca().orElse(null)?.hora() ?: return t(R.string.sem_hora)
    val termina = item.termina().orElse(null)?.hora() ?: return comeca
    return t(R.string.hora_ate_hora, comeca, termina)
}

@Composable
private fun FaixaDaSemana(dias: List<Dia>, escolhido: LocalDate, aoEscolher: (LocalDate) -> Unit) {
    Row(Modifier.fillMaxWidth()) {
        Periodo.semana(escolhido).dias().forEach { data ->
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    data.dayOfWeek.letra(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                NumeroDoDia(data, data == escolhido, true, ocupado(dias, data)) { aoEscolher(data) }
            }
        }
    }
}

private fun ocupado(dias: List<Dia>, data: LocalDate) =
    dias.firstOrNull { it.data() == data }?.itens()?.isNotEmpty() == true

@Composable
private fun GradeDoMes(dias: List<Dia>, escolhido: LocalDate, aoEscolher: (LocalDate) -> Unit) {
    val mes = Periodo.mes(escolhido)
    val primeira = Periodo.semana(mes.inicio()).inicio()
    val semanas = ChronoUnit.WEEKS.between(primeira, Periodo.semana(mes.fim()).inicio()).toInt() + 1
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row {
            DayOfWeek.entries.forEach {
                Text(
                    it.letra(),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        repeat(semanas) { semana ->
            Row {
                repeat(7) { coluna ->
                    val data = primeira.plusDays((semana * 7 + coluna).toLong())
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        NumeroDoDia(
                            data,
                            data == escolhido,
                            mes.contem(data),
                            ocupado(dias, data),
                        ) {
                            aoEscolher(data)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumeroDoDia(
    data: LocalDate,
    escolhido: Boolean,
    doMes: Boolean,
    ocupado: Boolean,
    aoTocar: () -> Unit,
) {
    val esquema = MaterialTheme.colorScheme
    val descricao = if (ocupado) t(R.string.dia_com_itens, data.longo()) else data.longo()
    Column(
        Modifier.clip(MaterialTheme.shapes.small)
            .clickable(onClick = aoTocar)
            .semantics {
                contentDescription = descricao
            }
            .size(width = 44.dp, height = 54.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            Modifier.size(42.dp),
            shape = CircleShape,
            color =
                when {
                    escolhido -> esquema.primary
                    data == LocalDate.now() -> esquema.primaryContainer
                    else -> Color.Transparent
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    data.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    color =
                        when {
                            escolhido -> esquema.onPrimary
                            doMes -> esquema.onSurface
                            else -> esquema.outline
                        },
                )
            }
        }
        Surface(
            Modifier.padding(top = 3.dp).size(6.dp),
            shape = CircleShape,
            color = if (ocupado) cores.compromisso.texto else Color.Transparent,
        ) {}
    }
}

/** O dia em escala: a altura de cada bloco é a duração. Blocos que se sobrepõem dividem a largura. */
@Composable
private fun LinhaDoTempo(dia: Dia, navegador: Navegador) {
    val itens = dia.comHora
    val doDia = itens.map { it.comeca().get() }.filter { it.toLocalDate() == dia.data() }
    val primeira = minOf(8, doDia.minOfOrNull { it.hour } ?: 8)
    val base = dia.data().atTime(primeira, 0)
    val passaDaMeiaNoite = doDia.size < itens.size
    val ultima = itens.maxOfOrNull { horasDesde(dia.data(), it) + 1 } ?: 0
    val horas = (if (passaDaMeiaNoite) maxOf(FIM_DA_NOITE, ultima) else 24) - primeira
    val colunas = distribuir(itens)
    Box(
        Modifier.fillMaxWidth().alvo("agenda-dia").requiredHeight(AlturaDaHora * horas)
    ) {
        repeat(horas) { indice ->
            Row(
                Modifier.fillMaxWidth().offset(y = AlturaDaHora * indice),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "%02d:00".format((primeira + indice) % 24),
                    Modifier.width(LarguraDaHora),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        itens.forEachIndexed { indice, item ->
            val (coluna, total) = colunas[indice]
            BlocoDaAgenda(item, base, base.plusHours(horas.toLong()), coluna, total) {
                navegador.ir(item.rota())
            }
        }
        if (dia.data() == LocalDate.now()) MarcaDeAgora(base)
    }
}

private fun horasDesde(data: LocalDate, item: ItemDoDia) =
    ChronoUnit.HOURS.between(data.atStartOfDay(), item.comeca().get()).toInt()

private fun distribuir(itens: List<ItemDoDia>): List<Pair<Int, Int>> {
    fun fim(item: ItemDoDia) = item.termina().orElse(item.comeca().get().plusMinutes(30))
    val colunas = itens.map { 0 }.toMutableList()
    itens.forEachIndexed { indice, item ->
        val ocupadas =
            (0 until indice)
                .filter { fim(itens[it]).isAfter(item.comeca().get()) }
                .map { colunas[it] }
        colunas[indice] = generateSequence(0) { it + 1 }.first { it !in ocupadas }
    }
    return itens.mapIndexed { indice, item ->
        val vizinhas =
            itens.indices.filter {
                itens[it].comeca().get().isBefore(fim(item)) &&
                    fim(itens[it]).isAfter(item.comeca().get())
            }
        colunas[indice] to vizinhas.maxOf { colunas[it] } + 1
    }
}

private fun alturaDe(minutos: Long): Dp = AlturaDaHora * (minutos / 60f)

@Composable
private fun BlocoDaAgenda(
    item: ItemDoDia,
    base: LocalDateTime,
    fimDoDia: LocalDateTime,
    coluna: Int,
    total: Int,
    aoTocar: () -> Unit,
) {
    val comeca = item.comeca().get()
    val termina = item.termina().orElse(comeca.plusMinutes(30))
    val topo = alturaDe(Duration.between(base, comeca).toMinutes())
    val ateOFim = if (termina.isAfter(fimDoDia)) fimDoDia else termina
    val altura = max(AlturaMinima, alturaDe(Duration.between(comeca, ateOFim).toMinutes()) - 3.dp)
    Row(
        Modifier.fillMaxWidth().padding(start = LarguraDaHora).offset(y = topo + 2.dp)
    ) {
        repeat(total) { indice ->
            if (indice != coluna) Box(Modifier.weight(1f))
            else
                Surface(
                    aoTocar,
                    Modifier.weight(1f).padding(end = 3.dp).requiredHeight(altura),
                    shape = MaterialTheme.shapes.extraSmall,
                    color = item.tipo().par().fundo,
                    contentColor = item.tipo().par().texto,
                ) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                        Text(
                            item.titulo(),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (altura >= 50.dp)
                            Text(
                                t(R.string.hora_ate_hora, comeca.hora(), termina.hora()),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                    }
                }
        }
    }
}

@Composable
private fun MarcaDeAgora(base: LocalDateTime) {
    val minutos = Duration.between(base, LocalDateTime.now()).toMinutes()
    if (minutos < 0) return
    Row(
        Modifier.fillMaxWidth()
            .padding(start = LarguraDaHora - 6.dp)
            .offset(y = alturaDe(minutos)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            Modifier.size(12.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.onSurface,
        ) {}
        HorizontalDivider(
            Modifier.heightIn(min = 2.dp),
            thickness = 2.dp,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
