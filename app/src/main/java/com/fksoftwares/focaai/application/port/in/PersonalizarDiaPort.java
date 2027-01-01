package com.fksoftwares.focaai.application.port.in;

import java.time.LocalDate;

/** Muda um dia só: quais rotinas valem, o que fica de fora, a hora de cada coisa e o feriado. */
public interface PersonalizarDiaPort {
  DiaAberto consultar(LocalDate dia);

  /** Devolve como o dia estava, para dar para desfazer. */
  EscolhasDoDia salvar(LocalDate dia, EscolhasDoDia escolhas);

  /** Só marca: nada no dia muda. */
  void marcarFeriado(LocalDate dia);

  /** O dia volta a ser o de costume. O que já teve resposta fica como está. */
  void desmarcarFeriado(LocalDate dia);
}
