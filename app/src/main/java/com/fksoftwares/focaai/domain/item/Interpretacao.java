package com.fksoftwares.focaai.domain.item;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/** O que deu para entender do texto. É uma sugestão: a pessoa muda com um toque. */
public final class Interpretacao {
  private final TipoDeItem tipo;
  private final String titulo;
  private final LocalDate data;
  private final LocalTime hora;
  private final List<String> itens;

  Interpretacao(
      TipoDeItem tipo, String titulo, LocalDate data, LocalTime hora, List<String> itens) {
    this.tipo = tipo;
    this.titulo = titulo;
    this.data = data;
    this.hora = hora;
    this.itens = List.copyOf(itens);
  }

  public TipoDeItem tipo() {
    return tipo;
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

  public List<String> itens() {
    return itens;
  }
}
