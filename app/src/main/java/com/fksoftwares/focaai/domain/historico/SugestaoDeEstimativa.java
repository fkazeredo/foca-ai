package com.fksoftwares.focaai.domain.historico;

import com.fksoftwares.focaai.domain.shared.Id;

public final class SugestaoDeEstimativa {
  private final Id tarefa;
  private final String titulo;
  private final int minutosEstimados;
  private final int minutosReais;
  private final int amostras;

  SugestaoDeEstimativa(
      Id tarefa, String titulo, int minutosEstimados, int minutosReais, int amostras) {
    this.tarefa = tarefa;
    this.titulo = titulo;
    this.minutosEstimados = minutosEstimados;
    this.minutosReais = minutosReais;
    this.amostras = amostras;
  }

  public Id tarefa() {
    return tarefa;
  }

  public String titulo() {
    return titulo;
  }

  public int minutosEstimados() {
    return minutosEstimados;
  }

  public int minutosReais() {
    return minutosReais;
  }

  public int amostras() {
    return amostras;
  }
}
