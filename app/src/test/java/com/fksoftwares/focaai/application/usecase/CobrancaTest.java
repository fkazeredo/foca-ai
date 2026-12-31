package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.domain.historico.*;
import com.fksoftwares.focaai.domain.item.*;
import com.fksoftwares.focaai.domain.shared.*;
import java.time.*;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.junit.Test;

/** A conversa de ponta a ponta, do aviso à resposta. */
public class CobrancaTest {
  private final Cenario c = new Cenario();
  private final LocalDate hoje = c.agora.toLocalDate();

  private Id anotar(TipoDeItem tipo, String titulo, int hora, int minuto, boolean firme) {
    return c.app.itens.salvar(
        null,
        PlanoDeItem.de(tipo, new Titulo(titulo))
            .quando(Quando.em(hoje, LocalTime.of(hora, minuto)))
            .avisando(ModoDeAviso.OS_DOIS, firme));
  }

  private List<TipoDeRegistro> historico() {
    return c.app.historico.consultar(Periodo.dia(hoje)).registros().stream()
        .map(Registro::tipo)
        .collect(Collectors.toList());
  }

  @Test
  public void vouFazerAgoraPerguntaDepoisETerminaFeito() {
    var id = anotar(TipoDeItem.LEMBRETE, "Avisar o Caio", 10, 30, false);
    c.ate(LocalTime.of(10, 30));
    assertEquals("Avisar o Caio", c.ultima().titulo());
    c.agora = hoje.atTime(10, 33);
    c.tocar("Vou fazer agora");
    c.ate(LocalTime.of(10, 43));
    assertEquals("Deu certo?", c.ultima().texto());
    c.tocar("Já fiz");
    assertTrue(c.app.itens.buscar(id).orElseThrow().feito(hoje));
    assertTrue(c.programados.isEmpty());
    assertEquals(List.of(TipoDeRegistro.FEITO), historico());
  }

  @Test
  public void aindaNaoLevaAAjudaSemAbrirOApp() {
    anotar(TipoDeItem.LEMBRETE, "Avisar o Caio", 10, 30, false);
    c.ate(LocalTime.of(10, 40));
    c.tocar("Ainda não");
    c.tocar("Falta tempo");
    assertEquals("Faça a versão curta", c.ultima().titulo());
    c.tocar("Vou fazer agora");
    assertEquals(1, c.programados.size());
  }

  @Test
  public void ignorarInsisteParaEVoltaANoite() {
    anotar(TipoDeItem.LEMBRETE, "Avisar o Caio", 17, 5, true);
    c.ate(LocalTime.of(18, 59));
    assertEquals(4, c.mostrados.size());
    c.ate(LocalTime.of(19, 0));
    assertEquals("Ainda dá tempo hoje.", c.ultima().texto());
    c.tocar("Amanhã");
    assertEquals(hoje.plusDays(1).atTime(17, 5), c.programados.get(0).quando());
  }

  @Test
  public void aSegundaVezQueAdiaPerguntaOQueEstaNoCaminho() {
    anotar(TipoDeItem.TAREFA, "Enviar relatório", 10, 30, false);
    c.ate(LocalTime.of(10, 30));
    c.tocar("Agora não");
    c.tocar("Em 10 min");
    c.ate(LocalTime.of(10, 40));
    c.tocar("Agora não");
    assertEquals("O que está no caminho?", c.ultima().titulo());
  }

  @Test
  public void responderDuasVezesRegistraUma() {
    anotar(TipoDeItem.LEMBRETE, "Avisar", 10, 30, false);
    c.ate(LocalTime.of(10, 30));
    c.tocar("Já fiz");
    c.tocar("Já fiz");
    assertEquals(1, historico().size());
  }

  @Test
  public void soltarTiraDaListaEDeixaRastroNoHistorico() {
    var id = anotar(TipoDeItem.LEMBRETE, "Avisar", 10, 30, true);
    c.ate(LocalTime.of(10, 50));
    c.tocar("Soltar");
    assertTrue(c.app.itens.buscar(id).isEmpty());
    assertEquals(List.of(TipoDeRegistro.PULADO), historico());
  }

  @Test
  public void compromissoCanceladoPodeVirarLembrete() {
    anotar(TipoDeItem.COMPROMISSO, "Dentista", 11, 0, false);
    c.ate(LocalTime.of(11, 0));
    c.tocar("Não vou");
    c.tocar("Me lembre amanhã");
    var itens = c.app.itens.listar();
    assertEquals(1, itens.size());
    assertEquals("Remarcar: Dentista", itens.get(0).titulo());
    assertEquals(hoje.plusDays(1).atTime(9, 0), c.programados.get(0).quando());
  }

  @Test
  public void muitasPerguntasViramUmaSo() {
    for (int i = 0; i < 3; i++) anotar(TipoDeItem.LEMBRETE, "Item " + i, 10, 30, false);
    c.ate(LocalTime.of(10, 40));
    assertEquals("3 coisas para confirmar", c.ultima().titulo());
  }

  @Test
  public void pararOSomNaoContaComoFeito() {
    var id = anotar(TipoDeItem.REMEDIO, "Vitamina", 10, 30, true);
    c.ate(LocalTime.of(10, 30));
    c.app.responderAvisos.pararSom(c.naTela.get(0));
    assertEquals(2, c.mostrados.size());
    assertTrue(c.app.itens.buscar(id).orElseThrow().aberto(hoje));
    c.ate(LocalTime.of(10, 40));
    assertEquals("Confirma para mim?", c.ultima().texto());
  }

  @Test
  public void baterOPontoAntecipaOQueVinhaDepois() {
    var ponto = anotar(TipoDeItem.MARCO, "Ponto", 17, 0, false);
    var aviso =
        c.app.itens.salvar(
            null,
            PlanoDeItem.de(TipoDeItem.LEMBRETE, new Titulo("Avisar"))
                .quando(Quando.em(hoje, LocalTime.of(17, 5)).depoisDe(ponto)));
    c.agora = hoje.atTime(16, 40);
    c.app.itens.concluir(ponto, hoje);
    assertEquals(hoje.atTime(16, 45), c.chamada(aviso, Passo.ABERTURA).orElseThrow().quando());
  }

  @Test
  public void avisoAntigoDeItemRemarcadoEDescartado() {
    var id = anotar(TipoDeItem.LEMBRETE, "Avisar", 10, 30, false);
    var antigo = c.programados.get(0);
    c.app.itens.mudarDeDia(id, hoje.plusDays(1));
    c.avancar(30);
    c.app.responderAvisos.entregar(antigo);
    assertTrue(c.mostrados.isEmpty());
  }

  @Test
  public void avisoAtrasadoPeloSistemaAindaChega() {
    anotar(TipoDeItem.LEMBRETE, "Avisar", 10, 30, false);
    var aviso = c.programados.get(0);
    c.avancar(43);
    c.app.responderAvisos.entregar(aviso);
    assertEquals(1, c.mostrados.size());
  }

  @Test
  public void comTitulosOcultosNadaPessoalAparece() {
    anotar(TipoDeItem.LEMBRETE, "Assunto particular", 10, 30, false);
    c.app.preferencias.salvar(c.app.preferencias.ler().comTitulosNosAvisos(false));
    c.ate(LocalTime.of(10, 30));
    assertFalse((c.ultima().titulo() + c.ultima().texto()).contains("particular"));
  }

  @Test
  public void desfazerTiraDoHistoricoEVoltaAAvisar() {
    var id = anotar(TipoDeItem.LEMBRETE, "Avisar", 15, 0, false);
    c.app.itens.concluir(id, hoje);
    assertEquals(Optional.empty(), c.chamada(id, Passo.ABERTURA));
    c.app.itens.reabrir(id, hoje);
    assertTrue(historico().isEmpty());
    assertTrue(c.chamada(id, Passo.ABERTURA).isPresent());
  }

  @Test
  public void excluirMantemOQueJaFoiFeitoNoHistorico() {
    var id = anotar(TipoDeItem.TAREFA, "Enviar relatório", 15, 0, false);
    c.app.itens.concluir(id, hoje);
    c.app.itens.excluir(id);
    assertEquals(1, historico().size());
  }

  @Test
  public void excluirARotinaLevaSoOQueSeRepetiaNela() {
    var rotina = c.app.rotinas.salvar(null, new Titulo("Trabalho"), Recorrencia.diaria());
    var plano =
        PlanoDeItem.de(TipoDeItem.MARCO, new Titulo("Ponto"))
            .quando(Quando.em(hoje, LocalTime.of(17, 0)));
    c.app.itens.salvar(null, plano.sempreEm(rotina));
    var deHoje = c.app.itens.salvar(null, plano.juntoDe(rotina));
    c.app.rotinas.excluir(rotina);
    assertEquals(1, c.app.itens.listar().size());
    assertTrue(c.app.itens.buscar(deHoje).orElseThrow().plano().rotina().isEmpty());
  }

  @Test
  public void oDiaSoViraAsQuatro() {
    anotar(TipoDeItem.TAREFA, "Enviar relatório", 15, 0, false);
    c.agora = hoje.plusDays(1).atTime(1, 30);
    assertEquals(hoje, c.app.hoje.consultar().dia().data());
    c.agora = hoje.plusDays(1).atTime(4, 0);
    assertEquals(1, c.app.hoje.consultar().deAntes().size());
  }

  @Test
  public void oQueDeuVontadeVoltaDepoisESoltarNaoContaComoGasto() {
    c.app.decisoes.guardar(new Titulo("Pedal"), Dinheiro.reais(600), 24);
    var aviso = c.programados.get(0);
    assertEquals(c.agora.plusHours(24), aviso.quando());
    c.agora = aviso.quando();
    c.app.responderAvisos.entregar(aviso);
    c.tocar("Não quero mais");
    var registro =
        c.app.historico.consultar(Periodo.dia(c.agora.toLocalDate())).registros().get(0);
    assertEquals(TipoDeRegistro.COMPRA_DESCARTADA, registro.tipo());
    assertEquals(Dinheiro.ZERO, registro.valor());
  }
}
