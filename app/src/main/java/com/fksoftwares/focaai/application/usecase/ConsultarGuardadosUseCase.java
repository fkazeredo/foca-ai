package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.ConsultarGuardadosPort;
import com.fksoftwares.focaai.application.port.in.Guardados;
import com.fksoftwares.focaai.application.port.out.DistracaoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;

public final class ConsultarGuardadosUseCase implements ConsultarGuardadosPort {
  private final ItemRepositoryPort itens;
  private final DistracaoRepositoryPort distracoes;
  private final RelogioPort relogio;

  public ConsultarGuardadosUseCase(
      ItemRepositoryPort itens, DistracaoRepositoryPort distracoes, RelogioPort relogio) {
    this.itens = itens;
    this.distracoes = distracoes;
    this.relogio = relogio;
  }

  @Override
  public Guardados consultar() {
    return Guardados.de(relogio.agora().toLocalDate(), itens.todos(), distracoes.todas());
  }
}
