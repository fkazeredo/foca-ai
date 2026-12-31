package com.fksoftwares.focaai.domain.rotina;

import com.fksoftwares.focaai.domain.shared.Etapas;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

/** Um dia da rotina. Imutável; quem decide as transições é a {@link Rotina}. */
public final class Execucao {
  public enum Estado {
    ABERTA,
    CONCLUIDA,
    PULADA
  }

  private final LocalDate dia;
  private final Estado estado;
  private final Etapas etapas;
  private final String pista;
  private final LocalDateTime liberadaPara;

  public Execucao(
      LocalDate dia, Estado estado, Etapas etapas, String pista, LocalDateTime liberadaPara) {
    this.dia = dia;
    this.estado = estado;
    this.etapas = etapas;
    this.pista = pista.trim();
    this.liberadaPara = liberadaPara;
  }

  static Execucao aberta(LocalDate dia, Etapas etapas) {
    return new Execucao(dia, Estado.ABERTA, etapas, "", null);
  }

  Execucao em(Estado novo) {
    return new Execucao(dia, novo, etapas, pista, liberadaPara);
  }

  Execucao com(Etapas novas) {
    return new Execucao(dia, estado, novas, pista, liberadaPara);
  }

  Execucao comPista(String nova) {
    return new Execucao(dia, estado, etapas, nova, liberadaPara);
  }

  Execucao liberada(LocalDateTime quando) {
    return new Execucao(dia, estado, etapas, pista, quando);
  }

  public LocalDate dia() {
    return dia;
  }

  public Estado estado() {
    return estado;
  }

  public Etapas etapas() {
    return etapas;
  }

  public String pista() {
    return pista;
  }

  public Optional<LocalDateTime> liberadaPara() {
    return Optional.ofNullable(liberadaPara);
  }
}
