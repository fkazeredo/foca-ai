package com.fksoftwares.focaai.domain.item;

import com.fksoftwares.focaai.domain.shared.Frase;
import java.time.DayOfWeek;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

/** As palavras que o app reconhece no idioma da pessoa, prontas para procurar em um texto. */
public final class Vocabulario {
  private static final int IGNORAR = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;

  /** Quando duas pistas servem, vale a que vem antes. */
  private static final List<TipoDeItem> ORDEM_DOS_TIPOS =
      List.of(
          TipoDeItem.IDEIA,
          TipoDeItem.DATA_ESPECIAL,
          TipoDeItem.ESPERANDO,
          TipoDeItem.CONTA,
          TipoDeItem.REMEDIO,
          TipoDeItem.PET,
          TipoDeItem.HIGIENE,
          TipoDeItem.CUIDADO,
          TipoDeItem.ACORDAR,
          TipoDeItem.SONO,
          TipoDeItem.LAZER,
          TipoDeItem.LISTA,
          TipoDeItem.COMPROMISSO,
          TipoDeItem.REFEICAO,
          TipoDeItem.MARCO,
          TipoDeItem.LEMBRETE,
          TipoDeItem.ACADEMIA,
          TipoDeItem.ESTUDO,
          TipoDeItem.CASA,
          TipoDeItem.HABITO);

  /** Estes aparecem em qualquer lugar da frase. Os outros, só no começo. */
  private static final Set<TipoDeItem> NO_MEIO_DA_FRASE =
      Set.of(TipoDeItem.DATA_ESPECIAL, TipoDeItem.COMPROMISSO);

  /** Comprar isto é repor o que acaba: não há o que perguntar. */
  private static final Set<TipoDeItem> SEMPRE_SE_REPOE =
      Set.of(TipoDeItem.REMEDIO, TipoDeItem.CUIDADO, TipoDeItem.PET);

  private static final List<Palavras> DIAS =
      List.of(
          Palavras.SEGUNDA,
          Palavras.TERCA,
          Palavras.QUARTA,
          Palavras.QUINTA,
          Palavras.SEXTA,
          Palavras.SABADO,
          Palavras.DOMINGO);

  private static final Map<Palavras, List<Frase>> PASSOS = new EnumMap<>(Palavras.class);

  static {
    PASSOS.put(
        Palavras.PASSO_DE_LIGAR, List.of(Frase.PASSO_ABRIR_CONTATO, Frase.PASSO_O_QUE_DIZER));
    PASSOS.put(
        Palavras.PASSO_DE_ENVIAR,
        List.of(
            Frase.PASSO_ABRIR_CONVERSA, Frase.PASSO_PRIMEIRA_FRASE, Frase.PASSO_JUNTAR_ANEXOS));
    PASSOS.put(
        Palavras.PASSO_DE_REVISAR, List.of(Frase.PASSO_PONTO_CERTO, Frase.PASSO_UMA_PAGINA));
    PASSOS.put(
        Palavras.PASSO_DE_ESCREVER, List.of(Frase.PASSO_ABRIR_ARQUIVO, Frase.PASSO_TOPICOS));
    PASSOS.put(
        Palavras.PASSO_DE_ESTUDAR, List.of(Frase.PASSO_ABRIR_MATERIAL, Frase.PASSO_UM_PARAGRAFO));
    PASSOS.put(
        Palavras.PASSO_DE_ARRUMAR, List.of(Frase.PASSO_UM_CANTO, Frase.PASSO_CINCO_COISAS));
    PASSOS.put(
        Palavras.PASSO_DE_PAGAR, List.of(Frase.PASSO_ABRIR_COBRANCA, Frase.PASSO_CONFERIR_VALOR));
    PASSOS.put(
        Palavras.PASSO_DE_PROGRAMAR,
        List.of(Frase.PASSO_ABRIR_PROJETO, Frase.PASSO_RODAR, Frase.PASSO_CASO_SIMPLES));
    PASSOS.put(Palavras.PASSO_DE_TREINAR, List.of(Frase.PASSO_ROUPA, Frase.PASSO_TENIS));
  }

  private final Map<TipoDeItem, Pattern> tipos;
  private final Pattern desejo;
  private final Pattern compra;
  private final Map<String, DayOfWeek> dias;
  private final String hoje;
  private final String amanha;
  private final Pattern dia;
  private final Pattern hora;
  private final Pattern duracao;
  private final Pattern periodo;
  private final Map<Pattern, Integer> duracoesComuns;
  private final Pattern separador;
  private final Pattern ligacao;
  private final Map<Pattern, List<Frase>> primeirosPassos;

  private Vocabulario(
      Map<TipoDeItem, Pattern> tipos,
      Pattern desejo,
      Pattern compra,
      Map<String, DayOfWeek> dias,
      String hoje,
      String amanha,
      Pattern dia,
      Pattern hora,
      Pattern duracao,
      Pattern periodo,
      Map<Pattern, Integer> duracoesComuns,
      Pattern separador,
      Pattern ligacao,
      Map<Pattern, List<Frase>> primeirosPassos) {
    this.tipos = tipos;
    this.desejo = desejo;
    this.compra = compra;
    this.dias = dias;
    this.hoje = hoje;
    this.amanha = amanha;
    this.dia = dia;
    this.hora = hora;
    this.duracao = duracao;
    this.periodo = periodo;
    this.duracoesComuns = duracoesComuns;
    this.separador = separador;
    this.ligacao = ligacao;
    this.primeirosPassos = primeirosPassos;
  }

  /** @param palavras o que cada grupo diz no idioma da pessoa */
  public static Vocabulario de(Function<Palavras, String> palavras) {
    var tipos = new LinkedHashMap<TipoDeItem, Pattern>();
    for (var tipo : ORDEM_DOS_TIPOS) {
      var doTipo = palavras.apply(Palavras.valueOf(tipo.name()));
      tipos.put(tipo, NO_MEIO_DA_FRASE.contains(tipo) ? contem(doTipo) : comeca(doTipo));
    }
    var dias = new LinkedHashMap<String, DayOfWeek>();
    for (var dia : DayOfWeek.values())
      dias.put(palavras.apply(DIAS.get(dia.ordinal())), dia);
    var hoje = palavras.apply(Palavras.HOJE);
    var amanha = palavras.apply(Palavras.AMANHA);
    return new Vocabulario(
        tipos,
        comeca(palavras.apply(Palavras.DESEJO)),
        comeca(palavras.apply(Palavras.COMPRAR)),
        dias,
        hoje,
        amanha,
        dia(palavras, hoje + "|" + amanha + "|" + String.join("|", dias.keySet())),
        hora(palavras),
        duracao(palavras),
        periodo(palavras),
        Map.of(
            comeca(palavras.apply(Palavras.COSTUMA_DURAR_1H)), 60,
            comeca(palavras.apply(Palavras.COSTUMA_DURAR_30_MIN)), 30),
        Pattern.compile(palavras.apply(Palavras.ENTRE_ITENS)),
        Pattern.compile(palavras.apply(Palavras.LIGAR_PARA) + " (\\p{Lu}\\p{L}+)"),
        primeirosPassos(palavras));
  }

  private static Pattern dia(Function<Palavras, String> palavras, String dias) {
    return Pattern.compile(
        "\\s*(?:"
            + palavras.apply(Palavras.ANTES_DO_DIA)
            + ")?(?<!\\p{L})("
            + dias
            + ")(?:"
            + palavras.apply(Palavras.DEPOIS_DO_DIA)
            + ")?(?!\\p{L})",
        IGNORAR);
  }

  private static Pattern hora(Function<Palavras, String> palavras) {
    return Pattern.compile(
        "\\s*(?:(?<!\\p{L})(?:"
            + palavras.apply(Palavras.ANTES_DA_HORA)
            + "))?\\s*\\b(\\d{1,2})(?:(?:"
            + palavras.apply(Palavras.HORAS)
            + ")(\\d{2})?|:(\\d{2}))(?!\\d)",
        IGNORAR);
  }

  /** "por 1h30", "durante 40 min". */
  private static Pattern duracao(Function<Palavras, String> palavras) {
    var horas = palavras.apply(Palavras.DURA_HORAS);
    var minutos = palavras.apply(Palavras.DURA_MINUTOS);
    return Pattern.compile(
        "\\s*(?<!\\p{L})(?:"
            + palavras.apply(Palavras.DURANTE)
            + ")\\s+(?:(\\d{1,2})\\s*(?:"
            + horas
            + ")(?:\\s*(\\d{2})(?:\\s*(?:"
            + minutos
            + "))?)?|(\\d{1,3})\\s*(?:"
            + minutos
            + "))(?![\\p{L}\\d])",
        IGNORAR);
  }

  /** "das 12h às 13h". A segunda hora precisa da unidade, para "de 2 a 3 caixas" não contar. */
  private static Pattern periodo(Function<Palavras, String> palavras) {
    var horas = palavras.apply(Palavras.HORAS);
    return Pattern.compile(
        "\\s*(?<!\\p{L})(?:"
            + palavras.apply(Palavras.DE_TAL_HORA)
            + ")\\s+(\\d{1,2})(?:(?:"
            + horas
            + ")(\\d{2})?|:(\\d{2}))?\\s*(?:"
            + palavras.apply(Palavras.ATE_TAL_HORA)
            + ")\\s*(\\d{1,2})(?:(?:"
            + horas
            + ")(\\d{2})?|:(\\d{2}))(?![\\p{L}\\d])",
        IGNORAR);
  }

  /** O gesto que abre cada tipo de trabalho, reconhecido pelo começo do título. */
  private static Map<Pattern, List<Frase>> primeirosPassos(Function<Palavras, String> palavras) {
    var passos = new LinkedHashMap<Pattern, List<Frase>>();
    PASSOS.forEach((grupo, frases) -> passos.put(comeca(palavras.apply(grupo)), frases));
    return passos;
  }

  private static Pattern comeca(String palavras) {
    return Pattern.compile("^(?:" + palavras + ")(?!\\p{L})", IGNORAR);
  }

  private static Pattern contem(String palavras) {
    return Pattern.compile("(?<!\\p{L})(?:" + palavras + ")(?!\\p{L})", IGNORAR);
  }

  Optional<TipoDeItem> tipo(String texto) {
    return tipos.entrySet().stream()
        .filter(pista -> pista.getValue().matcher(texto).find())
        .map(Map.Entry::getKey)
        .findFirst();
  }

  Compra compra(String texto) {
    if (desejo.matcher(texto).find()) return Compra.DESEJO;
    var comprar = compra.matcher(texto);
    if (!comprar.find()) return Compra.NAO;
    return tipo(texto.substring(comprar.end()).trim()).filter(SEMPRE_SE_REPOE::contains).isPresent()
        ? Compra.NAO
        : Compra.PERGUNTAR;
  }

  /** "Quero um fone novo" é sobre "fone novo". */
  String oQueComprar(String texto) {
    var resto = compra.matcher(desejo.matcher(texto).replaceFirst("").trim()).replaceFirst("").trim();
    return resto.isEmpty() ? texto : resto;
  }

  /** Vazio quando o título não diz que tipo de trabalho é. */
  List<Frase> primeirosPassos(String titulo) {
    return primeirosPassos.entrySet().stream()
        .filter(pista -> pista.getKey().matcher(titulo).find())
        .map(Map.Entry::getValue)
        .findFirst()
        .orElse(List.of());
  }

  /** Quem vai receber a ligação, quando o texto diz. */
  Optional<String> quemLigar(String texto) {
    var achado = ligacao.matcher(texto);
    return achado.find() ? Optional.of(achado.group(1)) : Optional.empty();
  }

  boolean hoje(String palavra) {
    return palavra.equals(hoje);
  }

  boolean amanha(String palavra) {
    return palavra.equals(amanha);
  }

  DayOfWeek diaDaSemana(String palavra) {
    return dias.get(palavra);
  }

  Pattern dia() {
    return dia;
  }

  Pattern hora() {
    return hora;
  }

  Pattern duracao() {
    return duracao;
  }

  Pattern periodo() {
    return periodo;
  }

  int duracaoComum(String texto) {
    return duracoesComuns.entrySet().stream()
        .filter(pista -> pista.getKey().matcher(texto).find())
        .mapToInt(Map.Entry::getValue)
        .findFirst()
        .orElse(0);
  }

  Pattern separador() {
    return separador;
  }
}
