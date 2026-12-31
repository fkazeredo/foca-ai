package com.fksoftwares.focaai.domain.shared;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Algo a dizer: uma frase com argumentos, o que a pessoa escreveu ou várias partes em sequência. */
public final class Texto {
  private final Frase frase;
  private final String livre;
  private final List<Object> partes;

  private Texto(Frase frase, String livre, List<Object> partes) {
    this.frase = frase;
    this.livre = livre;
    this.partes = partes;
  }

  public static Texto de(Frase frase, Object... argumentos) {
    return new Texto(Objects.requireNonNull(frase), null, List.of(argumentos));
  }

  /** O que a pessoa escreveu não se traduz. */
  public static Texto livre(String texto) {
    return new Texto(null, Objects.requireNonNull(texto), List.of());
  }

  public static Texto junto(List<Texto> partes) {
    return new Texto(null, null, List.copyOf(partes));
  }

  public Optional<Frase> frase() {
    return Optional.ofNullable(frase);
  }

  public Optional<String> livre() {
    return Optional.ofNullable(livre);
  }

  /** Os argumentos da frase ou as partes da sequência. */
  public List<Object> partes() {
    return partes;
  }

  @Override
  public boolean equals(Object outro) {
    return outro instanceof Texto && outro.toString().equals(toString());
  }

  @Override
  public int hashCode() {
    return toString().hashCode();
  }

  @Override
  public String toString() {
    if (livre != null) return livre;
    return partes.isEmpty() ? String.valueOf(frase) : (frase == null ? "" : frase) + "" + partes;
  }
}
