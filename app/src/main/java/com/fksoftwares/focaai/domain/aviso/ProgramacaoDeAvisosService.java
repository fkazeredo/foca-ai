package com.fksoftwares.focaai.domain.aviso;

import com.fksoftwares.focaai.domain.decisao.Decisao;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.item.Chamada;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.Passo;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import com.fksoftwares.focaai.domain.saida.Lembrete;
import com.fksoftwares.focaai.domain.saida.Saida;
import com.fksoftwares.focaai.domain.shared.Virada;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Calcula os próximos avisos. O passado nunca entra, então voltar depois de dias não cobra nada. */
public final class ProgramacaoDeAvisosService {
  private static final int DIAS_A_FRENTE = 65;
  private static final int OCORRENCIAS = 2;
  private static final int[] HORAS_DAS_DICAS = {9, 14, 19};
  private static final int MINUTOS_DA_ULTIMA_ETAPA = 5;

  public List<Aviso> programar(Fontes fontes, LocalDateTime agora) {
    var avisos = new ArrayList<Aviso>();
    var reservados = reservados(fontes, agora);
    for (var item : fontes.itens)
      if (!fontes.emFoco(item)) doItem(item, fontes.rotinas, agora, reservados, avisos);
    fontes.sessao.ifPresent(sessao -> daSessao(sessao, avisos));
    fontes.saida.ifPresent(saida -> daSaida(saida, agora, avisos));
    for (var decisao : fontes.decisoes) daDecisao(decisao, avisos);
    if (fontes.dicas && fontes.sessao.isEmpty() && fontes.saida.isEmpty()) dicas(agora, avisos);
    return avisos.stream()
        .filter(aviso -> aviso.quando().isAfter(agora))
        .sorted(Comparator.comparing(Aviso::quando))
        .collect(Collectors.toList());
  }

  /** O que se repete entra com as próximas ocorrências; cada entrega refaz a conta. */
  private void doItem(
      Item item,
      Rotinas rotinas,
      LocalDateTime agora,
      List<ItemDoDia> reservados,
      List<Aviso> avisos) {
    int encontrados = 0;
    for (var dia : dias(item, agora)) {
      if (!item.pendente(dia, rotinas)) continue;
      var futuras =
          semInterromper(item, item.chamadas(dia), reservados).stream()
              .filter(chamada -> chamada.quando().isAfter(agora))
              .collect(Collectors.toList());
      for (var chamada : futuras)
        avisos.add(
            new Aviso(
                TipoDeAviso.ITEM,
                item.id(),
                dia,
                chamada.passo(),
                item.titulo(),
                chamada.quando(),
                intensidade(item.tipo(), chamada.passo())));
      if (!futuras.isEmpty() && ++encontrados == OCORRENCIAS) return;
    }
  }

  /**
   * A hora escolhida toca sempre. As perguntas que cairiam dentro de um compromisso esperam ele
   * acabar, e as seguintes vão junto.
   */
  private List<Chamada> semInterromper(
      Item item, List<Chamada> chamadas, List<ItemDoDia> reservados) {
    var ajustadas = new ArrayList<Chamada>();
    var atraso = Duration.ZERO;
    for (var chamada : chamadas) {
      var previsto =
          chamada.passo() == Passo.ULTIMA_CHANCE
              ? chamada.quando()
              : chamada.quando().plus(atraso);
      boolean espera = chamada.passo().pergunta() || !item.tipo().tocaNaHora();
      var quando = espera ? livre(item, previsto, reservados) : previsto;
      if (chamada.passo() != Passo.VESPERA)
        atraso = atraso.plus(Duration.between(previsto, quando));
      ajustadas.add(chamada.em(quando));
    }
    return ajustadas;
  }

  private List<LocalDate> dias(Item item, LocalDateTime agora) {
    if (!item.plano().repete()) return item.plano().quando().dia().map(List::of).orElse(List.of());
    var ontem = Virada.dia(agora).minusDays(1);
    return Stream.iterate(ontem, dia -> dia.plusDays(1))
        .limit(DIAS_A_FRENTE)
        .collect(Collectors.toList());
  }

  /** Compromissos com duração, de ontem até amanhã: durante eles, as perguntas esperam. */
  private List<ItemDoDia> reservados(Fontes fontes, LocalDateTime agora) {
    var hoje = Virada.dia(agora);
    return Stream.of(hoje.minusDays(1), hoje, hoje.plusDays(1))
        .flatMap(dia -> new Dia(dia, fontes.itens, fontes.rotinas).itens().stream())
        .filter(item -> item.tipo() == TipoDeItem.COMPROMISSO && item.termina().isPresent())
        .collect(Collectors.toList());
  }

  private LocalDateTime livre(Item item, LocalDateTime quando, List<ItemDoDia> reservados) {
    if (item.tipo().naoEspera()) return quando;
    return reservados.stream()
        .filter(ocupado -> !quando.isBefore(ocupado.comeca().orElseThrow()))
        .map(ocupado -> ocupado.termina().orElseThrow())
        .filter(quando::isBefore)
        .max(Comparator.naturalOrder())
        .orElse(quando);
  }

  private void daSessao(SessaoDeFoco sessao, List<Aviso> avisos) {
    if (sessao.terminaEm().isEmpty()) return;
    var fim = sessao.terminaEm().get();
    var tipo = sessao.descanso() ? TipoDeAviso.FIM_DO_DESCANSO : TipoDeAviso.FIM_DO_FOCO;
    avisos.add(Aviso.geral(tipo, sessao.titulo(), fim, Intensidade.ALARME));
    if (!sessao.descanso() && sessao.cronometro().duracao() > 2 * MINUTOS_DA_ULTIMA_ETAPA * 60)
      avisos.add(
          Aviso.geral(
              TipoDeAviso.ULTIMA_ETAPA,
              sessao.titulo(),
              fim.minusMinutes(MINUTOS_DA_ULTIMA_ETAPA),
              Intensidade.DISCRETO));
  }

  private void daSaida(Saida saida, LocalDateTime agora, List<Aviso> avisos) {
    for (var lembrete : saida.lembretes(agora)) {
      var tipo =
          lembrete.motivo() == Lembrete.Motivo.CONFERIR_PLANO
              ? TipoDeAviso.RUA_PLANO
              : TipoDeAviso.RUA_VOLTA;
      avisos.add(Aviso.geral(tipo, "", lembrete.quando(), Intensidade.DISCRETO));
    }
  }

  /** Chama uma vez, sem dizer do que se trata. Depois disso, quem lembra é a tela Hoje. */
  private void daDecisao(Decisao decisao, List<Aviso> avisos) {
    boolean espera = decisao.escolha() == Decisao.Escolha.ESPERAR;
    decisao
        .voltarEm()
        .map(
            hora ->
                Aviso.geral(
                    espera ? TipoDeAviso.DECISAO : TipoDeAviso.VALEU_A_PENA,
                    "",
                    hora,
                    espera ? Intensidade.LEMBRETE : Intensidade.DISCRETO))
        .ifPresent(avisos::add);
  }

  private void dicas(LocalDateTime agora, List<Aviso> avisos) {
    for (int hora : HORAS_DAS_DICAS) {
      var quando = agora.toLocalDate().atTime(hora, 0);
      avisos.add(
          Aviso.geral(
              TipoDeAviso.DICA,
              "",
              quando.isAfter(agora) ? quando : quando.plusDays(1),
              Intensidade.DISCRETO));
    }
  }

  private Intensidade intensidade(TipoDeItem tipo, Passo passo) {
    switch (passo) {
      case ALARME_ANTES:
      case SAIR:
        return Intensidade.ALARME;
      case ABERTURA:
        return tipo.tocaNaHora() ? Intensidade.ALARME : Intensidade.LEMBRETE;
      case PERGUNTA:
        return tipo == TipoDeItem.ACORDAR ? Intensidade.ALARME : Intensidade.LEMBRETE;
      case INSISTENCIA:
        return Intensidade.POP_UP;
      case NA_BARRA:
        return Intensidade.DISCRETO;
      default:
        return Intensidade.LEMBRETE;
    }
  }
}
