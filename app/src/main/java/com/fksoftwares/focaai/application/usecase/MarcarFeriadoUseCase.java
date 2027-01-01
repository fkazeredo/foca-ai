package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.DiaDeFeriado;
import com.fksoftwares.focaai.application.port.in.MarcarFeriadoPort;
import com.fksoftwares.focaai.application.port.in.ProgramarAvisosPort;
import com.fksoftwares.focaai.application.port.out.FeriadoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TransacaoPort;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

public final class MarcarFeriadoUseCase implements MarcarFeriadoPort {
  private final FeriadoRepositoryPort feriados;
  private final RotinaRepositoryPort rotinas;
  private final ItemRepositoryPort itens;
  private final TransacaoPort transacao;
  private final ProgramarAvisosPort avisos;

  public MarcarFeriadoUseCase(
      FeriadoRepositoryPort feriados,
      RotinaRepositoryPort rotinas,
      ItemRepositoryPort itens,
      TransacaoPort transacao,
      ProgramarAvisosPort avisos) {
    this.feriados = feriados;
    this.rotinas = rotinas;
    this.itens = itens;
    this.transacao = transacao;
    this.avisos = avisos;
  }

  @Override
  public DiaDeFeriado consultar(LocalDate dia) {
    var todas = rotinas.todas();
    var todos = itens.todos();
    return new DiaDeFeriado(
        new Dia(dia, todos, new Rotinas(todas)), feriados.todos().contains(dia), todas, todos);
  }

  @Override
  public void marcar(LocalDate dia, Optional<Set<Id>> escolhidas) {
    transacao.executar(
        () -> {
          if (escolhidas.isPresent()) valerem(dia, escolhidas.get());
          else if (feriados.todos().contains(dia)) voltarAoNormal(dia);
          feriados.salvar(dia);
        });
    avisos.programar();
  }

  @Override
  public void desmarcar(LocalDate dia) {
    transacao.executar(
        () -> {
          voltarAoNormal(dia);
          feriados.excluir(dia);
        });
    avisos.programar();
  }

  private void valerem(LocalDate dia, Set<Id> escolhidas) {
    for (var rotina : rotinas.todas()) {
      rotina.ligarEm(dia, escolhidas.contains(rotina.id()));
      rotinas.salvar(rotina);
    }
  }

  private void voltarAoNormal(LocalDate dia) {
    for (var rotina : rotinas.todas()) {
      rotina.comoDeCostume(dia);
      rotinas.salvar(rotina);
    }
  }
}
