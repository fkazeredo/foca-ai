package com.fksoftwares.focaai.domain.shared;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.time.LocalTime;
import org.junit.Test;

public class RitmoTest {
  private static final LocalTime NOVE = LocalTime.of(9, 0);
  private static final LocalTime DEZENOVE = LocalTime.of(19, 0);

  @Test
  public void comecaComOsValoresQueOAppSempreUsou() {
    assertEquals(NOVE, Ritmo.padrao().manha());
    assertEquals(DEZENOVE, Ritmo.padrao().noite());
    assertEquals(10, Ritmo.padrao().intervalo());
    assertEquals(3, Ritmo.padrao().vezes());
  }

  @Test
  public void aNoiteVemDepoisDaManhaEAsPerguntasTemLimite() {
    assertThrows(RegraVioladaException.class, () -> new Ritmo(DEZENOVE, NOVE, 10, 3));
    assertThrows(RegraVioladaException.class, () -> new Ritmo(NOVE, DEZENOVE, 1, 3));
    assertThrows(RegraVioladaException.class, () -> new Ritmo(NOVE, DEZENOVE, 10, 4));
  }
}
