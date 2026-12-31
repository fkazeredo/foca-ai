package com.fksoftwares.focaai.domain.shared;

import static org.junit.Assert.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.Test;

public class ValoresTest {
  private final LocalDate quinta = LocalDate.of(2026, 12, 31);

  @Test
  public void tituloPrecisaDeTexto() {
    assertEquals("Pagar conta", new Titulo("  Pagar conta ").texto());
    assertThrows(RegraVioladaException.class, () -> new Titulo("   "));
    assertThrows(RegraVioladaException.class, () -> new Titulo("a".repeat(161)));
  }

  @Test
  public void mensalNoDia31UsaOUltimoDiaDoMesCurto() {
    var mensal = Recorrencia.mensal();
    assertTrue(mensal.ocorre(quinta, LocalDate.of(2027, 2, 28)));
    assertTrue(mensal.ocorre(quinta, LocalDate.of(2027, 3, 31)));
    assertFalse(mensal.ocorre(quinta, LocalDate.of(2027, 3, 28)));
  }

  @Test
  public void recorrenciaNaoAconteceAntesDoInicio() {
    assertFalse(Recorrencia.diaria().ocorre(quinta, quinta.minusDays(1)));
    assertEquals(
        Optional.of(LocalDate.of(2027, 1, 4)),
        Recorrencia.nosDias(Set.of(DayOfWeek.MONDAY)).proxima(quinta, quinta));
    assertEquals(Optional.empty(), Recorrencia.nenhuma().proxima(quinta, quinta.plusDays(1)));
  }

  @Test
  public void recorrenciaVoltaIgualDepoisDeGuardada() {
    for (var r :
        List.of(
            Recorrencia.nenhuma(),
            Recorrencia.diaria(),
            Recorrencia.mensal(),
            Recorrencia.nosDias(Set.of(DayOfWeek.TUESDAY, DayOfWeek.SUNDAY))))
      assertEquals(r, Recorrencia.de(r.codigo()));
  }

  @Test
  public void semanalSemDiaEscolhidoERecusada() {
    assertThrows(RegraVioladaException.class, () -> Recorrencia.nosDias(Set.of()));
  }

  @Test
  public void primeiroPassoEntraAntesDaEtapaAberta() {
    var etapas = Etapas.de(List.of("Abrir", "Revisar")).alternar(0).incluirAgora("Ler o título");
    assertEquals(Optional.of("Ler o título"), etapas.proxima());
    assertEquals(List.of("Abrir", "Ler o título", "Revisar"), etapas.textos());
    assertTrue(etapas.todas().get(0).feita());
  }

  @Test
  public void dinheiroNaoPerdeCentavosNemEstoura() {
    assertEquals(Dinheiro.centavos(1099), Dinheiro.centavos(999).somar(Dinheiro.centavos(100)));
    assertTrue(Dinheiro.centavos(5).subtrair(Dinheiro.centavos(10)).negativo());
    assertThrows(
        ArithmeticException.class,
        () -> Dinheiro.centavos(Long.MAX_VALUE).somar(Dinheiro.centavos(1)));
  }
}
