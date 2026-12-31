package com.fksoftwares.focaai.domain.decisao;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.domain.shared.*;
import java.time.LocalDateTime;
import org.junit.Test;

public class DecisaoTest {
  private final LocalDateTime agora = LocalDateTime.of(2026, 12, 31, 10, 0);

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

  @Test
  public void desejoVoltaNoPrazoEPodeSerAdiadoDeNovo() {
    var d = Desejo.guardar(new Titulo("Pedal"), Dinheiro.centavos(85000), 48, agora);
    assertFalse(d.prontoParaRever(agora.plusHours(47)));
    assertTrue(d.prontoParaRever(agora.plusHours(48)));
    d.adiar(24, agora.plusHours(48));
    assertFalse(d.prontoParaRever(agora.plusHours(50)));
  }

  @Test
  public void desistirNaoContaComoDinheiroEconomizado() {
    var d = Desejo.guardar(new Titulo("Pedal"), Dinheiro.centavos(85000), 48, agora);
    assertEquals(Dinheiro.ZERO, d.desistir(agora).valor());
    assertThrows(RegraVioladaException.class, () -> d.comprar(agora));
  }
}
