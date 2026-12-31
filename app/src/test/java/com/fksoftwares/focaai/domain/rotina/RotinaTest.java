package com.fksoftwares.focaai.domain.rotina;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.domain.shared.*;
import java.time.*;
import java.util.List;
import java.util.Optional;
import org.junit.Test;

public class RotinaTest {
  private final LocalDate hoje = LocalDate.of(2026, 12, 31);
  private final LocalDate amanha = hoje.plusDays(1);

  private PlanoDeRotina plano(Gatilho gatilho, String... etapas) {
    return new PlanoDeRotina(
        new Titulo("Sair de casa"), hoje, Recorrencia.diaria(), gatilho, 10, List.of(etapas), ModoDeAviso.SILENCIO);
  }

  @Test
  public void cadaDiaComecaDesmarcado() {
    var rotina = Rotina.nova(plano(Gatilho.as(LocalTime.of(8, 0)), "Chaves", "Carteira"));
    rotina.alternarEtapa(hoje, 0);
    assertEquals(Optional.of("Carteira"), rotina.proximoPasso(hoje));
    assertEquals(Optional.of("Chaves"), rotina.proximoPasso(amanha));
  }

  @Test
  public void editarORoteiroNaoReescreveODiaConcluido() {
    var rotina = Rotina.nova(plano(Gatilho.livre(), "Chaves", "Carteira"));
    rotina.concluir(hoje, hoje.atTime(8, 0));
    rotina.revisar(plano(Gatilho.livre(), "Mochila"));
    assertEquals(List.of("Chaves", "Carteira"), rotina.etapas(hoje).textos());
    assertEquals(List.of("Mochila"), rotina.etapas(amanha).textos());
    assertFalse(rotina.pendente(hoje));
  }

  @Test
  public void pularTiraSomenteAqueleDia() {
    var rotina = Rotina.nova(plano(Gatilho.livre()));
    rotina.pular(hoje);
    assertFalse(rotina.acontece(hoje));
    assertTrue(rotina.pendente(amanha));
    assertThrows(RegraVioladaException.class, () -> rotina.concluir(hoje, hoje.atTime(9, 0)));
  }

  @Test
  public void rotinaPausadaNaoCobra() {
    var rotina = Rotina.nova(plano(Gatilho.livre()));
    rotina.pausar();
    assertFalse(rotina.acontece(amanha));
    rotina.continuar();
    assertTrue(rotina.acontece(amanha));
  }

  @Test
  public void sequenciaEsperaAConclusaoRealENaoDuplica() {
    var origem = Id.novo();
    var treino = Rotina.nova(plano(Gatilho.apos(origem, 30)));
    assertEquals(Optional.empty(), treino.horario(hoje));
    assertTrue(treino.liberarApos(origem, hoje.atTime(18, 12)));
    assertFalse(treino.liberarApos(origem, hoje.atTime(19, 0)));
    assertEquals(Optional.of(LocalTime.of(18, 42)), treino.horario(hoje));
  }

  @Test
  public void sequenciaDeOutraOrigemNaoLibera() {
    var treino = Rotina.nova(plano(Gatilho.apos(Id.novo(), 30)));
    assertFalse(treino.liberarApos(Id.novo(), hoje.atTime(18, 12)));
  }
}
