package com.fksoftwares.focaai.domain.shared;

/** Uma regra de negócio recusou a operação. A mensagem pode ser mostrada na tela. */
public final class RegraVioladaException extends RuntimeException {
  public RegraVioladaException(String mensagem) {
    super(mensagem);
  }

  public static void exigir(boolean condicao, String mensagem) {
    if (!condicao) throw new RegraVioladaException(mensagem);
  }
}
