package com.fksoftwares.focaai.domain;

public final class Reflexao {
  private final boolean compra;
  private final String respostas;
  private final long preco;

  public Reflexao(boolean compra, String respostas, long preco) {
    if (preco < 0 || !respostas.matches("[SN?]{0,4}")) throw new IllegalArgumentException();
    this.compra = compra;
    this.respostas = respostas;
    this.preco = preco;
  }

  public boolean compra() {
    return compra;
  }

  public String respostas() {
    return respostas;
  }

  public long preco() {
    return preco;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof Reflexao that
        && java.util.Objects.equals(compra, that.compra)
        && java.util.Objects.equals(respostas, that.respostas)
        && java.util.Objects.equals(preco, that.preco);
  }

  @Override
  public int hashCode() {
    return java.util.Objects.hash(compra, respostas, preco);
  }

  public boolean podeAguardar() {
    return compra && respostas.length() > 2 && respostas.charAt(2) == 'N';
  }

  public long saldoApos(Saida s) {
    return Math.subtractExact(s.livre(), preco);
  }
}
