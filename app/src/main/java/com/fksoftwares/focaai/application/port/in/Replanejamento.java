package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.dia.SugestaoDeEncaixe;
import java.util.List;
import java.util.OptionalLong;

public final class Replanejamento {
  private final OptionalLong minutosLivres;
  private final List<SugestaoDeEncaixe> sugestoes;

  public Replanejamento(OptionalLong minutosLivres, List<SugestaoDeEncaixe> sugestoes) {
    this.minutosLivres = minutosLivres;
    this.sugestoes = sugestoes;
  }

  public OptionalLong minutosLivres() {
    return minutosLivres;
  }

  public List<SugestaoDeEncaixe> sugestoes() {
    return sugestoes;
  }
}
