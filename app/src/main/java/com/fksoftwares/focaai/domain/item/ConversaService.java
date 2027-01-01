package com.fksoftwares.focaai.domain.item;

import static com.fksoftwares.focaai.domain.item.Resposta.leva;
import static com.fksoftwares.focaai.domain.item.Resposta.que;

import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Ritmo;
import com.fksoftwares.focaai.domain.shared.Tempo;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * O que o app diz e oferece em cada passo. Os textos aparecem fora do aplicativo, onde outras
 * pessoas podem ler: falam do objetivo, nunca de dificuldade nem de saúde.
 */
public final class ConversaService {
  private static final int ANTES_DA_NOITE = 30;

  private final Vocabulario vocabulario;
  private final PrimeiroPassoService primeiroPasso;

  public ConversaService(Vocabulario vocabulario) {
    this.vocabulario = vocabulario;
    this.primeiroPasso = new PrimeiroPassoService(vocabulario);
  }

  public Conversa sobre(Item item, LocalDate dia, Passo passo, LocalDateTime agora, Ritmo ritmo) {
    switch (passo) {
      case QUANDO:
        return quando(item, dia, agora, ritmo);
      case O_QUE_PEGOU:
        return caminho(item, dia);
      case AJUDA_GRANDE:
        return ajuda(
            Frase.SO_O_PRIMEIRO_PEDACO,
            primeiroPasso.sugerir(item, dia, Impedimento.GRANDE_DEMAIS).get(0),
            que(Frase.COMECAR_POR_ELE, Acao.FOCO));
      case AJUDA_COMECO:
        return comeco(item, dia);
      case AJUDA_ENERGIA:
        return ajuda(
            Frase.CINCO_MINUTOS_BASTAM,
            Texto.de(Frase.DEPOIS_VOCE_DECIDE),
            que(Frase.SO_CINCO_MINUTOS, Acao.FOCO));
      case AJUDA_DESVIO:
        return ajuda(
            Frase.DE_VOLTA_AO_OBJETIVO,
            Texto.de(Frase.SO_ISSO_ANTES_DO_RESTO, item.titulo(dia)),
            que(Frase.VOU_FAZER_AGORA, Acao.VOU_AGORA));
      case AJUDA_TEMPO:
        return ajuda(
            Frase.FACA_A_VERSAO_CURTA,
            minimo(item, dia, Frase.DOIS_MINUTOS_CONTAM),
            que(Frase.VOU_FAZER_AGORA, Acao.VOU_AGORA));
      case O_QUE_FALTA:
        return new Conversa(
            Texto.de(Frase.O_QUE_FALTA_PARA_SAIR),
            Texto.livre(item.titulo(dia)),
            List.of(
                leva(Frase.ACHAR_UMA_COISA, Passo.SO_O_ESSENCIAL),
                leva(Frase.TERMINAR_ALGO, Passo.DEIXAR_PISTA),
                leva(Frase.NAO_VOU, Passo.REMARCAR)));
      case SO_O_ESSENCIAL:
        return saindo(Frase.SO_O_ESSENCIAL, essencial(item, dia));
      case DEIXAR_PISTA:
        return saindo(Frase.PARE_ONDE_ESTA, Texto.de(Frase.ANOTE_POR_ONDE_CONTINUAR));
      case AVISAR_ATRASO:
        return new Conversa(
            Texto.de(Frase.AVISE_QUEM_ESPERA),
            Texto.de(Frase.RECADO_DE_ATRASO),
            List.of(
                que(Frase.AVISEI_E_SAI, Acao.FEITO),
                leva(Frase.AINDA_NAO_SAI, Passo.O_QUE_FALTA)));
      case REMARCAR:
        return new Conversa(
            Texto.de(Frase.QUER_REMARCAR),
            Texto.livre(item.titulo(dia)),
            List.of(
                que(Frase.ME_LEMBRE_AMANHA, Acao.REMARCAR),
                que(Frase.SO_CANCELAR, soltar(item))));
      case NAO_LEMBRO:
        return new Conversa(
            Texto.de(Frase.AINDA_NAO_ESTA_MARCADO),
            Texto.de(Frase.CONFIRA_ANTES),
            List.of(
                que(Frase.JA_ESTAVA_FEITO, Acao.FEITO),
                que(Frase.FIZ_AGORA, Acao.FEITO),
                que(Frase.PULAR_HOJE, Acao.PULAR)));
      case NOTIFICACAO_ANTES:
        return antes(item, dia, item.plano(dia).antecedencia().notificacao());
      case VESPERA:
        return daData(item, dia, item.plano(dia).antecedencia().notificacao());
      case ALARME_ANTES:
        return item.tipo().avisaComDias()
            ? daData(item, dia, item.plano(dia).antecedencia().alarme())
            : antes(item, dia, item.plano(dia).antecedencia().alarme());
      default:
        return chamada(item, dia, passo);
    }
  }

  /** Vários itens em um aviso só: o título diz quais são, e o texto, a hora de cada um. */
  public Conversa sobreVarios(List<Item> itens, LocalDate dia, List<Conversa> conversas) {
    var nomes = itens.stream().map(item -> item.titulo(dia)).collect(Collectors.toList());
    return Conversa.deVarios(
        nomes.size() == 1
            ? Texto.livre(nomes.get(0))
            : nomes.size() == 2
                ? Texto.de(Frase.X_E_X, nomes.get(0), nomes.get(1))
                : Texto.de(Frase.X_ITENS_AGORA, nomes.size()),
        itens.stream()
            .filter(item -> item.momento(dia).isPresent())
            .map(item -> tituloEHora(item, dia))
            .collect(Collectors.toList()),
        conversas);
  }

  /** O que tem uma data, e não uma hora: o que importa é quantos dias faltam. */
  private Conversa daData(Item item, LocalDate dia, int minutos) {
    long dias = diasDeEspera(item.momento(dia).orElseThrow(), minutos);
    var combinado = que(Frase.COMBINADO, Acao.COMBINADO);
    switch (item.tipo()) {
      case CONTA:
        return sobreOTitulo(
            item,
            dia,
            quando(dias, Frase.VENCE_HOJE, Frase.VENCE_AMANHA, Frase.VENCE_EM, dia),
            que(Frase.JA_PAGUEI, Acao.FEITO),
            combinado);
      case DATA_ESPECIAL:
        return sobreOTitulo(
            item,
            dia,
            quando(dias, Frase.E_HOJE, Frase.E_AMANHA, Frase.E_NO_DIA, dia),
            combinado);
      default:
        return esperando(item, dia);
    }
  }

  private static Texto quando(
      long dias, Frase hoje, Frase amanha, Frase noDia, LocalDate dia) {
    if (dias == 0) return Texto.de(hoje);
    return dias == 1 ? Texto.de(amanha) : Texto.de(noDia, dia);
  }

  private static long diasDeEspera(LocalDateTime hora, int minutos) {
    return ChronoUnit.DAYS.between(
        hora.minusMinutes(minutos).toLocalDate(), hora.toLocalDate());
  }

  /** "Daqui a 2h" ajuda no mesmo dia. Com mais tempo, o que ajuda é a data. */
  private static Texto falta(
      LocalDateTime hora, int minutos, Frase daquiA, Frase amanha, Frase noDia) {
    long dias = diasDeEspera(hora, minutos);
    if (dias == 0 || minutos < Tempo.UM_DIA / 2)
      return Texto.de(daquiA, Tempo.emPalavras(minutos), hora.toLocalTime());
    return dias == 1
        ? Texto.de(amanha, hora.toLocalTime())
        : Texto.de(noDia, hora.toLocalDate(), hora.toLocalTime());
  }

  private static Texto falta(LocalDateTime hora, int minutos) {
    return falta(hora, minutos, Frase.DAQUI_A, Frase.E_AMANHA_AS, Frase.E_NO_DIA_AS);
  }

  private Conversa antes(Item item, LocalDate dia, int minutos) {
    var momento = item.momento(dia).orElseThrow();
    var hora = momento.toLocalTime();
    var combinado = que(Frase.COMBINADO, Acao.COMBINADO);
    switch (item.tipo()) {
      case COMPROMISSO:
        return sobreOTitulo(
            item,
            dia,
            item.saiEm(dia)
                .map(
                    sai ->
                        falta(
                            sai,
                            minutos,
                            Frase.SAIA_DAQUI_A,
                            Frase.SAIA_AMANHA_AS,
                            Frase.SAIA_NO_DIA_AS))
                .orElse(falta(momento, minutos)),
            que(Frase.JA_VOU, Acao.COMBINADO),
            leva(Frase.NAO_VOU, Passo.REMARCAR));
      case SONO:
        return sobreOTitulo(item, dia, Texto.de(Frase.HORA_DE_DESACELERAR, hora), combinado);
      case LAZER:
        return sobreOTitulo(
            item,
            dia,
            Texto.de(Frase.FALTA_POUCO_PARA_PARAR, paraEm(item, dia)),
            combinado);
      case ACORDAR:
        return sobreOTitulo(
            item,
            dia,
            falta(momento, minutos),
            combinado,
            que(Frase.JA_LEVANTEI, Acao.FEITO));
      default:
        return sobreOTitulo(
            item,
            dia,
            falta(momento, minutos),
            combinado,
            que(Frase.JA_FIZ, Acao.FEITO));
    }
  }

  private Conversa chamada(Item item, LocalDate dia, Passo passo) {
    switch (item.tipo()) {
      case TAREFA:
        return tarefa(item, dia, passo);
      case HABITO:
      case ESTUDO:
      case CASA:
      case PET:
      case ACADEMIA:
      case REFEICAO:
      case HIGIENE:
        return atividade(item, dia, passo);
      case COMPROMISSO:
        return compromisso(item, dia, passo);
      case CONTA:
        return conta(item, dia, passo);
      case DATA_ESPECIAL:
        return data(item, dia, passo);
      case ESPERANDO:
        return esperando(item, dia);
      case REMEDIO:
        return remedio(item, dia, passo);
      case CUIDADO:
        return sobreOTitulo(
            item,
            dia,
            Texto.de(passo == Passo.PERGUNTA ? Frase.JA_CUIDOU_DEPOIS : Frase.JA_CUIDOU),
            que(Frase.JA_FIZ, Acao.FEITO),
            que(Frase.EM_30_MIN, Acao.EM_30_MIN),
            que(Frase.AGORA_NAO, soltar(item)));
      case SONO:
        return sono(item, dia, passo);
      case LAZER:
        return lazer(item, dia, passo);
      case ACORDAR:
        return sobreOTitulo(
            item,
            dia,
            Texto.de(passo == Passo.PERGUNTA ? Frase.JA_LEVANTOU : Frase.HORA_DE_ACORDAR),
            que(Frase.JA_LEVANTEI, Acao.FEITO),
            que(Frase.MAIS_10_MIN, Acao.EM_10_MIN));
      case MARCO:
        return sobreOTitulo(
            item,
            dia,
            Texto.de(Frase.CHEGOU_A_HORA),
            que(Frase.FEITO, Acao.FEITO),
            que(Frase.EM_10_MIN, Acao.EM_10_MIN));
      case DESEJO:
        return sobreOTitulo(
            item,
            dia,
            Texto.de(Frase.AINDA_FAZ_SENTIDO),
            que(Frase.NAO_QUERO_MAIS, Acao.SOLTAR),
            que(Frase.ESPERAR_MAIS, Acao.EM_3_DIAS),
            que(Frase.DECIDI_COMPRAR, Acao.FEITO));
      default:
        return lembrete(item, dia, passo, Texto.de(Frase.BOM_MOMENTO));
    }
  }

  private Conversa sobreOTitulo(Item item, LocalDate dia, Texto apoio, Resposta... respostas) {
    return new Conversa(Texto.livre(item.titulo(dia)), apoio, List.of(respostas));
  }

  private Conversa tarefa(Item item, LocalDate dia, Passo passo) {
    var comecar = que(Frase.COMECAR, Acao.FOCO);
    var meAjuda = leva(Frase.ME_AJUDA, Passo.O_QUE_PEGOU);
    switch (passo) {
      case PERGUNTA:
      case NA_BARRA:
        return sobreOTitulo(
            item,
            dia,
            Texto.de(
                passo == Passo.PERGUNTA
                    ? Frase.JA_DEU_O_PRIMEIRO_PASSO
                    : Frase.FICA_AQUI_ATE_RESPONDER),
            comecar,
            que(Frase.JA_FIZ, Acao.FEITO),
            meAjuda);
      case INSISTENCIA:
        return aindaHoje(item, dia, comecar, meAjuda);
      case ULTIMA_CHANCE:
        return aindaDaTempo(item, dia, comecar);
      default:
        return sobreOTitulo(
            item, dia, apoioDaTarefa(item, dia), comecar, meAjuda, agoraNao(item, dia));
    }
  }

  private Conversa atividade(Item item, LocalDate dia, Passo passo) {
    if (passo == Passo.PREPARAR) return preparar(item, dia);
    if (passo == Passo.SAIR)
      return new Conversa(
          Texto.de(Frase.HORA_DE_SAIR),
          comOQueLevar(item, dia, List.of(tituloEHora(item, dia))),
          List.of(que(Frase.JA_VOU, Acao.NENHUMA), leva(Frase.NAO_VOU, Passo.REMARCAR)));
    var semMinimo = item.tipo().temMinimo() ? Frase.CADA_VEZ_CONTA : Frase.CHEGOU_A_HORA;
    return lembrete(item, dia, passo, minimo(item, dia, semMinimo));
  }

  private Conversa preparar(Item item, LocalDate dia) {
    var partes = new ArrayList<Texto>();
    partes.add(Texto.de(Frase.HORA_DE_SE_ARRUMAR));
    item.saiEm(dia).ifPresent(sai -> partes.add(Texto.de(Frase.SAIA_AS, sai.toLocalTime())));
    return new Conversa(
        Texto.de(Frase.TITULO_E_HORA, item.titulo(dia), hora(item, dia)),
        comOQueLevar(item, dia, partes),
        List.of(que(Frase.JA_VOU, Acao.NENHUMA), leva(Frase.NAO_VOU, Passo.REMARCAR)));
  }

  private static Texto tituloEHora(Item item, LocalDate dia) {
    return Texto.de(Frase.TITULO_E_HORA_COM_PONTO, item.titulo(dia), hora(item, dia));
  }

  private static LocalTime hora(Item item, LocalDate dia) {
    return item.momento(dia).orElseThrow().toLocalTime();
  }

  private Texto minimo(Item item, LocalDate dia, Frase semMinimo) {
    var minimo = item.plano(dia).detalhes().nota();
    return item.tipo().temMinimo() && !minimo.isEmpty()
        ? Texto.de(Frase.SO_O_MINIMO, minimo)
        : Texto.de(semMinimo);
  }

  private Conversa lembrete(Item item, LocalDate dia, Passo passo, Texto apoio) {
    var vou = que(Frase.VOU_FAZER_AGORA, Acao.VOU_AGORA);
    switch (passo) {
      case PERGUNTA:
      case NA_BARRA:
        return sobreOTitulo(
            item,
            dia,
            Texto.de(
                passo == Passo.PERGUNTA ? Frase.DEU_CERTO : Frase.FICA_AQUI_ATE_RESPONDER),
            que(Frase.JA_FIZ, Acao.FEITO),
            leva(Frase.AINDA_NAO, Passo.O_QUE_PEGOU));
      case INSISTENCIA:
        return aindaHoje(item, dia, vou, leva(Frase.ME_AJUDA, Passo.O_QUE_PEGOU));
      case ULTIMA_CHANCE:
        return aindaDaTempo(item, dia, vou);
      default:
        return sobreOTitulo(
            item, dia, apoio, vou, que(Frase.JA_FIZ, Acao.FEITO), agoraNao(item, dia));
    }
  }

  private Conversa aindaHoje(Item item, LocalDate dia, Resposta seguir, Resposta meAjuda) {
    var prazo = item.plano(dia).detalhes().prazo();
    return new Conversa(
        Texto.de(Frase.AINDA_E_OBJETIVO_DE_HOJE),
        prazo
            .map(data -> Texto.de(Frase.COM_PRAZO, item.titulo(dia), data))
            .orElse(Texto.livre(item.titulo(dia))),
        List.of(
            seguir,
            meAjuda,
            leva(Frase.OUTRA_HORA, Passo.QUANDO),
            que(item.repete() ? Frase.PULAR_HOJE : Frase.DEIXAR_PRA_LA, soltar(item))));
  }

  private Conversa aindaDaTempo(Item item, LocalDate dia, Resposta seguir) {
    return sobreOTitulo(
        item,
        dia,
        Texto.de(Frase.AINDA_DA_TEMPO),
        seguir,
        que(Frase.JA_FIZ, Acao.FEITO),
        que(Frase.AMANHA, Acao.AMANHA));
  }

  /** Quem já adiou antes encontra ajuda no lugar de mais um adiamento. */
  private Resposta agoraNao(Item item, LocalDate dia) {
    return leva(Frase.AGORA_NAO, item.adiamentos(dia) > 0 ? Passo.O_QUE_PEGOU : Passo.QUANDO);
  }

  private Acao soltar(Item item) {
    return item.repete() ? Acao.PULAR : Acao.SOLTAR;
  }

  private Texto apoioDaTarefa(Item item, LocalDate dia) {
    var passo = item.proximoPasso(dia);
    if (passo.isPresent()) return Texto.de(Frase.PROXIMO_PASSO, passo.get());
    int minutos = item.plano(dia).detalhes().minutos();
    return minutos == 0
        ? Texto.de(Frase.COMECE_POR_UMA_PARTE)
        : Texto.de(Frase.LEVA_UNS_MINUTOS, minutos);
  }

  private Conversa compromisso(Item item, LocalDate dia, Passo passo) {
    switch (passo) {
      case PREPARAR:
        return preparar(item, dia);
      case SAIR:
      case PERGUNTA:
      case INSISTENCIA:
      case NA_BARRA:
        return new Conversa(
            Texto.de(passo == Passo.SAIR ? Frase.HORA_DE_SAIR : Frase.JA_SAIU),
            comOQueLevar(item, dia, List.of(tituloEHora(item, dia))),
            List.of(
                que(Frase.SAI, Acao.FEITO),
                leva(Frase.AINDA_NAO, Passo.O_QUE_FALTA),
                leva(Frase.VOU_ATRASAR, Passo.AVISAR_ATRASO)));
      default:
        return sobreOTitulo(
            item,
            dia,
            comOQueLevar(item, dia, List.of(Texto.de(Frase.COMECA_AS, hora(item, dia)))),
            que(Frase.ESTOU_INDO, Acao.FEITO),
            leva(Frase.NAO_VOU, Passo.REMARCAR));
    }
  }

  private Texto comOQueLevar(Item item, LocalDate dia, List<Texto> partes) {
    var levar = item.plano(dia).detalhes().nota();
    var todas = new ArrayList<>(partes);
    if (!levar.isEmpty()) todas.add(Texto.de(Frase.LEVE, levar));
    return Texto.junto(todas);
  }

  private Texto essencial(Item item, LocalDate dia) {
    var levar = item.plano(dia).detalhes().nota();
    return levar.isEmpty()
        ? Texto.de(Frase.CARTEIRA_CHAVE_E_CELULAR)
        : Texto.de(Frase.CARTEIRA_E_MAIS, levar);
  }

  private Conversa saindo(Frase titulo, Texto apoio) {
    return new Conversa(
        Texto.de(titulo),
        apoio,
        List.of(que(Frase.SAI, Acao.FEITO), leva(Frase.VOU_ATRASAR, Passo.AVISAR_ATRASO)));
  }

  private Conversa conta(Item item, LocalDate dia, Passo passo) {
    return sobreOTitulo(
        item,
        dia,
        vencimento(item, dia, passo),
        que(Frase.JA_PAGUEI, Acao.FEITO),
        leva(Frase.MAIS_TARDE, Passo.QUANDO));
  }

  private Texto vencimento(Item item, LocalDate dia, Passo passo) {
    if (passo == Passo.PERGUNTA) return Texto.de(Frase.JA_RESOLVEU);
    if (passo == Passo.DIA_SEGUINTE) return Texto.de(Frase.VENCEU_ONTEM);
    return Texto.de(Frase.VENCE_EM, item.plano(dia).detalhes().prazo().orElse(dia));
  }

  private Conversa data(Item item, LocalDate dia, Passo passo) {
    return sobreOTitulo(
        item,
        dia,
        Texto.de(passo == Passo.PERGUNTA ? Frase.LEMBROU_HOJE : Frase.E_HOJE),
        que(Frase.JA_LEMBREI, Acao.FEITO),
        leva(Frase.MAIS_TARDE, Passo.QUANDO));
  }

  private Conversa esperando(Item item, LocalDate dia) {
    var quem = item.plano(dia).detalhes().nota();
    return sobreOTitulo(
        item,
        dia,
        quem.isEmpty() ? Texto.de(Frase.JA_CHEGOU) : Texto.de(Frase.JA_CHEGOU_DE, quem),
        que(Frase.JA_TIVE_RESPOSTA, Acao.FEITO),
        que(Frase.JA_COBREI, Acao.EM_3_DIAS),
        que(Frase.ESPERAR_MAIS, Acao.AMANHA));
  }

  private Conversa remedio(Item item, LocalDate dia, Passo passo) {
    if (passo == Passo.ABERTURA)
      return sobreOTitulo(
          item,
          dia,
          Texto.de(Frase.ESTA_NA_HORA),
          que(Frase.CONFIRMAR, Acao.FEITO),
          que(Frase.EM_10_MIN, Acao.EM_10_MIN),
          que(Frase.PULAR_HOJE, Acao.PULAR));
    return sobreOTitulo(
        item,
        dia,
        Texto.de(Frase.CONFIRMA_PARA_MIM),
        que(Frase.CONFIRMADO, Acao.FEITO),
        que(Frase.AINDA_NAO, Acao.EM_10_MIN),
        leva(Frase.NAO_LEMBRO, Passo.NAO_LEMBRO));
  }

  private Conversa sono(Item item, LocalDate dia, Passo passo) {
    return sobreOTitulo(
        item,
        dia,
        Texto.de(passo == Passo.PERGUNTA ? Frase.JA_DEITOU : Frase.HORA_DE_DORMIR),
        que(Frase.JA_DEITEI, Acao.FEITO),
        que(Frase.MAIS_10_MIN, Acao.EM_10_MIN));
  }

  private static LocalTime paraEm(Item item, LocalDate dia) {
    return item.terminaEm(dia).orElseThrow().toLocalTime();
  }

  private Conversa lazer(Item item, LocalDate dia, Passo passo) {
    if (passo == Passo.ABERTURA)
      return sobreOTitulo(
          item,
          dia,
          Texto.de(Frase.CHEGOU_A_HORA_ATE, paraEm(item, dia)),
          que(Frase.JA_COMECEI, Acao.VOU_AGORA),
          que(Frase.PULAR_HOJE, Acao.PULAR));
    return sobreOTitulo(
        item,
        dia,
        Texto.de(passo == Passo.PERGUNTA ? Frase.CONSEGUIU_PARAR : Frase.HORA_DE_PARAR),
        que(Frase.JA_PAREI, Acao.FEITO),
        que(Frase.MAIS_10_MIN, Acao.EM_10_MIN));
  }

  private Conversa quando(Item item, LocalDate dia, LocalDateTime agora, Ritmo ritmo) {
    boolean repete = item.repete();
    boolean cabeAindaHoje =
        agora.toLocalTime().isBefore(ritmo.noite().minusMinutes(ANTES_DA_NOITE));
    var maisTarde =
        cabeAindaHoje ? Texto.de(Frase.AS_HORAS, ritmo.noite()) : Texto.de(Frase.EM_1_HORA);
    return new Conversa(
        Texto.de(Frase.QUANDO_EU_VOLTO),
        Texto.livre(item.titulo(dia)),
        List.of(
            que(Frase.EM_10_MIN, Acao.EM_10_MIN),
            repete ? que(Frase.EM_30_MIN, Acao.EM_30_MIN) : que(maisTarde, Acao.MAIS_TARDE),
            repete ? que(Frase.PULAR_HOJE, Acao.PULAR) : que(Frase.AMANHA, Acao.AMANHA)));
  }

  private Conversa caminho(Item item, LocalDate dia) {
    return new Conversa(
        Texto.de(Frase.O_QUE_ESTA_NO_CAMINHO),
        Texto.livre(item.titulo(dia)),
        item.tipo().aceitaFoco()
            ? List.of(
                leva(Frase.E_GRANDE_DEMAIS, Passo.AJUDA_GRANDE),
                leva(Frase.POR_ONDE_COMECAR, Passo.AJUDA_COMECO),
                leva(Frase.FALTA_ENERGIA, Passo.AJUDA_ENERGIA))
            : List.of(
                leva(Frase.POR_ONDE_COMECAR, Passo.AJUDA_COMECO),
                leva(Frase.ME_DESVIEI, Passo.AJUDA_DESVIO),
                leva(Frase.FALTA_TEMPO, Passo.AJUDA_TEMPO)));
  }

  private Conversa comeco(Item item, LocalDate dia) {
    if (item.tipo().aceitaFoco())
      return ajuda(
          Frase.PASSO_BEM_PEQUENO,
          primeiroPasso.sugerir(item, dia, Impedimento.POR_ONDE_COMECAR).get(0),
          que(Frase.ABRIR_E_COMECAR, Acao.FOCO));
    return ajuda(
        Frase.COMECE_SIMPLES,
        vocabulario
            .quemLigar(item.titulo(dia))
            .map(pessoa -> Texto.de(Frase.FRASE_PARA_LIGAR, pessoa))
            .orElse(Texto.de(Frase.SO_O_PRIMEIRO_GESTO)),
        que(Frase.VOU_FAZER_AGORA, Acao.VOU_AGORA));
  }

  private Conversa ajuda(Frase titulo, Texto apoio, Resposta seguir) {
    return new Conversa(
        Texto.de(titulo), apoio, List.of(seguir, leva(Frase.OUTRA_HORA, Passo.QUANDO)));
  }
}
