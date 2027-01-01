package com.fksoftwares.focaai;

import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.Test;

public class DocumentosTest {
  private static String ler(String arquivo) throws IOException {
    var aqui = Path.of(arquivo);
    return Files.readString(Files.exists(aqui) ? aqui : Path.of("..").resolve(arquivo));
  }

  @Test
  public void asBoasPraticasSaoAsMesmasNosDoisArquivos() throws IOException {
    assertEquals(ler("AGENTS.md"), ler("CLAUDE.md"));
  }
}
