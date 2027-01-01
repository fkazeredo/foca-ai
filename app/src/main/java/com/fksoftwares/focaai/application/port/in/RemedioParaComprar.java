package com.fksoftwares.focaai.application.port.in;

/** Um remédio que a pessoa usa ou anotou para comprar. */
public final class RemedioParaComprar {
  private final String nome;
  private final boolean falta;

  public RemedioParaComprar(String nome, boolean falta) {
    this.nome = nome;
    this.falta = falta;
  }

  public String nome() {
    return nome;
  }

  public boolean falta() {
    return falta;
  }
}
