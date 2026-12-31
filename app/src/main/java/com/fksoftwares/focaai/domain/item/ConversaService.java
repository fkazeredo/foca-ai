package com.fksoftwares.focaai.domain.item;

import static com.fksoftwares.focaai.domain.item.Resposta.leva;
import static com.fksoftwares.focaai.domain.item.Resposta.que;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Pattern;

/**
 * O que o app diz e oferece em cada passo. Os textos aparecem fora do aplicativo, onde outras
 * pessoas podem ler: falam do objetivo, nunca de dificuldade nem de saúde.
 */
public final class ConversaService {
  private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
  private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM");
  private static final LocalTime LIMITE_PARA_A_NOITE = LocalTime.of(18, 30);
  private static final Pattern PESSOA =
      Pattern.compile("(?i:ligar|telefonar) (?:pr[oa]|para(?: [oa])?|ao|à) (\\p{Lu}\\p{L}+)");

  public Conversa sobre(Item item, LocalDate dia, Passo passo, LocalDateTime agora) {
    switch (passo) {
      case QUANDO:
        return quando(item, agora);
      case O_QUE_PEGOU:
        return caminho(item);
      case AJUDA_GRANDE:
        return ajuda(
            "Só o primeiro pedaço",
            item.proximoPasso(dia).orElse("Escolha a menor parte. O resto espera."),
            que("Começar por ele", Acao.FOCO));
      case AJUDA_COMECO:
        return comeco(item);
      case AJUDA_ENERGIA:
        return ajuda(
            "Cinco minutos bastam",
            "Depois você decide se continua.",
            que("Só 5 minutos", Acao.FOCO));
      case AJUDA_DESVIO:
        return ajuda(
            "De volta ao objetivo",
            item.titulo() + ". Só isso, antes de abrir outra coisa.",
            que("Vou fazer agora", Acao.VOU_AGORA));
      case AJUDA_TEMPO:
        return ajuda(
            "Faça a versão curta",
            "O que cabe em dois minutos já conta.",
            que("Vou fazer agora", Acao.VOU_AGORA));
      case O_QUE_FALTA:
        return new Conversa(
            "O que falta para sair?",
            item.titulo(),
            List.of(
                leva("Achar uma coisa", Passo.SO_O_ESSENCIAL),
                leva("Terminar algo", Passo.DEIXAR_PISTA),
                leva("Não vou", Passo.REMARCAR)));
      case SO_O_ESSENCIAL:
        return saindo("Só o essencial", essencial(item));
      case DEIXAR_PISTA:
        return saindo("Pare onde está", "Anote em uma linha por onde continuar na volta.");
      case AVISAR_ATRASO:
        return new Conversa(
            "Avise quem está esperando",
            "“Estou a caminho. Chego uns 10 minutos depois.”",
            List.of(que("Avisei e saí", Acao.FEITO), leva("Ainda não saí", Passo.O_QUE_FALTA)));
      case REMARCAR:
        return new Conversa(
            "Quer remarcar?",
            item.titulo(),
            List.of(
                que("Me lembre amanhã", Acao.REMARCAR),
                que("Só cancelar", item.plano().repete() ? Acao.PULAR : Acao.SOLTAR)));
      case NAO_LEMBRO:
        return new Conversa(
            "Aqui ainda não está marcado",
            "Confira antes. Na dúvida, não repita: pergunte a quem orienta você.",
            List.of(
                que("Já estava feito", Acao.FEITO),
                que("Fiz agora", Acao.FEITO),
                que("Pular hoje", Acao.PULAR)));
      default:
        return chamada(item, dia, passo);
    }
  }

  private Conversa chamada(Item item, LocalDate dia, Passo passo) {
    switch (item.tipo()) {
      case TAREFA:
        return tarefa(item, dia, passo);
      case COMPROMISSO:
        return compromisso(item, dia, passo);
      case CONTA:
        return conta(item, dia, passo);
      case REMEDIO:
        return remedio(item, passo);
      case MARCO:
        return new Conversa(
            item.titulo(),
            passo == Passo.ABERTURA ? "Chegou a hora." : "Já aconteceu?",
            List.of(que("Feito", Acao.FEITO), que("Em 10 min", Acao.EM_10_MIN)));
      case DESEJO:
        return new Conversa(
            item.titulo(),
            "Ainda faz sentido para você?",
            List.of(
                que("Não quero mais", Acao.SOLTAR),
                que("Esperar mais", Acao.EM_3_DIAS),
                que("Decidi comprar", Acao.FEITO)));
      default:
        return lembrete(item, dia, passo);
    }
  }

  private Conversa tarefa(Item item, LocalDate dia, Passo passo) {
    var comecar = que("Começar", Acao.FOCO);
    var destravar = leva("Destravar", Passo.O_QUE_PEGOU);
    switch (passo) {
      case PERGUNTA:
      case NA_BARRA:
        return new Conversa(
            item.titulo(),
            passo == Passo.PERGUNTA ? "Já deu o primeiro passo?" : "Fica aqui até você responder.",
            List.of(comecar, que("Já fiz", Acao.FEITO), destravar));
      case INSISTENCIA:
        return aindaHoje(item, comecar, destravar);
      case ULTIMA_CHANCE:
        return aindaDaTempo(item, comecar);
      default:
        return new Conversa(
            item.titulo(), apoioDaTarefa(item, dia), List.of(comecar, destravar, agoraNao(item, dia)));
    }
  }

  private Conversa lembrete(Item item, LocalDate dia, Passo passo) {
    var vou = que("Vou fazer agora", Acao.VOU_AGORA);
    var destravar = leva("Destravar", Passo.O_QUE_PEGOU);
    switch (passo) {
      case PERGUNTA:
      case NA_BARRA:
        return new Conversa(
            item.titulo(),
            passo == Passo.PERGUNTA ? "Deu certo?" : "Fica aqui até você responder.",
            List.of(que("Já fiz", Acao.FEITO), leva("Ainda não", Passo.O_QUE_PEGOU)));
      case INSISTENCIA:
        return aindaHoje(item, vou, destravar);
      case ULTIMA_CHANCE:
        return aindaDaTempo(item, vou);
      default:
        return new Conversa(
            item.titulo(),
            "Este é um bom momento.",
            List.of(vou, que("Já fiz", Acao.FEITO), agoraNao(item, dia)));
    }
  }

  private Conversa aindaHoje(Item item, Resposta seguir, Resposta destravar) {
    var prazo = item.plano().detalhes().prazo();
    return new Conversa(
        "Ainda é objetivo de hoje?",
        item.titulo() + prazo.map(data -> ". O prazo é " + data.format(DATA) + ".").orElse(""),
        List.of(seguir, destravar, leva("Outra hora", Passo.QUANDO), que("Soltar", soltar(item))));
  }

  private Conversa aindaDaTempo(Item item, Resposta seguir) {
    return new Conversa(
        item.titulo(),
        "Ainda dá tempo hoje.",
        List.of(seguir, que("Já fiz", Acao.FEITO), que("Amanhã", Acao.AMANHA)));
  }

  /** Quem já adiou antes encontra ajuda no lugar de mais um adiamento. */
  private Resposta agoraNao(Item item, LocalDate dia) {
    return leva("Agora não", item.adiamentos(dia) > 0 ? Passo.O_QUE_PEGOU : Passo.QUANDO);
  }

  private Acao soltar(Item item) {
    return item.plano().repete() ? Acao.PULAR : Acao.SOLTAR;
  }

  private String apoioDaTarefa(Item item, LocalDate dia) {
    var passo = item.proximoPasso(dia);
    if (passo.isPresent()) return "Próximo passo: " + passo.get();
    int minutos = item.plano().detalhes().minutos();
    return minutos == 0 ? "Comece por uma parte pequena." : "Leva uns " + minutos + " minutos.";
  }

  private Conversa compromisso(Item item, LocalDate dia, Passo passo) {
    var hora = item.momento(dia).orElseThrow().format(HORA);
    switch (passo) {
      case PREPARAR:
        return new Conversa(
            item.titulo() + ", " + hora,
            "Hora de se arrumar."
                + item.saiEm(dia).map(sai -> " Saia às " + sai.format(HORA) + ".").orElse("")
                + levar(item),
            List.of(que("Já vou", Acao.NENHUMA), leva("Não vou", Passo.REMARCAR)));
      case SAIR:
      case PERGUNTA:
      case INSISTENCIA:
      case NA_BARRA:
        return new Conversa(
            passo == Passo.SAIR ? "Hora de sair" : "Já saiu?",
            item.titulo() + ", " + hora + "." + levar(item),
            List.of(
                que("Saí", Acao.FEITO),
                leva("Ainda não", Passo.O_QUE_FALTA),
                leva("Vou atrasar", Passo.AVISAR_ATRASO)));
      default:
        return new Conversa(
            item.titulo(),
            "Começa às " + hora + "." + levar(item),
            List.of(que("Estou indo", Acao.FEITO), leva("Não vou", Passo.REMARCAR)));
    }
  }

  private String levar(Item item) {
    var levar = item.plano().detalhes().levar();
    return levar.isEmpty() ? "" : " Leve: " + levar + ".";
  }

  private String essencial(Item item) {
    var levar = item.plano().detalhes().levar();
    return "Carteira, chave e celular" + (levar.isEmpty() ? "" : ", mais: " + levar) + ".";
  }

  private Conversa saindo(String titulo, String apoio) {
    return new Conversa(
        titulo,
        apoio,
        List.of(que("Saí", Acao.FEITO), leva("Vou atrasar", Passo.AVISAR_ATRASO)));
  }

  private Conversa conta(Item item, LocalDate dia, Passo passo) {
    var vencimento = item.plano().detalhes().prazo().orElse(dia);
    var apoio =
        passo == Passo.VESPERA
            ? "Vence amanhã."
            : passo == Passo.PERGUNTA ? "Já resolveu?" : "Vence em " + vencimento.format(DATA) + ".";
    return new Conversa(
        item.titulo(),
        apoio,
        passo == Passo.VESPERA
            ? List.of(que("Já paguei", Acao.FEITO), que("Combinado", Acao.NENHUMA))
            : List.of(que("Já paguei", Acao.FEITO), leva("Mais tarde", Passo.QUANDO)));
  }

  private Conversa remedio(Item item, Passo passo) {
    int resta = item.plano().detalhes().quantidade();
    switch (passo) {
      case ABERTURA:
        return new Conversa(
            item.titulo(),
            resta > 0 && resta <= 7 ? "Restam " + resta + ". Vale repor." : "Está na hora.",
            List.of(
                que("Confirmar", Acao.FEITO),
                que("Em 10 min", Acao.EM_10_MIN),
                que("Pular hoje", Acao.PULAR)));
      default:
        return new Conversa(
            item.titulo(),
            "Confirma para mim?",
            List.of(
                que("Confirmado", Acao.FEITO),
                que("Ainda não", Acao.EM_10_MIN),
                leva("Não lembro", Passo.NAO_LEMBRO)));
    }
  }

  private Conversa quando(Item item, LocalDateTime agora) {
    var maisTarde =
        agora.toLocalTime().isBefore(LIMITE_PARA_A_NOITE) ? "Às 19:00" : "Em 1 hora";
    return new Conversa(
        "Combinado. Quando eu volto?",
        item.titulo(),
        List.of(
            que("Em 10 min", Acao.EM_10_MIN),
            item.plano().repete()
                ? que("Em 30 min", Acao.EM_30_MIN)
                : que(maisTarde, Acao.MAIS_TARDE),
            item.plano().repete() ? que("Pular hoje", Acao.PULAR) : que("Amanhã", Acao.AMANHA)));
  }

  private Conversa caminho(Item item) {
    return new Conversa(
        "O que está no caminho?",
        item.titulo(),
        item.tipo().aceitaFoco()
            ? List.of(
                leva("É grande demais", Passo.AJUDA_GRANDE),
                leva("Por onde começar", Passo.AJUDA_COMECO),
                leva("Falta energia", Passo.AJUDA_ENERGIA))
            : List.of(
                leva("Por onde começar", Passo.AJUDA_COMECO),
                leva("Me desviei", Passo.AJUDA_DESVIO),
                leva("Falta tempo", Passo.AJUDA_TEMPO)));
  }

  private Conversa comeco(Item item) {
    if (item.tipo().aceitaFoco())
      return ajuda(
          "Um passo bem pequeno",
          "Abra só o que você vai usar.",
          que("Abrir e começar", Acao.FOCO));
    var pessoa = PESSOA.matcher(item.titulo());
    var apoio =
        pessoa.find()
            ? "“Oi, " + pessoa.group(1) + "! Liguei rapidinho.” Dois minutos já contam."
            : "Faça só o primeiro gesto. O resto vem depois.";
    return ajuda("Comece simples", apoio, que("Vou fazer agora", Acao.VOU_AGORA));
  }

  private Conversa ajuda(String titulo, String apoio, Resposta seguir) {
    return new Conversa(titulo, apoio, List.of(seguir, leva("Outra hora", Passo.QUANDO)));
  }
}
