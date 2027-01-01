package com.fksoftwares.focaai.domain.item;

import com.fksoftwares.focaai.domain.shared.Ritmo;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Quando e quantas vezes procurar a pessoa. Cada tipo tem o seu ritmo, e todos param sozinhos. */
final class Chamadas {
  private static final List<Passo> PERGUNTAS =
      List.of(Passo.PERGUNTA, Passo.INSISTENCIA, Passo.NA_BARRA);
  private static final int INTERVALO_CURTO = 5;
  private static final int TOQUES_ATE_ACORDAR = 6;

  private final Item item;
  private final LocalDate dia;
  private final Ritmo ritmo;
  private final List<Chamada> lista = new ArrayList<>();

  Chamadas(Item item, LocalDate dia, Ritmo ritmo) {
    this.item = item;
    this.dia = dia;
    this.ritmo = ritmo;
  }

  List<Chamada> todas() {
    item.momento(dia).ifPresent(this::montar);
    lista.sort(Comparator.comparing(Chamada::quando));
    return List.copyOf(lista);
  }

  private void montar(LocalDateTime hora) {
    item.avisosContamAte(dia).ifPresent(this::antes);
    switch (item.tipo()) {
      case COMPROMISSO:
        compromisso(hora);
        break;
      case CONTA:
        chamar(Passo.ABERTURA, hora);
        chamar(Passo.PERGUNTA, noiteOuDepois(hora));
        chamar(Passo.DIA_SEGUINTE, hora.plusDays(1));
        break;
      case DATA_ESPECIAL:
      case ESPERANDO:
        chamar(Passo.ABERTURA, hora);
        chamar(Passo.PERGUNTA, noiteOuDepois(hora));
        break;
      case DESEJO:
      case MARCO:
        chamar(Passo.ABERTURA, hora);
        break;
      case CUIDADO:
      case SONO:
        chamar(Passo.ABERTURA, hora);
        chamar(Passo.PERGUNTA, hora.plusMinutes(ritmo.intervalo()));
        break;
      case LAZER:
        chamar(Passo.ABERTURA, hora);
        parar(item.terminaEm(dia).orElseThrow());
        break;
      case ACORDAR:
        chamar(Passo.ABERTURA, hora);
        for (int vez = 1; vez <= TOQUES_ATE_ACORDAR; vez++)
          chamar(Passo.PERGUNTA, hora.plusMinutes((long) vez * INTERVALO_CURTO));
        break;
      case LISTA:
      case IDEIA:
        break;
      case REFEICAO:
        chamar(Passo.ABERTURA, hora);
        chamar(Passo.PERGUNTA, quandoDeveTerTerminado(hora).plusMinutes(ritmo.intervalo()));
        break;
      default:
        antesDeSair(hora);
        chamar(Passo.ABERTURA, hora);
        insistir(quandoDeveTerTerminado(hora), ritmo.intervalo());
        ultimaChance(quandoDeveTerTerminado(hora));
    }
  }

  /** Uma atividade com duração, como a academia, só é perguntada depois que acaba. */
  private LocalDateTime quandoDeveTerTerminado(LocalDateTime hora) {
    return item.tipo().atividade() ? item.terminaEm(dia).orElse(hora) : hora;
  }

  private void parar(LocalDateTime fim) {
    chamar(Passo.FIM, fim);
    chamar(Passo.PERGUNTA, fim.plusMinutes(ritmo.intervalo()));
  }

  private void antes(LocalDateTime hora) {
    if (!item.tipo().tocaNaHora() || !item.naHoraPlanejada(dia)) return;
    var antecedencia = item.plano(dia).antecedencia();
    int notificacao = antecedencia.notificacao();
    int alarme = antecedencia.alarme();
    if (notificacao > 0 && notificacao != alarme)
      chamar(
          item.tipo().avisaComDias() ? Passo.VESPERA : Passo.NOTIFICACAO_ANTES,
          hora.minusMinutes(notificacao));
    if (alarme > 0 && !item.combinado(dia))
      chamar(Passo.ALARME_ANTES, hora.minusMinutes(alarme));
  }

  private void compromisso(LocalDateTime hora) {
    antesDeSair(hora);
    chamar(Passo.ABERTURA, hora);
    item.saiEm(dia).ifPresent(sair -> insistir(sair, INTERVALO_CURTO));
  }

  private void antesDeSair(LocalDateTime hora) {
    var detalhes = item.plano(dia).detalhes();
    var sair = hora.minusMinutes(detalhes.trajeto());
    if (detalhes.preparo() > 0) chamar(Passo.PREPARAR, sair.minusMinutes(detalhes.preparo()));
    if (detalhes.trajeto() > 0) chamar(Passo.SAIR, sair);
  }

  private void insistir(LocalDateTime hora, int intervalo) {
    PERGUNTAS.stream()
        .limit(ritmo.vezes())
        .forEach(
            passo ->
                chamar(passo, hora.plusMinutes((PERGUNTAS.indexOf(passo) + 1L) * intervalo)));
  }

  /** Uma volta à noite, só para o que é daquele dia e ainda pode ser feito. */
  private void ultimaChance(LocalDateTime hora) {
    if (!item.tipo().aceitaAjuda() || item.repete()) return;
    var noite = hora.toLocalDate().atTime(ritmo.noite());
    if (noite.isAfter(hora.plusMinutes(4L * ritmo.intervalo()))) chamar(Passo.ULTIMA_CHANCE, noite);
  }

  private LocalDateTime noiteOuDepois(LocalDateTime hora) {
    var noite = hora.toLocalDate().atTime(ritmo.noite());
    return noite.isAfter(hora.plusHours(1)) ? noite : hora.plusHours(1);
  }

  private void chamar(Passo passo, LocalDateTime quando) {
    lista.add(new Chamada(passo, quando));
  }
}
