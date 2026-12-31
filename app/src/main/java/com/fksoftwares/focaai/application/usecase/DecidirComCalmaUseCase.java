package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.DecidirComCalmaPort;
import com.fksoftwares.focaai.application.port.in.GerenciarItensPort;
import com.fksoftwares.focaai.application.port.out.HistoricoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.item.Detalhes;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Titulo;

public final class DecidirComCalmaUseCase implements DecidirComCalmaPort {
  private final GerenciarItensPort itens;
  private final HistoricoRepositoryPort historico;
  private final RelogioPort relogio;

  public DecidirComCalmaUseCase(
      GerenciarItensPort itens, HistoricoRepositoryPort historico, RelogioPort relogio) {
    this.itens = itens;
    this.historico = historico;
    this.relogio = relogio;
  }

  @Override
  public void guardar(Titulo nome, Dinheiro preco, int horas) {
    var quando = relogio.agora().plusHours(horas).withSecond(0).withNano(0);
    itens.salvar(
        null,
        PlanoDeItem.de(TipoDeItem.DESEJO, nome)
            .quando(Quando.em(quando.toLocalDate(), quando.toLocalTime()))
            .com(Detalhes.nenhum().custando(preco)));
  }

  @Override
  public void registrarPausa() {
    historico.registrar(Registro.de(TipoDeRegistro.PAUSA, "Um minuto", relogio.agora()));
  }
}
