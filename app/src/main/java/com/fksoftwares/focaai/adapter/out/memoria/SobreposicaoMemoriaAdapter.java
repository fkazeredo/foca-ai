package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.SobreposicaoRepositoryPort;
import java.util.HashSet;
import java.util.Set;

public final class SobreposicaoMemoriaAdapter implements SobreposicaoRepositoryPort {
  private final Set<String> aceitas = new HashSet<>();

  @Override
  public Set<String> aceitas() {
    return Set.copyOf(aceitas);
  }

  @Override
  public void aceitar(String chave) {
    aceitas.add(chave);
  }
}
