package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.tarefa.PlanoDeTarefa;
import com.fksoftwares.focaai.domain.tarefa.Tarefa;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface GerenciarTarefasPort {
  List<Tarefa> listar();

  Optional<Tarefa> buscar(Id id);

  /** Sem identificador, cria uma tarefa nova. */
  Id salvar(Id id, PlanoDeTarefa plano);

  void concluir(Id id);

  void reabrir(Id id);

  void excluir(Id id);

  void reagendar(Id id, LocalDate dia);

  void alternarEtapa(Id id, int indice);

  void comecarPor(Id id, String passo);

  void guardarPista(Id id, String pista);

  void fixar(Id id, boolean fixada);

  void ajustarEstimativa(Id id, int minutos);
}
