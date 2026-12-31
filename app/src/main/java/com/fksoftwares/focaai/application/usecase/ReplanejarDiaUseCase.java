package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.GerenciarItensPort;
import com.fksoftwares.focaai.application.port.in.Replanejamento;
import com.fksoftwares.focaai.application.port.in.ReplanejarDiaPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Virada;
import java.time.LocalDate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class ReplanejarDiaUseCase implements ReplanejarDiaPort {
  private final GerenciarItensPort itens;
  private final RotinaRepositoryPort rotinas;
  private final RelogioPort relogio;

  public ReplanejarDiaUseCase(
      GerenciarItensPort itens, RotinaRepositoryPort rotinas, RelogioPort relogio) {
    this.itens = itens;
    this.rotinas = rotinas;
    this.relogio = relogio;
  }

  @Override
  public Replanejamento avaliar() {
    var agora = relogio.agora();
    var hoje = Virada.dia(agora);
    var dia = new Dia(hoje, itens.listar(), new Rotinas(rotinas.todas()));
    var deAntes =
        itens.listar().stream()
            .filter(item -> item.atrasado(hoje))
            .map(item -> new ItemDoDia(item, hoje));
    var deHoje =
        Stream.concat(dia.faltaConfirmar(agora).stream(), dia.quandoDer().stream())
            .filter(item -> !item.item().plano().repete());
    return new Replanejamento(
        agora, dia.livreAte(agora), Stream.concat(deAntes, deHoje).collect(Collectors.toList()));
  }

  @Override
  public void mover(Id item, LocalDate dia) {
    itens.mudarDeDia(item, dia);
  }
}
