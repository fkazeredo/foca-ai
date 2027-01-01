package com.fksoftwares.focaai.domain.item;

/** O que um texto que fala em comprar quer dizer. */
public enum Compra {
  /** O texto não fala em comprar, ou o que falta já tem outro lugar no app. */
  NAO,

  /** "Comprar X" serve para repor algo e para algo novo: só a pessoa sabe. */
  PERGUNTAR,

  /** É vontade: passa por Decidir com calma, e não pelos itens do dia. */
  DESEJO
}
