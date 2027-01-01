@file:OptIn(ExperimentalMaterial3Api::class)

package com.fksoftwares.focaai.adapter.`in`.ui.componente

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.fksoftwares.focaai.domain.item.Antecedencia
import com.fksoftwares.focaai.domain.shared.Dinheiro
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
 * Diz que a hora é a madrugada que fecha o dia, e mostra quando vai tocar de verdade.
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

@Composable
fun EscolhaDeDuracao(
    rotulo: String,
    minutos: Int,
    opcoes: List<Int>,
    icone: ImageVector = Icons.Rounded.Timelapse,
    vazio: String = t(R.string.nao_sei),
    aoEscolher: (Int) -> Unit,
) {
    var aberto by remember { mutableStateOf(false) }
    LinhaDeEscolha(
        icone,
        rotulo,
        if (minutos == 0) vazio else duracao(minutos.toLong()),
        aoLimpar = if (minutos > 0) ({ aoEscolher(0) }) else null,
    ) {
        aberto = true
    }
    if (aberto)
        DialogoDeMinutos(rotulo, minutos, opcoes, { aberto = false }) {
            aoEscolher(it)
            aberto = false
        }
}

@Composable
fun DialogoDeMinutos(
    titulo: String,
    inicial: Int,
    opcoes: List<Int>,
    aoFechar: () -> Unit,
    aoEscolher: (Int) -> Unit,
) {
    var valor by remember { mutableIntStateOf(if (inicial == 0) opcoes.first() else inicial) }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(titulo, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    FilledTonalIconButton(
                        { valor = maxOf(1, if (valor <= 5) valor - 1 else valor - 5) },
                        Modifier.size(56.dp),
                    ) {
                        Icon(Icons.Rounded.Remove, t(R.string.menos))
                    }
                    Text(duracao(valor.toLong()), style = MaterialTheme.typography.headlineMedium)
                    FilledTonalIconButton(
                        { valor = minOf(720, if (valor < 5) valor + 1 else valor + 5) },
                        Modifier.size(56.dp),
                    ) {
                        Icon(Icons.Rounded.Add, t(R.string.mais))
                    }
                }
                AtalhosDeDuracao(opcoes, valor) { valor = it }
            }
        },
        confirmButton = { TextButton({ aoEscolher(valor) }) { Text(t(R.string.pronto)) } },
        dismissButton = { TextButton(aoFechar) { Text(t(R.string.cancelar)) } },
    )
}

@Composable
private fun AtalhosDeDuracao(opcoes: List<Int>, valor: Int, aoEscolher: (Int) -> Unit) {
    val esquema = MaterialTheme.colorScheme
    opcoes.chunked(3).forEach { fila ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            fila.forEach { minutos ->
                val marcado = minutos == valor
                Surface(
                    { aoEscolher(minutos) },
                    Modifier.weight(1f).heightIn(min = 48.dp).semantics { selected = marcado },
                    shape = MaterialTheme.shapes.extraSmall,
                    color = if (marcado) esquema.primary else esquema.surfaceContainerHighest,
                    contentColor = if (marcado) esquema.onPrimary else esquema.onSurface,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            duracao(minutos.toLong()),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
            repeat(3 - fila.size) { Spacer(Modifier.weight(1f)) }
        }
    }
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
                listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
                    .forEach { fila -> FilaDeTeclas(fila) { digitar(it) } }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tecla("00", Modifier.weight(1f)) { digitar("00") }
                    Tecla("0", Modifier.weight(1f)) { digitar("0") }
                    Surface(
                        {
                            centavos /= 10
                            intacto = false
                        },
                        Modifier.weight(1f).heightIn(min = 56.dp),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.Backspace, t(R.string.apagar))
                        }
                    }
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
        modifier.heightIn(min = 56.dp),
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

/** Quanto antes avisar. Não há o que escolher para a hora: nela, os dois tocam. */
@Composable
fun EscolhaDeAntecedencia(antecedencia: Antecedencia, aoEscolher: (Antecedencia) -> Unit) {
    val notificacao = antecedencia.notificacao()
    val alarme = antecedencia.alarme()
    Text(t(R.string.avisos), style = MaterialTheme.typography.titleSmall)
    EscolhaDeDuracao(
        t(R.string.notificacao_antes),
        notificacao,
        listOf(5, 10, 15, 30, 60),
        Icons.Rounded.Notifications,
        t(R.string.sem_aviso),
    ) {
        aoEscolher(Antecedencia.de(it, alarme))
    }
    EscolhaDeDuracao(
        t(R.string.alarme_antes),
        alarme,
        listOf(5, 10, 15, 30, 60),
        Icons.Rounded.Alarm,
        t(R.string.sem_aviso),
    ) {
        aoEscolher(Antecedencia.de(notificacao, it))
    }
    Apoio(t(R.string.na_hora_a_notificacao_e_o))
}

/** Para vencimentos e datas, minutos não ajudam: a antecedência é em dias. */
@Composable
fun EscolhaDeDiasAntes(antecedencia: Antecedencia, aoEscolher: (Antecedencia) -> Unit) {
    val notificacao = antecedencia.notificacaoEmDias()
    val alarme = antecedencia.alarmeEmDias()
    Text(t(R.string.avisos), style = MaterialTheme.typography.titleSmall)
    EscolhaEmLista(
        Icons.Rounded.Notifications,
        t(R.string.notificacao_antes),
        diasAntes(),
        notificacao,
    ) {
        aoEscolher(Antecedencia.emDias(it, alarme))
    }
    EscolhaEmLista(Icons.Rounded.Alarm, t(R.string.alarme_antes), diasAntes(), alarme) {
        aoEscolher(Antecedencia.emDias(notificacao, it))
    }
    Apoio(t(R.string.no_dia_a_notificacao_e_o))
}

@Composable
private fun diasAntes(): List<Opcao<Int>> =
    listOf(Opcao(0, t(R.string.sem_aviso)), Opcao(1, t(R.string.n_1_dia_antes))) +
        listOf(2, 3, 5, 7).map { Opcao(it, t(R.string.x_dias_antes, it)) }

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
