package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.fksoftwares.focaai.application.port.in.EscolhasDoDia;
import com.fksoftwares.focaai.application.port.in.ItemDaRotina;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.item.Detalhes;
import com.fksoftwares.focaai.domain.item.Passo;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Alcance;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.Before;
import org.junit.Test;

/** Mudar um dia não pode mexer nos outros, e o que muda vale em todas as telas. */
public class EditarTest {
  private static final LocalDate SEXTA = LocalDate.of(2027, 1, 1);
  private static final LocalDate DIA_8 = LocalDate.of(2027, 1, 8);

  private final Cenario cenario = new Cenario();
  private Id rotina;
  private Id almoco;

  @Before
  public void montar() {
    cenario.agora = SEXTA.atTime(8, 0);
    rotina = criarRotina("Trabalho", plano("Almoço", 12, 60));
    almoco = cenario.app.itens.listar().get(0).id();
  }

  private Id criarRotina(String nome, PlanoDeItem... planos) {
    return cenario.app.rotinas.salvar(
        null,
        new Titulo(nome),
        Recorrencia.diaria(),
        List.of(planos).stream()
            .map(plano -> new ItemDaRotina(null, plano))
            .collect(Collectors.toList()));
  }

  private PlanoDeItem plano(String nome, int hora, int minutos) {
    return PlanoDeItem.de(TipoDeItem.MARCO, new Titulo(nome))
        .quando(Quando.em(SEXTA, LocalTime.of(hora, 0)))
        .com(Detalhes.nenhum().durando(minutos));
  }

  private PlanoDeItem naRotina(String nome, int hora, int minutos) {
    return plano(nome, hora, minutos).naRotina(rotina);
  }

  private List<String> em(LocalDate dia) {
    return cenario.app.agenda.consultar(Periodo.dia(dia)).get(0).itens().stream()
        .map(EditarTest::resumo)
        .collect(Collectors.toList());
  }

  private static String resumo(ItemDoDia item) {
    return item.titulo() + " " + item.comeca().orElseThrow().toLocalTime();
  }

  @Test
  public void soEsteDiaDeixaOsOutrosComoEstavam() {
    cenario.app.itens.editar(
        almoco, SEXTA, Alcance.SO_ESTE_DIA, naRotina("Almoço com Caio", 13, 90));
    assertEquals(List.of("Almoço com Caio 13:00"), em(SEXTA));
    assertEquals(List.of("Almoço 12:00"), em(SEXTA.plusDays(1)));
    assertEquals(1, cenario.app.itens.listar().size());
    var hoje = cenario.app.hoje.consultar();
    assertEquals("Almoço com Caio 13:00", resumo(hoje.dia().itens().get(0)));
    assertEquals(SEXTA.atTime(14, 30), hoje.dia().itens().get(0).termina().orElseThrow());
    assertEquals(
        SEXTA.atTime(13, 0), cenario.chamada(almoco, Passo.ABERTURA).orElseThrow().quando());
  }

  @Test
  public void soEsteDiaVoltaAoNormalQuandoFicaIgualASerie() {
    cenario.app.itens.editar(almoco, SEXTA, Alcance.SO_ESTE_DIA, naRotina("Almoço", 13, 60));
    cenario.app.itens.editar(almoco, SEXTA, Alcance.SO_ESTE_DIA, naRotina("Almoço", 12, 60));
    assertEquals(List.of("Almoço 12:00"), em(SEXTA));
    assertTrue(cenario.app.itens.buscar(almoco).orElseThrow().planos().soNoDia().isEmpty());
  }

  @Test
  public void soEsteDiaNaoMudaARepeticaoNemARotina() {
    cenario.app.itens.editar(
        almoco, SEXTA, Alcance.SO_ESTE_DIA, plano("Almoço", 13, 60));
    var item = cenario.app.itens.buscar(almoco).orElseThrow();
    assertEquals(rotina, item.plano(SEXTA).rotina().orElseThrow());
    cenario.app.rotinas.ligarEm(rotina, SEXTA, false);
    assertTrue(em(SEXTA).isEmpty());
  }

  @Test
  public void esteEOsProximosDeixaOQuePassou() {
    cenario.app.itens.concluir(almoco, SEXTA);
    cenario.app.itens.editar(
        almoco, DIA_8, Alcance.ESTE_E_OS_PROXIMOS, naRotina("Almoço", 14, 60));
    assertEquals(List.of("Almoço 12:00"), em(SEXTA));
    assertEquals(List.of("Almoço 12:00"), em(DIA_8.minusDays(1)));
    assertEquals(List.of("Almoço 14:00"), em(DIA_8));
    assertEquals(List.of("Almoço 14:00"), em(DIA_8.plusDays(40)));
    assertEquals(1, cenario.app.itens.listar().size());
  }

  @Test
  public void esteEOsProximosDuasVezesGuardaCadaPeriodo() {
    cenario.app.itens.editar(
        almoco, DIA_8, Alcance.ESTE_E_OS_PROXIMOS, naRotina("Almoço", 14, 60));
    cenario.app.itens.editar(
        almoco, DIA_8.plusDays(7), Alcance.ESTE_E_OS_PROXIMOS, naRotina("Almoço", 15, 60));
    assertEquals(List.of("Almoço 12:00"), em(DIA_8.minusDays(1)));
    assertEquals(List.of("Almoço 14:00"), em(DIA_8));
    assertEquals(List.of("Almoço 15:00"), em(DIA_8.plusDays(7)));
    cenario.app.itens.editar(
        almoco, DIA_8.minusDays(2), Alcance.ESTE_E_OS_PROXIMOS, naRotina("Almoço", 11, 60));
    assertEquals(List.of("Almoço 12:00"), em(DIA_8.minusDays(3)));
    assertEquals(List.of("Almoço 11:00"), em(DIA_8));
    assertEquals(List.of("Almoço 11:00"), em(DIA_8.plusDays(7)));
  }

  @Test
  public void deixarDeSeRepetirDaquiEmDianteEncerraASerie() {
    cenario.app.itens.editar(
        almoco,
        DIA_8,
        Alcance.ESTE_E_OS_PROXIMOS,
        plano("Almoço", 14, 60).quando(Quando.em(DIA_8, LocalTime.of(14, 0))));
    assertEquals(List.of("Almoço 12:00"), em(DIA_8.minusDays(1)));
    assertEquals(List.of("Almoço 14:00"), em(DIA_8));
    assertTrue(em(DIA_8.plusDays(1)).isEmpty());
  }

  @Test
  public void todosMudaInclusiveOsDiasEditadosSozinhos() {
    cenario.app.itens.editar(almoco, DIA_8, Alcance.SO_ESTE_DIA, naRotina("Almoço", 13, 60));
    cenario.app.itens.editar(
        almoco, DIA_8.plusDays(1), Alcance.ESTE_E_OS_PROXIMOS, naRotina("Almoço", 14, 60));
    cenario.agora = DIA_8.plusDays(2).atTime(8, 0);
    cenario.app.itens.editar(
        almoco, DIA_8.plusDays(2), Alcance.TODOS, naRotina("Almoço", 15, 60));
    for (var dia : List.of(SEXTA, DIA_8, DIA_8.plusDays(1), DIA_8.plusDays(2)))
      assertEquals(List.of("Almoço 15:00"), em(dia));
  }

  @Test
  public void oDiaRespondidoContinuaComoFoi() {
    cenario.app.itens.editar(
        almoco, SEXTA, Alcance.SO_ESTE_DIA, naRotina("Almoço com Caio", 13, 60));
    cenario.app.itens.concluir(almoco, SEXTA);
    cenario.app.itens.editar(almoco, SEXTA, Alcance.TODOS, naRotina("Almoço", 15, 60));
    assertEquals(List.of("Almoço com Caio 13:00"), em(SEXTA));
    assertEquals(List.of("Almoço 15:00"), em(DIA_8));
    assertThrows(
        RegraVioladaException.class,
        () ->
            cenario.app.itens.editar(
                almoco, SEXTA, Alcance.SO_ESTE_DIA, naRotina("Almoço", 16, 60)));
  }

  @Test
  public void salvarARotinaSemMudarNadaGuardaOsDiasEditados() {
    cenario.app.itens.editar(almoco, DIA_8, Alcance.SO_ESTE_DIA, naRotina("Almoço", 13, 60));
    cenario.app.rotinas.salvar(
        rotina,
        new Titulo("Expediente"),
        Recorrencia.diaria(),
        List.of(new ItemDaRotina(almoco, plano("Almoço", 12, 60))));
    assertEquals(List.of("Almoço 13:00"), em(DIA_8));
  }

  @Test
  public void editarDoisConflitosResolveEmHojeENaAgenda() {
    cenario.app.itens.salvar(
        null,
        PlanoDeItem.de(TipoDeItem.COMPROMISSO, new Titulo("Dentista"))
            .quando(Quando.em(SEXTA, LocalTime.of(12, 30)))
            .com(Detalhes.nenhum().durando(60)));
    assertEquals(1, cenario.app.hoje.consultar().sobreposicoes().size());
    cenario.app.itens.editar(almoco, SEXTA, Alcance.SO_ESTE_DIA, naRotina("Almoço", 11, 60));
    assertTrue(cenario.app.hoje.consultar().sobreposicoes().isEmpty());
    assertTrue(cenario.app.sobreposicoes.em(Periodo.dia(SEXTA)).isEmpty());
    assertEquals(List.of("Almoço 11:00", "Dentista 12:30"), em(SEXTA));
  }

  @Test
  public void oMesmoItemEmDuasRotinasApareceETocaUmaVez() {
    criarRotina("Folga", plano("almoço", 12, 60));
    assertEquals(1, em(SEXTA).size());
    assertEquals(1, cenario.app.hoje.consultar().dia().itens().size());
    assertTrue(cenario.app.hoje.consultar().sobreposicoes().isEmpty());
    assertEquals(1, tocamHojeAs12());
    var aVista = cenario.app.hoje.consultar().dia().itens().get(0);
    assertTrue(aVista.repetido());
    cenario.app.itens.concluir(aVista.id(), SEXTA);
    assertEquals(1, em(SEXTA).size());
    assertTrue(cenario.app.hoje.consultar().dia().itens().get(0).feito());
    assertEquals(0, tocamHojeAs12());
    assertEquals(
        1,
        cenario.app.historico.consultar(Periodo.dia(SEXTA)).registros().stream()
            .map(Registro::tipo)
            .filter(TipoDeRegistro.FEITO::equals)
            .count());
  }

  private long tocamHojeAs12() {
    return cenario.programados.stream()
        .filter(aviso -> aviso.passo().equals(Optional.of(Passo.ABERTURA)))
        .filter(aviso -> aviso.quando().equals(SEXTA.atTime(12, 0)))
        .count();
  }

  @Test
  public void oQueMudaEmUmDosIguaisMudaNosDois() {
    var folga = criarRotina("Folga", plano("Almoço", 12, 60));
    var aVista = cenario.app.hoje.consultar().dia().itens().get(0).id();
    cenario.app.itens.editar(aVista, SEXTA, Alcance.SO_ESTE_DIA, naRotina("Almoço", 13, 60));
    assertEquals(List.of("Almoço 13:00"), em(SEXTA));
    assertEquals(List.of("Almoço 12:00"), em(DIA_8));
    cenario.app.itens.editar(
        aVista,
        DIA_8,
        Alcance.TODOS,
        cenario.app.itens.buscar(aVista).orElseThrow().plano()
            .quando(Quando.em(SEXTA, LocalTime.of(14, 0))));
    assertEquals(List.of("Almoço 14:00"), em(DIA_8));
    assertEquals(
        1,
        cenario.app.itens.listar().stream()
            .filter(item -> item.plano().rotina().orElseThrow().equals(folga))
            .count());
    var desfazer = cenario.app.itens.excluir(aVista, DIA_8, Alcance.SO_ESTE_DIA);
    assertTrue(em(DIA_8).isEmpty());
    assertFalse(em(DIA_8.plusDays(1)).isEmpty());
    desfazer.run();
    assertEquals(1, em(DIA_8).size());
  }

  @Test
  public void aMesmaCoisaEmHorasDiferentesPedeUmaEscolha() {
    criarRotina(
        "Folga",
        PlanoDeItem.de(TipoDeItem.REMEDIO, new Titulo("Vitamina"))
            .quando(Quando.em(SEXTA, LocalTime.of(9, 0))));
    criarRotina(
        "Noite",
        PlanoDeItem.de(TipoDeItem.REMEDIO, new Titulo("vitamina"))
            .quando(Quando.em(SEXTA, LocalTime.of(10, 0))),
        PlanoDeItem.de(TipoDeItem.REMEDIO, new Titulo("Vitamina"))
            .quando(Quando.em(SEXTA, LocalTime.of(20, 0))));
    var pares = cenario.app.sobreposicoes.em(Periodo.dia(SEXTA));
    assertEquals(1, pares.size());
    assertTrue(pares.get(0).repetido());
    cenario.app.itens.excluir(pares.get(0).segundo().id(), SEXTA, Alcance.TODOS);
    assertTrue(cenario.app.sobreposicoes.em(Periodo.dia(SEXTA)).isEmpty());
    assertEquals(List.of("Vitamina 09:00", "Almoço 12:00", "Vitamina 20:00"), em(SEXTA));
  }

  @Test
  public void tirarOuMudarAHoraEmReorganizarValeParaOsIguais() {
    criarRotina("Folga", plano("Almoço", 12, 60));
    var dia = cenario.app.dia.consultar(DIA_8);
    var rotinas = dia.escolhas().rotinas();
    assertEquals(1, dia.itensCom(rotinas).size());
    var aVista = dia.itensCom(rotinas).get(0).id();
    var antes =
        cenario.app.dia.salvar(
            DIA_8, new EscolhasDoDia(null, rotinas, Set.of(aVista), Map.of(), Map.of()));
    assertTrue(em(DIA_8).isEmpty());
    cenario.app.dia.salvar(DIA_8, antes);
    assertEquals(List.of("Almoço 12:00"), em(DIA_8));
    cenario.app.dia.salvar(
        DIA_8,
        new EscolhasDoDia(
            null, rotinas, Set.of(), Map.of(aVista, DIA_8.atTime(13, 0)), Map.of()));
    assertEquals(List.of("Almoço 13:00"), em(DIA_8));
    assertEquals(List.of("Almoço 12:00"), em(DIA_8.plusDays(1)));
  }

  @Test
  public void oRespondidoDaNoiteAnteriorNaoApareceDeNovoHoje() {
    var vitamina =
        cenario.app.itens.salvar(
            null,
            PlanoDeItem.de(TipoDeItem.REMEDIO, new Titulo("Vitamina"))
                .quando(
                    Quando.em(SEXTA, LocalTime.of(23, 0)).repetindo(Recorrencia.diaria())));
    cenario.agora = SEXTA.plusDays(1).atTime(0, 30);
    cenario.app.itens.concluir(vitamina, SEXTA);
    var vezes =
        cenario.app.hoje.consultar().naLinhaDoTempo().stream()
            .filter(item -> item.titulo().equals("Vitamina"))
            .collect(Collectors.toList());
    assertEquals(1, vezes.size());
    assertEquals(SEXTA.plusDays(1), vezes.get(0).dia());
  }
}
