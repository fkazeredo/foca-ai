package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.Optional;

/** Um item encontrado pelo nome, com o que ajuda a saber qual é. */
public final class Achado {
  /** O que ainda vale vem antes; depois, pela data. */
  public static final Comparator<Achado> EM_ORDEM =
      Comparator.comparing(Achado::encerrado).thenComparing(achado -> achado.item().dia());

  private final ItemDoDia item;
  private final boolean encerrado;
  private final Optional<String> rotina;

  private Achado(ItemDoDia item, boolean encerrado, Optional<String> rotina) {
    this.item = item;
    this.encerrado = encerrado;
    this.rotina = rotina;
  }

  public static Achado de(Item item, LocalDate hoje, Rotinas rotinas) {
    var dia = item.plano().quando().dia().orElse(hoje);
    boolean terminou = item.terminou(hoje);
    if (terminou) dia = item.ultimoDia().orElse(dia);
    else if (item.repete() && dia.isBefore(hoje)) dia = hoje;
    return new Achado(
        new ItemDoDia(item, dia),
        terminou || (!item.repete() && !item.aberto(dia) && !item.fora(dia)),
        item.plano().rotina().flatMap(rotinas::buscar).map(rotina -> rotina.nome().texto()));
  }

  public ItemDoDia item() {
    return item;
  }

  /** Já foi respondido ou deixou de se repetir. */
  public boolean encerrado() {
    return encerrado;
  }

  public Optional<String> rotina() {
    return rotina;
  }
}
