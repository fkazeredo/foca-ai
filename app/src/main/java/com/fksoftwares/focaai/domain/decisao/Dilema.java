package com.fksoftwares.focaai.domain.decisao;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.util.Objects;

/** Os fatos, antes de qualquer pergunta: o que é, quanto custa, o que a pessoa quer dizer. */
public final class Dilema {
  private final Caminho caminho;
  private final Titulo assunto;
  private final Dinheiro valor;
  private final String detalhe;

  public Dilema(Caminho caminho, Titulo assunto, Dinheiro valor, String detalhe) {
    exigir(!valor.negativo(), Frase.ERRO_VALOR_NEGATIVO);
    this.caminho = Objects.requireNonNull(caminho);
    this.assunto = Objects.requireNonNull(assunto);
    this.valor = caminho.envolveDinheiro() ? valor : Dinheiro.ZERO;
    this.detalhe = detalhe.trim();
  }

  public Caminho caminho() {
    return caminho;
  }

  public Titulo assunto() {
    return assunto;
  }

  /** Zero quando a pessoa não sabe ou quando não há dinheiro envolvido. */
  public Dinheiro valor() {
    return valor;
  }

  public String detalhe() {
    return detalhe;
  }

  boolean semPreco() {
    return caminho.envolveDinheiro() && !valor.positivo();
  }
}
