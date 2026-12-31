package com.fksoftwares.focaai.domain.alarme;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.domain.shared.*;
import java.time.*;
import java.util.Optional;
import java.util.Set;
import org.junit.Test;

public class AlarmeTest {
  private final LocalDateTime agora = LocalDateTime.of(2026, 12, 31, 10, 0);

  @Test
  public void horaQueJaPassouTocaAmanha() {
    var alarme = Alarme.novo(new Titulo("Levantar"), LocalTime.of(7, 0), Recorrencia.nenhuma(), agora);
    assertEquals(Optional.of(LocalDateTime.of(2027, 1, 1, 7, 0)), alarme.proximoToque(agora));
  }

  @Test
  public void alarmeUnicoDesligaDepoisDeDispensado() {
    var alarme = Alarme.novo(new Titulo("Forno"), LocalTime.of(10, 30), Recorrencia.nenhuma(), agora);
    alarme.dispensar(agora.withMinute(30));
    assertFalse(alarme.ligado());
    assertEquals(Optional.empty(), alarme.proximoToque(agora.withMinute(31)));
  }

  @Test
  public void alarmeRepetidoContinuaLigado() {
    var alarme =
        Alarme.novo(
            new Titulo("Levantar"), LocalTime.of(7, 0),
            Recorrencia.nosDias(Set.of(DayOfWeek.MONDAY)), agora);
    alarme.dispensar(LocalDateTime.of(2027, 1, 4, 7, 0));
    assertEquals(
        Optional.of(LocalDateTime.of(2027, 1, 11, 7, 0)),
        alarme.proximoToque(LocalDateTime.of(2027, 1, 4, 7, 1)));
  }

  @Test
  public void sonecaValeUmaVezEDesligarCancela() {
    var alarme = Alarme.novo(new Titulo("Levantar"), LocalTime.of(10, 0), Recorrencia.diaria(), agora.minusHours(1));
    alarme.adiar(agora, 10);
    assertEquals(Optional.of(agora.plusMinutes(10)), alarme.proximoToque(agora));
    alarme.desligar();
    assertEquals(Optional.empty(), alarme.proximoToque(agora));
  }

  @Test
  public void religarAlarmeUnicoVencidoMarcaParaAProximaVez() {
    var alarme = Alarme.novo(new Titulo("Forno"), LocalTime.of(10, 30), Recorrencia.nenhuma(), agora);
    alarme.dispensar(agora.withMinute(30));
    alarme.ligar(agora.withHour(11));
    assertEquals(Optional.of(LocalDateTime.of(2027, 1, 1, 10, 30)), alarme.proximoToque(agora.withHour(11)));
  }
}
