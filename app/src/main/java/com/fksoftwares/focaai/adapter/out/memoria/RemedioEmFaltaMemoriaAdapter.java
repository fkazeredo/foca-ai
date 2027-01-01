package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.RemedioEmFaltaRepositoryPort;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class RemedioEmFaltaMemoriaAdapter implements RemedioEmFaltaRepositoryPort {
  private final Set<String> nomes = new LinkedHashSet<>();

  @Override
  public List<String> todos() {
    return List.copyOf(nomes);
  }

  @Override
  public void incluir(String nome) {
    nomes.add(nome);
  }

  @Override
  public void tirar(String nome) {
    nomes.remove(nome);
  }
}
