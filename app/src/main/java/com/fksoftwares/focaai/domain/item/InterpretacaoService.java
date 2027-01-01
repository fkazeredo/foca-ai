package com.fksoftwares.focaai.domain.item;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Sugere tipo, dia e hora a partir do que foi escrito, por palavras conhecidas. */
public final class InterpretacaoService {
  private static final Pattern LISTA = Pattern.compile("^([^:\\d]{2,30}):\\s*(\\S.*)$");

  private static final int UM_DIA = 24 * 60;

  private final Vocabulario vocabulario;

  public InterpretacaoService(Vocabulario vocabulario) {
    this.vocabulario = vocabulario;
  }

  public Interpretacao entender(String texto, LocalDate hoje) {
    var limpo = texto.trim();
    var lista = LISTA.matcher(limpo);
    if (lista.matches())
      return new Interpretacao(
          TipoDeItem.LISTA,
          true,
          maiuscula(lista.group(1)),
          null,
          null,
          0,
          separar(lista.group(2)),
          Compra.NAO,
          "");
    var periodo = vocabulario.periodo().matcher(limpo);
    if (periodo.find()) {
      var de = hora(periodo.group(1), periodo.group(2), periodo.group(3));
      var ate = hora(periodo.group(4), periodo.group(5), periodo.group(6));
      if (de != null && ate != null && !de.equals(ate))
        return entender(periodo.replaceFirst(""), hoje, de, entre(de, ate));
    }
    var duracao = vocabulario.duracao().matcher(limpo);
    if (!duracao.find()) return entender(limpo, hoje, null, 0);
    return entender(duracao.replaceFirst(""), hoje, null, minutos(duracao));
  }

  private Interpretacao entender(String texto, LocalDate hoje, LocalTime comeca, int minutos) {
    var limpo = texto.trim();
    var hora = comeca == null ? hora(limpo) : comeca;
    var data = data(limpo, hoje);
    var tipo = vocabulario.tipo(limpo);
    var titulo = titulo(limpo, comeca == null ? hora : null, data);
    return new Interpretacao(
        tipo.orElse(TipoDeItem.TAREFA),
        tipo.isPresent(),
        titulo,
        data,
        hora,
        minutos == 0 ? vocabulario.duracaoComum(limpo) : minutos,
        List.of(),
        compra(limpo, tipo),
        maiuscula(vocabulario.oQueComprar(titulo)));
  }

  /** "Comprar ingresso do show" já tem um tipo mais certo do que a pergunta. */
  private Compra compra(String texto, Optional<TipoDeItem> tipo) {
    var compra = vocabulario.compra(texto);
    return compra == Compra.PERGUNTAR && !tipo.equals(Optional.of(TipoDeItem.LEMBRETE))
        ? Compra.NAO
        : compra;
  }

  private int minutos(Matcher duracao) {
    if (duracao.group(3) != null) return Integer.parseInt(duracao.group(3));
    int horas = Integer.parseInt(duracao.group(1));
    return horas * 60 + (duracao.group(2) == null ? 0 : Integer.parseInt(duracao.group(2)));
  }

  /** Um período que passa da meia-noite termina no dia seguinte. */
  private int entre(LocalTime de, LocalTime ate) {
    int minutos = (int) Duration.between(de, ate).toMinutes();
    return minutos < 0 ? minutos + UM_DIA : minutos;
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
    return hora(achada.group(1), achada.group(2), achada.group(3));
  }

  /** Os minutos vêm depois do "h" ou depois dos dois pontos. */
  private LocalTime hora(String hora, String depoisDoH, String depoisDosPontos) {
    int horas = Integer.parseInt(hora);
    var minutos = depoisDoH == null ? depoisDosPontos : depoisDoH;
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
