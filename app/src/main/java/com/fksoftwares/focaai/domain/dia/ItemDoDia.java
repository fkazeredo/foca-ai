package com.fksoftwares.focaai.domain.dia;

import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Um item visto em um dia específico. */
public final class ItemDoDia {
  /** Empates se resolvem pelo prazo mais próximo e, depois, pelo que toma menos tempo. */
  public static final Comparator<ItemDoDia> POR_RELEVANCIA =
      Comparator.comparing(ItemDoDia::relevancia)
          .thenComparing(item -> item.plano().detalhes().prazo().orElse(LocalDate.MAX))
          .thenComparing(item -> item.plano().detalhes().minutos());

  private final Item item;
  private final LocalDate dia;
  private final List<Item> iguais;

  public ItemDoDia(Item item, LocalDate dia) {
    this(item, dia, List.of());
  }

  private ItemDoDia(Item item, LocalDate dia, List<Item> iguais) {
    this.item = Objects.requireNonNull(item);
    this.dia = Objects.requireNonNull(dia);
    this.iguais = iguais;
  }

  /**
   * O mesmo item, na mesma hora, trazido por duas rotinas, é uma coisa só para quem vive o dia.
   * Aparece o que já foi mexido; os outros vão junto, para o que mudar em um valer em todos.
   */
  public static List<ItemDoDia> semRepetir(Collection<ItemDoDia> todos) {
    var juntos = new ArrayList<List<ItemDoDia>>();
    for (var novo : todos)
      juntos.stream()
          .filter(grupo -> grupo.get(0).igualA(novo))
          .findFirst()
          .ifPresentOrElse(
              grupo -> grupo.add(novo), () -> juntos.add(new ArrayList<>(List.of(novo))));
    return juntos.stream().map(ItemDoDia::juntar).collect(Collectors.toList());
  }

  private static ItemDoDia juntar(List<ItemDoDia> grupo) {
    if (grupo.size() == 1) return grupo.get(0);
    var aVista =
        grupo.stream()
            .min(
                Comparator.comparing((ItemDoDia um) -> um.item.fora(um.dia))
                    .thenComparing(ItemDoDia::aberto)
                    .thenComparing(um -> !um.item.mexido(um.dia))
                    .thenComparing(um -> um.id().valor()))
            .orElseThrow();
    return new ItemDoDia(
        aVista.item,
        aVista.dia,
        grupo.stream()
            .filter(outro -> outro != aVista)
            .map(ItemDoDia::item)
            .collect(Collectors.toUnmodifiableList()));
  }

  /** Conta a hora do plano, e não a adiada: adiar um não separa os dois. */
  private boolean igualA(ItemDoDia outro) {
    return item.repete()
        && outro.item.repete()
        && mesmaCoisa(outro)
        && plano().quando().momento(dia).equals(outro.plano().quando().momento(dia))
        && plano().detalhes().mesmoTempo(outro.plano().detalhes());
  }

  /** O mesmo tipo e o mesmo nome, no mesmo dia. */
  boolean mesmaCoisa(ItemDoDia outro) {
    return dia.equals(outro.dia)
        && tipo() == outro.tipo()
        && plano().titulo().parecidoCom(outro.plano().titulo());
  }

  /** Este e os iguais a ele neste dia. */
  public List<Item> todos() {
    return Stream.concat(Stream.of(item), iguais.stream()).collect(Collectors.toList());
  }

  /** Está em mais de uma rotina neste dia. */
  public boolean repetido() {
    return !iguais.isEmpty();
  }

  public boolean tem(Id id) {
    return todos().stream().anyMatch(um -> um.id().equals(id));
  }

  /** O que vale neste dia, com o que a pessoa mudou só nele. */
  public PlanoDeItem plano() {
    return item.plano(dia);
  }

  public Item item() {
    return item;
  }

  public LocalDate dia() {
    return dia;
  }

  public Id id() {
    return item.id();
  }

  public TipoDeItem tipo() {
    return item.tipo();
  }

  public String titulo() {
    return item.titulo(dia);
  }

  public String descricao() {
    return plano().detalhes().descricao();
  }

  public Optional<LocalDateTime> comeca() {
    return item.momento(dia);
  }

  public Optional<LocalDateTime> termina() {
    return item.terminaEm(dia);
  }

  public Optional<LocalDateTime> sai() {
    return item.saiEm(dia);
  }

  /** Quando a pessoa precisa parar o que está fazendo por causa deste item. */
  Optional<LocalDateTime> interrompe() {
    return item.preparaEm(dia).or(this::comeca);
  }

  /** Anotado para depois do outro: ficar perto dele é o combinado. */
  boolean esperaPor(ItemDoDia outro) {
    return plano().quando().espera(outro.id());
  }

  /** Com o tempo de se arrumar e o trajeto. */
  LocalDateTime inicio() {
    return interrompe().orElseThrow();
  }

  LocalDateTime ocupaAte() {
    return termina().or(this::comeca).orElseThrow();
  }

  public Optional<String> proximoPasso() {
    return item.proximoPasso(dia);
  }

  public Relevancia relevancia() {
    return Relevancia.de(item, dia);
  }

  public boolean aberto() {
    return item.aberto(dia);
  }

  public boolean feito() {
    return item.feito(dia);
  }

  public Optional<LocalDateTime> respondidoEm() {
    return item.respondidoEm(dia);
  }
}
