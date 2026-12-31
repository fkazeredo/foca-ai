package com.fksoftwares.focaai;

import static org.junit.Assert.*;

import android.content.Context;
import androidx.test.core.app.ApplicationProvider;
import com.fksoftwares.focaai.adapter.out.persistencia.*;
import com.fksoftwares.focaai.domain.agenda.*;
import com.fksoftwares.focaai.domain.foco.*;
import com.fksoftwares.focaai.domain.historico.*;
import com.fksoftwares.focaai.domain.rotina.*;
import com.fksoftwares.focaai.domain.saida.*;
import com.fksoftwares.focaai.domain.shared.*;
import com.fksoftwares.focaai.domain.tarefa.*;
import java.time.*;
import java.util.List;
import org.junit.After;
import org.junit.Test;

/** O que entra no banco precisa voltar igual. */
public class BancoTest {
  private final Banco banco =
      Banco.temporario(ApplicationProvider.<Context>getApplicationContext());
  private final LocalDate hoje = LocalDate.of(2026, 12, 31);

  @After
  public void fechar() {
    banco.close();
  }

  private Tarefa tarefaCompleta() {
    var tarefa =
        Tarefa.nova(
            new PlanoDeTarefa(
                new Titulo("Enviar orçamento"), hoje, LocalTime.of(15, 0), 30,
                Prioridade.ESSENCIAL, List.of("Abrir", "Enviar"), ModoDeAviso.ALARME));
    tarefa.alternarEtapa(0);
    tarefa.guardarPista("Falta o anexo");
    return tarefa;
  }

  @Test
  public void tarefaVoltaComEtapasPistaEConclusao() {
    var repositorio = new TarefaRoomAdapter(banco);
    var tarefa = tarefaCompleta();
    repositorio.salvar(tarefa);
    var lida = repositorio.buscar(tarefa.id()).orElseThrow();
    assertEquals("Falta o anexo", lida.pista());
    assertEquals("Enviar", lida.etapas().proxima().orElseThrow());
    assertEquals(ModoDeAviso.ALARME, lida.plano().aviso());
    lida.concluir(hoje.atTime(15, 7));
    repositorio.salvar(lida);
    assertEquals(hoje.atTime(15, 7), repositorio.todas().get(0).concluidaEm().orElseThrow());
    repositorio.excluir(tarefa.id());
    assertTrue(repositorio.todas().isEmpty());
  }

  @Test
  public void rotinaVoltaComCadaDiaSeparado() {
    var repositorio = new RotinaRoomAdapter(banco);
    var origem = Id.novo();
    var rotina =
        Rotina.nova(
            new PlanoDeRotina(
                new Titulo("Treino"), hoje, Recorrencia.nosDias(java.util.Set.of(DayOfWeek.values())),
                Gatilho.apos(origem, 30), 45, List.of("Roupa", "Água"), ModoDeAviso.NOTIFICACAO));
    rotina.liberarApos(origem, hoje.atTime(18, 0));
    rotina.alternarEtapa(hoje, 0);
    rotina.pular(hoje.plusDays(1));
    repositorio.salvar(rotina);
    var lida = repositorio.todas().get(0);
    assertEquals(LocalTime.of(18, 30), lida.horario(hoje).orElseThrow());
    assertEquals("Água", lida.proximoPasso(hoje).orElseThrow());
    assertFalse(lida.acontece(hoje.plusDays(1)));
    assertEquals("Roupa", lida.proximoPasso(hoje.plusDays(2)).orElseThrow());
  }

  @Test
  public void compromissoVoltaComDiasCancelados() {
    var repositorio = new CompromissoRoomAdapter(banco);
    var aula =
        Compromisso.novo(
            new PlanoDeCompromisso(
                new Titulo("Aula"), hoje, LocalTime.of(8, 0), LocalTime.of(9, 0),
                Recorrencia.diaria(), 5, 20, 15, ModoDeAviso.NOTIFICACAO));
    aula.cancelarEm(hoje.plusDays(1));
    repositorio.salvar(aula);
    var lida = repositorio.buscar(aula.id()).orElseThrow();
    assertFalse(lida.ocorre(hoje.plusDays(1)));
    assertEquals(hoje.atTime(7, 35), lida.preparaEm(hoje));
  }

  @Test
  public void sessaoSobreviveAoFechamentoDoApp() {
    var repositorio = new SessaoDeFocoRoomAdapter(banco);
    var inicio = new Instante(1_000_000, 50_000);
    var sessao =
        SessaoDeFoco.iniciar(
            new Titulo("Mixar"), Alvo.livre(), MetodoDeFoco.personalizado(30, 7), inicio);
    repositorio.salvar(sessao);
    var lida = repositorio.aberta().orElseThrow();
    assertEquals(20 * 60, lida.restante(new Instante(1_600_000, 650_000)));
    assertEquals(7, lida.metodo().pausa());
  }

  @Test
  public void saidaEncerradaViraModeloDaProxima() {
    var repositorio = new SaidaRoomAdapter(banco);
    var saida =
        Saida.iniciar(
            new Orcamento(Dinheiro.reais(200), Dinheiro.reais(50)), LocalTime.of(1, 0),
            "Voltar cedo", 45, hoje.atTime(20, 0));
    saida.gastar(Id.novo(), Dinheiro.reais(30));
    repositorio.salvar(saida);
    assertEquals(Dinheiro.reais(120), repositorio.aberta().orElseThrow().disponivel());
    repositorio.encerrar(saida);
    assertTrue(repositorio.aberta().isEmpty());
    assertEquals("Voltar cedo", repositorio.ultima().orElseThrow().combinado());
  }

  @Test
  public void copiaRestauraTudoEFalhaSemEstragarOQueExiste() {
    var tarefas = new TarefaRoomAdapter(banco);
    var historico = new HistoricoRoomAdapter(banco);
    var tarefa = tarefaCompleta();
    tarefas.salvar(tarefa);
    historico.registrar(tarefa.concluir(hoje.atTime(16, 0)));
    tarefas.salvar(tarefa);
    var retrato = new RetratoDoBanco(banco);
    var copia = retrato.tirar();
    tarefas.excluir(tarefa.id());
    retrato.recolocar(copia);
    assertEquals("Falta o anexo", tarefas.buscar(tarefa.id()).orElseThrow().pista());
    assertEquals(1, historico.de(Periodo.dia(hoje)).size());
    var estragada = copia.replace("\"registro\":[{", "\"registro\":[{\"coluna_que_nao_existe\":1,");
    assertThrows(RuntimeException.class, () -> retrato.recolocar(estragada));
    assertEquals(1, tarefas.todas().size());
  }
}
