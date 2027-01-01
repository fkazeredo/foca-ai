package com.fksoftwares.focaai.domain.dia;

import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;

/** Um item visto em um dia específico. */
public final class ItemDoDia {
  /** Empates se resolvem pelo prazo mais próximo e, depois, pelo que toma menos tempo. */
  public static final Comparator<ItemDoDia> POR_RELEVANCIA =
      Comparator.comparing(ItemDoDia::relevancia)
          .thenComparing(item -> item.item.plano().detalhes().prazo().orElse(LocalDate.MAX))
          .thenComparing(item -> item.item.plano().detalhes().minutos());

  private final Item item;
  private final LocalDate dia;

  public ItemDoDia(Item item, LocalDate dia) {
    this.item = Objects.requireNonNull(item);
    this.dia = Objects.requireNonNull(dia);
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
    return item.titulo();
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

  boolean conflitaCom(ItemDoDia outro) {
    return termina().isPresent()
        && outro.termina().isPresent()
        && comeca().orElseThrow().isBefore(outro.ocupaAte())
        && outro.comeca().orElseThrow().isBefore(ocupaAte());
  }
}
