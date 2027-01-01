package com.fksoftwares.focaai.domain.item;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.function.Predicate;

/**
 * O que vale em cada dia de um item: o plano de agora, os que valeram antes dele e o que a pessoa
 * mudou em um dia só. Imutável. Todos têm o mesmo tipo, e só o que se repete tem mais de um.
 */
public final class Planos {
  private final PlanoDeItem atual;

  /** Cada um com o último dia em que valeu. */
  private final NavigableMap<LocalDate, PlanoDeItem> anteriores;

  private final NavigableMap<LocalDate, PlanoDeItem> soNoDia;

  private Planos(
      PlanoDeItem atual,
      Map<LocalDate, PlanoDeItem> anteriores,
      Map<LocalDate, PlanoDeItem> soNoDia) {
    this.atual = atual;
    this.anteriores = new TreeMap<>(anteriores);
    this.soNoDia = new TreeMap<>(soNoDia);
  }

  public static Planos de(PlanoDeItem unico) {
    return new Planos(unico, Map.of(), Map.of());
  }

  /**
   * @param anteriores cada um com o último dia em que valeu
   * @param soNoDia o que foi mudado em um dia só
   */
  public static Planos reconstituir(
      PlanoDeItem atual,
      Map<LocalDate, PlanoDeItem> anteriores,
      Map<LocalDate, PlanoDeItem> soNoDia) {
    return new Planos(atual, anteriores, soNoDia);
  }

  void validar() {
    todos().forEach(PlanoDeItem::validar);
  }

  public PlanoDeItem em(LocalDate dia) {
    var mudado = soNoDia.get(dia);
    return mudado == null ? daSerie(dia) : mudado;
  }

  /** Sem olhar o que foi mudado só neste dia. */
  PlanoDeItem daSerie(LocalDate dia) {
    var antes = anteriores.ceilingEntry(dia);
    return antes == null ? atual : antes.getValue();
  }

  public PlanoDeItem atual() {
    return atual;
  }

  PlanoDeItem primeiro() {
    return anteriores.isEmpty() ? atual : anteriores.firstEntry().getValue();
  }

  public List<PlanoDeItem> todos() {
    var todos = new ArrayList<>(anteriores.values());
    todos.addAll(soNoDia.values());
    todos.add(atual);
    return todos;
  }

  public Map<LocalDate, PlanoDeItem> anteriores() {
    return Map.copyOf(anteriores);
  }

  public Map<LocalDate, PlanoDeItem> soNoDia() {
    return Map.copyOf(soNoDia);
  }

  Planos comAtual(PlanoDeItem novo) {
    return new Planos(novo, anteriores, soNoDia);
  }

  /** Os dias continuam os da série: aqui só muda o que acontece neste. */
  Planos soEm(LocalDate dia, PlanoDeItem novo) {
    var serie = daSerie(dia);
    var mudado = novo.nosDiasDe(serie);
    var mudados = new TreeMap<>(soNoDia);
    if (mudado.equals(serie)) mudados.remove(dia);
    else mudados.put(dia, mudado);
    return new Planos(atual, anteriores, mudados);
  }

  /** O novo vale deste dia em diante; até a véspera, continua valendo o que já valia. */
  Planos aPartirDe(LocalDate dia, PlanoDeItem novo) {
    var vespera = dia.minusDays(1);
    var antes = new TreeMap<>(anteriores.headMap(vespera, false));
    antes.put(vespera, daSerie(vespera));
    return new Planos(novo, antes, soNoDia).semMudancas(outro -> !outro.isBefore(dia));
  }

  /** O novo vale em todos os dias, menos nos que já foram respondidos de outro jeito. */
  Planos emTodos(PlanoDeItem novo, Predicate<LocalDate> respondido) {
    return new Planos(novo, Map.of(), soNoDia).semMudancas(respondido.negate());
  }

  Planos semMudancas(Predicate<LocalDate> em) {
    var ficam = new TreeMap<>(soNoDia);
    ficam.keySet().removeIf(em);
    return new Planos(atual, anteriores, ficam);
  }
}
