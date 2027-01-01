package com.fksoftwares.focaai.adapter.`in`.ui.componente

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shower
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.runtime.Composable
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.tema.Par
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import com.fksoftwares.focaai.domain.dia.Relevancia
import com.fksoftwares.focaai.domain.item.Grupo
import com.fksoftwares.focaai.domain.item.TipoDeItem


fun TipoDeItem.icone() =
    when (this) {
        TipoDeItem.TAREFA -> Icons.Rounded.CheckBox
        TipoDeItem.HABITO -> Icons.Rounded.Loop
        TipoDeItem.ESTUDO -> Icons.Rounded.School
        TipoDeItem.CASA -> Icons.Rounded.CleaningServices
        TipoDeItem.PET -> Icons.Rounded.Pets
        TipoDeItem.ACADEMIA -> Icons.Rounded.FitnessCenter
        TipoDeItem.REFEICAO -> Icons.Rounded.Restaurant
        TipoDeItem.HIGIENE -> Icons.Rounded.Shower
        TipoDeItem.COMPROMISSO -> Icons.Rounded.Event
        TipoDeItem.MARCO -> Icons.Rounded.Flag
        TipoDeItem.DATA_ESPECIAL -> Icons.Rounded.Cake
        TipoDeItem.LEMBRETE -> Icons.Rounded.Notifications
        TipoDeItem.CONTA -> Icons.Rounded.Payments
        TipoDeItem.ESPERANDO -> Icons.Rounded.HourglassTop
        TipoDeItem.REMEDIO -> Icons.Rounded.Medication
        TipoDeItem.CUIDADO -> Icons.Rounded.LocalDrink
        TipoDeItem.ACORDAR -> Icons.Rounded.WbSunny
        TipoDeItem.SONO -> Icons.Rounded.Bedtime
        TipoDeItem.LAZER -> Icons.Rounded.SportsEsports
        TipoDeItem.LISTA -> Icons.AutoMirrored.Rounded.FormatListBulleted
        TipoDeItem.DESEJO -> Icons.Rounded.Savings
        TipoDeItem.IDEIA -> Icons.Rounded.Lightbulb
    }

@Composable
fun TipoDeItem.par(): Par =
    when (grupo()) {
        Grupo.FAZER -> cores.tarefa
        Grupo.AGENDA -> cores.compromisso
        Grupo.LEMBRAR -> cores.alarme
        Grupo.CUIDAR -> cores.rotina
        Grupo.PARA_DEPOIS -> cores.compra
    }

@Composable
fun Grupo.nome(): String =
    when (this) {
        Grupo.FAZER -> t(R.string.fazer)
        Grupo.AGENDA -> t(R.string.na_agenda)
        Grupo.LEMBRAR -> t(R.string.lembrar)
        Grupo.CUIDAR -> t(R.string.cuidar_de_mim)
        Grupo.PARA_DEPOIS -> t(R.string.para_depois)
    }

@Composable
fun TipoDeItem.nome(): String =
    when (this) {
        TipoDeItem.TAREFA -> t(R.string.tarefa)
        TipoDeItem.HABITO -> t(R.string.habito)
        TipoDeItem.ESTUDO -> t(R.string.estudo)
        TipoDeItem.CASA -> t(R.string.rotinas_de_casa)
        TipoDeItem.PET -> t(R.string.animal_de_estimacao)
        TipoDeItem.ACADEMIA -> t(R.string.academia)
        TipoDeItem.REFEICAO -> t(R.string.refeicao)
        TipoDeItem.HIGIENE -> t(R.string.banho_e_higiene)
        TipoDeItem.COMPROMISSO -> t(R.string.compromisso)
        TipoDeItem.MARCO -> t(R.string.marco_do_dia)
        TipoDeItem.DATA_ESPECIAL -> t(R.string.data_especial)
        TipoDeItem.LEMBRETE -> t(R.string.lembrete)
        TipoDeItem.CONTA -> t(R.string.conta)
        TipoDeItem.ESPERANDO -> t(R.string.esperando_alguem)
        TipoDeItem.REMEDIO -> t(R.string.remedio)
        TipoDeItem.CUIDADO -> t(R.string.agua_comida_e_pausa)
        TipoDeItem.ACORDAR -> t(R.string.acordar)
        TipoDeItem.SONO -> t(R.string.hora_de_dormir)
        TipoDeItem.LAZER -> t(R.string.lazer)
        TipoDeItem.LISTA -> t(R.string.lista)
        TipoDeItem.DESEJO -> t(R.string.desejo)
        TipoDeItem.IDEIA -> t(R.string.ideia)
    }

@Composable
fun TipoDeItem.explicacao(): String =
    when (this) {
        TipoDeItem.TAREFA -> t(R.string.tipo_tarefa_explicado)
        TipoDeItem.HABITO -> t(R.string.tipo_habito_explicado)
        TipoDeItem.ESTUDO -> t(R.string.aula_curso_ou_leitura_depois_o)
        TipoDeItem.CASA -> t(R.string.louca_roupa_lixo_e_limpeza_nos)
        TipoDeItem.PET -> t(R.string.racao_agua_e_passeio_em_um)
        TipoDeItem.ACADEMIA -> t(R.string.treino_com_duracao_avisa_quando_se)
        TipoDeItem.REFEICAO -> t(R.string.cafe_almoco_jantar_ou_lanche_outras)
        TipoDeItem.HIGIENE -> t(R.string.banho_dentes_e_pele_em_um)
        TipoDeItem.COMPROMISSO -> t(R.string.tipo_compromisso_explicado)
        TipoDeItem.MARCO -> t(R.string.um_ponto_fixo_do_dia_como)
        TipoDeItem.DATA_ESPECIAL -> t(R.string.tipo_data_especial_explicado)
        TipoDeItem.LEMBRETE -> t(R.string.tipo_lembrete_explicado)
        TipoDeItem.CONTA -> t(R.string.tipo_conta_explicado)
        TipoDeItem.ESPERANDO -> t(R.string.tipo_esperando_explicado)
        TipoDeItem.REMEDIO -> t(R.string.tipo_remedio_explicado)
        TipoDeItem.CUIDADO -> t(R.string.tipo_cuidado_explicado)
        TipoDeItem.ACORDAR -> t(R.string.o_alarme_volta_a_tocar_ate)
        TipoDeItem.SONO -> t(R.string.tipo_sono_explicado)
        TipoDeItem.LAZER -> t(R.string.tipo_lazer_explicado)
        TipoDeItem.LISTA -> t(R.string.tipo_lista_explicado)
        TipoDeItem.DESEJO -> t(R.string.tipo_desejo_explicado)
        TipoDeItem.IDEIA -> t(R.string.tipo_ideia_explicado)
    }

/** O texto do botão que conclui. */
@Composable
fun TipoDeItem.verbo(): String =
    when (this) {
        TipoDeItem.COMPROMISSO -> t(R.string.ja_fui)
        TipoDeItem.MARCO -> t(R.string.feito)
        TipoDeItem.DATA_ESPECIAL -> t(R.string.ja_lembrei)
        TipoDeItem.CONTA -> t(R.string.ja_paguei)
        TipoDeItem.ESPERANDO -> t(R.string.ja_tive_resposta)
        TipoDeItem.REMEDIO -> t(R.string.confirmar)
        TipoDeItem.ACORDAR -> t(R.string.ja_levantei)
        TipoDeItem.SONO -> t(R.string.ja_deitei)
        TipoDeItem.LAZER -> t(R.string.ja_parei)
        TipoDeItem.LISTA -> t(R.string.terminei_a_lista)
        TipoDeItem.DESEJO -> t(R.string.decidi_comprar)
        TipoDeItem.IDEIA -> t(R.string.ja_usei)
        else -> t(R.string.ja_fiz)
    }

/** O que a anotação extra quer dizer em cada tipo. Nulo quando o tipo não tem. */
@Composable
fun TipoDeItem.rotuloDaNota(): String? =
    when (this) {
        TipoDeItem.COMPROMISSO,
        TipoDeItem.ACADEMIA -> t(R.string.o_que_levar)
        TipoDeItem.HABITO,
        TipoDeItem.ESTUDO -> t(R.string.o_minimo_que_ja_conta)
        TipoDeItem.ESPERANDO -> t(R.string.de_quem)
        else -> null
    }

/** Por que esta tarefa veio antes das outras. Nulo quando não há motivo especial. */
@Composable
fun Relevancia.motivo(): String? =
    when (this) {
        Relevancia.ESCOLHIDA -> t(R.string.voce_escolheu_para_hoje)
        Relevancia.VENCEU -> t(R.string.o_prazo_ja_passou)
        Relevancia.VENCE_HOJE -> t(R.string.o_prazo_e_hoje)
        Relevancia.TEM_CONSEQUENCIA -> t(R.string.se_ficar_para_depois_da_problema)
        Relevancia.VENCE_LOGO -> t(R.string.o_prazo_esta_chegando)
        else -> null
    }

/** O que diferencia este item, em poucas palavras. */
@Composable
fun ItemDoDia.detalhes(): List<String> {
    val campos = plano().detalhes()
    val etapas = item().etapas(dia())
    return listOfNotNull(
        campos.minutos().takeIf { it > 0 }?.let { duracao(it.toLong()) },
        sai().orElse(null)?.let { t(R.string.sair_as_x, it.hora()) },
        when {
            etapas.todas().isEmpty() -> null
            tipo() == TipoDeItem.LISTA ->
                t(R.string.itens_feitos, etapas.feitas(), etapas.todas().size)
            else -> t(R.string.etapas_feitas, etapas.feitas(), etapas.todas().size)
        },
        campos.prazo().orElse(null)?.let { t(R.string.ate_x, it.curto().lowercase()) },
        campos.valor().takeIf { it.positivo() }?.texto(),
    )
}

fun ItemDoDia.rota() = "item/${id()}/${dia()}"
