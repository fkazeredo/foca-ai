package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.SessaoDeFocoRepositoryPort;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import java.util.Optional;

public final class SessaoDeFocoMemoriaAdapter implements SessaoDeFocoRepositoryPort {
  private SessaoDeFoco aberta;

  @Override
  public Optional<SessaoDeFoco> aberta() {
    return Optional.ofNullable(aberta);
  }

  @Override
  public void salvar(SessaoDeFoco sessao) {
    aberta = sessao;
  }

  @Override
  public void limpar() {
    aberta = null;
  }
}
