package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.agenda.Compromisso;
import com.fksoftwares.focaai.domain.agenda.PlanoDeCompromisso;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface GerenciarAgendaPort {
  List<Dia> consultar(Periodo periodo);

  Optional<Compromisso> buscar(Id id);

  Id salvar(Id id, PlanoDeCompromisso plano);

  void cancelarEm(Id id, LocalDate dia);

  void excluir(Id id);
}
