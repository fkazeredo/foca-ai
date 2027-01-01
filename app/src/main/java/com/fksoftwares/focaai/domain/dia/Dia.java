package com.fksoftwares.focaai.domain.dia;

import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import com.fksoftwares.focaai.domain.shared.Feriado;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Um dia montado: o que é só dele e o que as rotinas daquele dia trazem. */
public final class Dia {
  /** Depois disso, o que não teve resposta passa a "falta confirmar". */
  private static final int MINUTOS_PARA_RESPONDER = 30;

  private final LocalDate data;
  private final List<ItemDoDia> itens;
  private final Feriado feriado;

  public Dia(LocalDate data, List<Item> todos, Rotinas rotinas) {
    this(
        data,
        ItemDoDia.semRepetir(
            todos.stream()
                .filter(item -> item.acontece(data, rotinas))
                .map(item -> new ItemDoDia(item, data))
                .collect(Collectors.toList()))
            .stream(),
        null);
  }

  private Dia(LocalDate data, Stream<ItemDoDia> itens, Feriado feriado) {
    this.data = data;
    this.feriado = feriado;
    this.itens =
        itens
            .sorted(
                Comparator.comparing(
                        (ItemDoDia item) -> item.comeca().orElse(data.plusDays(2).atStartOfDay()))
                    .thenComparing(ItemDoDia.POR_RELEVANCIA))
            .collect(Collectors.toUnmodifiableList());
  }

  /**
   * O dia de hoje com o que sobrou da noite: à 1:00, o dormir das 2:00 e o que ficou sem resposta
   * às 23:00 ainda importam. De manhã, só entra o que é de hoje.
   */
  public static Dia deAgora(
      LocalDateTime agora, List<Item> todos, Rotinas rotinas, LocalTime manha) {
    var hoje = new Dia(agora.toLocalDate(), todos, rotinas);
    if (!agora.toLocalTime().isBefore(manha)) return hoje;
    var ontem = new Dia(hoje.data.minusDays(1), todos, rotinas);
    return new Dia(
        hoje.data,
        Stream.concat(
            ontem.itens.stream().filter(item -> ontem.sobrou(item, agora)), hoje.itens.stream()),
        null);
  }

  private boolean sobrou(ItemDoDia item, LocalDateTime agora) {
    if (!item.aberto())
      return item.item().repete()
          && item.respondidoEm().map(LocalDateTime::toLocalDate)
              .equals(Optional.of(agora.toLocalDate()));
    return item.comeca().isPresent() && (!passou(item, agora) || item.tipo().pedeResposta());
  }

  /** Usa o feriado desta data, se houver um na lista. */
  public Dia com(List<Feriado> feriados) {
    return new Dia(
        data,
        itens.stream(),
        feriados.stream().filter(outro -> outro.dia().equals(data)).findFirst().orElse(null));
  }

  /** A pessoa marcou o dia como feriado ou folga. */
  public Optional<Feriado> feriado() {
    return Optional.ofNullable(feriado);
  }

  public LocalDate data() {
    return data;
  }

  public List<ItemDoDia> itens() {
    return itens;
  }

  /** Com hora, feitos ou não, na ordem do dia. */
  public List<ItemDoDia> comHora() {
    return filtrar(item -> item.comeca().isPresent());
  }

  public List<ItemDoDia> semHora() {
    return filtrar(item -> item.comeca().isEmpty());
  }

  /** Minutos livres entre o fim de tudo o que vem antes e a hora de parar por causa deste item. */
  public long livreAntesDe(ItemDoDia item) {
    LocalDateTime fim = null;
    for (var anterior : comHora()) {
      if (anterior == item) break;
      if (fim == null || anterior.ocupaAte().isAfter(fim)) fim = anterior.ocupaAte();
    }
    return fim == null ? 0 : Math.max(0, Duration.between(fim, item.inicio()).toMinutes());
  }

  /** Falso para o que não acontece ou aparece junto com outro igual. */
  public boolean tem(Item item) {
    return itens.stream().anyMatch(outro -> outro.id().equals(item.id()));
  }

  /** O que aparece no dia com este item, sozinho ou junto com os iguais a ele. */
  public Optional<ItemDoDia> com(Id item) {
    return itens.stream().filter(um -> um.tem(item)).findFirst();
  }

  public List<ItemDoDia> feitos() {
    return filtrar(item -> !item.aberto());
  }

  public List<ItemDoDia> faltaConfirmar(LocalDateTime agora) {
    return filtrar(
        item ->
            item.aberto()
                && item.tipo().pedeResposta()
                && item.comeca().filter(hora -> hora.isBefore(limite(agora))).isPresent());
  }

  public List<ItemDoDia> daquiParaFrente(LocalDateTime agora) {
    return filtrar(item -> item.aberto() && item.comeca().isPresent() && !passou(item, agora));
  }

  /** O que ainda vem nesta noite e pertence ao dia que terminou. */
  List<ItemDoDia> daNoiteAnterior(LocalDateTime agora) {
    return daquiParaFrente(agora).stream()
        .filter(item -> item.dia().isBefore(data))
        .collect(Collectors.toList());
  }

  private boolean passou(ItemDoDia item, LocalDateTime agora) {
    return item.tipo().pedeResposta()
        ? item.comeca().orElseThrow().isBefore(limite(agora))
        : !item.ocupaAte().isAfter(agora);
  }

  private LocalDateTime limite(LocalDateTime agora) {
    return agora.minusMinutes(MINUTOS_PARA_RESPONDER);
  }

  public List<ItemDoDia> quandoDer() {
    return filtrar(item -> item.aberto() && item.comeca().isEmpty());
  }

  /** Até quando dá para fazer outra coisa. Vazio quando não há mais nada marcado. */
  public Optional<LocalDateTime> livreAte(LocalDateTime agora) {
    return daquiParaFrente(agora).stream()
        .filter(item -> item.tipo().interrompeOTempoLivre())
        .filter(item -> item.tipo().ocupaTempo() || item.comeca().orElseThrow().isAfter(agora))
        .map(item -> item.interrompe().orElseThrow())
        .map(hora -> hora.isBefore(agora) ? agora : hora)
        .min(Comparator.naturalOrder());
  }

  private List<ItemDoDia> filtrar(Predicate<ItemDoDia> criterio) {
    return itens.stream().filter(criterio).collect(Collectors.toList());
  }
}
