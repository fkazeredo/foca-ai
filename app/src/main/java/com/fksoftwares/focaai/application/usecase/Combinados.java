package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.out.RegraRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.TextosPort;
import com.fksoftwares.focaai.domain.regra.Exemplos;
import com.fksoftwares.focaai.domain.regra.Ocorrencias;
import com.fksoftwares.focaai.domain.regra.Regras;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Texto;

/** As regras e o que aconteceu com elas, lidos juntos e no mesmo instante. */
final class Combinados {
  private final RegraRepositoryPort repositorio;
  private final RelogioPort relogio;
  private final TextosPort textos;

  Combinados(RegraRepositoryPort repositorio, RelogioPort relogio, TextosPort textos) {
    this.repositorio = repositorio;
    this.relogio = relogio;
    this.textos = textos;
  }

  Regras regras() {
    return new Regras(repositorio.todas(), exemplos(), relogio.agora());
  }

  Ocorrencias ocorrencias() {
    var agora = relogio.agora();
    return new Ocorrencias(
        repositorio.ocorrenciasDesde(agora.minusDays(Ocorrencias.DIAS_QUE_CONTAM)), agora);
  }

  Exemplos exemplos() {
    return momento -> textos.ler(Texto.de(Frase.valueOf("EXEMPLO_" + momento.name())));
  }
}
