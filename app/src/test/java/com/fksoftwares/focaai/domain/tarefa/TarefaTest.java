package com.fksoftwares.focaai.domain.tarefa;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.shared.*;
import java.time.*;
import java.util.List;
import org.junit.Test;

public class TarefaTest {
  private final LocalDate hoje = LocalDate.of(2026, 12, 31);
  private final LocalDateTime agora = hoje.atTime(10, 0);

  private PlanoDeTarefa plano(LocalDate dia, LocalTime hora, String... etapas) {
    return new PlanoDeTarefa(
        new Titulo("Enviar orçamento"), dia, hora, 30, Prioridade.NORMAL, List.of(etapas),
        hora == null ? ModoDeAviso.SILENCIO : ModoDeAviso.NOTIFICACAO);
  }

  @Test
  public void bastaOTitulo() {
    var tarefa = Tarefa.nova(PlanoDeTarefa.somente(new Titulo("Comprar cordas")));
    assertTrue(tarefa.aberta());
    assertFalse(tarefa.atrasada(hoje));
  }

  @Test
  public void horarioSemDiaELembreteSemHorarioSaoRecusados() {
    assertThrows(RegraVioladaException.class, () -> plano(null, LocalTime.NOON));
    assertThrows(
        RegraVioladaException.class,
        () -> new PlanoDeTarefa(new Titulo("X"), hoje, null, 0, Prioridade.NORMAL, List.of(), ModoDeAviso.ALARME));
  }

  @Test
  public void concluirContaOFatoComHoraEUmaVezSo() {
    var tarefa = Tarefa.nova(plano(hoje, null, "Abrir", "Enviar"));
    var fato = tarefa.concluir(agora);
    assertEquals(TipoDeRegistro.TAREFA_CONCLUIDA, fato.tipo());
    assertEquals(agora, fato.quando());
    assertEquals(tarefa.id(), fato.referencia().orElseThrow());
    assertThrows(RegraVioladaException.class, () -> tarefa.concluir(agora));
  }

  @Test
  public void reabrirDevolveATarefaComAsEtapasQueTinha() {
    var tarefa = Tarefa.nova(plano(hoje, null, "Abrir", "Enviar"));
    tarefa.alternarEtapa(0);
    tarefa.concluir(agora);
    assertThrows(RegraVioladaException.class, () -> tarefa.alternarEtapa(1));
    tarefa.reabrir();
    assertEquals("Enviar", tarefa.proximoPasso().orElseThrow());
  }

  @Test
  public void aPistaVemAntesDaProximaEtapa() {
    var tarefa = Tarefa.nova(plano(hoje, null, "Abrir"));
    tarefa.guardarPista("Página 3, segunda pergunta");
    assertEquals("Página 3, segunda pergunta", tarefa.proximoPasso().orElseThrow());
    tarefa.guardarPista("  ");
    assertEquals("Abrir", tarefa.proximoPasso().orElseThrow());
  }

  @Test
  public void reagendarPreservaEtapasEPista() {
    var tarefa = Tarefa.nova(plano(hoje.minusDays(3), null, "Abrir", "Enviar"));
    tarefa.alternarEtapa(0);
    tarefa.guardarPista("Falta o anexo");
    assertTrue(tarefa.atrasada(hoje));
    tarefa.reagendar(hoje);
    assertFalse(tarefa.atrasada(hoje));
    assertEquals("Falta o anexo", tarefa.pista());
    assertEquals("Enviar", tarefa.etapas().proxima().orElseThrow());
  }

  @Test
  public void editarOTituloNaoDesmarcaEtapas() {
    var tarefa = Tarefa.nova(plano(hoje, null, "Abrir", "Enviar"));
    tarefa.alternarEtapa(0);
    tarefa.revisar(plano(hoje, LocalTime.of(15, 0), "Abrir", "Enviar", "Confirmar"));
    assertEquals("Enviar", tarefa.etapas().proxima().orElseThrow());
  }
}
