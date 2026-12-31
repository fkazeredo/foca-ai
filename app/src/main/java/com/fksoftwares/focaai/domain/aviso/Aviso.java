package com.fksoftwares.focaai.domain.aviso;

import com.fksoftwares.focaai.domain.item.Passo;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/** Algo que precisa chegar à pessoa em um horário. */
public final class Aviso {
  private final TipoDeAviso tipo;
  private final Id item;
  private final LocalDate dia;
  private final Passo passo;
  private final String titulo;
  private final LocalDateTime quando;
  private final Intensidade intensidade;

  public Aviso(
      TipoDeAviso tipo,
      Id item,
      LocalDate dia,
      Passo passo,
      String titulo,
      LocalDateTime quando,
      Intensidade intensidade) {
    this.tipo = Objects.requireNonNull(tipo);
    this.item = item;
    this.dia = dia;
    this.passo = passo;
    this.titulo = titulo;
    this.quando = quando;
    this.intensidade = intensidade;
  }

  public static Aviso geral(
      TipoDeAviso tipo, String titulo, LocalDateTime quando, Intensidade intensidade) {
    return new Aviso(tipo, null, null, null, titulo, quando, intensidade);
  }

  /** O mesmo assunto em outro ponto da conversa. */
  public Aviso em(Passo novo, LocalDateTime agora, Intensidade nova) {
    return new Aviso(tipo, item, dia, novo, titulo, agora, nova);
  }

  /** Dois avisos com a mesma chave são o mesmo aviso. */
  public String chave() {
    return tipo + "|" + (item == null ? "" : item + "|" + dia + "|" + passo) + "|" + quando;
  }

  public TipoDeAviso tipo() {
    return tipo;
  }

  public Optional<Id> item() {
    return Optional.ofNullable(item);
  }

  public Optional<LocalDate> dia() {
    return Optional.ofNullable(dia);
  }

  public Optional<Passo> passo() {
    return Optional.ofNullable(passo);
  }

  public String titulo() {
    return titulo;
  }

  public LocalDateTime quando() {
    return quando;
  }

  public Intensidade intensidade() {
    return intensidade;
  }
}
