package com.fksoftwares.focaai.domain.shared;

import java.util.Objects;
import java.util.UUID;

public final class Id {
  private final String valor;

  private Id(String valor) {
    this.valor = Objects.requireNonNull(valor);
  }

  public static Id novo() {
    return new Id(UUID.randomUUID().toString());
  }

  public static Id de(String valor) {
    RegraVioladaException.exigir(!valor.isBlank(), Frase.ERRO_IDENTIFICADOR);
    return new Id(valor);
  }

  public String valor() {
    return valor;
  }

  @Override
  public boolean equals(Object outro) {
    return outro instanceof Id && ((Id) outro).valor.equals(valor);
  }

  @Override
  public int hashCode() {
    return valor.hashCode();
  }

  @Override
  public String toString() {
    return valor;
  }
}
