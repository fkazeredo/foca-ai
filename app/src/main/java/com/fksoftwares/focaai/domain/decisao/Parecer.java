package com.fksoftwares.focaai.domain.decisao;

import com.fksoftwares.focaai.domain.shared.Texto;
import java.util.List;
import java.util.Optional;

/** O que os fatos dizem. Fala da decisão, nunca da pessoa. */
public final class Parecer {
  private final Veredito veredito;
  private final Texto titulo;
  private final List<Texto> contra;
  private final List<Texto> aFavor;
  private final Texto conclusao;
  private final Texto regra;
  private final Texto historico;
  private final int minutosDeEspera;
  private final int minimoDeEspera;

  Parecer(
      Veredito veredito,
      Texto titulo,
      List<Texto> contra,
      List<Texto> aFavor,
      Texto conclusao,
      Texto regra,
      Texto historico,
      int minutosDeEspera,
      int minimoDeEspera) {
    this.veredito = veredito;
    this.titulo = titulo;
    this.contra = List.copyOf(contra);
    this.aFavor = List.copyOf(aFavor);
    this.conclusao = conclusao;
    this.regra = regra;
    this.historico = historico;
    this.minutosDeEspera = minutosDeEspera;
    this.minimoDeEspera = minimoDeEspera;
  }

  public Veredito veredito() {
    return veredito;
  }

  public Texto titulo() {
    return titulo;
  }

  /** O que pesa contra, do mais grave ao mais leve. */
  public List<Texto> contra() {
    return contra;
  }

  public List<Texto> aFavor() {
    return aFavor;
  }

  public Optional<Texto> conclusao() {
    return Optional.ofNullable(conclusao);
  }

  /** A regra que ainda não foi cumprida. */
  public Optional<Texto> regra() {
    return Optional.ofNullable(regra);
  }

  public Optional<Texto> historico() {
    return Optional.ofNullable(historico);
  }

  /** Quanto vale a pena esperar neste caso. */
  public int minutosDeEspera() {
    return minutosDeEspera;
  }

  /** Uma compra não espera menos que isto. Nas outras decisões, é zero. */
  public int minimoDeEspera() {
    return minimoDeEspera;
  }
}
