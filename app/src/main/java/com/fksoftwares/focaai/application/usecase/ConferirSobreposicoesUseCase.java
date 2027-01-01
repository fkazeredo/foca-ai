package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.ConferirSobreposicoesPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.SobreposicaoRepositoryPort;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.dia.Sobreposicao;
import com.fksoftwares.focaai.domain.dia.SobreposicaoService;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class ConferirSobreposicoesUseCase implements ConferirSobreposicoesPort {
  private static final int DIAS_A_FRENTE = 7;

  private final ItemRepositoryPort itens;
  private final RotinaRepositoryPort rotinas;
  private final SobreposicaoRepositoryPort aceitas;
  private final RelogioPort relogio;
  private final SobreposicaoService sobreposicoes = new SobreposicaoService();

  public ConferirSobreposicoesUseCase(
      ItemRepositoryPort itens,
      RotinaRepositoryPort rotinas,
      SobreposicaoRepositoryPort aceitas,
      RelogioPort relogio) {
    this.itens = itens;
    this.rotinas = rotinas;
    this.aceitas = aceitas;
    this.relogio = relogio;
  }

  @Override
  public List<Sobreposicao> proximas() {
    var agora = relogio.agora();
    var hoje = agora.toLocalDate();
    var vistas = new HashSet<String>();
    return encontrar(Stream.iterate(hoje, dia -> dia.plusDays(1)).limit(DIAS_A_FRENTE)).stream()
        .filter(par -> !par.acabou(agora))
        .filter(par -> vistas.add(par.chave()))
        .collect(Collectors.toList());
  }

  @Override
  public List<Sobreposicao> em(Periodo periodo) {
    return encontrar(periodo.dias().stream());
  }

  private List<Sobreposicao> encontrar(Stream<LocalDate> dias) {
    var todos = itens.todos();
    var todas = new Rotinas(rotinas.todas());
    List<ItemDoDia> juntos =
        dias.flatMap(dia -> new Dia(dia, todos, todas).itens().stream())
            .collect(Collectors.toList());
    return sobreposicoes.encontrar(juntos, aceitas.aceitas());
  }

  @Override
  public void aceitar(Sobreposicao sobreposicao) {
    aceitas.aceitar(sobreposicao.chave());
  }
}
