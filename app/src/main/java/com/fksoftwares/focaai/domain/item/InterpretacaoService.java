package com.fksoftwares.focaai.domain.item;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Sugere tipo, dia e hora a partir do que foi escrito, por palavras conhecidas. */
public final class InterpretacaoService {
  private static final Pattern LISTA = Pattern.compile("^([^:\\d]{2,30}):\\s*(\\S.*)$");

  private final Vocabulario vocabulario;

  public InterpretacaoService(Vocabulario vocabulario) {
    this.vocabulario = vocabulario;
  }

  public Interpretacao entender(String texto, LocalDate hoje) {
    var limpo = texto.trim();
    var lista = LISTA.matcher(limpo);
    if (lista.matches())
      return new Interpretacao(
          TipoDeItem.LISTA, true, maiuscula(lista.group(1)), null, null, separar(lista.group(2)));
    var hora = hora(limpo);
    var data = data(limpo, hoje);
    var tipo = vocabulario.tipo(limpo);
    return new Interpretacao(
        tipo.orElse(TipoDeItem.TAREFA),
        tipo.isPresent(),
        titulo(limpo, hora, data),
        data,
        hora,
        List.of());
  }

  private List<String> separar(String itens) {
    return Arrays.stream(vocabulario.separador().split(itens))
        .map(String::trim)
        .filter(item -> !item.isEmpty())
        .map(this::maiuscula)
        .collect(Collectors.toList());
  }

  private LocalTime hora(String texto) {
    var achada = vocabulario.hora().matcher(texto);
    if (!achada.find()) return null;
    int horas = Integer.parseInt(achada.group(1));
    var minutos = achada.group(2) == null ? achada.group(3) : achada.group(2);
    int minuto = minutos == null ? 0 : Integer.parseInt(minutos);
    return horas > 23 || minuto > 59 ? null : LocalTime.of(horas, minuto);
  }

  private LocalDate data(String texto, LocalDate hoje) {
    var achado = vocabulario.dia().matcher(texto);
    if (!achado.find()) return null;
    var palavra = achado.group(1).toLowerCase();
    if (vocabulario.hoje(palavra)) return hoje;
    if (vocabulario.amanha(palavra)) return hoje.plusDays(1);
    return hoje.with(TemporalAdjusters.next(vocabulario.diaDaSemana(palavra)));
  }

  /** Tira do título o que já virou dia e hora, sem deixar o título vazio. */
  private String titulo(String texto, LocalTime hora, LocalDate data) {
    var resto = texto;
    if (hora != null) resto = vocabulario.hora().matcher(resto).replaceFirst("");
    if (data != null) resto = vocabulario.dia().matcher(resto).replaceFirst("");
    resto = resto.trim();
    return maiuscula(resto.isEmpty() ? texto : resto);
  }

  private String maiuscula(String texto) {
    return texto.isEmpty() ? texto : texto.substring(0, 1).toUpperCase() + texto.substring(1);
  }
}
