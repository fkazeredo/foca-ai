package com.fksoftwares.focaai;

import static org.junit.Assert.assertFalse;

import com.fksoftwares.focaai.domain.item.Palavras;
import com.fksoftwares.focaai.domain.shared.Frase;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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

  /** Um número seguido de "h", "m" ou "min", ou duas datas ligadas por "a". */
  private static final Pattern UNIDADE =
      Pattern.compile("(?:\\}|%\\d*d|\\d) ?(?:h|m|min)\\b|\\} \\p{L}+ \\$|^ min");

  /** O resultado de um {@code when} ou uma palavra passada a um componente. */
  private static final Pattern SOLTA =
      Pattern.compile("-> \"\\p{Ll}+\"|\"\\p{L}[^\"]*\", Modifier");

  @Test
  public void todaFraseTemTexto() {
    for (var frase : Frase.values()) assertFalse(frase.name(), Leitura.de(frase).isBlank());
  }

  @Test
  public void todoGrupoDePalavrasTemAsSuas() {
    for (var grupo : Palavras.values())
      assertFalse(
          grupo.name(),
          Leitura.recurso("palavras_" + grupo.name().toLowerCase(Locale.ROOT)).isEmpty());
  }

  /** Texto escrito direto no código não teria tradução. */
  @Test
  public void oCodigoNaoTemTextoFixo() throws IOException {
    for (var pasta : List.of("adapter/in", "application", "configuration", "domain"))
      try (var arquivos = Files.walk(raiz().resolve(pasta))) {
        for (var arquivo : arquivos.filter(Files::isRegularFile).collect(Collectors.toList()))
          conferir(arquivo);
      }
  }

  private void conferir(Path arquivo) throws IOException {
    var codigo = COMENTARIO.matcher(Files.readString(arquivo)).replaceAll("");
    var literais = LITERAL.matcher(codigo.replaceAll("label = \"[^\"]*\"", ""));
    while (literais.find()) {
      var texto = literais.group(1);
      var onde = arquivo.getFileName() + ": " + texto;
      assertFalse(onde, FALA.matcher(texto).find());
      assertFalse(onde, UNIDADE.matcher(texto).find());
    }
    assertFalse(arquivo.getFileName() + ": palavra solta", SOLTA.matcher(codigo).find());
  }

  private static Path raiz() {
    var pasta = Path.of("src/main/java/com/fksoftwares/focaai");
    return Files.exists(pasta) ? pasta : Path.of("app").resolve(pasta);
  }
}
