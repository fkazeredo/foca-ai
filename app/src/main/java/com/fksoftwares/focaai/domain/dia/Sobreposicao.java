package com.fksoftwares.focaai.domain.dia;

import com.fksoftwares.focaai.domain.shared.Id;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

/** Dois itens do mesmo dia que disputam a hora, ficam perto demais ou são a mesma coisa. */
public final class Sobreposicao {
  /** Item, começo e fim de cada um dos dois. */
  private static final int TAMANHO_DA_CHAVE = 6;

  private final ItemDoDia primeiro;
  private final ItemDoDia segundo;

  Sobreposicao(ItemDoDia primeiro, ItemDoDia segundo) {
    this.primeiro = primeiro;
    this.segundo = segundo;
  }

  public ItemDoDia primeiro() {
    return primeiro;
  }

  public ItemDoDia segundo() {
    return segundo;
  }

  public LocalDate dia() {
    return segundo.dia();
  }

  /** A mesma coisa em horas diferentes, trazida por duas rotinas: falta escolher qual vale. */
  public boolean repetido() {
    return primeiro.mesmaCoisa(segundo) && !mesmaRotina();
  }

  boolean mesmaRotina() {
    return primeiro.plano().rotina().equals(segundo.plano().rotina());
  }

  boolean temItemEmComumCom(Sobreposicao outra) {
    return primeiro == outra.primeiro
        || primeiro == outra.segundo
        || segundo == outra.primeiro
        || segundo == outra.segundo;
  }

  /** Falso quando só estão muito perto. */
  public boolean juntos() {
    return segundo.inicio().isBefore(primeiro.ocupaAte())
        || segundo.inicio().equals(primeiro.inicio());
  }

  /** Um está inteiro dentro do outro, como o almoço dentro do trabalho. */
  public boolean umDentroDoOutro() {
    return juntos()
        && (!segundo.ocupaAte().isAfter(primeiro.ocupaAte())
            || segundo.inicio().equals(primeiro.inicio()));
  }

  /** Por quanto tempo os dois acontecem juntos ou, se só estão perto, quanto sobra entre eles. */
  public long minutos() {
    var fim = primeiro.ocupaAte();
    if (!juntos()) return Duration.between(fim, segundo.inicio()).toMinutes();
    var acaba = segundo.ocupaAte().isBefore(fim) ? segundo.ocupaAte() : fim;
    return Math.max(0, Duration.between(segundo.inicio(), acaba).toMinutes());
  }

  /** Um dos dois já terminou: não há mais o que resolver. */
  public boolean acabou(LocalDateTime agora) {
    return !primeiro.ocupaAte().isAfter(agora) || !segundo.ocupaAte().isAfter(agora);
  }

  /** O segundo só bate por causa do tempo de se arrumar ou do trajeto. */
  public boolean porCausaDoTrajeto() {
    return segundo.inicio().isBefore(segundo.comeca().orElseThrow());
  }

  /** Vale para os dois nestas horas, em qualquer dia. Mudar a hora de um pede outra resposta. */
  public String chave() {
    return trecho(primeiro) + "|" + trecho(segundo);
  }

  /** Os dois itens de que uma chave fala. */
  static Set<Id> itensDa(String chave) {
    var partes = chave.split("\\|");
    return partes.length < TAMANHO_DA_CHAVE
        ? Set.of()
        : Set.of(Id.de(partes[0]), Id.de(partes[TAMANHO_DA_CHAVE / 2]));
  }

  private static String trecho(ItemDoDia item) {
    return item.id() + "|" + hora(item.inicio()) + "|" + hora(item.ocupaAte());
  }

  private static String hora(LocalDateTime quando) {
    return quando.toLocalTime().withSecond(0).withNano(0).toString();
  }
}
