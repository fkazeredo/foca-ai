package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.DiarioRepositoryPort;
import com.fksoftwares.focaai.domain.diario.Observacao;
import com.fksoftwares.focaai.domain.diario.RegistroDoDia;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class DiarioMemoriaAdapter implements DiarioRepositoryPort {
  private final Map<LocalDate, RegistroDoDia> dias = new TreeMap<>();
  private final List<Observacao> observacoes = new ArrayList<>();

  @Override
  public List<RegistroDoDia> dias() {
    return new ArrayList<>(dias.values());
  }

  @Override
  public void salvar(RegistroDoDia registro) {
    dias.put(registro.dia(), registro);
  }

  @Override
  public List<Observacao> observacoes() {
    return new ArrayList<>(observacoes);
  }

  @Override
  public void salvar(Observacao observacao) {
    observacoes.add(observacao);
  }

  @Override
  public void excluirObservacao(Id id) {
    observacoes.removeIf(observacao -> observacao.id().equals(id));
  }
}
