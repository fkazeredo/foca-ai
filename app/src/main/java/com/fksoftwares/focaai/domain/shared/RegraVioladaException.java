package com.fksoftwares.focaai.domain.shared;

/** Uma regra de negócio recusou a operação. O motivo pode ser mostrado na tela. */
public final class RegraVioladaException extends RuntimeException {
  private final transient Texto motivo;

  public RegraVioladaException(Frase frase, Object... argumentos) {
    super(frase.name());
    this.motivo = Texto.de(frase, argumentos);
  }

  public static void exigir(boolean condicao, Frase frase, Object... argumentos) {
    if (!condicao) throw new RegraVioladaException(frase, argumentos);
  }

  public Texto motivo() {
    return motivo;
  }
}
