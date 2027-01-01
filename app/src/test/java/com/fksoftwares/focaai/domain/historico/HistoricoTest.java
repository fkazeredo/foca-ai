package com.fksoftwares.focaai.domain.historico;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.domain.shared.*;
import java.time.*;
import java.util.*;
import org.junit.Test;

public class HistoricoTest {
  private final LocalDate quinta = LocalDate.of(2026, 12, 31);
  private final Id tarefa = Id.novo();

  private Registro foco(int diasAtras, int minutos) {
    return Registro.de(TipoDeRegistro.FOCO, "Revisar", quinta.minusDays(diasAtras).atTime(10, 0))
        .sobre(tarefa)
        .durando(minutos * 60L);
  }

  @Test
  public void semanaVaiDeSegundaADomingo() {
    var semana = Periodo.semana(quinta);
    assertEquals(LocalDate.of(2026, 12, 28), semana.inicio());
    assertEquals(LocalDate.of(2027, 1, 3), semana.fim());
    assertEquals(LocalDate.of(2026, 12, 21), semana.anterior().inicio());
    assertEquals(LocalDate.of(2026, 11, 1), Periodo.mes(quinta).anterior().inicio());
  }

  @Test
  public void panoramaSomaFocoSemContarDescanso() {
    var descanso =
        Registro.de(TipoDeRegistro.DESCANSO, "Descanso", quinta.atTime(11, 0)).durando(300);
    var panorama = Panorama.de(Periodo.semana(quinta), List.of(foco(0, 25), foco(1, 30), foco(9, 60), descanso), List.of());
    assertEquals(55 * 60, panorama.segundosEmFoco());
    assertEquals(25 * 60, panorama.focoEm(quinta));
  }

  @Test
  public void estimativaSoMudaComAmostraSuficiente() {
    var servico = new PercepcaoDeTempoService();
    assertTrue(servico.comparar(tarefa, "Revisar", 30, List.of(foco(1, 55), foco(2, 55))).isEmpty());
    var sugestao =
        servico
            .comparar(tarefa, "Revisar", 30, List.of(foco(1, 52), foco(2, 55), foco(3, 58), foco(4, 55)))
            .orElseThrow();
    assertEquals(55, sugestao.minutosReais());
    assertEquals(4, sugestao.amostras());
  }

  @Test
  public void estimativaCertaNaoGeraRecado() {
    var servico = new PercepcaoDeTempoService();
    assertTrue(
        servico.comparar(tarefa, "Revisar", 30, List.of(foco(1, 31), foco(2, 29), foco(3, 33))).isEmpty());
  }
}
