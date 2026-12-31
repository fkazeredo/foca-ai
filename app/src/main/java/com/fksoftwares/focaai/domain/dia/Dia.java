package com.fksoftwares.focaai.domain.dia;

import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Um dia montado: o que é só dele e o que as rotinas daquele dia trazem. */
public final class Dia {
  /** Depois disso, o que não teve resposta passa a "falta confirmar". */
  private static final int MINUTOS_PARA_RESPONDER = 30;

  private final LocalDate data;
  private final List<ItemDoDia> itens;

  public Dia(LocalDate data, List<Item> todos, Rotinas rotinas) {
    this.data = data;
    this.itens =
        todos.stream()
            .filter(item -> item.acontece(data, rotinas))
            .map(item -> new ItemDoDia(item, data))
            .sorted(
                Comparator.comparing(
                        (ItemDoDia item) -> item.comeca().orElse(data.plusDays(2).atStartOfDay()))
                    .thenComparing(item -> item.item().plano().detalhes().prioridade()))
            .collect(Collectors.toUnmodifiableList());
  }

  public LocalDate data() {
    return data;
  }

  public List<ItemDoDia> itens() {
    return itens;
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
        .filter(item -> item.tipo() != TipoDeItem.CONTA && item.tipo() != TipoDeItem.DESEJO)
        .filter(item -> item.tipo().ocupaTempo() || item.comeca().orElseThrow().isAfter(agora))
        .map(item -> item.interrompe().orElseThrow())
        .map(hora -> hora.isBefore(agora) ? agora : hora)
        .min(Comparator.naturalOrder());
  }

  /** O que se sobrepõe entre compromissos e marcos com duração, em pares. */
  public List<List<String>> conflitos() {
    var ocupados =
        filtrar(
            item -> item.aberto() && item.tipo().ocupaTempo() && item.termina().isPresent());
    var pares = new ArrayList<List<String>>();
    for (int i = 0; i < ocupados.size(); i++)
      for (int j = i + 1; j < ocupados.size(); j++)
        if (ocupados.get(i).conflitaCom(ocupados.get(j)))
          pares.add(List.of(ocupados.get(i).titulo(), ocupados.get(j).titulo()));
    return pares;
  }

  private List<ItemDoDia> filtrar(Predicate<ItemDoDia> criterio) {
    return itens.stream().filter(criterio).collect(Collectors.toList());
  }
}
