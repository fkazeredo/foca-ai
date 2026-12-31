package com.fksoftwares.focaai.domain.aviso;

import static org.junit.Assert.*;

import java.time.LocalDateTime;
import org.junit.Test;

public class MensagemTest {
  @Test
  public void oModoRuaNuncaRevelaOMotivoNaNotificacao() {
    for (var tipo : new TipoDeAviso[] {TipoDeAviso.RUA_PLANO, TipoDeAviso.RUA_VOLTA}) {
      var aviso =
          new Aviso(tipo, null, "Orçamento R$ 200", LocalDateTime.MIN, Intensidade.DISCRETO);
      var mensagem = Mensagem.de(aviso, true);
      var tudo = (mensagem.titulo() + " " + mensagem.texto()).toLowerCase();
      for (var proibida : new String[] {"r$", "gast", "dinheiro", "orçamento", "rua", "impuls"})
        assertFalse(proibida, tudo.contains(proibida));
    }
  }
}
