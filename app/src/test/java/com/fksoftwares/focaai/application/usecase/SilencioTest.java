package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.domain.aviso.Aviso;
import com.fksoftwares.focaai.domain.aviso.Intensidade;
import com.fksoftwares.focaai.domain.aviso.TipoDeAviso;
import com.fksoftwares.focaai.domain.item.*;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.Test;

/** O cenário começa às 10:00. */
public class SilencioTest {
  private final Cenario c = new Cenario();

  private Id anotar(TipoDeItem tipo, String titulo, int hora) {
    return c.app.itens.salvar(
        null,
        PlanoDeItem.de(tipo, new Titulo(titulo))
            .quando(Quando.em(c.agora.toLocalDate(), LocalTime.of(hora, 0))));
  }

  private List<Intensidade> chegaram() {
    return c.naTela.stream().map(Aviso::intensidade).distinct().collect(Collectors.toList());
  }

  @Test
  public void ligadoTudoChegaCaladoEDepoisVoltaATocar() {
    anotar(TipoDeItem.REMEDIO, "Vitamina", 11);
    anotar(TipoDeItem.ACORDAR, "Acordar", 11);
    anotar(TipoDeItem.LEMBRETE, "Regar as plantas", 13);
    c.app.silencio.ligar(c.agora.plusHours(2));
    assertTrue(c.calou);
    c.ate(LocalTime.of(11, 59));
    assertEquals(List.of(Intensidade.DISCRETO), chegaram());
    c.naTela.clear();
    c.ate(LocalTime.of(13, 0));
    assertTrue(chegaram().contains(Intensidade.ALARME));
  }

  @Test
  public void noFimDizUmaVezOQuePassouESoOQueFicouSemResposta() {
    var feita = anotar(TipoDeItem.REMEDIO, "Pomada", 11);
    anotar(TipoDeItem.REMEDIO, "Vitamina", 11);
    c.app.silencio.ligar(c.agora.plusHours(2));
    c.ate(LocalTime.of(11, 30));
    c.app.itens.concluir(feita, c.agora.toLocalDate());
    c.ate(LocalTime.of(12, 0));
    var resumos =
        c.naTela.stream().filter(a -> a.tipo() == TipoDeAviso.FIM_DO_SILENCIO).count();
    assertEquals(1, resumos);
    assertTrue(
        c.mostrados.stream()
            .anyMatch(
                m ->
                    com.fksoftwares.focaai.Leitura.ler(m.texto())
                        .equals("Passou da hora em silêncio: Vitamina.")));
    assertTrue(c.app.hoje.consultar().silencio().isEmpty());
  }

  @Test
  public void semNadaPendenteOFimNaoAvisa() {
    c.app.silencio.ligar(c.agora.plusHours(1));
    c.ate(LocalTime.of(12, 0));
    assertTrue(c.naTela.isEmpty());
  }

  @Test
  public void ateDesligarNaoTemFimEDesligarDevolveOSom() {
    anotar(TipoDeItem.REMEDIO, "Vitamina", 15);
    c.app.silencio.ligar(null);
    assertFalse(c.temProgramado(TipoDeAviso.FIM_DO_SILENCIO));
    c.avancar(3 * 24 * 60);
    assertTrue(c.app.hoje.consultar().silencio().isPresent());
    c.app.silencio.desligar();
    assertTrue(c.app.silencio.atual().isEmpty());
  }

  @Test
  public void mostraAntesOQueVaiFicarSemSom() {
    anotar(TipoDeItem.REMEDIO, "Vitamina", 11);
    anotar(TipoDeItem.LEMBRETE, "Regar as plantas", 15);
    var calados = c.app.silencio.oQueFicaCalado(c.agora.plusHours(2));
    assertEquals(1, calados.size());
    assertEquals("Vitamina", calados.get(0).titulo());
    assertEquals(11, calados.get(0).quando().getHour());
    assertEquals(0, calados.get(0).quando().getMinute());
    assertEquals(2, c.app.silencio.oQueFicaCalado(null).size());
    assertThrows(
        RegraVioladaException.class, () -> c.app.silencio.ligar(c.agora.minusMinutes(1)));
  }

  @Test
  public void ligarDeNovoMudaOFimSemEsquecerOComeco() {
    anotar(TipoDeItem.REMEDIO, "Vitamina", 11);
    c.app.silencio.ligar(c.agora.plusHours(2));
    c.ate(LocalTime.of(11, 30));
    c.app.silencio.ligar(c.agora.plusHours(1));
    c.ate(LocalTime.of(12, 30));
    assertEquals(
        1, c.naTela.stream().filter(a -> a.tipo() == TipoDeAviso.FIM_DO_SILENCIO).count());
  }
}
