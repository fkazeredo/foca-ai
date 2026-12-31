package com.fksoftwares.focaai.domain.aviso;

/** Do que só fica na barra ao que ocupa a tela. */
public enum Intensidade {
  DISCRETO,
  LEMBRETE,
  /** Continuação de uma conversa: aparece, mas não faz barulho. */
  CONVERSA,
  POP_UP,
  ALARME
}
