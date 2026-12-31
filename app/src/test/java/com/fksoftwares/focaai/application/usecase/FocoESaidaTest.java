package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.domain.aviso.TipoDeAviso;
import com.fksoftwares.focaai.domain.foco.*;
import com.fksoftwares.focaai.domain.historico.*;
import com.fksoftwares.focaai.domain.item.*;
import com.fksoftwares.focaai.domain.saida.Orcamento;
import com.fksoftwares.focaai.domain.shared.*;
import java.time.LocalTime;
import org.junit.Test;

public class FocoESaidaTest {
  private final Cenario c = new Cenario();

  private Panorama hoje() {
    return c.app.historico.consultar(Periodo.dia(c.agora.toLocalDate()));
  }

  @Test
  public void anotarDistracaoNaoMexeNaSessao() {
    c.app.foco.iniciar(new Titulo("Mixar"), Alvo.livre(), MetodoDeFoco.POMODORO);
    c.avancar(10);
    c.app.foco.anotar("Comprar cordas");
    c.avancar(5);
    assertEquals(15 * 60, c.app.foco.atual().orElseThrow().decorrido(c.instante()));
    assertEquals(1, c.app.foco.distracoes().size());
  }

  @Test
  public void distracaoViraUmaTarefaSo() {
    c.app.foco.anotar("Comprar cordas");
    var id = c.app.foco.distracoes().get(0).id();
    c.app.foco.virarTarefa(id);
    assertTrue(c.app.foco.distracoes().isEmpty());
    assertThrows(RegraVioladaException.class, () -> c.app.foco.virarTarefa(id));
    assertEquals(1, c.app.itens.listar().size());
  }

  @Test
  public void encerrarOFocoNaoConcluiATarefaEGuardaAPista() {
    var dia = c.agora.toLocalDate();
    var id =
        c.app.itens.salvar(
            null, PlanoDeItem.de(TipoDeItem.TAREFA, new Titulo("Revisar")).quando(Quando.noDia(dia)));
    c.app.foco.iniciar(new Titulo("Revisar"), Alvo.item(id, dia), MetodoDeFoco.POMODORO);
    c.avancar(12);
    c.app.foco.encerrar("Parei na seção 3");
    var tarefa = c.app.itens.buscar(id).orElseThrow();
    assertTrue(tarefa.aberto(dia));
    assertEquals("Parei na seção 3", tarefa.pista(dia));
    assertEquals(12 * 60, hoje().segundosEmFoco());
  }

  @Test
  public void umaSessaoPorVez() {
    c.app.foco.iniciar(new Titulo("A"), Alvo.livre(), MetodoDeFoco.LIVRE);
    assertThrows(
        RegraVioladaException.class,
        () -> c.app.foco.iniciar(new Titulo("B"), Alvo.livre(), MetodoDeFoco.LIVRE));
  }

  @Test
  public void descartarNaoEntraNoHistorico() {
    c.app.foco.iniciar(new Titulo("A"), Alvo.livre(), MetodoDeFoco.LIVRE);
    c.avancar(20);
    c.app.foco.descartar();
    assertTrue(hoje().registros().isEmpty());
    assertTrue(c.app.foco.atual().isEmpty());
  }

  @Test
  public void pausarCancelaOAvisoDeFimEContinuarRecalcula() {
    c.app.foco.iniciar(new Titulo("A"), Alvo.livre(), MetodoDeFoco.POMODORO);
    c.avancar(5);
    c.app.foco.pausar();
    assertFalse(c.temProgramado(TipoDeAviso.FIM_DO_FOCO));
    c.avancar(30);
    c.app.foco.continuar();
    assertEquals(c.agora.plusMinutes(20), c.programado(TipoDeAviso.FIM_DO_FOCO).quando());
  }

  @Test
  public void encerrarASaidaCancelaLembretesEGuardaAConfiguracao() {
    var orcamento = new Orcamento(Dinheiro.reais(200), Dinheiro.reais(50));
    c.app.saidas.iniciar(orcamento, LocalTime.of(23, 0), "", 45);
    assertTrue(c.temProgramado(TipoDeAviso.RUA_PLANO));
    c.app.saidas.gastar(Id.novo(), Dinheiro.reais(30));
    c.app.saidas.encerrar();
    assertFalse(c.temProgramado(TipoDeAviso.RUA_PLANO));
    assertEquals(Dinheiro.reais(30), hoje().registros().get(0).valor());
    assertEquals(
        Dinheiro.reais(200), c.app.saidas.ultima().orElseThrow().orcamento().limite());
  }
}
