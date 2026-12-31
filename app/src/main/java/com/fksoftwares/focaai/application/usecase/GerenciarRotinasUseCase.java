package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.GerenciarRotinasPort;
import com.fksoftwares.focaai.application.port.in.ProgramarAvisosPort;
import com.fksoftwares.focaai.application.port.out.HistoricoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TransacaoPort;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.rotina.PlanoDeRotina;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public final class GerenciarRotinasUseCase implements GerenciarRotinasPort {
  private final RotinaRepositoryPort rotinas;
  private final HistoricoRepositoryPort historico;
  private final SequenciaDeRotinas sequencia;
  private final RelogioPort relogio;
  private final TransacaoPort transacao;
  private final ProgramarAvisosPort avisos;

  public GerenciarRotinasUseCase(
      RotinaRepositoryPort rotinas,
      HistoricoRepositoryPort historico,
      SequenciaDeRotinas sequencia,
      RelogioPort relogio,
      TransacaoPort transacao,
      ProgramarAvisosPort avisos) {
    this.rotinas = rotinas;
    this.historico = historico;
    this.sequencia = sequencia;
    this.relogio = relogio;
    this.transacao = transacao;
    this.avisos = avisos;
  }

  @Override
  public List<Rotina> listar() {
    return rotinas.todas();
  }

  @Override
  public Optional<Rotina> buscar(Id id) {
    return rotinas.buscar(id);
  }

  @Override
  public Id salvar(Id id, PlanoDeRotina plano) {
    var rotina = id == null ? Rotina.nova(plano) : exigir(id);
    if (id != null) rotina.revisar(plano);
    rotinas.salvar(rotina);
    avisos.programar();
    return rotina.id();
  }

  @Override
  public void concluir(Id id, LocalDate dia) {
    transacao.executar(
        () -> {
          var rotina = exigir(id);
          historico.registrar(rotina.concluir(dia, relogio.agora()));
          rotinas.salvar(rotina);
          sequencia.liberar(id, relogio.agora());
        });
    avisos.programar();
  }

  @Override
  public void reabrir(Id id, LocalDate dia) {
    transacao.executar(
        () -> {
          var rotina = exigir(id);
          rotina.reabrir(dia);
          rotinas.salvar(rotina);
          historico.sobre(id).stream()
              .filter(registro -> registro.tipo() == TipoDeRegistro.ROTINA_CONCLUIDA)
              .filter(registro -> registro.dia().equals(dia))
              .forEach(registro -> historico.excluir(registro.id()));
        });
    avisos.programar();
  }

  @Override
  public void pular(Id id, LocalDate dia) {
    alterar(id, rotina -> rotina.pular(dia));
    avisos.programar();
  }

  @Override
  public void pausar(Id id, boolean pausada) {
    alterar(id, pausada ? Rotina::pausar : Rotina::continuar);
    avisos.programar();
  }

  @Override
  public void alternarEtapa(Id id, LocalDate dia, int indice) {
    alterar(id, rotina -> rotina.alternarEtapa(dia, indice));
  }

  @Override
  public void excluir(Id id) {
    rotinas.excluir(id);
    avisos.programar();
  }

  private void alterar(Id id, Consumer<Rotina> mudanca) {
    var rotina = exigir(id);
    mudanca.accept(rotina);
    rotinas.salvar(rotina);
  }

  private Rotina exigir(Id id) {
    return rotinas.buscar(id).orElseThrow(() -> new RegraVioladaException("Essa rotina não existe mais"));
  }
}
