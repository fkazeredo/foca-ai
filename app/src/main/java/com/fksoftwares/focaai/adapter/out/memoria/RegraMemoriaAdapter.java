package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.RegraRepositoryPort;
import com.fksoftwares.focaai.domain.regra.Ocorrencia;
import com.fksoftwares.focaai.domain.regra.Regra;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class RegraMemoriaAdapter implements RegraRepositoryPort {
  private final Map<Id, Regra> regras = new LinkedHashMap<>();
  private final List<Ocorrencia> ocorrencias = new ArrayList<>();

  @Override
  public List<Regra> todas() {
    return new ArrayList<>(regras.values());
  }

  @Override
  public void salvar(Regra regra) {
    regras.put(regra.id(), regra);
  }

  @Override
  public void excluir(Id regra) {
    regras.remove(regra);
  }

  @Override
  public List<Ocorrencia> ocorrenciasDesde(LocalDateTime inicio) {
    return ocorrencias.stream()
        .filter(ocorrencia -> !ocorrencia.quando().isBefore(inicio))
        .collect(Collectors.toList());
  }

  @Override
  public void registrar(Ocorrencia ocorrencia) {
    ocorrencias.add(ocorrencia);
  }
}
