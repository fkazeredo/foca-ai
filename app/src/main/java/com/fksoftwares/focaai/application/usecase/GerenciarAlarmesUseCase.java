package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.GerenciarAlarmesPort;
import com.fksoftwares.focaai.application.port.in.ProgramarAvisosPort;
import com.fksoftwares.focaai.application.port.out.AlarmeRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.domain.alarme.Alarme;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public final class GerenciarAlarmesUseCase implements GerenciarAlarmesPort {
  private final AlarmeRepositoryPort alarmes;
  private final RelogioPort relogio;
  private final ProgramarAvisosPort avisos;

  public GerenciarAlarmesUseCase(
      AlarmeRepositoryPort alarmes, RelogioPort relogio, ProgramarAvisosPort avisos) {
    this.alarmes = alarmes;
    this.relogio = relogio;
    this.avisos = avisos;
  }

  @Override
  public List<Alarme> listar() {
    return alarmes.todos();
  }

  @Override
  public Optional<Alarme> buscar(Id id) {
    return alarmes.buscar(id);
  }

  @Override
  public Id salvar(Id id, Titulo titulo, LocalTime hora, Recorrencia recorrencia) {
    var agora = relogio.agora();
    var alarme = id == null ? Alarme.novo(titulo, hora, recorrencia, agora) : exigir(id);
    if (id != null) alarme.revisar(titulo, hora, recorrencia, agora);
    guardar(alarme);
    return alarme.id();
  }

  @Override
  public void ligar(Id id, boolean ligado) {
    var alarme = exigir(id);
    if (ligado) alarme.ligar(relogio.agora());
    else alarme.desligar();
    guardar(alarme);
  }

  @Override
  public void excluir(Id id) {
    alarmes.excluir(id);
    avisos.programar();
  }

  private void guardar(Alarme alarme) {
    alarmes.salvar(alarme);
    avisos.programar();
  }

  private Alarme exigir(Id id) {
    return alarmes.buscar(id).orElseThrow(() -> new RegraVioladaException("Esse alarme não existe mais"));
  }
}
