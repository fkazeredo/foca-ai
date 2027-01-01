package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.SobreposicaoRepositoryPort;
import com.fksoftwares.focaai.domain.dia.Resolucao;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SobreposicaoMemoriaAdapter implements SobreposicaoRepositoryPort {
  private final Map<String, Resolucao> resolucoes = new LinkedHashMap<>();

  @Override
  public List<Resolucao> todas() {
    return List.copyOf(resolucoes.values());
  }

  @Override
  public void salvar(Resolucao resolucao) {
    resolucoes.put(resolucao.chave(), resolucao);
  }

  @Override
  public void excluir(String chave) {
    resolucoes.remove(chave);
  }
}
