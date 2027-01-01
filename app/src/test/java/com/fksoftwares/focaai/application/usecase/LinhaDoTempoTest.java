package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.item.Detalhes;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Feriado;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.Test;

public class LinhaDoTempoTest {
  private static final LocalDate HOJE = LocalDate.of(2026, 12, 31);
  private final Cenario cenario = new Cenario();

  private Id anotar(TipoDeItem tipo, String nome, int hora, int minutos) {
    return cenario.app.itens.salvar(
        null,
        PlanoDeItem.de(tipo, new Titulo(nome))
            .quando(Quando.em(HOJE, LocalTime.of(hora, 0)))
            .com(Detalhes.nenhum().durando(minutos)));
  }

  private List<String> naLinha() {
    return cenario.app.hoje.consultar().naLinhaDoTempo().stream()
        .map(ItemDoDia::titulo)
        .collect(Collectors.toList());
  }

  @Test
  public void oFeitoContinuaNoLugarEOQueEstaNoCartaoNaoSeRepete() {
    var reuniao = anotar(TipoDeItem.COMPROMISSO, "Reunião", 11, 60);
    anotar(TipoDeItem.LEMBRETE, "Regar as plantas", 15, 0);
    anotar(TipoDeItem.LAZER, "Série", 21, 60);
    assertEquals(List.of("Reunião", "Regar as plantas", "Série"), naLinha());
    cenario.agora = HOJE.atTime(11, 5);
    assertEquals(
        "Reunião",
        cenario.app.hoje.consultar().proximaAcao().orElseThrow().item().titulo());
    assertEquals(List.of("Regar as plantas", "Série"), naLinha());
    cenario.app.itens.concluir(reuniao, HOJE);
    assertEquals(List.of("Reunião", "Regar as plantas", "Série"), naLinha());
  }

  @Test
  public void osDiasVaoDeOntemAteTresSemanasAFrenteComOsFeriados() {
    cenario.app.dia.marcarFeriado(Feriado.chamado(HOJE.plusDays(1), "Ano Novo"));
    var dias = cenario.app.hoje.consultar().dias();
    assertEquals(HOJE.minusDays(1), dias.get(0).data());
    assertEquals(HOJE, dias.get(1).data());
    assertEquals("Ano Novo", dias.get(2).feriado().orElseThrow().nome());
    assertEquals(HOJE.plusDays(21), dias.get(dias.size() - 1).data());
  }

  @Test
  public void oTempoLivreContaDoFimDeTudoOQueVemAntes() {
    anotar(TipoDeItem.COMPROMISSO, "Reunião", 11, 240);
    anotar(TipoDeItem.LEMBRETE, "Regar as plantas", 12, 0);
    anotar(TipoDeItem.LAZER, "Série", 21, 60);
    var dia = cenario.app.hoje.consultar().dia();
    assertEquals(0, dia.livreAntesDe(dia.comHora().get(0)));
    assertEquals(0, dia.livreAntesDe(dia.comHora().get(1)));
    assertEquals(6 * 60, dia.livreAntesDe(dia.comHora().get(2)));
  }

  @Test
  public void oRemedioQueFaltaApareceNoProximoHorarioDele() {
    for (int hora : new int[] {11, 20})
      cenario.app.itens.salvar(
          null,
          PlanoDeItem.de(TipoDeItem.REMEDIO, new Titulo("Vitamina"))
              .quando(Quando.em(HOJE, LocalTime.of(hora, 0)).repetindo(Recorrencia.diaria())));
    cenario.app.remedios.marcar(new Titulo("vitamina"));
    var hoje = cenario.app.hoje.consultar();
    assertEquals(
        HOJE.atTime(11, 0), hoje.horaDoRemedio("vitamina").orElseThrow().comeca().orElseThrow());
    assertTrue(hoje.horaDoRemedio("Pomada").isEmpty());
    var primeiro = hoje.horaDoRemedio("vitamina").orElseThrow();
    cenario.app.itens.concluir(primeiro.id(), HOJE);
    assertEquals(
        HOJE.atTime(20, 0),
        cenario.app.hoje.consultar().horaDoRemedio("vitamina").orElseThrow().comeca().orElseThrow());
  }

  @Test
  public void comPoucaEnergiaSoFicaOQueFalta() {
    var reuniao = anotar(TipoDeItem.COMPROMISSO, "Reunião", 11, 60);
    anotar(TipoDeItem.LEMBRETE, "Regar as plantas", 15, 0);
    cenario.app.itens.concluir(reuniao, HOJE);
    cenario.app.preferencias.salvar(
        cenario.app.preferencias.ler().comPoucaEnergiaEm(HOJE));
    assertEquals(List.of("Regar as plantas"), naLinha());
    assertFalse(cenario.app.hoje.consultar().dia().comHora().isEmpty());
  }
}
