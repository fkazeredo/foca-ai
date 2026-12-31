package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.alarme.Alarme;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface GerenciarAlarmesPort {
  List<Alarme> listar();

  Optional<Alarme> buscar(Id id);

  Id salvar(Id id, Titulo titulo, LocalTime hora, Recorrencia recorrencia);

  void ligar(Id id, boolean ligado);

  void excluir(Id id);
}
