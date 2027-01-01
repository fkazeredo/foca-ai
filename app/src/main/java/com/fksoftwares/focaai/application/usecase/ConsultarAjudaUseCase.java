package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.Ajuda;
import com.fksoftwares.focaai.application.port.in.ConsultarAjudaPort;
import com.fksoftwares.focaai.application.port.in.ConsultarHojePort;
import com.fksoftwares.focaai.application.port.in.ReplanejarDiaPort;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.item.Impedimento;
import com.fksoftwares.focaai.domain.item.PrimeiroPassoService;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.item.Vocabulario;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class ConsultarAjudaUseCase implements ConsultarAjudaPort {
  private final ConsultarHojePort hoje;
  private final ReplanejarDiaPort replanejar;
  private final PrimeiroPassoService primeiroPasso;

  public ConsultarAjudaUseCase(
      ConsultarHojePort hoje, ReplanejarDiaPort replanejar, Vocabulario vocabulario) {
    this.hoje = hoje;
    this.replanejar = replanejar;
    this.primeiroPasso = new PrimeiroPassoService(vocabulario);
  }

  @Override
  public Ajuda consultar() {
    var dia = hoje.consultar();
    var plano = replanejar.avaliar();
    var data = dia.dia().data();
    var tarefas =
        Stream.concat(
                dia.dia().quandoDer().stream(),
                dia.deAntes().stream().map(item -> new ItemDoDia(item, data)))
            .filter(item -> item.tipo() == TipoDeItem.TAREFA)
            .sorted(ItemDoDia.POR_RELEVANCIA)
            .collect(Collectors.toList());
    var passo =
        tarefas.stream()
            .findFirst()
            .map(
                item ->
                    primeiroPasso
                        .sugerir(item.item(), item.dia(), Impedimento.POR_ONDE_COMECAR)
                        .get(0))
            .orElse(null);
    return new Ajuda(dia, plano, tarefas, passo);
  }
}
