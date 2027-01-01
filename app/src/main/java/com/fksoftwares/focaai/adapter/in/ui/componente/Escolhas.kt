@file:OptIn(ExperimentalMaterial3Api::class)

package com.fksoftwares.focaai.adapter.`in`.ui.componente

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.domain.shared.Dinheiro
import com.fksoftwares.focaai.domain.shared.Madrugada
import com.fksoftwares.focaai.domain.shared.Recorrencia
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

/** Uma linha do formulário que abre as alternativas em uma lista. */
@Composable
fun <T> EscolhaEmLista(
    icone: ImageVector,
    rotulo: String,
    opcoes: List<Opcao<T>>,
    escolhida: T?,
    aoEscolher: (T) -> Unit,
) {
    var aberto by remember { mutableStateOf(false) }
    LinhaDeEscolha(icone, rotulo, opcoes.firstOrNull { it.valor == escolhida }?.nome.orEmpty()) {
        aberto = true
    }
    if (aberto)
        AlertDialog(
            onDismissRequest = { aberto = false },
            title = { Text(rotulo, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ListaDeOpcoes(opcoes, escolhida) {
                        aberto = false
                        aoEscolher(it)
                    }
                }
            },
            confirmButton = { BotaoDeTexto(t(R.string.cancelar)) { aberto = false } },
        )
}

/** Como [EscolhaEmLista], para mais de uma opção. O campo fechado mostra as escolhidas. */
@Composable
fun EscolhaDeVarios(
    icone: ImageVector,
    rotulo: String,
    opcoes: List<Opcao<String>>,
    escolhidas: List<String>,
    vazio: String,
    aoMudar: (List<String>) -> Unit,
) {
    var aberto by rememberSaveable { mutableStateOf(false) }
    val nomes = opcoes.filter { it.valor in escolhidas }.joinToString(", ") { it.nome }
    LinhaDeEscolha(icone, rotulo, nomes.ifEmpty { vazio }) { aberto = true }
    if (!aberto) return
    AlertDialog(
        onDismissRequest = { aberto = false },
        title = { Text(rotulo, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                opcoes.forEach { opcao ->
                    OpcaoComCaixa(opcao, opcao.valor in escolhidas) { sim ->
                        aoMudar(if (sim) escolhidas + opcao.valor else escolhidas - opcao.valor)
                    }
                }
            }
        },
        confirmButton = { BotaoDeTexto(t(R.string.pronto)) { aberto = false } },
    )
}

@Composable
private fun OpcaoComCaixa(opcao: Opcao<String>, marcada: Boolean, aoMudar: (Boolean) -> Unit) =
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(marcada, role = Role.Checkbox, onValueChange = aoMudar),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Checkbox(marcada, null)
        Column {
            Text(opcao.nome, style = MaterialTheme.typography.bodyLarge)
            opcao.explicacao?.let { Apoio(it) }
        }
    }

/** Um campo que se escolhe tocando, nunca digitando. */
@Composable
fun LinhaDeEscolha(
    icone: ImageVector,
    rotulo: String,
    valor: String,
    modifier: Modifier = Modifier,
    aoLimpar: (() -> Unit)? = null,
    aoTocar: () -> Unit,
) {
    Surface(
        aoTocar,
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Row(
            Modifier.heightIn(min = 62.dp).padding(start = 18.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(icone, null, tint = MaterialTheme.colorScheme.primary)
            Text(rotulo, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(
                valor,
                Modifier.weight(1f, fill = false)
                    .padding(vertical = 8.dp)
                    .padding(end = if (aoLimpar == null) 10.dp else 0.dp),
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.End,
            )
            if (aoLimpar != null)
                IconButton(aoLimpar) { Icon(Icons.Rounded.Close, t(R.string.tirar_x, rotulo)) }
        }
    }
}

@Composable
fun EscolhaDeDia(
    dia: LocalDate?,
    rotulo: String = t(R.string.dia),
    opcional: Boolean = false,
    aoEscolher: (LocalDate?) -> Unit,
) {
    var aberto by remember { mutableStateOf(false) }
    LinhaDeEscolha(
        Icons.Rounded.CalendarMonth,
        rotulo,
        dia?.curto() ?: t(R.string.sem_dia),
        aoLimpar = if (opcional && dia != null) ({ aoEscolher(null) }) else null,
    ) {
        aberto = true
    }
    if (aberto) {
        val inicial = (dia ?: LocalDate.now()).atStartOfDay().toInstant(ZoneOffset.UTC)
        val estado = rememberDatePickerState(initialSelectedDateMillis = inicial.toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { aberto = false },
            confirmButton = {
                TextButton({
                    estado.selectedDateMillis?.let {
                        aoEscolher(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    aberto = false
                }) {
                    Text(t(R.string.pronto))
                }
            },
            dismissButton = { TextButton({ aberto = false }) { Text(t(R.string.cancelar)) } },
        ) {
            DatePicker(estado)
        }
    }
}

@Composable
fun EscolhaDeHora(
    rotulo: String,
    hora: LocalTime?,
    opcional: Boolean = false,
    vazio: String = t(R.string.sem_hora),
    sugestao: LocalTime = proximaHoraCheia(),
    aoEscolher: (LocalTime?) -> Unit,
) {
    var aberto by remember { mutableStateOf(false) }
    LinhaDeEscolha(
        Icons.Rounded.Schedule,
        rotulo,
        hora?.texto() ?: vazio,
        aoLimpar = if (opcional && hora != null) ({ aoEscolher(null) }) else null,
    ) {
        aberto = true
    }
    if (aberto)
        DialogoDeHora(rotulo, hora ?: sugestao, { aberto = false }) {
            aoEscolher(it)
            aberto = false
        }
}

/**
 * Diz que a hora é a madrugada que fecha o dia, e mostra quando vai tocar de verdade. À tarde e à
 * noite não há o que perguntar, e ela some.
 *
 * @param dia nulo quando o item se repete nos dias de uma rotina
 */
@Composable
fun CaixaDeMadrugada(
    marcada: Boolean,
    hora: LocalTime,
    dia: LocalDate?,
    aoMudar: (Boolean) -> Unit,
) {
    if (!Madrugada.pode(hora)) return
    Column {
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(marcada, role = Role.Checkbox, onValueChange = aoMudar),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Checkbox(marcada, null, Modifier.padding(start = 12.dp))
            Text(t(R.string.de_madrugada_no_fim_do_dia), style = MaterialTheme.typography.bodyLarge)
        }
        if (marcada)
            Apoio(
                if (dia == null) t(R.string.toca_as_x_do_dia_seguinte, hora.texto())
                else t(R.string.toca_x_as_x, dia.plusDays(1).curto(), hora.texto())
            )
    }
}

fun proximaHoraCheia(): LocalTime =
    LocalTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0)

@Composable
fun DialogoDeHora(
    titulo: String,
    inicial: LocalTime,
    aoFechar: () -> Unit,
    aoEscolher: (LocalTime) -> Unit,
) {
    val estado = rememberTimePickerState(inicial.hour, inicial.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(titulo, style = MaterialTheme.typography.titleMedium) },
        text = {
            Box(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center,
            ) {
                TimePicker(estado)
            }
        },
        confirmButton = {
            TextButton({ aoEscolher(LocalTime.of(estado.hour, estado.minute)) }) {
                Text(t(R.string.pronto))
            }
        },
        dismissButton = { TextButton(aoFechar) { Text(t(R.string.cancelar)) } },
    )
}

/** R$ 99.999,99. */
private const val MAIOR_VALOR = 9_999_999L

/** Teclado próprio: o valor já nasce em reais e centavos, sem vírgula para digitar. */
@Composable
fun DialogoDeValor(
    titulo: String,
    aoFechar: () -> Unit,
    inicial: Long = 0,
    aoEscolher: (Long) -> Unit,
) {
    var centavos by remember { mutableLongStateOf(inicial) }
    /** O valor que já existia continua à vista; o primeiro número digitado toma o lugar dele. */
    var intacto by remember { mutableStateOf(true) }
    fun digitar(tecla: String) {
        val atual = if (intacto) 0 else centavos
        val novo = if (tecla == "00") atual * 100 else atual * 10 + tecla.toLong()
        if (novo <= MAIOR_VALOR) centavos = novo
        intacto = false
    }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(titulo, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    Dinheiro.centavos(centavos).texto(),
                    style = MaterialTheme.typography.headlineLarge,
                )
                Teclado(::digitar) {
                    centavos /= 10
                    intacto = false
                }
            }
        },
        confirmButton = {
            TextButton({ aoEscolher(centavos) }, enabled = centavos > 0) {
                Text(t(R.string.pronto))
            }
        },
        dismissButton = { TextButton(aoFechar) { Text(t(R.string.cancelar)) } },
    )
}

/** Os números do app. Nada de teclado do aparelho por cima da tela. */
@Composable
fun Teclado(aoDigitar: (String) -> Unit, aoApagar: () -> Unit) =
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
        ).forEach { fila ->
            FilaDeTeclas(fila, aoDigitar)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tecla("00", Modifier.weight(1f)) { aoDigitar("00") }
            Tecla("0", Modifier.weight(1f)) { aoDigitar("0") }
            Surface(
                aoApagar,
                Modifier.weight(1f).heightIn(min = 52.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.Backspace, t(R.string.apagar))
                }
            }
        }
    }

@Composable
private fun FilaDeTeclas(teclas: List<String>, aoTocar: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        teclas.forEach { Tecla(it, Modifier.weight(1f)) { aoTocar(it) } }
    }
}

@Composable
private fun Tecla(texto: String, modifier: Modifier, aoTocar: () -> Unit) {
    Surface(
        aoTocar,
        modifier.heightIn(min = 52.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(texto, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
fun EscolhaDeRepeticao(
    codigo: String,
    dia: LocalDate,
    podeNaoRepetir: Boolean = true,
    aoEscolher: (String) -> Unit,
) {
    val atual = Recorrencia.de(codigo)
    val semanal = atual.dias().isNotEmpty()
    val opcoes =
        listOfNotNull(
            if (podeNaoRepetir) Opcao("NENHUMA", t(R.string.nao_repete)) else null,
            Opcao("DIARIA", t(R.string.todo_dia)),
            Opcao("SEMANAL", t(R.string.dias_da_semana)),
            Opcao("MENSAL", t(R.string.todo_mes)),
        )
    EscolhaEmLista(
        Icons.Rounded.Repeat,
        t(R.string.repetir),
        opcoes,
        if (semanal) "SEMANAL" else codigo,
    ) {
        aoEscolher(
            if (it != "SEMANAL") it
            else if (semanal) codigo
            else Recorrencia.nosDias(setOf(dia.dayOfWeek)).codigo()
        )
    }
    if (semanal)
        DiasDaSemana(atual.dias()) { dias ->
            if (dias.isNotEmpty()) aoEscolher(Recorrencia.nosDias(dias).codigo())
        }
}

@Composable
fun DiasDaSemana(escolhidos: Set<DayOfWeek>, aoMudar: (Set<DayOfWeek>) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        DayOfWeek.entries.forEach { dia ->
            val marcado = dia in escolhidos
            val nome = dia.nome()
            Box(
                Modifier.weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .clickable { aoMudar(if (marcado) escolhidos - dia else escolhidos + dia) }
                    .semantics {
                        contentDescription = nome
                        selected = marcado
                    },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    Modifier.size(38.dp),
                    shape = CircleShape,
                    color =
                        if (marcado) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            dia.letra(),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EscolhaDeValor(
    rotulo: String,
    centavos: Long,
    vazio: String = t(R.string.nao_sei),
    aoEscolher: (Long) -> Unit,
) {
    var aberto by remember { mutableStateOf(false) }
    LinhaDeEscolha(
        Icons.Rounded.Payments,
        rotulo,
        if (centavos == 0L) vazio else Dinheiro.centavos(centavos).texto(),
        aoLimpar = if (centavos > 0) ({ aoEscolher(0) }) else null,
    ) {
        aberto = true
    }
    if (aberto)
        DialogoDeValor(rotulo, { aberto = false }, centavos) {
            aoEscolher(it)
            aberto = false
        }
}
