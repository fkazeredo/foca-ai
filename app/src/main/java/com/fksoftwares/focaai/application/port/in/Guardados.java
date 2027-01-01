package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.decisao.ComprasEmEspera;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.foco.Distracao;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** O que a linha do tempo não mostra: espera por um dia ou pela hora em que a pessoa precisar. */
public final class Guardados {
  /** Cada uma tem um botão em Hoje. */
  public enum Parte {
    LISTAS,
    IDEIAS,
    SEM_DATA,
    DESEJOS;

    /** Onde o que se anota assim vai ficar. Vazio quando ele já aparece em um dia. */
    public static Optional<Parte> de(TipoDeItem tipo, boolean temDia) {
      if (tipo == TipoDeItem.LISTA) return Optional.of(LISTAS);
      if (tipo == TipoDeItem.IDEIA) return Optional.of(IDEIAS);
      return temDia ? Optional.empty() : Optional.of(SEM_DATA);
    }
  }

  private final LocalDate hoje;
  private final List<ItemDoDia> listas;
  private final List<ItemDoDia> ideias;
  private final List<ItemDoDia> semData;
  private final List<Distracao> distracoes;
  private final ComprasEmEspera desejos;

  private Guardados(
      LocalDate hoje,
      Collection<Item> itens,
      List<Distracao> distracoes,
      ComprasEmEspera desejos) {
    this.hoje = hoje;
    this.distracoes = distracoes;
    this.desejos = desejos;
    listas = os(itens, item -> item.tipo() == TipoDeItem.LISTA);
    ideias = os(itens, item -> item.tipo() == TipoDeItem.IDEIA);
    semData =
        os(
            itens,
            item -> !item.tipo().ficaGuardado() && (item.semData() || item.fora(hoje)));
  }

  /** @param distracoes o que foi anotado durante o foco e ainda não virou nada */
  public static Guardados de(
      LocalDate hoje,
      Collection<Item> itens,
      List<Distracao> distracoes,
      ComprasEmEspera desejos) {
    return new Guardados(hoje, itens, distracoes, desejos);
  }

  /** O que tem dia vem antes, do mais próximo para o mais distante. */
  private List<ItemDoDia> os(Collection<Item> itens, Predicate<Item> quais) {
    return itens.stream()
        .filter(item -> !item.repete() && (item.aberto(hoje) || item.fora(hoje)))
        .filter(quais)
        .map(item -> new ItemDoDia(item, item.plano().quando().dia().orElse(hoje)))
        .sorted(
            Comparator.comparing(
                item -> item.plano().quando().dia().orElse(LocalDate.MAX)))
        .collect(Collectors.toList());
  }

  public LocalDate hoje() {
    return hoje;
  }

  /** Os desejos não são itens: eles estão em {@link #desejos()}. */
  public List<ItemDoDia> itens(Parte parte) {
    switch (parte) {
      case LISTAS:
        return listas;
      case IDEIAS:
        return ideias;
      case SEM_DATA:
        return semData;
      default:
        return List.of();
    }
  }

  public List<Distracao> distracoes() {
    return distracoes;
  }

  public ComprasEmEspera desejos() {
    return desejos;
  }

  public int quantos(Parte parte) {
    if (parte == Parte.DESEJOS) return desejos.todas().size();
    return itens(parte).size() + (parte == Parte.SEM_DATA ? distracoes.size() : 0);
  }
}
