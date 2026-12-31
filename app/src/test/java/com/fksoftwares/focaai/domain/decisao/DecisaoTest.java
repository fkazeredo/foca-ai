package com.fksoftwares.focaai.domain.decisao;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.domain.shared.*;
import org.junit.Test;

public class DecisaoTest {
  @Test
  public void soSugereEsperarQuandoEsperarNaoTrazConsequencia() {
    var r = Reflexao.sobre(Caminho.COMPRAR).responder(Resposta.NAO).responder(Resposta.NAO);
    assertFalse(r.podeEsperar());
    assertTrue(r.responder(Resposta.NAO).podeEsperar());
    assertFalse(r.responder(Resposta.SIM).podeEsperar());
  }

  @Test
  public void pularLevaDiretoAoFimSemInventarResposta() {
    var r = Reflexao.sobre(Caminho.COMPRAR).pular();
    assertTrue(r.terminou());
    assertFalse(r.podeEsperar());
  }
}
