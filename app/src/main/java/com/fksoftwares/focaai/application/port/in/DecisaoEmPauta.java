package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.decisao.Decisao;
import com.fksoftwares.focaai.domain.decisao.Fase;
import com.fksoftwares.focaai.domain.regra.Regras;
import com.fksoftwares.focaai.domain.regra.Termos;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;

/** Uma decisão como ela está agora, com a regra que vale para ela. */
public final class DecisaoEmPauta {
  private final Decisao decisao;
  private final Fase fase;
  private final Termos regra;

  private DecisaoEmPauta(Decisao decisao, Fase fase, Termos regra) {
    this.decisao = decisao;
    this.fase = fase;
    this.regra = regra;
  }

  public static DecisaoEmPauta de(Decisao decisao, Regras regras, LocalDateTime agora) {
    return new DecisaoEmPauta(
        decisao, decisao.fase(agora), regras.para(decisao.reflexao().dilema().impulso(decisao.quando())).orElse(null));
  }

  /** A que aparece em Hoje: primeiro o que pede resposta, depois o que está em espera. */
  public static Optional<DecisaoEmPauta> primeira(
      Collection<Decisao> decisoes, Regras regras, LocalDateTime agora) {
    return decisoes.stream()
        .filter(decisao -> decisao.apareceEmHoje(agora))
        .map(decisao -> de(decisao, regras, agora))
        .min(
            Comparator.comparing(DecisaoEmPauta::fase)
                .thenComparing(pauta -> pauta.decisao().voltarEm().orElseThrow()));
  }

  public Decisao decisao() {
    return decisao;
  }

  public Fase fase() {
    return fase;
  }

  public Optional<Termos> regra() {
    return Optional.ofNullable(regra);
  }
}
