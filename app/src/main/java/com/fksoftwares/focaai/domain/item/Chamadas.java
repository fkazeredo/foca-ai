package com.fksoftwares.focaai.domain.item;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Quando e quantas vezes procurar a pessoa. Cada tipo tem o seu ritmo, e todos param sozinhos. */
final class Chamadas {
  private static final int INTERVALO = 10;
  private static final int INTERVALO_PARA_SAIR = 5;
  private static final LocalTime NOITE = LocalTime.of(19, 0);

  private final Item item;
  private final LocalDate dia;
  private final List<Chamada> lista = new ArrayList<>();

  Chamadas(Item item, LocalDate dia) {
    this.item = item;
    this.dia = dia;
  }

  List<Chamada> todas() {
    item.momento(dia).ifPresent(this::montar);
    return List.copyOf(lista);
  }

  private void montar(LocalDateTime hora) {
    switch (item.tipo()) {
      case COMPROMISSO:
        compromisso(hora);
        break;
      case CONTA:
      case DATA_ESPECIAL:
        chamar(Passo.VESPERA, hora.minusDays(1));
        chamar(Passo.ABERTURA, hora);
        chamar(Passo.PERGUNTA, noiteOuDepois(hora));
        break;
      case DESEJO:
      case MARCO:
      case ESPERANDO:
        chamar(Passo.ABERTURA, hora);
        break;
      case CUIDADO:
        chamar(Passo.ABERTURA, hora);
        chamar(Passo.PERGUNTA, hora.plusMinutes(INTERVALO));
        break;
      case SONO:
      case LAZER:
        preparar(hora);
        chamar(Passo.ABERTURA, hora);
        chamar(Passo.PERGUNTA, hora.plusMinutes(INTERVALO));
        break;
      case LISTA:
      case IDEIA:
        break;
      default:
        chamar(Passo.ABERTURA, hora);
        insistir(hora, INTERVALO);
        ultimaChance(hora);
    }
  }

  private void preparar(LocalDateTime hora) {
    int antes = item.plano().detalhes().preparo();
    if (antes > 0) chamar(Passo.PREPARAR, hora.minusMinutes(antes));
  }

  private void compromisso(LocalDateTime hora) {
    var detalhes = item.plano().detalhes();
    var sair = hora.minusMinutes(detalhes.trajeto());
    preparar(sair);
    if (detalhes.trajeto() == 0) {
      chamar(Passo.ABERTURA, hora);
      return;
    }
    chamar(Passo.SAIR, sair);
    insistir(sair, INTERVALO_PARA_SAIR);
  }

  private void insistir(LocalDateTime hora, int intervalo) {
    chamar(Passo.PERGUNTA, hora.plusMinutes(intervalo));
    chamar(Passo.INSISTENCIA, hora.plusMinutes(2L * intervalo));
    chamar(Passo.NA_BARRA, hora.plusMinutes(3L * intervalo));
  }

  /** Uma volta à noite, só para o que é daquele dia e ainda pode ser feito. */
  private void ultimaChance(LocalDateTime hora) {
    if (!item.tipo().aceitaAjuda() || item.plano().repete()) return;
    var noite = hora.toLocalDate().atTime(NOITE);
    if (noite.isAfter(hora.plusMinutes(4L * INTERVALO))) chamar(Passo.ULTIMA_CHANCE, noite);
  }

  private LocalDateTime noiteOuDepois(LocalDateTime hora) {
    var noite = hora.toLocalDate().atTime(NOITE);
    return noite.isAfter(hora.plusHours(1)) ? noite : hora.plusHours(1);
  }

  private void chamar(Passo passo, LocalDateTime quando) {
    lista.add(new Chamada(passo, quando));
  }
}
