package com.fksoftwares.focaai.domain.decisao;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.regra.Impulso;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDateTime;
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

  /** O nome do produto em um texto que veio de outro app, sem o endereço dele. */
  public static String assuntoDe(String compartilhado) {
    return compartilhado
        .lines()
        .map(linha -> linha.replaceAll("\\S+://\\S+", "").trim())
        .filter(linha -> !linha.isEmpty())
        .findFirst()
        .map(linha -> linha.substring(0, Math.min(linha.length(), Titulo.LIMITE)))
        .orElse("");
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

  public Impulso impulso(LocalDateTime quando) {
    return Impulso.de(caminho.momento(), quando).custando(valor);
  }

  boolean semPreco() {
    return caminho.envolveDinheiro() && !valor.positivo();
  }
}
