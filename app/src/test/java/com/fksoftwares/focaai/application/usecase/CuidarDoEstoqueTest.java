package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.fksoftwares.focaai.application.port.in.ItemDaRotina;
import com.fksoftwares.focaai.domain.aviso.Intensidade;
import com.fksoftwares.focaai.domain.aviso.TipoDeAviso;
import com.fksoftwares.focaai.domain.estoque.AvisoDeEstoque;
import com.fksoftwares.focaai.domain.estoque.Previsao;
import com.fksoftwares.focaai.domain.item.Acao;
import com.fksoftwares.focaai.domain.item.Detalhes;
import com.fksoftwares.focaai.domain.item.Dose;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Porcao;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.junit.Test;

public class CuidarDoEstoqueTest {
  /** Quinta-feira. */
  private static final LocalDate HOJE = LocalDate.of(2026, 12, 31);

  private static final BigDecimal MG_75 = new BigDecimal("75");
  private static final BigDecimal MG_37 = new BigDecimal("37.5");

  private final Cenario cenario = new Cenario();

  private static Dose dose(Porcao... porcoes) {
    return Dose.de(List.of(porcoes));
  }

  private PlanoDeItem vitamina(String nome, int hora, Dose dose) {
    return PlanoDeItem.de(TipoDeItem.REMEDIO, new Titulo(nome))
        .quando(Quando.em(HOJE, LocalTime.of(hora, 0)))
        .com(Detalhes.nenhum().tomando(dose));
  }

  private Id diaria(String nome, int hora, Dose dose) {
    var plano = vitamina(nome, hora, dose);
    return cenario.app.itens.salvar(
        null, plano.quando(plano.quando().repetindo(Recorrencia.diaria())));
  }

  private int resta(BigDecimal miligramas) {
    return prevista(miligramas).estoque().resta();
  }

  private Previsao prevista(BigDecimal miligramas) {
    return cenario.app.estoque.prever().stream()
        .filter(previsao -> previsao.estoque().miligramas().compareTo(miligramas) == 0)
        .findFirst()
        .orElseThrow();
  }

  @Test
  public void aDoseSomaOsTamanhosEDescontaDeCadaUm() {
    var dose = dose(new Porcao(MG_75, 1), new Porcao(MG_37, 2));
    assertEquals(0, new BigDecimal("150").compareTo(dose.total()));
    var id = diaria("Vitamina", 12, dose);
    cenario.app.estoque.contar("Vitamina", Map.of(MG_75, 30, MG_37, 20));
    cenario.app.itens.concluir(id, HOJE);
    assertEquals(29, resta(MG_75));
    assertEquals(18, resta(MG_37));
    cenario.app.itens.reabrir(id, HOJE);
    assertEquals(30, resta(MG_75));
    assertEquals(20, resta(MG_37));
    cenario.app.itens.responder(id, HOJE, Acao.PULAR);
    assertEquals(30, resta(MG_75));
    assertEquals(HOJE.plusDays(11), prevista(MG_37).falta().orElseThrow());
    assertThrows(
        RegraVioladaException.class, () -> dose(new Porcao(MG_75, 1), new Porcao(MG_75, 2)));
  }

  @Test
  public void aPrevisaoSegueOsDiasDasRotinasEUmEstoqueSo() {
    var dose = dose(new Porcao(MG_75, 2));
    cenario.app.rotinas.salvar(
        null, new Titulo("Trabalho"), Recorrencia.diasUteis(),
        List.of(new ItemDaRotina(null, vitamina("Vitamina", 12, dose))));
    var folga =
        cenario.app.rotinas.salvar(
            null, new Titulo("Folga"), Recorrencia.de("SEMANAL:6"),
            List.of(new ItemDaRotina(null, vitamina("vitamina ", 14, Dose.nenhuma()))));
    var doSabado =
        cenario.app.itens.listar().stream()
            .filter(item -> item.plano().rotina().orElseThrow().equals(folga))
            .findFirst()
            .orElseThrow();
    assertEquals(dose, doSabado.plano().detalhes().dose());
    cenario.app.estoque.contar("Vitamina", Map.of(MG_75, 7));
    // Quinta, sexta e sábado. Domingo não toma, e na segunda só sobra um.
    assertEquals(LocalDate.of(2027, 1, 4), prevista(MG_75).falta().orElseThrow());
  }

  @Test
  public void editarUmValeParaOMesmoRemedioDasOutrasRotinas() {
    var trabalho = comManhaENoite("Trabalho", Recorrencia.diasUteis());
    var folga = comManhaENoite("Folga", Recorrencia.de("SEMANAL:67"));
    var uma = dose(new Porcao(MG_75, 1));
    var duas = dose(new Porcao(MG_75, 2));
    salvar(trabalho, 8, uma);
    assertEquals(List.of(uma, uma), doses(trabalho));
    assertEquals(List.of(uma, uma), doses(folga));
    salvar(trabalho, 8, duas);
    assertEquals(List.of(duas, uma), doses(trabalho));
    assertEquals(List.of(duas, uma), doses(folga));
  }

  private Id comManhaENoite(String nome, Recorrencia dias) {
    return cenario.app.rotinas.salvar(
        null, new Titulo(nome), dias,
        List.of(
            new ItemDaRotina(null, vitamina("Vitamina", 8, Dose.nenhuma())),
            new ItemDaRotina(null, vitamina("vitamina", 20, Dose.nenhuma()))));
  }

  private void salvar(Id rotina, int hora, Dose dose) {
    cenario.app.itens.salvar(
        da(rotina).get(hora < 12 ? 0 : 1).id(), vitamina("Vitamina", hora, dose).naRotina(rotina));
  }

  private List<Dose> doses(Id rotina) {
    return da(rotina).stream()
        .map(item -> item.plano().detalhes().dose())
        .collect(Collectors.toList());
  }

  private List<Item> da(Id rotina) {
    return cenario.app.itens.listar().stream()
        .filter(item -> item.plano().rotina().equals(Optional.of(rotina)))
        .sorted(Comparator.comparing(item -> item.plano().quando().hora().orElseThrow()))
        .collect(Collectors.toList());
  }

  @Test
  public void trocarONomeLevaOEstoque() {
    var id = diaria("Vitamna", 12, dose(new Porcao(MG_75, 1)));
    cenario.app.estoque.contar("Vitamna", Map.of(MG_75, 12));
    cenario.app.itens.salvar(id, vitamina("Vitamina", 12, dose(new Porcao(MG_75, 1))));
    assertEquals(1, cenario.app.estoque.listar().size());
    assertEquals("Vitamina", cenario.app.estoque.listar().get(0).nome());
    assertEquals(12, resta(MG_75));
  }

  @Test
  public void oEsquecidoContaNaPrevisaoEDaParaCorrigir() {
    var id = diaria("Vitamina", 12, dose(new Porcao(MG_75, 1)));
    cenario.app.estoque.contar("Vitamina", Map.of(MG_75, 20));
    cenario.app.itens.concluir(id, HOJE);
    cenario.agora = HOJE.plusDays(3).atTime(10, 0);
    assertEquals(19, resta(MG_75));
    assertEquals(2, prevista(MG_75).semResposta());
    assertEquals(HOJE.plusDays(20), prevista(MG_75).falta().orElseThrow());
    cenario.app.itens.concluir(id, HOJE.plusDays(1));
    assertEquals(18, resta(MG_75));
    assertEquals(HOJE.plusDays(20), prevista(MG_75).falta().orElseThrow());
    cenario.app.itens.responder(id, HOJE.plusDays(2), Acao.PULAR);
    assertEquals(HOJE.plusDays(21), prevista(MG_75).falta().orElseThrow());
    // Depois de contar, o que ficou para trás já está na conta.
    cenario.app.itens.reabrir(id, HOJE.plusDays(1));
    cenario.app.estoque.contar("Vitamina", Map.of(MG_75, 5));
    cenario.app.itens.concluir(id, HOJE.plusDays(1));
    assertEquals(5, resta(MG_75));
    assertEquals(0, prevista(MG_75).semResposta());
  }

  @Test
  public void confirmarMaisDoQueTinhaNaoAtrapalhaDesfazerNemComprar() {
    var id = diaria("Vitamina", 12, dose(new Porcao(MG_75, 2)));
    cenario.app.estoque.contar("Vitamina", Map.of(MG_75, 1));
    assertEquals(HOJE, prevista(MG_75).falta().orElseThrow());
    cenario.app.itens.concluir(id, HOJE);
    assertEquals(0, resta(MG_75));
    cenario.app.itens.reabrir(id, HOJE);
    assertEquals(1, resta(MG_75));
    cenario.app.itens.concluir(id, HOJE);
    cenario.app.estoque.comprar("Vitamina", Map.of(MG_75, 30));
    assertEquals(30, resta(MG_75));
  }

  @Test
  public void acabandoTocaAlarmeTresVezesAoDiaAteComprar() {
    diaria("Vitamina", 12, dose(new Porcao(MG_75, 1)));
    cenario.app.estoque.contar("Vitamina", Map.of(MG_75, 9));
    assertTrue(cenario.app.hoje.consultar().acabando().isEmpty());
    assertEquals(HOJE.plusDays(2).atTime(9, 0), cenario.programado(TipoDeAviso.ESTOQUE).quando());
    cenario.app.estoque.contar("Vitamina", Map.of(MG_75, 7));
    assertEquals(1, cenario.app.hoje.consultar().acabando().size());
    var doDia =
        cenario.programados.stream()
            .filter(aviso -> aviso.tipo() == TipoDeAviso.ESTOQUE)
            .filter(aviso -> aviso.quando().toLocalDate().equals(HOJE))
            .collect(Collectors.toList());
    assertEquals(2, doDia.size());
    assertEquals(Intensidade.ALARME, doDia.get(0).intensidade());
    cenario.app.responderAvisos.entregar(doDia.get(0));
    assertEquals("Está acabando: Vitamina", cenario.titulo());
    cenario.app.estoque.comprar("Vitamina", Map.of(MG_75, 120));
    assertFalse(cenario.temProgramado(TipoDeAviso.ESTOQUE));
  }

  @Test
  public void aPessoaEscolheQuantosDiasAntesEAsHoras() {
    diaria("Vitamina", 12, dose(new Porcao(MG_75, 1)));
    cenario.app.estoque.contar("Vitamina", Map.of(MG_75, 20));
    cenario.app.preferencias.salvar(
        cenario.app.preferencias.ler()
            .comAvisoDeEstoque(new AvisoDeEstoque(30, List.of(LocalTime.of(16, 0)))));
    assertEquals(1, cenario.app.hoje.consultar().acabando().size());
    assertEquals(HOJE.atTime(16, 0), cenario.programado(TipoDeAviso.ESTOQUE).quando());
  }
}
