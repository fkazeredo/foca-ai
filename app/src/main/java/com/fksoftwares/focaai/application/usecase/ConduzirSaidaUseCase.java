package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.ConduzirSaidaPort;
import com.fksoftwares.focaai.application.port.in.ProgramarAvisosPort;
import com.fksoftwares.focaai.application.port.out.HistoricoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.SaidaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TransacaoPort;
import com.fksoftwares.focaai.domain.saida.Orcamento;
import com.fksoftwares.focaai.domain.saida.Saida;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import java.time.LocalTime;
import java.util.Optional;

public final class ConduzirSaidaUseCase implements ConduzirSaidaPort {
  private final SaidaRepositoryPort saidas;
  private final HistoricoRepositoryPort historico;
  private final RelogioPort relogio;
  private final TransacaoPort transacao;
  private final ProgramarAvisosPort avisos;

  public ConduzirSaidaUseCase(
      SaidaRepositoryPort saidas,
      HistoricoRepositoryPort historico,
      RelogioPort relogio,
      TransacaoPort transacao,
      ProgramarAvisosPort avisos) {
    this.saidas = saidas;
    this.historico = historico;
    this.relogio = relogio;
    this.transacao = transacao;
    this.avisos = avisos;
  }

  @Override
  public Optional<Saida> atual() {
    return saidas.aberta();
  }

  @Override
  public Optional<Saida> ultima() {
    return saidas.ultima();
  }

  @Override
  public void iniciar(
      Orcamento orcamento, LocalTime volta, String combinado, int minutosEntreLembretes) {
    RegraVioladaException.exigir(saidas.aberta().isEmpty(), Frase.ERRO_RUA_LIGADO);
    saidas.salvar(
        Saida.iniciar(orcamento, volta, combinado, minutosEntreLembretes, relogio.agora()));
    avisos.programar();
  }

  @Override
  public void gastar(Id recibo, Dinheiro valor) {
    var saida = exigir();
    saida.gastar(recibo, valor);
    saidas.salvar(saida);
  }

  @Override
  public void desfazerUltimoGasto() {
    var saida = exigir();
    saida.desfazerUltimoGasto();
    saidas.salvar(saida);
  }

  @Override
  public void encerrar() {
    transacao.executar(
        () -> {
          var saida = exigir();
          historico.registrar(saida.encerrar(relogio.agora()));
          saidas.encerrar(saida);
        });
    avisos.programar();
  }

  private Saida exigir() {
    return saidas.aberta().orElseThrow(() -> new RegraVioladaException(Frase.ERRO_RUA_DESLIGADO));
  }
}
