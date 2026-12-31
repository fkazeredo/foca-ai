package com.fksoftwares.focaai.domain.item;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Sugere tipo, dia e hora a partir do que foi escrito, por palavras conhecidas. */
public final class InterpretacaoService {
  private static final int IGNORAR = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
  private static final Pattern LISTA = Pattern.compile("^([^:\\d]{2,30}):\\s*(\\S.*)$");
  private static final Pattern HORA =
      Pattern.compile("\\s*(?:às|as|à)?\\s*\\b(\\d{1,2})(?:h(\\d{2})?|:(\\d{2}))(?!\\d)", IGNORAR);
  private static final Pattern DIA =
      Pattern.compile(
          "\\s*(?:na |no )?(?<!\\p{L})"
              + "(hoje|amanhã|segunda|terça|quarta|quinta|sexta|sábado|domingo)"
              + "(?:-feira)?(?!\\p{L})",
          IGNORAR);
  private static final Map<TipoDeItem, Pattern> PISTAS = pistas();

  private static Map<TipoDeItem, Pattern> pistas() {
    var pistas = new LinkedHashMap<TipoDeItem, Pattern>();
    pistas.put(TipoDeItem.CONTA, comeca("pagar|boleto|fatura|aluguel|conta d[aeo]|mensalidade"));
    pistas.put(TipoDeItem.REMEDIO, comeca("remédio|vitamina|comprimido|tomar (?:o |a )?(?:remédio|vitamina|comprimido)"));
    pistas.put(TipoDeItem.LISTA, comeca("lista|mercado|mala"));
    pistas.put(TipoDeItem.DESEJO, comeca("quero (?:um|uma|comprar)|queria"));
    pistas.put(
        TipoDeItem.COMPROMISSO,
        contem("dentista|médic[oa]|consulta|exame|reunião|ensaio|show|aula|encontro|entrevista|voo"));
    pistas.put(
        TipoDeItem.LEMBRETE,
        comeca(
            "ligar|telefonar|mandar|responder|avisar|comprar|levar|buscar|pegar|beber|lembrar|devolver"));
    return pistas;
  }

  private static Pattern comeca(String palavras) {
    return Pattern.compile("^(?:" + palavras + ")(?!\\p{L})", IGNORAR);
  }

  private static Pattern contem(String palavras) {
    return Pattern.compile("(?<!\\p{L})(?:" + palavras + ")(?!\\p{L})", IGNORAR);
  }

  public Interpretacao entender(String texto, LocalDate hoje) {
    var limpo = texto.trim();
    var lista = LISTA.matcher(limpo);
    if (lista.matches())
      return new Interpretacao(
          TipoDeItem.LISTA, maiuscula(lista.group(1)), null, null, separar(lista.group(2)));
    var hora = hora(limpo);
    var data = data(limpo, hoje);
    return new Interpretacao(tipo(limpo), titulo(limpo, hora, data), data, hora, List.of());
  }

  private TipoDeItem tipo(String texto) {
    return PISTAS.entrySet().stream()
        .filter(pista -> pista.getValue().matcher(texto).find())
        .map(Map.Entry::getKey)
        .findFirst()
        .orElse(TipoDeItem.TAREFA);
  }

  private List<String> separar(String itens) {
    return Arrays.stream(itens.split(",|;| e "))
        .map(String::trim)
        .filter(item -> !item.isEmpty())
        .map(this::maiuscula)
        .collect(Collectors.toList());
  }

  private LocalTime hora(String texto) {
    var achada = HORA.matcher(texto);
    if (!achada.find()) return null;
    int horas = Integer.parseInt(achada.group(1));
    var minutos = achada.group(2) == null ? achada.group(3) : achada.group(2);
    int minuto = minutos == null ? 0 : Integer.parseInt(minutos);
    return horas > 23 || minuto > 59 ? null : LocalTime.of(horas, minuto);
  }

  private LocalDate data(String texto, LocalDate hoje) {
    var achado = DIA.matcher(texto);
    if (!achado.find()) return null;
    switch (achado.group(1).toLowerCase()) {
      case "hoje":
        return hoje;
      case "amanhã":
        return hoje.plusDays(1);
      case "segunda":
        return proximo(hoje, DayOfWeek.MONDAY);
      case "terça":
        return proximo(hoje, DayOfWeek.TUESDAY);
      case "quarta":
        return proximo(hoje, DayOfWeek.WEDNESDAY);
      case "quinta":
        return proximo(hoje, DayOfWeek.THURSDAY);
      case "sexta":
        return proximo(hoje, DayOfWeek.FRIDAY);
      case "sábado":
        return proximo(hoje, DayOfWeek.SATURDAY);
      default:
        return proximo(hoje, DayOfWeek.SUNDAY);
    }
  }

  private LocalDate proximo(LocalDate hoje, DayOfWeek dia) {
    return hoje.with(TemporalAdjusters.next(dia));
  }

  /** Tira do título o que já virou dia e hora, sem deixar o título vazio. */
  private String titulo(String texto, LocalTime hora, LocalDate data) {
    var resto = texto;
    if (hora != null) resto = HORA.matcher(resto).replaceFirst("");
    if (data != null) resto = DIA.matcher(resto).replaceFirst("");
    resto = resto.trim();
    return maiuscula(resto.isEmpty() ? texto : resto);
  }

  private String maiuscula(String texto) {
    return texto.isEmpty() ? texto : texto.substring(0, 1).toUpperCase() + texto.substring(1);
  }
}
