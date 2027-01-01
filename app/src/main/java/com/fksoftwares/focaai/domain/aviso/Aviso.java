package com.fksoftwares.focaai.domain.aviso;

import com.fksoftwares.focaai.domain.item.Passo;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Algo que precisa chegar à pessoa em um horário. */
public final class Aviso {
  private final TipoDeAviso tipo;
  private final Id item;
  private final LocalDate dia;
  private final Passo passo;
  private final String titulo;
  private final LocalDateTime quando;
  private final Intensidade intensidade;

  /** Os de outros itens que chegam neste mesmo aviso. */
  private final List<Aviso> juntos;

  public Aviso(
      TipoDeAviso tipo,
      Id item,
      LocalDate dia,
      Passo passo,
      String titulo,
      LocalDateTime quando,
      Intensidade intensidade) {
    this(tipo, item, dia, passo, titulo, quando, intensidade, List.of());
  }

  private Aviso(
      TipoDeAviso tipo,
      Id item,
      LocalDate dia,
      Passo passo,
      String titulo,
      LocalDateTime quando,
      Intensidade intensidade,
      List<Aviso> juntos) {
    this.tipo = Objects.requireNonNull(tipo);
    this.item = item;
    this.dia = dia;
    this.passo = passo;
    this.titulo = titulo;
    this.quando = quando;
    this.intensidade = intensidade;
    this.juntos = List.copyOf(juntos);
  }

  /** Um aviso só para todos, com a força do mais forte. */
  public static Aviso juntar(List<Aviso> naMesmaHora) {
    var principal =
        naMesmaHora.stream().max(Comparator.comparing(Aviso::intensidade)).orElseThrow();
    return principal.com(
        naMesmaHora.stream().filter(aviso -> aviso != principal).collect(Collectors.toList()));
  }

  public Aviso com(List<Aviso> outros) {
    return new Aviso(tipo, item, dia, passo, titulo, quando, intensidade, outros);
  }

  /** Cada item com o seu, para responder um por vez. */
  public List<Aviso> separados() {
    return Stream.concat(Stream.of(com(List.of())), juntos.stream()).collect(Collectors.toList());
  }

  public List<Aviso> juntos() {
    return juntos;
  }

  public static Aviso geral(
      TipoDeAviso tipo, String titulo, LocalDateTime quando, Intensidade intensidade) {
    return new Aviso(tipo, null, null, null, titulo, quando, intensidade);
  }

  /** O mesmo assunto em outro ponto da conversa. */
  public Aviso em(Passo novo, LocalDateTime agora, Intensidade nova) {
    return new Aviso(tipo, item, dia, novo, titulo, agora, nova, juntos);
  }

  /** O que tocaria fica só na barra. Uma conversa já não faz barulho, e continua aparecendo. */
  public Aviso calado() {
    return intensidade == Intensidade.CONVERSA
        ? this
        : new Aviso(tipo, item, dia, passo, titulo, quando, Intensidade.DISCRETO, juntos);
  }

  /** Dois avisos com a mesma chave são o mesmo aviso. */
  public String chave() {
    var deste =
        tipo + "|" + (item == null ? "" : item + "|" + dia + "|" + passo) + "|" + quando;
    return juntos.stream().map(Aviso::chave).reduce(deste, (todas, uma) -> todas + "+" + uma);
  }

  public TipoDeAviso tipo() {
    return tipo;
  }

  public Optional<Id> item() {
    return Optional.ofNullable(item);
  }

  public Optional<LocalDate> dia() {
    return Optional.ofNullable(dia);
  }

  public Optional<Passo> passo() {
    return Optional.ofNullable(passo);
  }

  public String titulo() {
    return titulo;
  }

  public LocalDateTime quando() {
    return quando;
  }

  public Intensidade intensidade() {
    return intensidade;
  }
}
