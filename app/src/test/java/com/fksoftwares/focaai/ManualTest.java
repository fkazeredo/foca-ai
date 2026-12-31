package com.fksoftwares.focaai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.fksoftwares.focaai.adapter.in.ui.manual.Bloco;
import com.fksoftwares.focaai.adapter.in.ui.manual.Manual;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/** O manual do aplicativo é o arquivo do projeto. Se ele mudar de forma, a tela precisa saber. */
public class ManualTest {
  private static Path projeto(String caminho) {
    var aqui = Path.of(caminho);
    return Files.exists(aqui) ? aqui : Path.of("..").resolve(caminho);
  }

  private static Manual manual() throws IOException {
    return Manual.ler(Files.readString(projeto("docs/manual.md")));
  }

  private static List<Bloco> todos(Manual manual) {
    var blocos = new ArrayList<>(manual.abertura());
    manual.capitulos().forEach(capitulo -> blocos.addAll(capitulo.blocos()));
    return blocos;
  }

  @Test
  public void separaTitulosListasETabelas() {
    var manual =
        Manual.ler(
            "# Nome\n\nAbertura.\n\n## Um\n\nTexto\n\n- **a** b\n- c\n\n1. d\n2. e\n\n"
                + "### Dentro\n\n| X | Y |\n| --- | --- |\n| 1 | 2 |\n\n## Dois\n\nFim.\n");
    assertEquals("Abertura.", manual.abertura().get(0).texto());
    assertEquals(2, manual.capitulos().size());
    var blocos = manual.capitulos().get(0).blocos();
    assertEquals(List.of(List.of("**a** b"), List.of("c")), blocos.get(1).linhas());
    assertEquals(Bloco.Tipo.NUMEROS, blocos.get(2).tipo());
    assertEquals("d", blocos.get(2).texto());
    assertEquals("Dentro", blocos.get(3).texto());
    assertEquals(List.of(List.of("X", "Y"), List.of("1", "2")), blocos.get(4).linhas());
  }

  @Test
  public void nenhumaMarcaDoArquivoSobraNaTela() throws IOException {
    for (var bloco : todos(manual()))
      for (var linha : bloco.linhas())
        for (var texto : linha) {
          assertFalse(texto, texto.isBlank() || texto.matches("(?s)^(#|- |\\d+\\. |\\|).*"));
          assertFalse(texto, texto.contains("](") || texto.contains("`"));
          assertEquals(texto, 1, texto.split("\\*\\*", -1).length % 2);
        }
  }

  @Test
  public void cadaLinhaDaTabelaTemTodasAsColunas() throws IOException {
    for (var bloco : todos(manual()))
      if (bloco.tipo() == Bloco.Tipo.TABELA)
        for (var linha : bloco.linhas())
          assertEquals(linha.toString(), bloco.linhas().get(0).size(), linha.size());
  }

  @Test
  public void oManualEDaVersaoQueEstaSendoEntregue() throws IOException {
    var versao =
        Files.readString(projeto("app/build.gradle.kts")).split("val versao = \"")[1].split("\"")[0];
    assertTrue(versao, manual().abertura().get(0).texto().contains("versão " + versao + "."));
  }
}
