package com.fksoftwares.focaai.domain.shared;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import java.text.Normalizer;
import java.util.Locale;

public final class Titulo {
  public static final int LIMITE = 160;
  private final String texto;

  public Titulo(String texto) {
    this.texto = texto.trim();
    exigir(!this.texto.isEmpty(), Frase.ERRO_SEM_TITULO);
    exigir(this.texto.length() <= LIMITE, Frase.ERRO_TITULO_LONGO, LIMITE);
  }

  public String texto() {
    return texto;
  }

  /** A mesma coisa, mesmo com outra maiúscula ou um espaço a mais. */
  public boolean parecidoCom(Titulo outro) {
    return semEnfeites().equalsIgnoreCase(outro.semEnfeites());
  }

  /** "voo" acha "Vôo para Recife". */
  public boolean tem(String pedaco) {
    return semAcentos(texto).contains(semAcentos(pedaco.trim()));
  }

  private static String semAcentos(String texto) {
    return Normalizer.normalize(texto, Normalizer.Form.NFD)
        .replaceAll("\\p{M}", "")
        .toLowerCase(Locale.ROOT);
  }

  private String semEnfeites() {
    return texto.replaceAll("\\s+", " ");
  }

  @Override
  public boolean equals(Object outro) {
    return outro instanceof Titulo && ((Titulo) outro).texto.equals(texto);
  }

  @Override
  public int hashCode() {
    return texto.hashCode();
  }
}
