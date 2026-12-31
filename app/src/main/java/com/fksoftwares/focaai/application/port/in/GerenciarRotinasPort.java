package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface GerenciarRotinasPort {
  List<Rotina> listar();

  Optional<Rotina> buscar(Id id);

  /** Sem identificador, cria uma rotina nova. */
  Id salvar(Id id, Titulo nome, Recorrencia dias);

  /** Liga ou desliga a rotina em um dia só. */
  void ligarEm(Id id, LocalDate dia, boolean ligada);

  /** Leva junto o que se repetia nela. O histórico fica. */
  void excluir(Id id);
}
