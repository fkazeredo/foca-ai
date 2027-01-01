package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.shared.Feriado;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Um dia visto por quem vai escolher o que entra nele. */
public final class DiaAberto {
  private final LocalDate data;
  private final Feriado feriado;
  private final List<Rotina> rotinas;
  private final List<Item> itens;

  /** @param feriado nulo em um dia comum */
  public DiaAberto(LocalDate data, Feriado feriado, List<Rotina> rotinas, List<Item> itens) {
    this.data = data;
    this.feriado = feriado;
    this.rotinas = List.copyOf(rotinas);
    this.itens = List.copyOf(itens);
  }

  public LocalDate data() {
    return data;
  }

  public Optional<Feriado> feriado() {
    return Optional.ofNullable(feriado);
  }

  /** Todas, inclusive as que não têm dia e só valem quando a pessoa liga. */
  public List<Rotina> rotinas() {
    return rotinas;
  }

  /** As rotinas que valeriam se a data fosse neste dia da semana. */
  public Set<Id> comoEm(DayOfWeek outro) {
    return ids(rotina -> rotina.costumaValer(outro));
  }

  /** O que dá para escolher com estas rotinas, na ordem do dia. O que já teve resposta não entra. */
  public List<ItemDoDia> itensCom(Set<Id> ligadas) {
    return itens.stream()
        .filter(item -> item.cabeEm(data) && !item.tipo().ficaGuardado())
        .filter(item -> daRotina(item, ligadas))
        .map(item -> new ItemDoDia(item, data))
        .collect(Collectors.collectingAndThen(Collectors.toList(), ItemDoDia::semRepetir))
        .stream()
        .filter(item -> item.aberto() || item.item().fora(data))
        .sorted(
            Comparator.comparing(
                (ItemDoDia item) ->
                    item.comeca().orElse(data.plusDays(3).atStartOfDay())))
        .collect(Collectors.toList());
  }

  private boolean daRotina(Item item, Set<Id> ligadas) {
    return item.plano(data).rotina().map(ligadas::contains).orElse(true);
  }

  /** Como o dia está agora. */
  public EscolhasDoDia escolhas() {
    var ligadas = ids(rotina -> rotina.vale(data));
    var possiveis = itensCom(ligadas);
    return new EscolhasDoDia(
        feriado,
        ligadas,
        possiveis.stream()
            .filter(item -> item.item().fora(data))
            .map(ItemDoDia::id)
            .collect(Collectors.toSet()),
        horas(possiveis),
        Map.of());
  }

  private Map<Id, LocalDateTime> horas(List<ItemDoDia> possiveis) {
    return possiveis.stream()
        .filter(item -> item.item().horaDesteDia(data).isPresent())
        .collect(
            Collectors.toMap(
                ItemDoDia::id, item -> item.item().horaDesteDia(data).orElseThrow()));
  }

  /** Falso quando o dia segue o costume: as rotinas de sempre e nada fora. */
  public boolean mudou() {
    var agora = escolhas();
    return !agora.rotinas().equals(comoEm(data.getDayOfWeek()))
        || !agora.fora().isEmpty()
        || !agora.horas().isEmpty();
  }

  /** Os remédios que deixariam de avisar: a pessoa precisa ver isso antes de salvar. */
  public List<String> remediosSemAviso(EscolhasDoDia escolhas) {
    var costume = ids(rotina -> rotina.costumaValer(data.getDayOfWeek()) || rotina.vale(data));
    return itensCom(costume).stream()
        .filter(item -> item.tipo() == TipoDeItem.REMEDIO)
        .filter(item -> !entra(item, escolhas))
        .map(ItemDoDia::titulo)
        .distinct()
        .collect(Collectors.toList());
  }

  private boolean entra(ItemDoDia item, EscolhasDoDia escolhas) {
    return escolhas.fora().stream().noneMatch(item::tem)
        && !escolhas.mudancas().containsKey(item.id())
        && item.todos().stream().anyMatch(um -> daRotina(um, escolhas.rotinas()));
  }

  private Set<Id> ids(Predicate<Rotina> criterio) {
    return rotinas.stream().filter(criterio).map(Rotina::id).collect(Collectors.toSet());
  }
}
