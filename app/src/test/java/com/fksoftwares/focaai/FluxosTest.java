package com.fksoftwares.focaai;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.application.*;
import com.fksoftwares.focaai.domain.*;
import java.time.*;
import java.util.*;
import org.junit.Test;

public class FluxosTest {
  LocalDate dia = LocalDate.parse("2026-01-01");

  Item tarefa(String tipo) {
    return new Item(
        "Teste",
        tipo,
        dia.toString(),
        "10:30",
        30,
        Recorrencia.DIARIA,
        10,
        5,
        "A",
        "Abrir\nSalvar",
        true);
  }

  @Test
  public void rotinaIsolaEtapasEHistorico() {
    var r = tarefa("Rotina");
    r.alternarEtapa(dia, 0);
    assertEquals("Salvar", r.proximo(dia));
    assertEquals("Abrir", r.proximo(dia.plusDays(1)));
    r.alternar(dia);
    assertFalse(r.pendente(dia));
    assertTrue(r.pendente(dia.plusDays(1)));
    assertEquals(LocalTime.of(10, 15), r.limite(dia).toLocalTime());
  }

  @Test
  public void prazoECompromissoNaoSaoMovidos() {
    var a = new Agenda();
    var e = tarefa("Evento");
    a.adicionar(e);
    assertThrows(IllegalStateException.class, () -> a.mover(e.id(), dia.plusDays(1)));
    assertEquals(15, a.livres(dia.atTime(10, 0)));
  }

  @Test
  public void respostasAusentesNaoSaoFracassos() {
    assertEquals("Sem dados", Resumo.utilidade(List.of("Pular", "Mudei de objetivo")));
    assertEquals("1 de 2", Resumo.utilidade(List.of("Sim", "Pular", "Em parte")));
  }

  @Test
  public void duplicidadeEOrcamento() {
    var a = new Agenda();
    a.sair(10000, 3000, 1000, "");
    a.gastar("id", 4000);
    a.gastar("id", 4000);
    assertEquals(3000, a.saida().livre());
    assertThrows(IllegalArgumentException.class, () -> a.gastar("outro", -1));
  }

  @Test
  public void alertasRespeitamAntecedenciaConclusaoESilencio() {
    var c = new Caderno();
    var e = tarefa("Evento");
    c.agenda().adicionar(e);
    var agora = dia.atTime(10, 0);
    var a = Alertas.proximos(c, agora);
    assertTrue(a.stream().anyMatch(x -> x.quando().equals(dia.atTime(10, 15))));
    e.alternar(dia);
    assertFalse(
        Alertas.proximos(c, agora).stream()
            .anyMatch(x -> x.quando().toLocalDate().equals(dia) && x.id().equals(e.id())));
  }

  @Test
  public void focoCanceladoNaoEntraNoHistorico() {
    var c = new Caderno();
    c.iniciar("A", "", "", "Livre", 1000, 0);
    assertThrows(IllegalStateException.class, () -> c.iniciar("B", "", "", "Livre", 2000, 0));
    c.encerrar(2500, false);
    assertTrue(c.registros().isEmpty());
  }

  @Test
  public void relatorioSeparaNotasPrivadasEIntervalos() {
    var c = new Caderno();
    c.anotar("Foco", "privado", 600);
    c.anotar("Intervalo", "", 300);
    c.anotar("Diário", "reservado", 420);
    var r = Panorama.gerar(c, LocalDate.now(), 7);
    assertEquals(600, r.segundos());
    assertFalse(r.texto().contains("reservado"));
    assertFalse(r.texto().contains("privado"));
  }

  @Test
  public void orientacoesUnicas() {
    assertEquals(120, new HashSet<>(Dicas.todas()).size());
  }

  @Test
  public void reaberturaPreservaEstadoESessao() {
    var g = new com.google.gson.Gson();
    var c = new Caderno();
    var item = tarefa("Rotina");
    item.lembrar(dia, "Retomar no segundo passo");
    item.alternarEtapa(dia, 0);
    c.agenda().adicionar(item);
    c.iniciar("Revisar", item.id(), dia.toString(), "Curto", 1000, 300);
    c.alternar(31000);
    var lido = g.fromJson(g.toJson(c), Caderno.class);
    assertEquals(270, lido.foco().restante(999000));
    assertTrue(lido.agenda().buscar(item.id()).feita(dia, 0));
    assertEquals("Retomar no segundo passo", lido.agenda().buscar(item.id()).pista(dia));
  }

  @Test
  public void voltaMeiaNoiteNaoDuplicaAviso() {
    var c = new Caderno();
    var h = dia.atTime(23, 0);
    c.configurar("intervalo", "30");
    c.agenda()
        .sair(
            1000,
            100,
            h.plusHours(2).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            "");
    var lista = Alertas.proximos(c, h.plusMinutes(75));
    assertEquals(1, lista.stream().filter(x -> x.quando().equals(h.plusMinutes(90))).count());
    c.agenda().voltar();
    assertTrue(Alertas.proximos(c, h).isEmpty());
  }

  @Test
  public void diaSemPrazoAindaPreservaMarcacoes() {
    var t =
        new Item(
            "Revisar",
            "Tarefa",
            dia.toString(),
            "",
            30,
            Recorrencia.UNICA,
            0,
            0,
            "A",
            "Abrir\nSalvar",
            false);
    t.alternarEtapa(dia, 0);
    assertEquals("Salvar", t.mover(dia.plusDays(1)).proximo(dia.plusDays(1)));
  }

  @Test
  public void rotinaRelativaSomenteAoConcluir() {
    var c = new Caderno();
    var t = tarefa("Tarefa");
    c.agenda().adicionar(t);
    c.vincular(t.id(), "Preparar material", 30);
    assertEquals(1, c.agenda().todos().size());
    c.concluir(t.id(), dia, dia.atTime(23, 45));
    c.concluir(t.id(), dia, dia.atTime(23, 50));
    assertEquals(2, c.agenda().todos().size());
    assertEquals("00:15", c.agenda().todos().get(1).hora());
    assertEquals(dia.plusDays(1).toString(), c.agenda().todos().get(1).data());
  }

  @Test
  public void naoContarTempoExtraAposAlteracaoDeRelogio() {
    var f = Foco.iniciar(1000, 300, 500);
    assertEquals(10, f.medir(6000000, 10500));
    assertEquals(10, f.medir(100, 10500));
  }

  @Test
  public void exclusaoImpedeAvisosAntigos() {
    var c = new Caderno();
    var t = tarefa("Alarme");
    c.agenda().adicionar(t);
    c.agenda().remover(t.id());
    assertTrue(Alertas.proximos(c, dia.atStartOfDay()).isEmpty());
  }

  @Test
  public void alertaDesligadoNaoInterrompeFoco() {
    var c = new Caderno();
    c.configurar("dicas", "1");
    c.iniciar("Revisar", "", "", "Livre", 0, 0);
    assertFalse(Alertas.podeAvisar(c, "dica", dia));
    assertFalse(Alertas.podeAvisar(c, "rua", dia));
    assertTrue(Alertas.podeAvisar(c, "foco", dia));
    c.encerrar(1, false);
    assertFalse(Alertas.podeAvisar(c, "foco", dia));
  }

  @Test
  public void rascunhoDeCompraPreservaValor() {
    var decisao = new Reflexao(true, "N?N", 35000);
    assertTrue(decisao.podeAguardar());
    assertEquals(-27000, decisao.saldoApos(new Saida(8000, 0, 0)));
    assertThrows(IllegalArgumentException.class, () -> new Reflexao(true, "", -2));
  }

  @Test
  public void historicoDeTempoSeparaEtapas() {
    var c = new Caderno();
    c.iniciar("Etapa", "", "", "Livre", 0, 0);
    c.encerrar(300000, true);
    c.iniciar("Outra", "", "", "Livre", 0, 0);
    c.encerrar(5000, true);
    assertEquals(300, Panorama.segundosPorTarefa(c, "Etapa", LocalDate.now(), 7));
  }

  @Test
  public void alarmeExigeHoraMesmoForaDaTela() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new Item("A", "Alarme", dia.toString(), "", 0, Recorrencia.UNICA, 0, 0, "B", "", true));
  }

  @Test
  public void construtorDeFocoProtegeDuracao() {
    assertThrows(IllegalArgumentException.class, () -> new Foco(0, -1, -5, false, 0));
  }

  @Test
  public void edicaoDeRotinaNaoApagaEtapasDeOcorrenciaConcluida() {
    var r = tarefa("Rotina");
    r.alternarEtapa(dia, 0);
    r.alternar(dia);
    var nova =
        r.revisar(
            new Item(
                "R",
                "Rotina",
                dia.toString(),
                "",
                0,
                Recorrencia.DIARIA,
                0,
                0,
                "B",
                "Outra etapa",
                false));
    assertTrue(nova.feita(dia, 0));
    assertArrayEquals(new String[] {"Abrir", "Salvar"}, nova.lista(dia));
    assertEquals("Outra etapa", nova.proximo(dia.plusDays(1)));
  }
}
