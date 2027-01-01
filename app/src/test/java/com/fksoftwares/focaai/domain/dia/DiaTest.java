package com.fksoftwares.focaai.domain.dia;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.domain.item.*;
import com.fksoftwares.focaai.domain.rotina.*;
import com.fksoftwares.focaai.domain.shared.*;
import java.time.*;
import java.util.List;
import java.util.Optional;
import org.junit.Test;

public class DiaTest {
  private static final LocalDate HOJE = LocalDate.of(2027, 1, 4);
  private static final Rotinas NENHUMA = new Rotinas(List.of());

  private Item item(TipoDeItem tipo, String titulo, int hora, int minuto, int dura) {
    return Item.novo(
        PlanoDeItem.de(tipo, new Titulo(titulo))
            .quando(Quando.em(HOJE, LocalTime.of(hora, minuto)))
            .com(Detalhes.nenhum().durando(dura)));
  }

  private Item tarefa(String titulo, int dura, Prioridade prioridade) {
    return Item.novo(
        PlanoDeItem.de(TipoDeItem.TAREFA, new Titulo(titulo))
            .quando(Quando.noDia(HOJE))
            .com(Detalhes.nenhum().durando(dura).com(prioridade)));
  }

  private Dia dia(Item... itens) {
    return new Dia(HOJE, List.of(itens), NENHUMA);
  }

  private Optional<String> agora(Dia dia, int hora, int minuto) {
    return new ProximaAcaoService()
        .escolher(dia, HOJE.atTime(hora, minuto))
        .map(acao -> acao.item().titulo());
  }

  @Test
  public void aTarefaSoCabeAntesDoAlmoco() {
    var almoco = item(TipoDeItem.MARCO, "Almoço", 13, 0, 60);
    var longa = tarefa("Longa", 120, Prioridade.ALTA);
    var curta = tarefa("Curta", 20, Prioridade.NORMAL);
    assertEquals(Optional.of("Curta"), agora(dia(almoco, longa, curta), 12, 30));
    assertEquals(Optional.of("Longa"), agora(dia(almoco, longa, curta), 9, 0));
  }

  private Item comPrazo(String titulo, Prioridade prioridade, int dias) {
    return Item.novo(
        PlanoDeItem.de(TipoDeItem.TAREFA, new Titulo(titulo))
            .quando(Quando.noDia(HOJE))
            .com(Detalhes.nenhum().com(prioridade).ate(HOJE.plusDays(dias))));
  }

  @Test
  public void aOrdemJuntaEscolhaPrazoEConsequencia() {
    var podeEsperar = comPrazo("Pode esperar", Prioridade.BAIXA, 0);
    var logo = comPrazo("Vence logo", Prioridade.NORMAL, 2);
    var consequencia = tarefa("Tem consequência", 10, Prioridade.ALTA);
    var venceHoje = comPrazo("Vence hoje", Prioridade.NORMAL, 0);
    var normal = tarefa("Normal", 5, Prioridade.NORMAL);
    var escolhida = tarefa("Escolhida", 300, Prioridade.BAIXA);
    escolhida.porEmPrimeiro(HOJE, true);
    var ordem =
        dia(podeEsperar, normal, logo, consequencia, venceHoje, escolhida).quandoDer().stream()
            .map(ItemDoDia::titulo)
            .toList();
    assertEquals(
        List.of(
            "Escolhida", "Vence hoje", "Tem consequência", "Vence logo", "Normal", "Pode esperar"),
        ordem);
  }

  @Test
  public void aEscolhidaApareceMesmoSemCaber() {
    var escolhida = tarefa("Escolhida", 300, Prioridade.NORMAL);
    escolhida.porEmPrimeiro(HOJE, true);
    var almoco = item(TipoDeItem.MARCO, "Almoço", 13, 0, 60);
    assertEquals(Optional.of("Escolhida"), agora(dia(almoco, escolhida), 12, 30));
  }

  @Test
  public void oQueChegouVemAntesDaTarefa() {
    var aviso = item(TipoDeItem.LEMBRETE, "Avisar", 10, 0, 0);
    assertEquals(Optional.of("Avisar"), agora(dia(tarefa("Curta", 5, Prioridade.ALTA), aviso), 10, 5));
  }

  @Test
  public void oFimDoDiaNaoApareceDeManha() {
    var todoDia = Rotina.nova(new Titulo("Casa"), Recorrencia.diaria(), HOJE);
    var dormir = Item.novo(
        PlanoDeItem.de(TipoDeItem.MARCO, new Titulo("Dormir"))
            .quando(Quando.em(HOJE, LocalTime.of(0, 0)).deMadrugada(true))
            .naRotina(todoDia.id()));
    var dia = new Dia(HOJE, List.of(dormir), new Rotinas(List.of(todoDia)));
    assertEquals(Optional.empty(), agora(dia, 8, 20));
    assertEquals(HOJE.plusDays(1).atStartOfDay(), dia.livreAte(HOJE.atTime(8, 20)).orElseThrow());
  }

  @Test
  public void semRespostaPorMeiaHoraViraFaltaConfirmar() {
    var dia = dia(item(TipoDeItem.REMEDIO, "Vitamina", 8, 0, 0));
    assertEquals(1, dia.daquiParaFrente(HOJE.atTime(8, 30)).size());
    assertEquals(1, dia.faltaConfirmar(HOJE.atTime(8, 31)).size());
    assertTrue(dia.daquiParaFrente(HOJE.atTime(8, 31)).isEmpty());
  }

  @Test
  public void compromissoPassaSozinho() {
    var dia = dia(item(TipoDeItem.COMPROMISSO, "Reunião", 9, 0, 60));
    assertEquals(1, dia.daquiParaFrente(HOJE.atTime(9, 50)).size());
    assertTrue(dia.daquiParaFrente(HOJE.atTime(10, 0)).isEmpty());
    assertTrue(dia.faltaConfirmar(HOJE.atTime(12, 0)).isEmpty());
  }

  @Test
  public void compromissoEmCimaDoAlmocoEhConflito() {
    var dia =
        dia(item(TipoDeItem.MARCO, "Almoço", 13, 0, 60), item(TipoDeItem.COMPROMISSO, "Visita", 13, 30, 60));
    assertEquals(List.of(List.of("Almoço", "Visita")), dia.conflitos());
  }

  @Test
  public void rotinasSeSobrepoemNoMesmoDia() {
    var trabalho = Rotina.nova(new Titulo("Trabalho"), Recorrencia.diasUteis(), HOJE);
    var cuidados = Rotina.nova(new Titulo("Cuidados"), Recorrencia.diaria(), HOJE);
    var ponto = Item.novo(item(TipoDeItem.MARCO, "Ponto", 8, 0, 0).plano().naRotina(trabalho.id()));
    var vitamina = Item.novo(item(TipoDeItem.REMEDIO, "Vitamina", 7, 45, 0).plano().naRotina(cuidados.id()));
    var rotinas = new Rotinas(List.of(trabalho, cuidados));
    var itens = List.of(ponto, vitamina);
    assertEquals("Vitamina", new Dia(HOJE, itens, rotinas).itens().get(0).titulo());
    trabalho.ligarEm(HOJE, false);
    assertEquals(1, new Dia(HOJE, itens, rotinas).itens().size());
    assertEquals(1, rotinas.desligadasEm(HOJE).size());
  }
}
