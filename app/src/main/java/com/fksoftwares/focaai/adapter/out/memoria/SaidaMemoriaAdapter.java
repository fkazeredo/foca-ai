package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.SaidaRepositoryPort;
import com.fksoftwares.focaai.domain.saida.Saida;
import java.util.Optional;

public final class SaidaMemoriaAdapter implements SaidaRepositoryPort {
  private Saida aberta;
  private Saida ultima;

  @Override
  public Optional<Saida> aberta() {
    return Optional.ofNullable(aberta);
  }

  @Override
  public Optional<Saida> ultima() {
    return Optional.ofNullable(ultima);
  }

  @Override
  public void salvar(Saida saida) {
    aberta = saida;
  }

  @Override
  public void encerrar(Saida saida) {
    aberta = null;
    ultima = saida;
  }
}
