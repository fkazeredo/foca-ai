package com.fksoftwares.focaai.domain.orientacao;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.Leitura;
import java.time.LocalDateTime;
import java.util.HashSet;
import org.junit.Test;

public class OrientacaoTest {
  @Test
  public void cadaSituacaoTemDicasSemRepeticao() {
    var vistas = new HashSet<String>();
    for (var situacao : Situacao.values()) {
      assertTrue(situacao.name(), BibliotecaDeDicas.sobre(situacao).size() >= 8);
      for (var dica : BibliotecaDeDicas.sobre(situacao)) assertTrue(vistas.add(Leitura.recurso("dicas_" + situacao.name().toLowerCase()).get(dica.numero())));
    }
  }

  @Test
  public void aDicaAcompanhaOPeriodoDoDia() {
    var servico = new EscolhaDeDicaService();
    assertEquals(Situacao.PRIORIDADES, servico.escolher(LocalDateTime.of(2026, 12, 31, 9, 0)).situacao());
    assertEquals(Situacao.NOITE, servico.escolher(LocalDateTime.of(2026, 12, 31, 19, 0)).situacao());
    assertNotEquals(
        servico.escolher(LocalDateTime.of(2026, 12, 31, 9, 0)).numero(),
        servico.escolher(LocalDateTime.of(2027, 1, 1, 9, 0)).numero());
  }
}
