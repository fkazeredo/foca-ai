package com.fksoftwares.focaai.domain.dia;

import com.fksoftwares.focaai.domain.tarefa.Tarefa;

public final class SugestaoDeEncaixe {
  private final Tarefa tarefa;
  private final Encaixe encaixe;

  SugestaoDeEncaixe(Tarefa tarefa, Encaixe encaixe) {
    this.tarefa = tarefa;
    this.encaixe = encaixe;
  }

  public Tarefa tarefa() {
    return tarefa;
  }

  public Encaixe encaixe() {
    return encaixe;
  }
}
