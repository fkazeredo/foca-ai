package com.fksoftwares.focaai.domain.foco;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.shared.*;
import org.junit.Test;

public class SessaoDeFocoTest {
  private static final long MIN = 60_000;

  private Instante em(double minutos) {
    return new Instante((long) (1_000_000_000L + minutos * MIN), (long) (500_000 + minutos * MIN));
  }

  private SessaoDeFoco pomodoro() {
    return SessaoDeFoco.iniciar(new Titulo("Revisar"), Alvo.livre(), MetodoDeFoco.POMODORO, em(0));
  }

  @Test
  public void pausaNaoContaComoFoco() {
    var sessao = pomodoro();
    sessao.pausar(em(8));
    sessao.continuar(em(11));
    var fato = sessao.encerrar(em(15)).orElseThrow();
    assertEquals(12 * 60, fato.segundos());
    assertEquals(TipoDeRegistro.FOCO, fato.tipo());
  }

  @Test
  public void blocoEsquecidoAbertoParaNoLimite() {
    var sessao = pomodoro();
    assertTrue(sessao.acabou(em(300)));
    assertEquals(25 * 60, sessao.encerrar(em(300)).orElseThrow().segundos());
  }

  @Test
  public void mudarORelogioDoAparelhoNaoAlteraOTempo() {
    var sessao = pomodoro();
    var adiantado = new Instante(em(10).epoch() + 600 * MIN, em(10).monotonico());
    assertEquals(15 * 60, sessao.restante(adiantado));
  }

  @Test
  public void reiniciarOAparelhoPreservaOQueJaFoiFeito() {
    var sessao = pomodoro();
    var depoisDoBoot = new Instante(em(10).epoch(), 2_000);
    sessao.sincronizar(depoisDoBoot);
    var seguinte = new Instante(em(12).epoch(), 2_000 + 2 * MIN);
    assertEquals(13 * 60, sessao.restante(seguinte));
  }

  @Test
  public void transicoesInvalidasSaoRecusadas() {
    var sessao = pomodoro();
    assertThrows(RegraVioladaException.class, () -> sessao.continuar(em(1)));
    sessao.pausar(em(1));
    assertThrows(RegraVioladaException.class, () -> sessao.pausar(em(2)));
    sessao.encerrar(em(2));
    assertThrows(RegraVioladaException.class, () -> sessao.continuar(em(3)));
  }

  @Test
  public void sessaoDeSegundosNaoViraHistorico() {
    assertTrue(pomodoro().encerrar(em(0.05)).isEmpty());
  }

  @Test
  public void descansoSegueOMetodoENaoSomaFoco() {
    var sessao = pomodoro();
    var descanso = sessao.descansar(em(25));
    assertEquals(5 * 60, descanso.restante(em(25)));
    assertEquals(TipoDeRegistro.DESCANSO, descanso.encerrar(em(30)).orElseThrow().tipo());
    var livre = SessaoDeFoco.iniciar(new Titulo("Mixar"), Alvo.livre(), MetodoDeFoco.FLOWTIME, em(0));
    assertEquals(8 * 60, livre.descansar(em(40)).restante(em(40)));
  }

  @Test
  public void quartoBlocoDoPomodoroPedePausaLonga() {
    var sessao = pomodoro();
    for (int bloco = 1; bloco < 4; bloco++) sessao = sessao.descansar(em(25)).proximoBloco(em(0));
    assertEquals(4, sessao.bloco());
    assertEquals(15 * 60, sessao.descansar(em(25)).restante(em(25)));
  }

  @Test
  public void oPersonalizadoTerminaNosBlocosPlanejados() {
    var metodo = MetodoDeFoco.personalizado(40, 10, 2);
    assertEquals(metodo, MetodoDeFoco.de(metodo.codigo()));
    assertFalse(metodo.completa(1));
    assertTrue(metodo.completa(2));
    assertFalse(MetodoDeFoco.POMODORO.completa(8));
  }

  @Test
  public void maisTempoEstendeOBloco() {
    var sessao = pomodoro();
    sessao.estender(5, em(25));
    assertFalse(sessao.acabou(em(25)));
    assertEquals(5 * 60, sessao.restante(em(25)));
  }
}
