package com.fksoftwares.focaai.domain.regra;

import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/** Uma vez em que o impulso apareceu e o que a pessoa fez com ele. */
public final class Ocorrencia {
  public enum Desfecho {
    /** Nenhuma regra valia ali. */
    LIVRE,
    SEGUIDA,
    EXCECAO,
    /** Algo que não dependia da pessoa. Não gasta exceção. */
    IMPREVISTO,
    /** Fez mesmo sem exceção, onde o app não tem como impedir. */
    FORA,
    SUGESTAO_RECUSADA
  }

  private final Id id;
  private final Id regra;
  private final Momento momento;
  private final Id item;
  private final LocalDateTime quando;
  private final Desfecho desfecho;
  private final String nota;

  /** @param regra nula quando nenhuma valia */
  public Ocorrencia(
      Id id,
      Id regra,
      Momento momento,
      Id item,
      LocalDateTime quando,
      Desfecho desfecho,
      String nota) {
    this.id = Objects.requireNonNull(id);
    this.regra = regra;
    this.momento = Objects.requireNonNull(momento);
    this.item = item;
    this.quando = Objects.requireNonNull(quando);
    this.desfecho = Objects.requireNonNull(desfecho);
    this.nota = nota.trim();
  }

  public static Ocorrencia de(Impulso impulso, Id regra, Desfecho desfecho, String nota) {
    return new Ocorrencia(
        Id.novo(),
        regra,
        impulso.momento(),
        impulso.item().orElse(null),
        impulso.quando(),
        desfecho,
        nota);
  }

  boolean foi(Desfecho esperado) {
    return desfecho == esperado;
  }

  boolean daRegra(Id esperada) {
    return esperada.equals(regra);
  }

  public Id id() {
    return id;
  }

  public Optional<Id> regra() {
    return Optional.ofNullable(regra);
  }

  public Momento momento() {
    return momento;
  }

  public Optional<Id> item() {
    return Optional.ofNullable(item);
  }

  public LocalDateTime quando() {
    return quando;
  }

  public Desfecho desfecho() {
    return desfecho;
  }

  /** O motivo da exceção ou o que houve no imprevisto. */
  public String nota() {
    return nota;
  }
}
