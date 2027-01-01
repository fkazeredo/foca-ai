package com.fksoftwares.focaai.domain.estoque;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.item.Porcao;
import com.fksoftwares.focaai.domain.shared.Frase;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;

/**
 * Quantos a pessoa tem de um remédio de um tamanho. Não há cadastro: nasce do nome do item, e itens
 * de mesmo nome usam o mesmo estoque.
 */
public final class Estoque {
  private final String nome;
  private final BigDecimal miligramas;
  private final int saldo;
  private final LocalDate contadoEm;

  /**
   * @param saldo negativo quando a pessoa confirmou mais do que tinha contado, para desfazer voltar
   *     ao ponto certo
   * @param contadoEm o que aconteceu antes deste dia já está dentro da contagem
   */
  public Estoque(String nome, BigDecimal miligramas, int saldo, LocalDate contadoEm) {
    this.nome = nome.trim();
    this.miligramas = miligramas.signum() == 0 ? BigDecimal.ZERO : miligramas.stripTrailingZeros();
    this.saldo = saldo;
    this.contadoEm = Objects.requireNonNull(contadoEm);
  }

  public static Estoque contado(String nome, BigDecimal miligramas, int quantos, LocalDate hoje) {
    exigir(quantos >= 0, Frase.ERRO_QUANTIDADE);
    return new Estoque(nome, miligramas, quantos, hoje);
  }

  /** Dois itens com a mesma chave tiram do mesmo lugar. Maiúsculas e espaços não importam. */
  public static String chave(String nome, BigDecimal miligramas) {
    var igual = nomeIgual(nome);
    var tamanho = miligramas.signum() == 0 ? BigDecimal.ZERO : miligramas.stripTrailingZeros();
    return igual + "|" + tamanho.toPlainString();
  }

  public static String nomeIgual(String nome) {
    return nome.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
  }

  /** Um dia anterior à contagem já estava nela: confirmar depois não desconta de novo. */
  public Estoque tomar(Porcao porcao, LocalDate dia) {
    return dia.isBefore(contadoEm) ? this : com(saldo - porcao.unidades());
  }

  public Estoque devolver(Porcao porcao, LocalDate dia) {
    return dia.isBefore(contadoEm) ? this : com(saldo + porcao.unidades());
  }

  public Estoque comprar(int quantos) {
    exigir(quantos >= 0, Frase.ERRO_QUANTIDADE);
    return com(resta() + quantos);
  }

  public Estoque chamado(String novo) {
    return new Estoque(novo, miligramas, saldo, contadoEm);
  }

  private Estoque com(int novo) {
    return new Estoque(nome, miligramas, novo, contadoEm);
  }

  public String chave() {
    return chave(nome, miligramas);
  }

  public String nome() {
    return nome;
  }

  public BigDecimal miligramas() {
    return miligramas;
  }

  public int resta() {
    return Math.max(0, saldo);
  }

  public int saldo() {
    return saldo;
  }

  public LocalDate contadoEm() {
    return contadoEm;
  }
}
