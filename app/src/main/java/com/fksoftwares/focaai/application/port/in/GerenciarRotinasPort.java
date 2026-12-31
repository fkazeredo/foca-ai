package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.rotina.PlanoDeRotina;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface GerenciarRotinasPort {
  List<Rotina> listar();

  Optional<Rotina> buscar(Id id);

  Id salvar(Id id, PlanoDeRotina plano);

  void concluir(Id id, LocalDate dia);

  void reabrir(Id id, LocalDate dia);

  void pular(Id id, LocalDate dia);

  void pausar(Id id, boolean pausada);

  void alternarEtapa(Id id, LocalDate dia, int indice);

  void excluir(Id id);
}
