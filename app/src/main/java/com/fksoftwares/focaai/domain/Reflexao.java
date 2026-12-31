package com.fksoftwares.focaai.domain;

public record Reflexao(boolean compra, String respostas, long preco) {
  public Reflexao {
    if (preco < 0 || !respostas.matches("[SN?]{0,4}")) throw new IllegalArgumentException();
  }

  public boolean podeAguardar() {
    return compra && respostas.length() > 2 && respostas.charAt(2) == 'N';
  }

  public long saldoApos(Saida s) {
    return Math.subtractExact(s.livre(), preco);
  }
}
