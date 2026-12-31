package com.fksoftwares.focaai.domain.orientacao;

public enum Situacao {
  COMECAR("Não consigo começar"),
  PRIORIDADES("Está tudo misturado"),
  DISTRACAO("Perdi o foco"),
  IMPULSO("Quero decidir com calma"),
  ROTINA("Fiquei dias fora"),
  TEMPO("Não consigo parar"),
  PAUSA("Preciso descansar"),
  NOITE("Preparar a noite"),
  RETOMADA("Onde eu parei?");

  private final String nome;

  Situacao(String nome) {
    this.nome = nome;
  }

  public String nome() {
    return nome;
  }
}
