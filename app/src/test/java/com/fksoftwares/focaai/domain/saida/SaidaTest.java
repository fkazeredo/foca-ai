package com.fksoftwares.focaai.domain.saida;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.domain.shared.*;
import java.time.*;
import org.junit.Test;

public class SaidaTest {
  private final LocalDateTime inicio = LocalDateTime.of(2026, 12, 31, 20, 0);

  private Saida saida() {
    return Saida.iniciar(
        new Orcamento(Dinheiro.centavos(20000), Dinheiro.centavos(5000)),
        LocalTime.of(1, 0), "", 45, inicio);
  }

  @Test
  public void aReservaDaVoltaNaoEntraNoQueDaParaGastar() {
    var s = saida();
    s.gastar(Id.novo(), Dinheiro.centavos(6000));
    assertEquals(Dinheiro.centavos(9000), s.disponivel());
    assertThrows(
        RegraVioladaException.class,
        () -> new Orcamento(Dinheiro.centavos(100), Dinheiro.centavos(200)));
  }

  @Test
  public void toqueRepetidoNaoDuplicaOGasto() {
    var s = saida();
    var recibo = Id.novo();
    s.gastar(recibo, Dinheiro.centavos(3000));
    s.gastar(recibo, Dinheiro.centavos(3000));
    assertEquals(Dinheiro.centavos(3000), s.gasto());
  }

  @Test
  public void passarDoLimiteContinuaPermitido() {
    var s = saida();
    s.gastar(Id.novo(), Dinheiro.centavos(17000));
    assertTrue(s.disponivel().negativo());
    assertThrows(RegraVioladaException.class, () -> s.gastar(Id.novo(), Dinheiro.ZERO));
  }

  @Test
  public void voltaDepoisDaMeiaNoiteCaiNoDiaSeguinte() {
    assertEquals(LocalDateTime.of(2027, 1, 1, 1, 0), saida().volta());
  }

  @Test
  public void lembretesNaoSeRepetemNoMesmoHorario() {
    var horarios = saida().lembretes(inicio).stream().map(Lembrete::quando).toList();
    assertEquals(horarios.size(), horarios.stream().distinct().count());
    assertTrue(horarios.contains(LocalDateTime.of(2027, 1, 1, 0, 30)));
    assertTrue(horarios.contains(LocalDateTime.of(2027, 1, 1, 1, 0)));
  }
}
