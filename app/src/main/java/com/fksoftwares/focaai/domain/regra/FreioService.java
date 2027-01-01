package com.fksoftwares.focaai.domain.regra;

import com.fksoftwares.focaai.domain.regra.Ocorrencia.Desfecho;
import com.fksoftwares.focaai.domain.shared.Virada;
import java.util.Optional;

/** Decide se uma regra entra na frente do impulso. No máximo uma, e nada quando não há motivo. */
public final class FreioService {
  public Optional<Freada> avaliar(Impulso impulso, Regras regras, Ocorrencias ocorrencias) {
    return regras
        .para(impulso, ocorrencias.vez(impulso))
        .filter(regra -> !cumprida(regra, impulso, ocorrencias))
        .map(regra -> frear(regra, impulso, ocorrencias));
  }

  /** Quem já esperou o combinado pode seguir. */
  private boolean cumprida(Regra regra, Impulso impulso, Ocorrencias ocorrencias) {
    int espera = termos(regra, impulso).espera();
    return espera > 0 && ocorrencias.jaEsperou(impulso, espera);
  }

  private Freada frear(Regra regra, Impulso impulso, Ocorrencias ocorrencias) {
    var termos = termos(regra, impulso);
    int usadas = ocorrencias.naSemana(regra.id(), Desfecho.EXCECAO);
    int restantes = Math.max(0, termos.excecoes() - usadas);
    return new Freada(
        regra.id(),
        termos,
        restantes > 0
            ? Freada.Saida.EXCECAO
            : impulso.oAppControla() ? Freada.Saida.NENHUMA : Freada.Saida.MESMO_ASSIM,
        restantes,
        ocorrencias.naSemana(regra.id(), Desfecho.SEGUIDA),
        impulso.aceitaImprevisto());
  }

  private Termos termos(Regra regra, Impulso impulso) {
    return regra
        .termos(Virada.dia(impulso.quando()))
        .orElseThrow();
  }
}
