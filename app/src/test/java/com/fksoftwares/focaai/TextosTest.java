package com.fksoftwares.focaai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import com.fksoftwares.focaai.domain.decisao.Caminho;
import com.fksoftwares.focaai.domain.orientacao.BibliotecaDeDicas;
import com.fksoftwares.focaai.domain.orientacao.Situacao;
import com.fksoftwares.focaai.domain.shared.Frase;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.Test;

/** O núcleo fala por chaves. Nenhuma pode ficar sem texto no idioma padrão. */
public class TextosTest {
  private static final Pattern COMENTARIO =
      Pattern.compile("/\\*.*?\\*/|//[^\\n]*", Pattern.DOTALL);
  private static final Pattern LITERAL = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"");

  /** Duas palavras seguidas ou uma com inicial maiúscula. */
  private static final Pattern FALA = Pattern.compile("\\p{L} \\p{L}|^\\p{Lu}\\p{Ll}+$");

  @Test
  public void todaFraseTemTexto() {
    for (var frase : Frase.values()) assertFalse(frase.name(), Leitura.de(frase).isBlank());
  }

  /** Texto escrito direto na tela não teria tradução. */
  @Test
  public void asTelasNaoTemTextoFixo() throws IOException {
    try (var arquivos = Files.walk(telas())) {
      for (var arquivo : arquivos.filter(Files::isRegularFile).collect(Collectors.toList())) {
        var codigo = COMENTARIO.matcher(Files.readString(arquivo)).replaceAll("");
        var literais = LITERAL.matcher(codigo.replaceAll("label = \"[^\"]*\"", ""));
        while (literais.find())
          assertFalse(
              arquivo.getFileName() + ": " + literais.group(),
              FALA.matcher(literais.group(1)).find());
      }
    }
  }

  private static Path telas() {
    var pasta = Path.of("src/main/java/com/fksoftwares/focaai/adapter/in");
    return Files.exists(pasta) ? pasta : Path.of("app").resolve(pasta);
  }

  @Test
  public void cadaSituacaoTemAQuantidadeCertaDeDicas() {
    for (var situacao : Situacao.values())
      assertEquals(
          BibliotecaDeDicas.sobre(situacao).size(),
          Leitura.recurso("dicas_" + situacao.name().toLowerCase(Locale.ROOT)).size());
  }

  @Test
  public void cadaCaminhoTemTodasAsPerguntas() {
    for (var caminho : Caminho.values())
      assertEquals(
          caminho.perguntas(),
          Leitura.recurso("caminho_" + caminho.name().toLowerCase(Locale.ROOT) + "_perguntas")
              .size());
  }
}
