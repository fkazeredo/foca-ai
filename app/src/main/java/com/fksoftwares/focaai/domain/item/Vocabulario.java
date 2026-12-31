package com.fksoftwares.focaai.domain.item;

import com.fksoftwares.focaai.domain.shared.Frase;
import java.time.DayOfWeek;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/** As palavras que o app reconhece em um idioma. Cada idioma novo entra aqui com as suas. */
public final class Vocabulario {
  private static final int IGNORAR = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;

  private final Map<TipoDeItem, Pattern> tipos;
  private final Map<String, DayOfWeek> dias;
  private final String hoje;
  private final String amanha;
  private final Pattern dia;
  private final Pattern hora;
  private final Pattern separador;
  private final Pattern ligacao;
  private final Map<Pattern, List<Frase>> primeirosPassos;

  private Vocabulario(
      Map<TipoDeItem, Pattern> tipos,
      Map<String, DayOfWeek> dias,
      String hoje,
      String amanha,
      Pattern dia,
      Pattern hora,
      Pattern separador,
      Pattern ligacao,
      Map<Pattern, List<Frase>> primeirosPassos) {
    this.tipos = tipos;
    this.dias = dias;
    this.hoje = hoje;
    this.amanha = amanha;
    this.dia = dia;
    this.hora = hora;
    this.separador = separador;
    this.ligacao = ligacao;
    this.primeirosPassos = primeirosPassos;
  }

  /** Enquanto só existe um idioma, qualquer código cai no português. */
  public static Vocabulario de(String idioma) {
    return portugues();
  }

  public static Vocabulario portugues() {
    var tipos = new LinkedHashMap<TipoDeItem, Pattern>();
    tipos.put(TipoDeItem.IDEIA, comeca("ideia"));
    tipos.put(TipoDeItem.DATA_ESPECIAL, contem("aniversário|bodas"));
    tipos.put(TipoDeItem.ESPERANDO, comeca("esperando|aguardando|esperar resposta|cobrar"));
    tipos.put(
        TipoDeItem.CONTA, comeca("pagar|boleto|fatura|aluguel|conta d[aeo]|mensalidade"));
    tipos.put(
        TipoDeItem.REMEDIO,
        comeca(
            "remédio|vitamina|comprimido|tomar (?:o |a )?(?:remédio|vitamina|comprimido)"));
    tipos.put(
        TipoDeItem.CUIDADO,
        comeca("beber|água|tomar água|comer|lanche|lanchar|alongar|descansar|respirar"));
    tipos.put(TipoDeItem.ACORDAR, comeca("acordar|despertar|levantar da cama"));
    tipos.put(TipoDeItem.SONO, comeca("dormir|deitar|hora de dormir|ir para a cama"));
    tipos.put(
        TipoDeItem.LAZER,
        comeca("jogar|jogo|assistir|série|filme|parar de (?:jogar|assistir|ver)"));
    tipos.put(TipoDeItem.LISTA, comeca("lista|mercado|mala"));
    tipos.put(TipoDeItem.DESEJO, comeca("quero (?:um|uma|comprar)|queria"));
    tipos.put(
        TipoDeItem.COMPROMISSO,
        contem(
            "dentista|médic[oa]|consulta|exame|reunião|ensaio|show|aula|encontro|entrevista|voo"));
    tipos.put(
        TipoDeItem.MARCO,
        comeca("almoço|almoçar|jantar|começar o trabalho|fim do expediente"));
    tipos.put(
        TipoDeItem.LEMBRETE,
        comeca(
            "ligar|telefonar|mandar|responder|avisar|comprar|levar|buscar|pegar|lembrar|devolver"));
    tipos.put(
        TipoDeItem.HABITO, comeca("caminhar|correr|treinar|academia|ler|meditar|estudar|praticar"));
    var dias = new LinkedHashMap<String, DayOfWeek>();
    dias.put("segunda", DayOfWeek.MONDAY);
    dias.put("terça", DayOfWeek.TUESDAY);
    dias.put("quarta", DayOfWeek.WEDNESDAY);
    dias.put("quinta", DayOfWeek.THURSDAY);
    dias.put("sexta", DayOfWeek.FRIDAY);
    dias.put("sábado", DayOfWeek.SATURDAY);
    dias.put("domingo", DayOfWeek.SUNDAY);
    return new Vocabulario(
        tipos,
        dias,
        "hoje",
        "amanhã",
        Pattern.compile(
            "\\s*(?:na |no )?(?<!\\p{L})(hoje|amanhã|"
                + String.join("|", dias.keySet())
                + ")(?:-feira)?(?!\\p{L})",
            IGNORAR),
        Pattern.compile(
            "\\s*(?:às|as|à)?\\s*\\b(\\d{1,2})(?:h(\\d{2})?|:(\\d{2}))(?!\\d)", IGNORAR),
        Pattern.compile(",|;| e "),
        Pattern.compile("(?i:ligar|telefonar) (?:pr[oa]|para(?: [oa])?|ao|à) (\\p{Lu}\\p{L}+)"),
        primeirosPassos());
  }

  /** O gesto que abre cada tipo de trabalho, reconhecido pelo começo do título. */
  private static Map<Pattern, List<Frase>> primeirosPassos() {
    var passos = new LinkedHashMap<Pattern, List<Frase>>();
    passos.put(
        comeca("ligar|telefonar"),
        List.of(Frase.PASSO_ABRIR_CONTATO, Frase.PASSO_O_QUE_DIZER));
    passos.put(
        comeca("enviar|mandar|responder|avisar|e-mail|mensagem"),
        List.of(
            Frase.PASSO_ABRIR_CONVERSA, Frase.PASSO_PRIMEIRA_FRASE, Frase.PASSO_JUNTAR_ANEXOS));
    passos.put(
        comeca("revisar|conferir|corrigir|verificar"),
        List.of(Frase.PASSO_PONTO_CERTO, Frase.PASSO_UMA_PAGINA));
    passos.put(
        comeca("escrever|redigir|fazer (?:a|o) (?:relatório|texto|proposta)"),
        List.of(Frase.PASSO_ABRIR_ARQUIVO, Frase.PASSO_TOPICOS));
    passos.put(
        comeca("estudar|ler|aprender|pesquisar"),
        List.of(Frase.PASSO_ABRIR_MATERIAL, Frase.PASSO_UM_PARAGRAFO));
    passos.put(
        comeca("limpar|arrumar|organizar|lavar|guardar|faxina"),
        List.of(Frase.PASSO_UM_CANTO, Frase.PASSO_CINCO_COISAS));
    passos.put(
        comeca("pagar|comprar|boleto"),
        List.of(Frase.PASSO_ABRIR_COBRANCA, Frase.PASSO_CONFERIR_VALOR));
    passos.put(
        comeca("programar|implementar|desenvolver|testar|código"),
        List.of(Frase.PASSO_ABRIR_PROJETO, Frase.PASSO_RODAR, Frase.PASSO_CASO_SIMPLES));
    passos.put(
        comeca("treinar|correr|caminhar|academia"),
        List.of(Frase.PASSO_ROUPA, Frase.PASSO_TENIS));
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

  Pattern separador() {
    return separador;
  }
}
