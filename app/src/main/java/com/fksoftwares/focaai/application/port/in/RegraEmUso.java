package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.regra.Ocorrencia.Desfecho;
import com.fksoftwares.focaai.domain.regra.Ocorrencias;
import com.fksoftwares.focaai.domain.regra.Regra;
import com.fksoftwares.focaai.domain.regra.Termos;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.util.Optional;

/** Uma regra como ela está hoje, com o que aconteceu na semana. */
public final class RegraEmUso {
  private final Regra regra;
  private final LocalDate hoje;
  private final int seguidas;
  private final int excecoes;

  public RegraEmUso(Regra regra, LocalDate hoje, Ocorrencias ocorrencias) {
    this.regra = regra;
    this.hoje = hoje;
    this.seguidas = ocorrencias.naSemana(regra.id(), Desfecho.SEGUIDA);
    this.excecoes =
        ocorrencias.naSemana(regra.id(), Desfecho.EXCECAO)
            + ocorrencias.naSemana(regra.id(), Desfecho.FORA);
  }

  public Id id() {
    return regra.id();
  }

  public boolean deFabrica() {
    return regra.deFabrica();
  }

  public Termos termos() {
    return regra.termos(hoje).orElseThrow();
  }

  /** Algo muda amanhã: a pessoa afrouxou, desligou ou apagou. */
  public boolean mudaAmanha() {
    return regra.mudaEm(hoje).isPresent();
  }

  /** O que passa a valer amanhã. Vazio quando nada muda ou quando ela acaba. */
  public Optional<Termos> proximos() {
    return regra.proximos(hoje);
  }

  public int seguidas() {
    return seguidas;
  }

  /** As exceções e o que foi feito fora da regra. */
  public int excecoes() {
    return excecoes;
  }
}
