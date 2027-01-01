package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.fksoftwares.focaai.application.port.in.ItemDaRotina;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Alcance;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/** Apagar um dia não pode levar os outros. */
public class ExcluirTest {
  private static final LocalDate SEXTA = LocalDate.of(2027, 1, 1);
  private static final LocalDate DIA_29 = LocalDate.of(2027, 1, 29);

  private final Cenario cenario = new Cenario();
  private Id rotina;
  private Id violao;

  @Before
  public void montar() {
    cenario.agora = SEXTA.atTime(8, 0);
    rotina =
        cenario.app.rotinas.salvar(
            null,
            new Titulo("Música"),
            Recorrencia.diaria(),
            List.of(
                new ItemDaRotina(
                    null,
                    PlanoDeItem.de(TipoDeItem.HABITO, new Titulo("Tocar violão"))
                        .quando(Quando.em(SEXTA, LocalTime.of(20, 0))))));
    violao = cenario.app.itens.listar().get(0).id();
  }

  private boolean acontece(LocalDate dia) {
    return cenario.app.agenda.consultar(Periodo.dia(dia)).get(0).itens().stream()
        .map(ItemDoDia::titulo)
        .anyMatch("Tocar violão"::equals);
  }

  @Test
  public void soEsteDiaDeixaTodosOsOutros() {
    var desfazer = cenario.app.itens.excluir(violao, DIA_29, Alcance.SO_ESTE_DIA);
    assertFalse(acontece(DIA_29));
    assertTrue(acontece(DIA_29.minusDays(1)));
    assertTrue(acontece(DIA_29.plusDays(1)));
    desfazer.run();
    assertTrue(acontece(DIA_29));
  }

  @Test
  public void esteEOsProximosDeixaOQuePassou() {
    var desfazer = cenario.app.itens.excluir(violao, DIA_29, Alcance.ESTE_E_OS_PROXIMOS);
    assertTrue(acontece(DIA_29.minusDays(1)));
    assertFalse(acontece(DIA_29));
    assertFalse(acontece(DIA_29.plusDays(30)));
    assertEquals(1, cenario.app.itens.listar().size());
    cenario.agora = DIA_29.atTime(9, 0);
    assertTrue(cenario.app.itens.listar().isEmpty());
    desfazer.run();
    assertTrue(acontece(DIA_29));
  }

  @Test
  public void todosOsDiasSomeEDesfazerDevolve() {
    var desfazer = cenario.app.itens.excluir(violao, DIA_29, Alcance.TODOS);
    assertFalse(acontece(SEXTA));
    assertFalse(acontece(DIA_29));
    desfazer.run();
    assertTrue(acontece(SEXTA));
    assertEquals(rotina, cenario.app.itens.listar().get(0).plano().rotina().orElseThrow());
  }

  @Test
  public void encerrarARotinaGuardaOsDiasQuePassaram() {
    cenario.agora = DIA_29.atTime(9, 0);
    var desfazer = cenario.app.rotinas.encerrar(rotina, DIA_29);
    assertTrue(acontece(DIA_29.minusDays(1)));
    assertFalse(acontece(DIA_29));
    assertTrue(cenario.app.rotinas.listar().isEmpty());
    assertTrue(cenario.app.dia.consultar(DIA_29).rotinas().isEmpty());
    desfazer.run();
    assertTrue(acontece(DIA_29));
    assertEquals(1, cenario.app.rotinas.listar().size());
  }

  @Test
  public void encerrarNoPrimeiroDiaNaoDeixaNada() {
    cenario.app.rotinas.encerrar(rotina, SEXTA);
    assertFalse(acontece(SEXTA));
    assertTrue(cenario.app.rotinas.buscar(rotina).isEmpty());
  }

  @Test
  public void tirarDoFormularioDaRotinaNaoApagaOPassado() {
    cenario.agora = DIA_29.atTime(9, 0);
    cenario.app.rotinas.salvar(rotina, new Titulo("Música"), Recorrencia.diaria(), List.of());
    assertTrue(acontece(DIA_29.minusDays(1)));
    assertFalse(acontece(DIA_29));
  }
}
