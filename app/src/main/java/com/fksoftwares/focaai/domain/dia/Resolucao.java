package com.fksoftwares.focaai.domain.dia;

import com.fksoftwares.focaai.domain.shared.Id;
import java.util.Objects;

/**
 * O que a pessoa decidiu sobre um par de itens. O par deixa de aparecer como conflito enquanto as
 * horas forem estas. Os avisos juntos valem para os dois itens, mesmo que a hora mude.
 */
public final class Resolucao {
  private final String chave;
  private final boolean avisosJuntos;

  private Resolucao(String chave, boolean avisosJuntos) {
    this.chave = Objects.requireNonNull(chave);
    this.avisosJuntos = avisosJuntos;
  }

  public static Resolucao certoAssim(Sobreposicao par) {
    return new Resolucao(par.chave(), false);
  }

  /** Quando os dois tocarem na mesma hora, chega um aviso só. */
  public static Resolucao comAvisosJuntos(Sobreposicao par) {
    return new Resolucao(par.chave(), true);
  }

  public static Resolucao reconstituir(String chave, boolean avisosJuntos) {
    return new Resolucao(chave, avisosJuntos);
  }

  /** O conflito continua resolvido, e cada um volta a avisar sozinho. */
  public Resolucao separada() {
    return new Resolucao(chave, false);
  }

  public boolean junta(Id um, Id outro) {
    return avisosJuntos && !um.equals(outro) && fala(um) && fala(outro);
  }

  public boolean junta(Id item) {
    return avisosJuntos && fala(item);
  }

  private boolean fala(Id item) {
    return Sobreposicao.itensDa(chave).contains(item);
  }

  public String chave() {
    return chave;
  }

  public boolean avisosJuntos() {
    return avisosJuntos;
  }
}
