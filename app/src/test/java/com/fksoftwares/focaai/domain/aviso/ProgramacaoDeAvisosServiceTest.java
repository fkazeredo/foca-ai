package com.fksoftwares.focaai.domain.aviso;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.domain.agenda.*;
import com.fksoftwares.focaai.domain.alarme.Alarme;
import com.fksoftwares.focaai.domain.foco.*;
import com.fksoftwares.focaai.domain.shared.*;
import com.fksoftwares.focaai.domain.tarefa.*;
import java.time.*;
import java.util.List;
import org.junit.Test;

public class ProgramacaoDeAvisosServiceTest {
  private final LocalDate hoje = LocalDate.of(2026, 12, 31);
  private final LocalDateTime agora = hoje.atTime(10, 0);
  private final ProgramacaoDeAvisosService servico = new ProgramacaoDeAvisosService();

  private Compromisso ensaio() {
    return Compromisso.novo(
        new PlanoDeCompromisso(
            new Titulo("Ensaio"), hoje, LocalTime.of(19, 30), LocalTime.of(22, 0),
            Recorrencia.nenhuma(), 10, 30, 0, ModoDeAviso.NOTIFICACAO));
  }

  @Test
  public void compromissoAvisaPrepararSairEComecar() {
    var avisos = servico.programar(Fontes.vazias().comCompromissos(List.of(ensaio())), agora);
    assertEquals(
        List.of(TipoDeAviso.PREPARAR, TipoDeAviso.SAIR, TipoDeAviso.COMPROMISSO),
        avisos.stream().map(Aviso::tipo).toList());
    assertEquals(hoje.atTime(18, 50), avisos.get(0).quando());
  }

  @Test
  public void concluirATarefaCancelaOLembrete() {
    var tarefa =
        Tarefa.nova(
            new PlanoDeTarefa(
                new Titulo("Ligar"), hoje, LocalTime.of(15, 0), 0, Prioridade.NORMAL, List.of(), ModoDeAviso.NOTIFICACAO));
    var fontes = Fontes.vazias().comTarefas(List.of(tarefa));
    assertEquals(1, servico.programar(fontes, agora).size());
    tarefa.concluir(agora);
    assertTrue(servico.programar(fontes, agora).isEmpty());
  }

  @Test
  public void voltarDepoisDeDiasNaoDisparaAvisosVelhos() {
    var avisos =
        servico.programar(Fontes.vazias().comCompromissos(List.of(ensaio())), agora.plusDays(5));
    assertTrue(avisos.isEmpty());
  }

  @Test
  public void alarmeTocaForteEDicaFicaDiscreta() {
    var alarme = Alarme.novo(new Titulo("Forno"), LocalTime.of(10, 30), Recorrencia.nenhuma(), agora);
    var avisos = servico.programar(Fontes.vazias().comAlarmes(List.of(alarme)).comDicas(true), agora);
    assertEquals(Intensidade.ALARME, avisos.get(0).intensidade());
    assertTrue(
        avisos.stream()
            .filter(a -> a.tipo() == TipoDeAviso.DICA)
            .allMatch(a -> a.intensidade() == Intensidade.DISCRETO));
  }

  @Test
  public void qualquerItemPodeTocarComoAlarme() {
    var tarefa =
        Tarefa.nova(
            new PlanoDeTarefa(
                new Titulo("Ligar para o banco"), hoje, LocalTime.of(15, 0), 0, Prioridade.NORMAL, List.of(),
                ModoDeAviso.ALARME));
    var aviso = servico.programar(Fontes.vazias().comTarefas(List.of(tarefa)), agora).get(0);
    assertEquals(Intensidade.ALARME, aviso.intensidade());
  }

  @Test
  public void focoPausadoNaoAvisaFim() {
    var inicio = new Instante(epoch(agora), 1_000);
    var sessao = SessaoDeFoco.iniciar(new Titulo("Revisar"), Alvo.livre(), MetodoDeFoco.POMODORO, inicio);
    var fontes = Fontes.vazias().comSessao(sessao).comDicas(true);
    assertTrue(tipos(fontes).contains(TipoDeAviso.FIM_DO_FOCO));
    assertFalse("em foco, dica espera", tipos(fontes).contains(TipoDeAviso.DICA));
    sessao.pausar(new Instante(inicio.epoch() + 60_000, 61_000));
    assertFalse(tipos(fontes).contains(TipoDeAviso.FIM_DO_FOCO));
  }

  private List<TipoDeAviso> tipos(Fontes fontes) {
    return servico.programar(fontes, agora).stream().map(Aviso::tipo).toList();
  }

  private long epoch(LocalDateTime quando) {
    return quando.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
  }
}
