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
  private final Id referencia;
  private final long segundos;
  private final Dinheiro valor;
  private final LocalDate doDia;
  private final String assunto;

  /**
   * @param doDia o dia a que o fato pertence, quando não é o mesmo em que aconteceu
   * @param assunto o tipo do item, ou vazio
   */
  public Registro(
      Id id,
      TipoDeRegistro tipo,
      String titulo,
      LocalDateTime quando,
      Id referencia,
      long segundos,
      Dinheiro valor,
      LocalDate doDia,
      String assunto) {
    this.id = Objects.requireNonNull(id);
    this.tipo = Objects.requireNonNull(tipo);
    this.titulo = Objects.requireNonNull(titulo);
    this.quando = Objects.requireNonNull(quando);
    this.referencia = referencia;
    this.segundos = segundos;
    this.valor = Objects.requireNonNull(valor);
    this.doDia = doDia;
    this.assunto = Objects.requireNonNull(assunto);
  }

  public static Registro de(TipoDeRegistro tipo, String titulo, LocalDateTime quando) {
    return new Registro(Id.novo(), tipo, titulo, quando, null, 0, Dinheiro.ZERO, null, "");
  }

  public Registro sobre(Id item) {
    return new Registro(id, tipo, titulo, quando, item, segundos, valor, doDia, assunto);
  }

  public Registro durando(long novosSegundos) {
    return new Registro(id, tipo, titulo, quando, referencia, novosSegundos, valor, doDia, assunto);
  }

  public Registro custando(Dinheiro novoValor) {
    return new Registro(id, tipo, titulo, quando, referencia, segundos, novoValor, doDia, assunto);
  }

  public Registro doDia(LocalDate dia) {
    return new Registro(
        id, tipo, titulo, quando, referencia, segundos, valor, dia, assunto);
  }

  public Registro sobreUm(String novoAssunto) {
    return new Registro(
        id, tipo, titulo, quando, referencia, segundos, valor, doDia, novoAssunto);
  }

  public Id id() {
    return id;
  }

  public TipoDeRegistro tipo() {
    return tipo;
  }

  /** Vazio quando o tipo já diz tudo. */
  public String titulo() {
    return titulo;
  }

  public LocalDateTime quando() {
    return quando;
  }

  public LocalDate dia() {
    return quando.toLocalDate();
  }

  /** Responder à 0:30 o que era das 22:00 conta para o dia das 22:00. */
  public LocalDate doDia() {
    return doDia == null ? dia() : doDia;
  }

  public String assunto() {
    return assunto;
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
