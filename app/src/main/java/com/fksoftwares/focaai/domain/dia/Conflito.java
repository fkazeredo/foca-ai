package com.fksoftwares.focaai.domain.dia;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Os pares que têm algum item em comum, para a pessoa resolver de uma vez. Cada item aparece uma
 * vez, mesmo que bata com vários.
 */
public final class Conflito {
  private final List<Sobreposicao> pares;

  private Conflito(List<Sobreposicao> pares) {
    this.pares = List.copyOf(pares);
  }

  public static List<Conflito> juntar(Collection<Sobreposicao> pares) {
    var grupos = new ArrayList<List<Sobreposicao>>();
    for (var par : pares) {
      var junto = new ArrayList<Sobreposicao>();
      for (var grupo : List.copyOf(grupos))
        if (grupo.stream().anyMatch(par::temItemEmComumCom)) {
          junto.addAll(grupo);
          grupos.remove(grupo);
        }
      junto.add(par);
      grupos.add(junto);
    }
    var conflitos = new ArrayList<Conflito>();
    for (var grupo : grupos) conflitos.add(new Conflito(grupo));
    return conflitos;
  }

  public List<Sobreposicao> pares() {
    return pares;
  }

  /** Só há a mesma coisa duas vezes: o que falta é escolher qual fica. */
  public boolean repetido() {
    return pares.stream().allMatch(Sobreposicao::repetido);
  }

  public LocalDate dia() {
    return pares.get(0).dia();
  }

  public List<ItemDoDia> itens() {
    var itens = new LinkedHashSet<ItemDoDia>();
    for (var par : pares) itens.addAll(List.of(par.primeiro(), par.segundo()));
    return List.copyOf(itens);
  }
}
