package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.domain.aviso.TipoDeAviso;
import com.fksoftwares.focaai.domain.historico.*;
import com.fksoftwares.focaai.domain.rotina.*;
import com.fksoftwares.focaai.domain.shared.*;
import com.fksoftwares.focaai.domain.tarefa.PlanoDeTarefa;
import java.time.*;
import java.util.List;
import org.junit.Test;

public class TarefasERotinasTest {
  private final Cenario c = new Cenario();
  private final LocalDate hoje = c.agora.toLocalDate();

  private PlanoDeTarefa plano(String titulo, LocalTime hora) {
    return new PlanoDeTarefa(
        new Titulo(titulo), hoje, hora, 0, Prioridade.NORMAL, List.of(),
        hora == null ? ModoDeAviso.SILENCIO : ModoDeAviso.NOTIFICACAO);
  }

  private List<Registro> historico() {
    return c.app.historico.consultar(Periodo.dia(hoje)).registros();
  }

  @Test
  public void excluirATarefaMantemOQueJaFoiFeitoNoHistorico() {
    var id = c.app.tarefas.salvar(null, plano("Enviar orçamento", null));
    c.app.tarefas.concluir(id);
    c.app.tarefas.excluir(id);
    assertEquals(1, historico().size());
    assertEquals("Enviar orçamento", historico().get(0).titulo());
  }

  @Test
  public void desfazerAConclusaoRetiraOFatoDoHistorico() {
    var id = c.app.tarefas.salvar(null, plano("Enviar orçamento", null));
    c.app.tarefas.concluir(id);
    c.app.tarefas.reabrir(id);
    assertTrue(historico().isEmpty());
    assertTrue(c.app.tarefas.buscar(id).orElseThrow().aberta());
  }

  @Test
  public void concluirCancelaOLembreteProgramado() {
    var id = c.app.tarefas.salvar(null, plano("Ligar", LocalTime.of(15, 0)));
    assertTrue(c.temProgramado(TipoDeAviso.TAREFA));
    c.app.tarefas.concluir(id);
    assertFalse(c.temProgramado(TipoDeAviso.TAREFA));
  }

  @Test
  public void terminarUmaRotinaLiberaAQueEsperavaPorEla() {
    var expediente =
        c.app.rotinas.salvar(null, rotina("Encerrar expediente", Gatilho.livre(), ModoDeAviso.SILENCIO));
    var treino =
        c.app.rotinas.salvar(
            null, rotina("Treino", Gatilho.apos(expediente, 30), ModoDeAviso.NOTIFICACAO));
    c.agora = hoje.atTime(18, 12);
    c.app.rotinas.concluir(expediente, hoje);
    assertEquals(
        LocalTime.of(18, 42),
        c.app.rotinas.buscar(treino).orElseThrow().horario(hoje).orElseThrow());
    assertEquals(hoje.atTime(18, 42), c.programado(TipoDeAviso.ROTINA).quando());
  }

  @Test
  public void meuDiaMudouLevaParaAmanhaSoOQueFoiEscolhido() {
    var fica = c.app.tarefas.salvar(null, plano("Fica", null));
    var vai = c.app.tarefas.salvar(null, plano("Vai", null));
    c.app.replanejar.mover(vai, hoje.plusDays(1));
    var titulos =
        c.app.replanejar.avaliar().sugestoes().stream().map(s -> s.tarefa().titulo()).toList();
    assertEquals(List.of("Fica"), titulos);
    assertEquals(hoje, c.app.tarefas.buscar(fica).orElseThrow().plano().dia().orElseThrow());
  }

  private PlanoDeRotina rotina(String titulo, Gatilho gatilho, ModoDeAviso aviso) {
    return new PlanoDeRotina(
        new Titulo(titulo), hoje, Recorrencia.diaria(), gatilho, 0, List.of(), aviso);
  }
}
