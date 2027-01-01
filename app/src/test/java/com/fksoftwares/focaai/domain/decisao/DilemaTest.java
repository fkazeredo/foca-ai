package com.fksoftwares.focaai.domain.decisao;

import static org.junit.Assert.assertEquals;

import com.fksoftwares.focaai.domain.shared.Titulo;
import org.junit.Test;

public class DilemaTest {
  @Test
  public void oNomeDoProdutoSaiDoTextoCompartilhadoSemOEndereco() {
    assertEquals("Cadeira", Dilema.assuntoDe("Cadeira\nhttps://loja.exemplo/1"));
    assertEquals("Cadeira", Dilema.assuntoDe("https://loja.exemplo/1\nCadeira"));
    assertEquals("Veja: Cadeira", Dilema.assuntoDe("Veja: Cadeira https://loja.exemplo/1"));
    assertEquals("", Dilema.assuntoDe("https://loja.exemplo/1"));
    assertEquals(Titulo.LIMITE, Dilema.assuntoDe("a".repeat(500)).length());
  }
}
