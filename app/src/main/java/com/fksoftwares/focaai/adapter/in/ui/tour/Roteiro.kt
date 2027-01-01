package com.fksoftwares.focaai.adapter.`in`.ui.tour

import androidx.annotation.StringRes
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.configuration.Demonstracao.Momento

/** Abre a escolha da técnica para a tarefa que está no cartão azul. */
const val COMECAR_A_PROXIMA = "comecar"

/** A tela que fica por trás de um passo. Ela se monta sozinha, sem depender do passo anterior. */
data class Quadro(
    val rota: String,
    val momento: Momento = Momento.ANOTADO,
    val escrito: Boolean = false,
)

/** Uma explicação que aponta para uma peça da tela. */
class Passo(
    @StringRes val titulo: Int,
    @StringRes val texto: Int,
    val alvo: String,
    val quadro: Quadro,
)

private val Inicio = Quadro("hoje", Momento.INICIO)
private val Escrito = Quadro("anotar", Momento.INICIO, escrito = true)
private val Hoje = Quadro("hoje")
private val EmFoco = Quadro("foco", Momento.EM_FOCO)
private val ComAvisos = Quadro("hoje", Momento.COM_AVISOS)
private val ComGuardados = Quadro("hoje", Momento.COM_GUARDADOS)
private val Rotinas = Quadro("rotinas")

/** Tudo acontece nas telas de verdade, com dados de exemplo. */
val Passos =
    listOf(
        Passo(
            R.string.tudo_comeca_neste_botao,
            R.string.ele_esta_em_todas_as_abas,
            "anotar",
            Inicio,
        ),
        Passo(
            R.string.escreva_do_seu_jeito,
            R.string.se_preferir_toque_no_microfone_e,
            "texto",
            Quadro("anotar", Momento.INICIO),
        ),
        Passo(
            R.string.o_tipo_aparece_sozinho,
            R.string.cada_tipo_so_pede_o_que,
            "tipo",
            Escrito,
        ),
        Passo(
            R.string.pronto_para_salvar,
            R.string.dia_e_hora_voce_escolhe_tocando,
            "salvar",
            Escrito,
        ),
        Passo(
            R.string.seu_dia_em_uma_linha_do,
            R.string.o_que_voce_anotou_ja_esta,
            "daqui",
            Hoje,
        ),
        Passo(
            R.string.o_cartao_azul_mostra_o_que,
            R.string.ele_mostra_uma_coisa_por_vez,
            "agora",
            Hoje,
        ),
        Passo(
            R.string.um_toque_para_comecar,
            R.string.antes_voce_escolhe_como_quer_trabalhar,
            "comecar",
            Hoje,
        ),
        Passo(
            R.string.cinco_minutos_ja_bastam,
            R.string.ou_escolha_pomodoro_flowtime_tempo_livre,
            "comecar-agora",
            Quadro(COMECAR_A_PROXIMA),
        ),
        Passo(
            R.string.o_tempo_do_foco_fica_aqui,
            R.string.da_para_pausar_e_mudar_a,
            "cronometro",
            EmFoco,
        ),
        Passo(
            R.string.lembrou_de_outra_coisa,
            R.string.anote_aqui_e_continue_depois_ela_2,
            "anotar-no-foco",
            EmFoco,
        ),
        Passo(
            R.string.dois_itens_na_mesma_hora,
            R.string.o_app_olha_os_proximos_dias_2,
            "sobreposicoes",
            ComAvisos,
        ),
        Passo(
            R.string.listas_e_ideias_ficam_aqui,
            R.string.e_tambem_as_tarefas_sem_data_2,
            "guardados",
            ComGuardados,
        ),
        Passo(
            R.string.a_agenda_tem_o_dia_inteiro,
            R.string.tambem_da_para_ver_a_semana,
            "aba-agenda",
            Hoje,
        ),
        Passo(
            R.string.seu_dia_hora_a_hora,
            R.string.tudo_junto_com_a_duracao_de,
            "agenda-dia",
            Quadro("agenda"),
        ),
        Passo(
            R.string.a_lupa_acha_pelo_nome,
            R.string.escreva_um_pedaco_do_nome_ela,
            "procurar",
            Quadro("agenda"),
        ),
        Passo(
            R.string.e_o_que_voce_ja_fez,
            R.string.fica_do_outro_lado_em_ja,
            "ja-foi",
            Quadro("agenda"),
        ),
        Passo(
            R.string.um_resumo_da_sua_semana,
            R.string.tempo_de_foco_o_que_foi,
            "grafico",
            Quadro("agenda/passado"),
        ),
        Passo(
            R.string.o_que_se_repete_fica_aqui,
            R.string.trabalho_casa_treino_cada_conjunto_vira,
            "aba-rotinas",
            Hoje,
        ),
        Passo(
            R.string.cada_rotina_tem_seus_dias,
            R.string.no_mesmo_dia_cabem_varias_toque,
            "rotina",
            Rotinas,
        ),
        Passo(
            R.string.quando_travar_abra_apoio,
            R.string.ele_fica_no_menu_embaixo_e,
            "aba-apoio",
            Hoje,
        ),
        Passo(
            R.string.cada_opcao_ja_faz_algo,
            R.string.comecar_abre_o_foco_no_primeiro,
            "caminhos",
            Quadro("apoio"),
        ),
        Passo(
            R.string.um_remedio_esta_faltando,
            R.string.marque_aqui_ele_aparece_em_hoje,
            "comprar-remedio",
            Quadro("apoio"),
        ),
        Passo(
            R.string.antes_de_agir_por_impulso_2,
            R.string.diga_o_que_voce_esta_para_2,
            "impulsos",
            Quadro("calma"),
        ),
        Passo(
            R.string.suas_regras_entram_na_frente,
            R.string.algumas_ja_vem_ligadas_voce_muda,
            "regras",
            Quadro("regras"),
        ),
        Passo(
            R.string.relatorios_mostra_a_sua_evolucao,
            R.string.o_que_estava_planejado_e_o,
            "aba-relatorios",
            Hoje,
        ),
        Passo(
            R.string.silencio_quando_voce_precisar,
            R.string.o_sino_liga_o_nao_perturbe,
            "silencio",
            Hoje,
        ),
        Passo(
            R.string.ajustes_fica_no_topo,
            R.string.em_todas_as_abas_no_mesmo,
            "ajustes",
            Hoje,
        ),
    )
