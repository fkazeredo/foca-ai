package com.fksoftwares.focaai.adapter.shared;

import android.content.Context;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.domain.item.Vocabulario;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.text.NumberFormat;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Currency;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Transforma o que o núcleo diz em texto no idioma dos recursos. Traduzir o aplicativo é criar
 * outra pasta de recursos: nenhuma classe muda.
 */
public final class Textos {
  private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

  private Textos() {}

  public static String ler(Context contexto, Texto texto) {
    if (texto.livre().isPresent()) return texto.livre().get();
    var partes =
        texto.partes().stream().map(parte -> escrever(contexto, parte)).collect(Collectors.toList());
    return texto
        .frase()
        .map(frase -> contexto.getString(recurso(contexto, frase), partes.toArray()))
        .orElseGet(() -> String.join(" ", partes));
  }

  private static int recurso(Context contexto, Frase frase) {
    return recurso(contexto, "frase_", frase);
  }

  /** O nome liga a chave ao recurso. Um teste garante que nenhuma fica sem o seu. */
  @SuppressWarnings("DiscouragedApi")
  private static int recurso(Context contexto, String prefixo, Enum<?> chave) {
    return contexto
        .getResources()
        .getIdentifier(
            prefixo + chave.name().toLowerCase(Locale.ROOT), "string", contexto.getPackageName());
  }

  /** O que o app reconhece quando a pessoa escreve neste idioma. */
  public static Vocabulario vocabulario(Context contexto) {
    return Vocabulario.de(
        palavras -> contexto.getString(recurso(contexto, "palavras_", palavras)));
  }

  private static String escrever(Context contexto, Object parte) {
    if (parte instanceof Texto) return ler(contexto, (Texto) parte);
    if (parte instanceof LocalTime) return ((LocalTime) parte).format(HORA);
    if (parte instanceof Dinheiro) return dinheiro(contexto, (Dinheiro) parte);
    if (parte instanceof DayOfWeek)
      return ((DayOfWeek) parte).getDisplayName(TextStyle.SHORT, idioma(contexto));
    if (parte instanceof Month)
      return ((Month) parte).getDisplayName(TextStyle.SHORT, idioma(contexto));
    if (parte instanceof LocalDate) return ((LocalDate) parte).format(data(contexto));
    return parte.toString();
  }

  private static DateTimeFormatter data(Context contexto) {
    return DateTimeFormatter.ofPattern(
        contexto.getString(R.string.formato_data), idioma(contexto));
  }

  public static Locale idioma(Context contexto) {
    return Locale.forLanguageTag(contexto.getString(R.string.idioma));
  }

  /** Sempre com os centavos: o número não muda de forma enquanto a pessoa digita. */
  public static String dinheiro(Context contexto, Dinheiro valor) {
    var formato = NumberFormat.getCurrencyInstance(idioma(contexto));
    formato.setCurrency(Currency.getInstance(contexto.getString(R.string.moeda)));
    return formato.format(valor.emCentavos() / 100.0);
  }
}
