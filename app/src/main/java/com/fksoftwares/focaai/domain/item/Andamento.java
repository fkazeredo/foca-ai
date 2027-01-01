package com.fksoftwares.focaai.domain.item;

import com.fksoftwares.focaai.domain.shared.Etapas;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

/** O que aconteceu com um item em um dia. Imutável; quem decide as transições é o {@link Item}. */
public final class Andamento {
  public enum Estado {
    ABERTO,
    FEITO,
    PULADO,
    /** A pessoa tirou do dia antes de ele acontecer. Não é pular: não chegou a valer. */
    FORA
  }

  private final LocalDate dia;
  private final Estado estado;
  private final LocalDateTime respondidoEm;
  private final Etapas etapas;
  private final String pista;
  private final LocalDateTime marcadoPara;
  private final int adiamentos;
  private final boolean combinado;

  public Andamento(
      LocalDate dia,
      Estado estado,
      LocalDateTime respondidoEm,
      Etapas etapas,
      String pista,
      LocalDateTime marcadoPara,
      int adiamentos,
      boolean combinado) {
    this.dia = dia;
    this.estado = estado;
    this.respondidoEm = respondidoEm;
    this.etapas = etapas;
    this.pista = pista.trim();
    this.marcadoPara = marcadoPara;
    this.adiamentos = adiamentos;
    this.combinado = combinado;
  }

  static Andamento aberto(LocalDate dia, Etapas etapas) {
    return new Andamento(dia, Estado.ABERTO, null, etapas, "", null, 0, false);
  }

  Andamento respondido(Estado novo, LocalDateTime agora) {
    return new Andamento(dia, novo, agora, etapas, pista, null, adiamentos, false);
  }

  Andamento reaberto() {
    return new Andamento(dia, Estado.ABERTO, null, etapas, pista, null, adiamentos, false);
  }

  Andamento fora() {
    return new Andamento(dia, Estado.FORA, null, etapas, pista, marcadoPara, adiamentos, false);
  }

  /** Volta ao dia com a hora que tinha. */
  Andamento dentro() {
    return new Andamento(dia, Estado.ABERTO, null, etapas, pista, marcadoPara, adiamentos, false);
  }

  Andamento com(Etapas novas) {
    return new Andamento(
        dia, estado, respondidoEm, novas, pista, marcadoPara, adiamentos, combinado);
  }

  Andamento comPista(String nova) {
    return new Andamento(
        dia, estado, respondidoEm, etapas, nova, marcadoPara, adiamentos, combinado);
  }

  Andamento marcado(LocalDateTime quando) {
    return new Andamento(dia, estado, respondidoEm, etapas, pista, quando, adiamentos, false);
  }

  Andamento adiado(LocalDateTime quando) {
    return new Andamento(dia, estado, respondidoEm, etapas, pista, quando, adiamentos + 1, false);
  }

  /** A pessoa já respondeu ao aviso antes desta hora. */
  Andamento ciente() {
    return new Andamento(
        dia, estado, respondidoEm, etapas, pista, marcadoPara, adiamentos, true);
  }

  public LocalDate dia() {
    return dia;
  }

  public Estado estado() {
    return estado;
  }

  public Optional<LocalDateTime> respondidoEm() {
    return Optional.ofNullable(respondidoEm);
  }

  public Etapas etapas() {
    return etapas;
  }

  public String pista() {
    return pista;
  }

  /** Nova hora combinada, no lugar da planejada. */
  public Optional<LocalDateTime> marcadoPara() {
    return Optional.ofNullable(marcadoPara);
  }

  public int adiamentos() {
    return adiamentos;
  }

  /** Outra hora pede outro combinado: mudar a hora desfaz. */
  public boolean combinado() {
    return combinado;
  }
}
