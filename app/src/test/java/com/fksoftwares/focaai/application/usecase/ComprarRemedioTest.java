package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.fksoftwares.focaai.application.port.in.RemedioParaComprar;
import com.fksoftwares.focaai.domain.aviso.Aviso;
import com.fksoftwares.focaai.domain.aviso.Intensidade;
import com.fksoftwares.focaai.domain.aviso.TipoDeAviso;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.Test;

public class ComprarRemedioTest {
  private static final LocalDate HOJE = LocalDate.of(2026, 12, 31);
  private final Cenario cenario = new Cenario();

  private void anotar(String nome, int hora) {
    cenario.app.itens.salvar(
        null,
        PlanoDeItem.de(TipoDeItem.REMEDIO, new Titulo(nome))
            .quando(
                Quando.em(HOJE, LocalTime.of(hora, 0)).repetindo(Recorrencia.diaria())));
  }

  private List<String> nomes(boolean falta) {
    return cenario.app.remedios.listar().stream()
        .filter(remedio -> remedio.falta() == falta)
        .map(RemedioParaComprar::nome)
        .collect(Collectors.toList());
  }

  private List<LocalDateTime> alarmes() {
    return cenario.programados.stream()
        .filter(aviso -> aviso.tipo() == TipoDeAviso.COMPRAR_REMEDIO)
        .filter(aviso -> aviso.intensidade() == Intensidade.ALARME)
        .map(Aviso::quando)
        .collect(Collectors.toList());
  }

  @Test
  public void aListaTrazOsQueAPessoaUsaUmaVezCada() {
    anotar("Vitamina", 11);
    anotar("vitamina", 20);
    anotar("Colírio", 20);
    assertEquals(List.of("Colírio", "Vitamina"), nomes(false));
    cenario.app.remedios.marcar(new Titulo("vitamina"));
    cenario.app.remedios.marcar(new Titulo("VITAMINA"));
    cenario.app.remedios.marcar(new Titulo("Pomada"));
    assertEquals(List.of("Pomada", "vitamina"), nomes(true));
    assertEquals(List.of("Colírio"), nomes(false));
    cenario.app.remedios.desmarcar("Pomada");
    assertEquals(List.of("vitamina"), nomes(true));
  }

  @Test
  public void tocaTodosOsDiasAtePessoaComprar() {
    assertTrue(alarmes().isEmpty());
    cenario.app.remedios.marcar(new Titulo("Vitamina"));
    cenario.app.remedios.marcar(new Titulo("Pomada"));
    assertEquals(
        List.of("Vitamina", "Pomada"), cenario.app.hoje.consultar().remediosEmFalta());
    assertEquals(
        List.of(
            HOJE.atTime(14, 0),
            HOJE.atTime(19, 0),
            HOJE.plusDays(1).atTime(9, 0),
            HOJE.plusDays(1).atTime(14, 0),
            HOJE.plusDays(1).atTime(19, 0)),
        alarmes());
    cenario.ate(LocalTime.of(14, 0));
    assertEquals("Comprar Vitamina, Pomada", cenario.titulo());
    cenario.agora = HOJE.plusDays(3).atTime(20, 0);
    cenario.app.programarAvisos.programar();
    assertEquals(HOJE.plusDays(4).atTime(9, 0), alarmes().get(0));
  }

  @Test
  public void compreiMaisParaOAvisoFicaNoHistoricoETemDesfazer() {
    cenario.app.remedios.marcar(new Titulo("Vitamina"));
    var desfazer = cenario.app.remedios.comprei("Vitamina");
    assertTrue(alarmes().isEmpty());
    assertTrue(cenario.app.hoje.consultar().remediosEmFalta().isEmpty());
    assertEquals(1, comprados());
    desfazer.run();
    assertFalse(alarmes().isEmpty());
    assertEquals(0, comprados());
  }

  @Test
  public void excluirParaOAvisoSemContarComoCompraETemDesfazer() {
    cenario.app.remedios.marcar(new Titulo("Vitamina"));
    var desfazer = cenario.app.remedios.desmarcar("Vitamina");
    assertTrue(alarmes().isEmpty());
    assertTrue(cenario.app.remedios.listar().isEmpty());
    assertEquals(0, comprados());
    desfazer.run();
    assertEquals(List.of("Vitamina"), nomes(true));
    assertFalse(alarmes().isEmpty());
  }

  private long comprados() {
    return cenario.app.historico.consultar(Periodo.dia(HOJE)).registros().stream()
        .filter(registro -> registro.titulo().equals("Comprar Vitamina"))
        .count();
  }
}
