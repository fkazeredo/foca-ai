package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.GerenciarRotinasPort;
import com.fksoftwares.focaai.application.port.in.ProgramarAvisosPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TransacaoPort;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import com.fksoftwares.focaai.domain.shared.Titulo;
import com.fksoftwares.focaai.domain.shared.Virada;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public final class GerenciarRotinasUseCase implements GerenciarRotinasPort {
  private final RotinaRepositoryPort rotinas;
  private final ItemRepositoryPort itens;
  private final RelogioPort relogio;
  private final TransacaoPort transacao;
  private final ProgramarAvisosPort avisos;

  public GerenciarRotinasUseCase(
      RotinaRepositoryPort rotinas,
      ItemRepositoryPort itens,
      RelogioPort relogio,
      TransacaoPort transacao,
      ProgramarAvisosPort avisos) {
    this.rotinas = rotinas;
    this.itens = itens;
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
  public Id salvar(Id id, Titulo nome, Recorrencia dias) {
    var rotina =
        id == null ? Rotina.nova(nome, dias, Virada.dia(relogio.agora())) : exigir(id);
    if (id != null) rotina.revisar(nome, dias);
    return guardar(rotina);
  }

  @Override
  public void ligarEm(Id id, LocalDate dia, boolean ligada) {
    var rotina = exigir(id);
    rotina.ligarEm(dia, ligada);
    guardar(rotina);
  }

  @Override
  public void excluir(Id id) {
    transacao.executar(
        () -> {
          for (var item : itens.todos())
            if (item.plano().rotina().equals(Optional.of(id))) desprender(item.id());
          rotinas.excluir(id);
        });
    avisos.programar();
  }

  /** O que valia só em um dia continua; o que se repetia na rotina sai com ela. */
  private void desprender(Id id) {
    var item = itens.buscar(id).orElseThrow();
    if (item.plano().todaVez()) {
      itens.excluir(id);
      return;
    }
    item.revisar(item.plano().juntoDe(null));
    itens.salvar(item);
  }

  private Id guardar(Rotina rotina) {
    rotinas.salvar(rotina);
    avisos.programar();
    return rotina.id();
  }

  private Rotina exigir(Id id) {
    return rotinas
        .buscar(id)
        .orElseThrow(() -> new RegraVioladaException("Essa rotina não existe mais"));
  }
}
