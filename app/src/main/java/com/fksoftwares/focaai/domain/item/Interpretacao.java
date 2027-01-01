package com.fksoftwares.focaai.domain.item;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/** O que deu para entender do texto. É uma sugestão: a pessoa muda com um toque. */
public final class Interpretacao {
  private final TipoDeItem tipo;
  private final boolean reconheceu;
  private final String titulo;
  private final LocalDate data;
  private final LocalTime hora;
  private final int minutos;
  private final List<String> itens;
  private final Compra compra;
  private final String produto;

  Interpretacao(
      TipoDeItem tipo,
      boolean reconheceu,
      String titulo,
      LocalDate data,
      LocalTime hora,
      int minutos,
      List<String> itens,
      Compra compra,
      String produto) {
    this.tipo = tipo;
    this.reconheceu = reconheceu;
    this.titulo = titulo;
    this.data = data;
    this.hora = hora;
    this.minutos = minutos;
    this.itens = List.copyOf(itens);
    this.compra = compra;
    this.produto = produto;
  }

  public TipoDeItem tipo() {
    return tipo;
  }

  /** Falso quando o tipo é só o mais comum, sem nenhuma palavra que o indique. */
  public boolean reconheceu() {
    return reconheceu;
  }

  public String titulo() {
    return titulo;
  }

  public Optional<LocalDate> data() {
    return Optional.ofNullable(data);
  }

  public Optional<LocalTime> hora() {
    return Optional.ofNullable(hora);
  }

  /** Quanto dura, pelo que foi escrito ou pelo que costuma durar. Zero quando não dá para saber. */
  public int minutos() {
    return minutos;
  }

  public List<String> itens() {
    return itens;
  }

  public Compra compra() {
    return compra;
  }

  /** O que a pessoa pensa em comprar, sem o "quero" e sem o "comprar". */
  public String produto() {
    return produto;
  }
}
