package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.domain.aviso.*;
import com.fksoftwares.focaai.domain.shared.*;
import com.fksoftwares.focaai.domain.tarefa.PlanoDeTarefa;
import java.time.*;
import java.util.List;
import org.junit.Test;

public class AvisosTest {
  private final Cenario c = new Cenario();

  private Id tarefa(LocalTime hora) {
    return c.app.tarefas.salvar(
        null,
        new PlanoDeTarefa(
            new Titulo("Ligar para o banco"), c.agora.toLocalDate(), hora, 0, Prioridade.NORMAL,
            List.of(), ModoDeAviso.NOTIFICACAO));
  }

  @Test
  public void oAvisoDizQualETarefa() {
    tarefa(LocalTime.of(10, 30));
    var aviso = c.programado(TipoDeAviso.TAREFA);
    c.avancar(30);
    c.app.responderAvisos.entregar(aviso);
    assertEquals("Ligar para o banco", c.mostrados.get(0).titulo());
  }

  @Test
  public void comTitulosOcultosNadaPessoalAparece() {
    tarefa(LocalTime.of(10, 30));
    c.app.preferencias.salvar(c.app.preferencias.ler().comTitulosNosAvisos(false));
    c.app.responderAvisos.entregar(c.programado(TipoDeAviso.TAREFA));
    assertFalse((c.mostrados.get(0).titulo() + c.mostrados.get(0).texto()).contains("banco"));
  }

  @Test
  public void avisoDeTarefaRemarcadaEDescartado() {
    var id = tarefa(LocalTime.of(10, 30));
    var antigo = c.programado(TipoDeAviso.TAREFA);
    c.app.tarefas.reagendar(id, c.agora.toLocalDate().plusDays(1));
    c.avancar(30);
    c.app.responderAvisos.entregar(antigo);
    assertTrue(c.mostrados.isEmpty());
  }

  @Test
  public void avisoAtrasadoPeloSistemaAindaChega() {
    tarefa(LocalTime.of(10, 30));
    var aviso = c.programado(TipoDeAviso.TAREFA);
    c.avancar(43);
    c.app.responderAvisos.entregar(aviso);
    assertEquals(1, c.mostrados.size());
  }

  @Test
  public void sonecaDeTarefaConcluidaNaoToca() {
    var id = tarefa(LocalTime.of(10, 30));
    var aviso = c.programado(TipoDeAviso.TAREFA);
    c.avancar(30);
    c.app.responderAvisos.adiar(aviso);
    var soneca = c.sonecas.get(0);
    assertEquals(c.agora.plusMinutes(10), soneca.quando());
    c.app.tarefas.concluir(id);
    c.app.responderAvisos.entregarSoneca(soneca);
    assertTrue(c.mostrados.isEmpty());
  }

  @Test
  public void concluirPelaNotificacaoDuasVezesRegistraUma() {
    var id = tarefa(LocalTime.of(10, 30));
    var aviso = c.programado(TipoDeAviso.TAREFA);
    c.app.responderAvisos.concluir(aviso);
    c.app.responderAvisos.concluir(aviso);
    assertFalse(c.app.tarefas.buscar(id).orElseThrow().aberta());
    assertEquals(
        1,
        c.app
            .historico
            .consultar(com.fksoftwares.focaai.domain.historico.Periodo.dia(c.agora.toLocalDate()))
            .registros()
            .size());
  }

  @Test
  public void alarmeAdiadoVoltaEmDezMinutos() {
    c.app.alarmes.salvar(null, new Titulo("Levantar"), LocalTime.of(10, 5), Recorrencia.diaria());
    var aviso = c.programado(TipoDeAviso.ALARME);
    c.avancar(5);
    c.app.responderAvisos.adiar(aviso);
    assertEquals(c.agora.plusMinutes(10), c.programado(TipoDeAviso.ALARME).quando());
  }
}
