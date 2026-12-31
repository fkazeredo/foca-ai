package com.fksoftwares.focaai.domain.historico;

import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/** Fato que já aconteceu. É produzido pelos agregados e nunca muda. */
public final class Registro {
  private final Id id;
  private final TipoDeRegistro tipo;
  private final String titulo;
  private final LocalDateTime quando;
  private final boolean horaConhecida;
  private final Id referencia;
  private final long segundos;
  private final Dinheiro valor;

  public Registro(
      Id id,
      TipoDeRegistro tipo,
      String titulo,
      LocalDateTime quando,
      boolean horaConhecida,
      Id referencia,
      long segundos,
      Dinheiro valor) {
    this.id = Objects.requireNonNull(id);
    this.tipo = Objects.requireNonNull(tipo);
    this.titulo = Objects.requireNonNull(titulo);
    this.quando = Objects.requireNonNull(quando);
    this.horaConhecida = horaConhecida;
    this.referencia = referencia;
    this.segundos = segundos;
    this.valor = Objects.requireNonNull(valor);
  }

  public static Registro de(TipoDeRegistro tipo, String titulo, LocalDateTime quando) {
    return new Registro(Id.novo(), tipo, titulo, quando, true, null, 0, Dinheiro.ZERO);
  }

  /** Para dados antigos, que guardavam apenas o dia. */
  public static Registro semHora(TipoDeRegistro tipo, String titulo, LocalDate dia) {
    return new Registro(
        Id.novo(), tipo, titulo, dia.atStartOfDay(), false, null, 0, Dinheiro.ZERO);
  }

  public Registro sobre(Id item) {
    return new Registro(id, tipo, titulo, quando, horaConhecida, item, segundos, valor);
  }

  public Registro durando(long novosSegundos) {
    return new Registro(id, tipo, titulo, quando, horaConhecida, referencia, novosSegundos, valor);
  }

  public Registro custando(Dinheiro novoValor) {
    return new Registro(id, tipo, titulo, quando, horaConhecida, referencia, segundos, novoValor);
  }

  public Id id() {
    return id;
  }

  public TipoDeRegistro tipo() {
    return tipo;
  }

  public String titulo() {
    return titulo;
  }

  public LocalDateTime quando() {
    return quando;
  }

  public LocalDate dia() {
    return quando.toLocalDate();
  }

  public boolean horaConhecida() {
    return horaConhecida;
  }

  public Optional<Id> referencia() {
    return Optional.ofNullable(referencia);
  }

  public long segundos() {
    return segundos;
  }

  public Dinheiro valor() {
    return valor;
  }
}
