package com.fksoftwares.focaai.domain.dia;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.domain.agenda.*;
import com.fksoftwares.focaai.domain.rotina.*;
import com.fksoftwares.focaai.domain.shared.*;
import com.fksoftwares.focaai.domain.tarefa.*;
import java.time.*;
import java.util.*;
import org.junit.Test;

public class DiaTest {
  private final LocalDate hoje = LocalDate.of(2026, 12, 31);

  private Tarefa tarefa(String titulo, LocalDate dia, LocalTime hora, int minutos, Prioridade p) {
    return Tarefa.nova(
        new PlanoDeTarefa(new Titulo(titulo), dia, hora, minutos, p, List.of(), ModoDeAviso.SILENCIO));
  }

  private Compromisso reuniao(int h, int preparo, int trajeto) {
    return Compromisso.novo(
        new PlanoDeCompromisso(
            new Titulo("Reunião"), hoje, LocalTime.of(h, 0), LocalTime.of(h + 1, 0),
            Recorrencia.nenhuma(), preparo, trajeto, 0, ModoDeAviso.SILENCIO));
  }

  private Dia dia(List<Tarefa> t, Compromisso... c) {
    return new Dia(hoje, t, List.of(), List.of(c));
  }

  @Test
  public void tempoLivreDescontaPreparoETrajeto() {
    assertEquals(
        OptionalLong.of(20), dia(List.of(), reuniao(14, 10, 10)).minutosLivres(hoje.atTime(13, 20)));
    assertEquals(OptionalLong.empty(), dia(List.of()).minutosLivres(hoje.atTime(13, 20)));
    assertEquals(
        OptionalLong.of(0), dia(List.of(), reuniao(14, 0, 0)).minutosLivres(hoje.atTime(14, 30)));
  }

  @Test
  public void aFixadaVemPrimeiroDepoisAEssencial() {
    var normal = tarefa("Normal", hoje, null, 0, Prioridade.NORMAL);
    var essencial = tarefa("Essencial", hoje, null, 0, Prioridade.ESSENCIAL);
    var opcional = tarefa("Opcional", hoje, null, 0, Prioridade.OPCIONAL);
    var servico = new ProximaAcaoService();
    var d = dia(List.of(normal, opcional, essencial));
    assertEquals("Essencial", servico.escolher(d, hoje.atTime(9, 0)).orElseThrow().titulo());
    opcional.fixar();
    var depoisDeFixar = dia(List.of(normal, opcional, essencial));
    assertEquals(
        "Opcional", servico.escolher(depoisDeFixar, hoje.atTime(9, 0)).orElseThrow().titulo());
  }

  @Test
  public void tarefaComHoraFuturaNaoPassaNaFrente() {
    var depois = tarefa("Às cinco", hoje, LocalTime.of(17, 0), 0, Prioridade.ESSENCIAL);
    var agora = tarefa("Sem hora", hoje, null, 0, Prioridade.OPCIONAL);
    var d = dia(List.of(depois, agora));
    assertEquals(
        "Sem hora", new ProximaAcaoService().escolher(d, hoje.atTime(9, 0)).orElseThrow().titulo());
    assertEquals(
        "Às cinco", new ProximaAcaoService().escolher(d, hoje.atTime(17, 5)).orElseThrow().titulo());
  }

  @Test
  public void replanejarNaoMexeEmHorarioMarcado() {
    var antiga = tarefa("Armário", hoje.minusDays(4), null, 40, Prioridade.NORMAL);
    var curta = tarefa("Conta", hoje, null, 12, Prioridade.NORMAL);
    var marcada = tarefa("Ligar às 15h", hoje, LocalTime.of(15, 0), 5, Prioridade.NORMAL);
    var sugestoes =
        new ReplanejamentoService().avaliar(List.of(antiga, curta, marcada), OptionalLong.of(20), hoje);
    assertEquals(2, sugestoes.size());
    assertEquals(Encaixe.NAO_CABE_AGORA, sugestoes.get(0).encaixe());
    assertEquals(Encaixe.CABE_AGORA, sugestoes.get(1).encaixe());
  }

  @Test
  public void diasForaNaoAcumulamRotinasAntigas() {
    var rotina =
        Rotina.nova(
            new PlanoDeRotina(
                new Titulo("Mesa"), hoje.minusDays(10), Recorrencia.diaria(), Gatilho.livre(), 5,
                List.of(), ModoDeAviso.SILENCIO));
    var d = new Dia(hoje, List.of(), List.of(rotina), List.of());
    assertEquals(1, d.itens().size());
  }
}
