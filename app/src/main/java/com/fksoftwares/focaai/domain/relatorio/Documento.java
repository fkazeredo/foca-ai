package com.fksoftwares.focaai.domain.relatorio;

import java.util.List;

/** O relatório já escrito no idioma da pessoa. A tela, o PDF e a prévia mostram este mesmo texto. */
public final class Documento {
  private final String titulo;
  private final String periodo;
  private final String rodape;
  private final List<Parte> partes;

  public Documento(String titulo, String periodo, String rodape, List<Parte> partes) {
    this.titulo = titulo;
    this.periodo = periodo;
    this.rodape = rodape;
    this.partes = List.copyOf(partes);
  }

  public String titulo() {
    return titulo;
  }

  public String periodo() {
    return periodo;
  }

  public String rodape() {
    return rodape;
  }

  public List<Parte> partes() {
    return partes;
  }

  /** Um assunto do relatório: uma explicação curta e, depois, números ou barras. */
  public static final class Parte {
    private final Secao secao;
    private final String titulo;
    private final String apoio;
    private final List<Linha> linhas;
    private final List<Barra> barras;

    /** @param apoio o que ajuda a ler, ou vazio */
    public Parte(
        Secao secao, String titulo, String apoio, List<Linha> linhas, List<Barra> barras) {
      this.secao = secao;
      this.titulo = titulo;
      this.apoio = apoio;
      this.linhas = List.copyOf(linhas);
      this.barras = List.copyOf(barras);
    }

    public Secao secao() {
      return secao;
    }

    public String titulo() {
      return titulo;
    }

    public String apoio() {
      return apoio;
    }

    public List<Linha> linhas() {
      return linhas;
    }

    public List<Barra> barras() {
      return barras;
    }
  }

  public static final class Linha {
    /** Sem proporção para desenhar. */
    public static final int SEM_BARRA = -1;

    private final String nome;
    private final String valor;
    private final String detalhe;
    private final int porcento;

    public Linha(String nome, String valor, String detalhe, int porcento) {
      this.nome = nome;
      this.valor = valor;
      this.detalhe = detalhe;
      this.porcento = porcento;
    }

    public static Linha simples(String nome, String valor) {
      return new Linha(nome, valor, "", SEM_BARRA);
    }

    public String nome() {
      return nome;
    }

    public String valor() {
      return valor;
    }

    public String detalhe() {
      return detalhe;
    }

    public int porcento() {
      return porcento;
    }
  }

  /** O planejado e o feito de um dia, de uma semana ou de um mês. */
  public static final class Barra {
    private final String rotulo;
    private final Contagem contagem;

    public Barra(String rotulo, Contagem contagem) {
      this.rotulo = rotulo;
      this.contagem = contagem;
    }

    public String rotulo() {
      return rotulo;
    }

    public Contagem contagem() {
      return contagem;
    }
  }
}
