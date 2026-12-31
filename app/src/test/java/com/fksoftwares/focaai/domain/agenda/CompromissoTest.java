package com.fksoftwares.focaai.domain.agenda;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.domain.shared.*;
import java.time.*;
import org.junit.Test;

public class CompromissoTest {
  private final LocalDate hoje = LocalDate.of(2026, 12, 31);

  private Compromisso as(int h, int m, int hFim, int mFim) {
    return Compromisso.novo(
        new PlanoDeCompromisso(
            new Titulo("Ensaio"),
            hoje,
            LocalTime.of(h, m),
            LocalTime.of(hFim, mFim),
            Recorrencia.nenhuma(),
            10,
            30,
            15,
            ModoDeAviso.NOTIFICACAO));
  }

  @Test
  public void horaDeSairDescontaTrajetoEHoraDePrepararDescontaOsDois() {
    var ensaio = as(19, 30, 22, 0);
    assertEquals(hoje.atTime(19, 0), ensaio.saiEm(hoje));
    assertEquals(hoje.atTime(18, 50), ensaio.preparaEm(hoje));
  }

  @Test
  public void encostarNaoEConflito() {
    assertTrue(as(8, 0, 9, 0).conflitaCom(as(8, 30, 9, 30), hoje));
    assertFalse(as(8, 0, 9, 0).conflitaCom(as(9, 0, 10, 0), hoje));
  }

  @Test
  public void showQueViraANoiteTerminaNoDiaSeguinte() {
    assertEquals(hoje.plusDays(1).atTime(1, 0), as(22, 0, 1, 0).terminaEm(hoje));
    assertThrows(RegraVioladaException.class, () -> as(22, 0, 22, 0));
  }

  @Test
  public void cancelarUmDiaMantemASerie() {
    var aula =
        Compromisso.novo(
            new PlanoDeCompromisso(
                new Titulo("Aula"), hoje, LocalTime.of(8, 0), LocalTime.of(9, 0),
                Recorrencia.diaria(), 0, 0, 0, ModoDeAviso.SILENCIO));
    aula.cancelarEm(hoje.plusDays(1));
    assertFalse(aula.ocorre(hoje.plusDays(1)));
    assertTrue(aula.ocorre(hoje.plusDays(2)));
  }
}
