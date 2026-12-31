package com.fksoftwares.focaai.adapter.in.ui.manual;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * O manual do projeto, lido do mesmo arquivo que fica em docs. Entende só o Markdown que ele usa:
 * títulos, parágrafos, listas de um nível, tabelas e negrito.
 */
public final class Manual {
  private static final Pattern CAPITULO = Pattern.compile("^## ", Pattern.MULTILINE);
  private static final Pattern NUMERO = Pattern.compile("^\\d+\\. ");

  private final List<Bloco> abertura;
  private final List<Capitulo> capitulos;

  private Manual(List<Bloco> abertura, List<Capitulo> capitulos) {
    this.abertura = abertura;
    this.capitulos = capitulos;
  }

  public static Manual ler(String markdown) {
    var partes = CAPITULO.split(markdown.replace("\r\n", "\n"));
    var capitulos = new ArrayList<Capitulo>();
    for (int i = 1; i < partes.length; i++) {
      var titulo = partes[i].lines().findFirst().orElseThrow();
      capitulos.add(new Capitulo(titulo, blocos(partes[i].substring(titulo.length()))));
    }
    return new Manual(blocos(partes[0].replaceFirst("^# .*", "")), List.copyOf(capitulos));
  }

  /** O que vem antes do primeiro capítulo. */
  public List<Bloco> abertura() {
    return abertura;
  }

  public List<Capitulo> capitulos() {
    return capitulos;
  }

  private static List<Bloco> blocos(String texto) {
    var blocos = new ArrayList<Bloco>();
    for (var trecho : texto.split("\n\\s*\n"))
      if (!trecho.isBlank()) blocos.add(bloco(trecho.strip().lines().collect(Collectors.toList())));
    return blocos;
  }

  private static Bloco bloco(List<String> linhas) {
    var primeira = linhas.get(0);
    if (primeira.startsWith("### ")) return simples(Bloco.Tipo.SUBTITULO, linhas, "^### ");
    if (primeira.startsWith("- ")) return simples(Bloco.Tipo.MARCADORES, linhas, "^- ");
    if (NUMERO.matcher(primeira).find())
      return simples(Bloco.Tipo.NUMEROS, linhas, NUMERO.pattern());
    if (primeira.startsWith("|")) return tabela(linhas);
    return new Bloco(Bloco.Tipo.PARAGRAFO, List.of(List.of(String.join(" ", linhas))));
  }

  private static Bloco simples(Bloco.Tipo tipo, List<String> linhas, String marca) {
    return new Bloco(
        tipo,
        linhas.stream()
            .map(linha -> List.of(linha.replaceFirst(marca, "")))
            .collect(Collectors.toList()));
  }

  private static Bloco tabela(List<String> linhas) {
    var lidas = new ArrayList<List<String>>();
    for (int i = 0; i < linhas.size(); i++) if (i != 1) lidas.add(celulas(linhas.get(i)));
    return new Bloco(Bloco.Tipo.TABELA, lidas);
  }

  private static List<String> celulas(String linha) {
    var miolo = linha.strip().replaceAll("^\\||\\|$", "");
    var celulas = new ArrayList<String>();
    for (var celula : miolo.split("\\|")) celulas.add(celula.strip());
    return List.copyOf(celulas);
  }
}
