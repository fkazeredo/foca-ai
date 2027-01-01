package com.fksoftwares.focaai.domain.aviso;

import com.fksoftwares.focaai.domain.decisao.Decisao;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.dia.Resolucao;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.item.Chamada;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.Passo;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.saida.Lembrete;
import com.fksoftwares.focaai.domain.saida.Saida;
import com.fksoftwares.focaai.domain.shared.Tempo;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Calcula os próximos avisos. O passado nunca entra, então voltar depois de dias não cobra nada. */
public final class ProgramacaoDeAvisosService {
  private static final int DIAS_A_FRENTE = 65;
  private static final int OCORRENCIAS = 2;
  private static final int MINUTOS_DA_ULTIMA_ETAPA = 5;
  private static final LocalTime MEIO_DO_DIA = LocalTime.of(14, 0);

  public List<Aviso> programar(Fontes fontes, LocalDateTime agora) {
    var avisos = new ArrayList<Aviso>();
    var reservados = reservados(fontes, agora);
    var dias = new HashMap<LocalDate, Dia>();
    for (var item : fontes.itens)
      if (!fontes.emFoco(item))
        doItem(
            item,
            dia -> dias.computeIfAbsent(dia, fontes::dia).tem(item),
            fontes,
            agora,
            reservados,
            avisos);
    fontes.sessao.ifPresent(sessao -> daSessao(sessao, avisos));
    fontes.saida.ifPresent(saida -> daSaida(saida, agora, avisos));
    for (var decisao : fontes.decisoes) daDecisao(decisao, avisos);
    if (!fontes.remediosEmFalta.isEmpty()) doQueFaltaComprar(fontes, agora.toLocalDate(), avisos);
    fontes.fimDoSilencio.ifPresent(
        fim ->
            avisos.add(
                Aviso.geral(TipoDeAviso.FIM_DO_SILENCIO, "", fim, Intensidade.LEMBRETE)));
    var futuros =
        avisos.stream()
            .filter(aviso -> aviso.quando().isAfter(agora))
            .sorted(Comparator.comparing(Aviso::quando))
            .collect(Collectors.toList());
    return juntar(futuros, fontes.resolucoes);
  }

  /** O que a pessoa pediu para avisar junto e cai no mesmo minuto vira um aviso só. */
  private static List<Aviso> juntar(List<Aviso> avisos, List<Resolucao> resolucoes) {
    if (resolucoes.stream().noneMatch(Resolucao::avisosJuntos)) return avisos;
    var grupos = new ArrayList<List<Aviso>>();
    for (var aviso : avisos) {
      var junto = new ArrayList<Aviso>();
      for (var grupo : List.copyOf(grupos))
        if (grupo.stream().anyMatch(outro -> chegamJuntos(outro, aviso, resolucoes))) {
          junto.addAll(grupo);
          grupos.remove(grupo);
        }
      junto.add(aviso);
      grupos.add(junto);
    }
    return grupos.stream()
        .map(grupo -> grupo.size() == 1 ? grupo.get(0) : Aviso.juntar(grupo))
        .sorted(Comparator.comparing(Aviso::quando))
        .collect(Collectors.toList());
  }

  private static boolean chegamJuntos(Aviso um, Aviso outro, List<Resolucao> resolucoes) {
    return um.item().isPresent()
        && outro.item().isPresent()
        && um.quando().truncatedTo(ChronoUnit.MINUTES)
            .equals(outro.quando().truncatedTo(ChronoUnit.MINUTES))
        && resolucoes.stream()
            .anyMatch(resolucao -> resolucao.junta(um.item().get(), outro.item().get()));
  }

  /**
   * O que se repete entra com as próximas ocorrências, e cada entrega refaz a conta. Das que vêm
   * depois, entram só os avisos que chegam antes da próxima conta, como o de uma semana antes.
   */
  private void doItem(
      Item item,
      Predicate<LocalDate> aparece,
      Fontes fontes,
      LocalDateTime agora,
      List<ItemDoDia> reservados,
      List<Aviso> avisos) {
    int encontrados = 0;
    var proximaConta = LocalDateTime.MAX;
    for (var dia : dias(item, agora)) {
      if (!item.pendente(dia, fontes.rotinas) || !aparece.test(dia)) continue;
      boolean sobra = encontrados >= OCORRENCIAS;
      if (sobra && dia.minusDays(diasAntes(item)).isAfter(proximaConta.toLocalDate())) return;
      var limite = proximaConta;
      var futuras =
          semInterromper(item, item.chamadas(dia, fontes.ritmo), reservados).stream()
              .filter(chamada -> chamada.quando().isAfter(agora))
              .filter(chamada -> !sobra || chamada.quando().isBefore(limite))
              .collect(Collectors.toList());
      for (var chamada : futuras)
        avisos.add(
            new Aviso(
                TipoDeAviso.ITEM,
                item.id(),
                dia,
                chamada.passo(),
                item.titulo(dia),
                chamada.quando(),
                intensidade(item.tipo(), chamada.passo())));
      if (!futuras.isEmpty() && ++encontrados == OCORRENCIAS)
        proximaConta = futuras.get(futuras.size() - 1).quando();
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

  /** Quantos dias antes da hora o item pode começar a chamar. */
  private static int diasAntes(Item item) {
    return item.planos().todos().stream()
        .mapToInt(ProgramacaoDeAvisosService::diasAntes)
        .max()
        .orElseThrow();
  }

  private static int diasAntes(PlanoDeItem plano) {
    int minutos =
        Math.max(plano.antecedencia().notificacao(), plano.antecedencia().alarme())
            + plano.detalhes().trajeto()
            + plano.detalhes().preparo();
    return minutos / Tempo.UM_DIA + 1;
  }

  private List<LocalDate> dias(Item item, LocalDateTime agora) {
    if (!item.repete()) return item.plano().quando().dia().map(List::of).orElse(List.of());
    var ontem = agora.toLocalDate().minusDays(1);
    return Stream.iterate(ontem, dia -> dia.plusDays(1))
        .limit(DIAS_A_FRENTE + diasAntes(item))
        .collect(Collectors.toList());
  }

  /** Compromissos com duração, de ontem até amanhã: durante eles, as perguntas esperam. */
  private List<ItemDoDia> reservados(Fontes fontes, LocalDateTime agora) {
    var hoje = agora.toLocalDate();
    return Stream.of(hoje.minusDays(1), hoje, hoje.plusDays(1))
        .flatMap(dia -> fontes.dia(dia).itens().stream())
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

  /**
   * De manhã, à tarde e à noite, todos os dias, até a pessoa dizer que comprou. Um alarme só para
   * todos, e dois dias bastam, porque cada entrega refaz a conta.
   */
  private void doQueFaltaComprar(Fontes fontes, LocalDate hoje, List<Aviso> avisos) {
    var nomes = String.join(", ", fontes.remediosEmFalta);
    for (var dia : List.of(hoje, hoje.plusDays(1)))
      for (var hora : new TreeSet<>(List.of(fontes.ritmo.manha(), MEIO_DO_DIA, fontes.ritmo.noite())))
        avisos.add(
            Aviso.geral(
                TipoDeAviso.COMPRAR_REMEDIO, nomes, dia.atTime(hora), Intensidade.ALARME));
  }

  private Intensidade intensidade(TipoDeItem tipo, Passo passo) {
    switch (passo) {
      case ALARME_ANTES:
      case DIA_SEGUINTE:
      case SAIR:
      case FIM:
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
