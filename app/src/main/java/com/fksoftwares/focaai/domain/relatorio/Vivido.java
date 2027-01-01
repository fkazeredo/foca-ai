package com.fksoftwares.focaai.domain.relatorio;

import com.fksoftwares.focaai.domain.historico.Planejado;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

/** Um item do plano de um dia e o que aconteceu com ele. */
public final class Vivido {
  private final Planejado plano;
  private final boolean planejado;
  private final List<Registro> registros;

  Vivido(Planejado plano, boolean planejado, List<Registro> registros) {
    this.plano = plano;
    this.planejado = planejado;
    this.registros = List.copyOf(registros);
  }

  public Planejado plano() {
    return plano;
  }

  /** Falso para o que foi respondido em um dia cujo plano não foi gravado. */
  public boolean planejado() {
    return planejado;
  }

  public Desfecho desfecho() {
    return ultimaResposta()
        .map(registro -> de(registro.tipo()))
        .orElse(tem(TipoDeRegistro.INICIADO) ? Desfecho.INICIADO : Desfecho.SEM_RESPOSTA);
  }

  private static Desfecho de(TipoDeRegistro tipo) {
    if (tipo == TipoDeRegistro.PULADO) return Desfecho.PULADO;
    return tipo == TipoDeRegistro.ABANDONADO ? Desfecho.ABANDONADO : Desfecho.FEITO;
  }

  public Optional<Registro> ultimaResposta() {
    return registros.stream()
        .filter(registro -> registro.tipo().encerra())
        .reduce((antes, depois) -> depois);
  }

  private boolean tem(TipoDeRegistro tipo) {
    return registros.stream().anyMatch(registro -> registro.tipo() == tipo);
  }

  public int adiamentos() {
    return (int)
        registros.stream()
            .filter(registro -> registro.tipo() == TipoDeRegistro.ADIAMENTO)
            .count();
  }

  public boolean feito() {
    return desfecho() == Desfecho.FEITO;
  }

  /** Minutos entre a hora prevista e a confirmação. Confirmar antes conta como zero. */
  public Optional<Long> demora() {
    if (!feito() || plano.previsto().isEmpty()) return Optional.empty();
    return ultimaResposta()
        .map(
            resposta ->
                Math.max(
                    0,
                    Duration.between(plano.previsto().get(), resposta.quando()).toMinutes()));
  }
}
