package com.fksoftwares.focaai;

import com.fksoftwares.focaai.domain.item.Palavras;
import com.fksoftwares.focaai.domain.item.Vocabulario;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;

/** Lê os mesmos recursos que o aplicativo usa, para os testes verem o texto final. */
public final class Leitura {
  private static final Map<String, List<String>> RECURSOS = carregar();

  private Leitura() {}

  private static Map<String, List<String>> carregar() {
    var recursos = new HashMap<String, List<String>>();
    var pasta = new File("src/main/res/values");
    if (!pasta.exists()) pasta = new File("app/src/main/res/values");
    try {
      for (var arquivo : pasta.listFiles((dir, nome) -> nome.endsWith(".xml"))) {
        var raiz =
            DocumentBuilderFactory.newInstance()
                .newDocumentBuilder()
                .parse(arquivo)
                .getDocumentElement();
        var filhos = raiz.getChildNodes();
        for (int i = 0; i < filhos.getLength(); i++)
          if (filhos.item(i) instanceof Element)
            recursos.put(
                ((Element) filhos.item(i)).getAttribute("name"), textos((Element) filhos.item(i)));
      }
    } catch (Exception erro) {
      throw new IllegalStateException(erro);
    }
    return recursos;
  }

  private static List<String> textos(Element elemento) {
    var itens = elemento.getElementsByTagName("item");
    if (itens.getLength() == 0) return List.of(limpo(elemento.getTextContent()));
    var textos = new ArrayList<String>();
    for (int i = 0; i < itens.getLength(); i++) textos.add(limpo(itens.item(i).getTextContent()));
    return textos;
  }

  private static String limpo(String texto) {
    return semAspas(texto).replace("\\'", "'").replace("\\\"", "\"").replace("\\n", "\n");
  }

  /** No Android, as aspas em volta guardam os espaços das pontas. */
  private static String semAspas(String texto) {
    boolean entreAspas =
        texto.length() > 1 && texto.startsWith("\"") && texto.endsWith("\"");
    return entreAspas ? texto.substring(1, texto.length() - 1) : texto;
  }

  public static Vocabulario vocabulario() {
    return Vocabulario.de(Leitura::de);
  }

  private static String de(Palavras palavras) {
    return texto("palavras_", palavras);
  }

  private static String texto(String prefixo, Enum<?> chave) {
    return recurso(prefixo + chave.name().toLowerCase(Locale.ROOT)).stream()
        .findFirst()
        .orElseThrow(() -> new AssertionError("Sem texto para " + chave));
  }

  public static List<String> recurso(String nome) {
    return RECURSOS.getOrDefault(nome, List.of());
  }

  public static String de(Frase frase) {
    return texto("frase_", frase);
  }

  public static String ler(Texto texto) {
    if (texto.livre().isPresent()) return texto.livre().get();
    var partes =
        texto.partes().stream()
            .map(parte -> parte instanceof Texto ? ler((Texto) parte) : parte.toString())
            .collect(Collectors.toList());
    return texto.frase().isPresent()
        ? String.format(de(texto.frase().get()), partes.toArray())
        : String.join(" ", partes);
  }
}
