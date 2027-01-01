package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Um dia visto por quem vai decidir se ele é feriado. */
public final class DiaDeFeriado {
  private final Dia dia;
  private final boolean marcado;
  private final List<Rotina> rotinas;
  private final List<Item> itens;

  public DiaDeFeriado(Dia dia, boolean marcado, List<Rotina> rotinas, List<Item> itens) {
    this.dia = dia;
    this.marcado = marcado;
    this.rotinas = List.copyOf(rotinas);
    this.itens = List.copyOf(itens);
  }

  public LocalDate data() {
    return dia.data();
  }

  public boolean marcado() {
    return marcado;
  }

  public List<Rotina> rotinas() {
    return rotinas;
  }

  /** As rotinas do dia já foram trocadas por causa do feriado. */
  public boolean mudou() {
    return marcado && !ligadas().equals(comoEm(data().getDayOfWeek()));
  }

  public Set<Id> ligadas() {
    return ids(rotina -> rotina.vale(data()));
  }

  /** As rotinas que valeriam se o feriado fosse neste dia da semana. */
  public Set<Id> comoEm(DayOfWeek outro) {
    return ids(rotina -> rotina.costumaValer(outro));
  }

  /** O que não depende de rotina continua no dia. */
  public List<ItemDoDia> foraDasRotinas() {
    return dia.itens().stream()
        .filter(item -> item.aberto() && item.item().plano().rotina().isEmpty())
        .collect(Collectors.toList());
  }

  /** Os remédios que deixariam de avisar: a pessoa precisa ver isso antes de marcar. */
  public List<String> remediosSemAviso(Set<Id> escolhidas) {
    return itens.stream()
        .filter(item -> item.tipo() == TipoDeItem.REMEDIO)
        .filter(item -> perdeODia(item.plano().rotina(), escolhidas))
        .map(Item::titulo)
        .distinct()
        .collect(Collectors.toList());
  }

  private boolean perdeODia(Optional<Id> rotina, Set<Id> escolhidas) {
    return rotina
        .filter(id -> !escolhidas.contains(id))
        .filter(
            id ->
                rotinas.stream()
                    .anyMatch(
                        outra ->
                            outra.id().equals(id)
                                && outra.costumaValer(data().getDayOfWeek())))
        .isPresent();
  }

  private Set<Id> ids(Predicate<Rotina> criterio) {
    return rotinas.stream().filter(criterio).map(Rotina::id).collect(Collectors.toSet());
  }
}
