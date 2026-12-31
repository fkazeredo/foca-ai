package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.DecidirComprasPort;
import com.fksoftwares.focaai.application.port.in.ProgramarAvisosPort;
import com.fksoftwares.focaai.application.port.out.DesejoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.HistoricoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.TransacaoPort;
import com.fksoftwares.focaai.domain.decisao.Desejo;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

public final class DecidirComprasUseCase implements DecidirComprasPort {
  private final DesejoRepositoryPort desejos;
  private final HistoricoRepositoryPort historico;
  private final RelogioPort relogio;
  private final TransacaoPort transacao;
  private final ProgramarAvisosPort avisos;

  public DecidirComprasUseCase(
      DesejoRepositoryPort desejos,
      HistoricoRepositoryPort historico,
      RelogioPort relogio,
      TransacaoPort transacao,
      ProgramarAvisosPort avisos) {
    this.desejos = desejos;
    this.historico = historico;
    this.relogio = relogio;
    this.transacao = transacao;
    this.avisos = avisos;
  }

  @Override
  public List<Desejo> esperando() {
    return desejos.todos().stream().filter(Desejo::esperando).collect(Collectors.toList());
  }

  @Override
  public void guardar(Titulo nome, Dinheiro preco, int horas) {
    desejos.salvar(Desejo.guardar(nome, preco, horas, relogio.agora()));
    avisos.programar();
  }

  @Override
  public void adiar(Id id, int horas) {
    decidir(id, (desejo, agora) -> desejo.adiar(horas, agora));
  }

  @Override
  public void desistir(Id id) {
    decidir(id, Desejo::desistir);
  }

  @Override
  public void comprar(Id id) {
    decidir(id, Desejo::comprar);
  }

  @Override
  public void registrarPausa() {
    historico.registrar(Registro.de(TipoDeRegistro.PAUSA, "Um minuto", relogio.agora()));
  }

  private void decidir(Id id, BiFunction<Desejo, LocalDateTime, Registro> decisao) {
    transacao.executar(
        () -> {
          var desejo =
              desejos
                  .buscar(id)
                  .orElseThrow(() -> new RegraVioladaException("Essa compra não existe mais"));
          historico.registrar(decisao.apply(desejo, relogio.agora()));
          desejos.salvar(desejo);
        });
    avisos.programar();
  }
}
