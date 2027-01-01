package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.DecidirComCalmaPort;
import com.fksoftwares.focaai.application.port.in.DecisaoEmPauta;
import com.fksoftwares.focaai.application.port.in.ProgramarAvisosPort;
import com.fksoftwares.focaai.application.port.out.DecisaoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.HistoricoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RegraRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.SaidaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TextosPort;
import com.fksoftwares.focaai.application.port.out.TransacaoPort;
import com.fksoftwares.focaai.domain.decisao.Avaliacao;
import com.fksoftwares.focaai.domain.decisao.ComprasEmEspera;
import com.fksoftwares.focaai.domain.decisao.Contexto;
import com.fksoftwares.focaai.domain.decisao.Decisao;
import com.fksoftwares.focaai.domain.decisao.Parecer;
import com.fksoftwares.focaai.domain.decisao.ParecerService;
import com.fksoftwares.focaai.domain.decisao.PlanoSeVoltar;
import com.fksoftwares.focaai.domain.decisao.Reflexao;
import com.fksoftwares.focaai.domain.decisao.Retrospecto;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.saida.Saida;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class DecidirComCalmaUseCase implements DecidirComCalmaPort {
  private final DecisaoRepositoryPort decisoes;
  private final Combinados combinados;
  private final SaidaRepositoryPort saidas;
  private final HistoricoRepositoryPort historico;
  private final RelogioPort relogio;
  private final TransacaoPort transacao;
  private final ProgramarAvisosPort avisos;
  private final ParecerService parecer = new ParecerService();

  public DecidirComCalmaUseCase(
      DecisaoRepositoryPort decisoes,
      RegraRepositoryPort regras,
      TextosPort textos,
      SaidaRepositoryPort saidas,
      HistoricoRepositoryPort historico,
      RelogioPort relogio,
      TransacaoPort transacao,
      ProgramarAvisosPort avisos) {
    this.decisoes = decisoes;
    this.combinados = new Combinados(regras, relogio, textos);
    this.saidas = saidas;
    this.historico = historico;
    this.relogio = relogio;
    this.transacao = transacao;
    this.avisos = avisos;
  }

  @Override
  public Parecer avaliar(Id decisao, Reflexao reflexao) {
    return parecer.avaliar(reflexao, contexto(decisao, reflexao));
  }

  private Contexto contexto(Id decisao, Reflexao reflexao) {
    var dilema = reflexao.dilema();
    int esperados = decisao == null ? 0 : exigir(decisao).minutosAte(relogio.agora());
    return Contexto.de(
            combinados.regras().para(dilema.impulso(relogio.agora())),
            Retrospecto.de(decisoes.todas(), dilema.caminho()))
        .naRua(
            saidas
                .aberta()
                .filter(saida -> saida.orcamento().temLimite())
                .map(Saida::disponivel))
        .tendoEsperado(esperados);
  }

  @Override
  public void esperar(Id decisao, Reflexao reflexao, int minutos, PlanoSeVoltar plano) {
    int espera = Math.max(minutos, minimoDeEspera(decisao, reflexao));
    escolher(
        decisao,
        reflexao,
        d -> {
          var registro = d.esperar(espera, plano, relogio.agora());
          comprasEmEspera().receber(d);
          return registro;
        });
  }

  /** Quem não está bem não precisa de regra: a decisão só espera. */
  private int minimoDeEspera(Id decisao, Reflexao reflexao) {
    return reflexao.naoEstaBem() ? 0 : parecer.minimo(reflexao, contexto(decisao, reflexao));
  }

  @Override
  public void trocar(Id sai, Reflexao entra, int minutos, PlanoSeVoltar plano) {
    transacao.executar(
        () -> {
          desistir(sai);
          esperar(null, entra, minutos, plano);
        });
  }

  @Override
  public void esperarMais(Id id, int dias) {
    var decisao = exigir(id);
    decisao.esperarMais(dias, relogio.agora());
    decisoes.salvar(decisao);
    avisos.programar();
  }

  @Override
  public ComprasEmEspera comprasEmEspera() {
    return ComprasEmEspera.de(decisoes.todas());
  }

  @Override
  public void naoFazer(Id decisao, Reflexao reflexao) {
    escolher(decisao, reflexao, d -> d.naoFazer(relogio.agora()));
  }

  @Override
  public void fazer(Id decisao, Reflexao reflexao, String razao) {
    escolher(decisao, reflexao, d -> d.fazer(razao, relogio.agora()));
  }

  @Override
  public void desistir(Id decisao) {
    gravar(exigir(decisao), d -> d.naoFazer(relogio.agora()));
  }

  private void escolher(Id id, Reflexao reflexao, Function<Decisao, Registro> escolha) {
    var agora = relogio.agora();
    var decisao = id == null ? Decisao.sobre(reflexao, agora) : exigir(id);
    if (id != null) decisao.refletirDeNovo(reflexao, agora);
    gravar(decisao, escolha);
  }

  private void gravar(Decisao decisao, Function<Decisao, Registro> escolha) {
    transacao.executar(
        () -> {
          historico.registrar(escolha.apply(decisao));
          decisoes.salvar(decisao);
        });
    avisos.programar();
  }

  @Override
  public void responder(Id id, Avaliacao avaliacao) {
    var decisao = exigir(id);
    decisao.avaliar(avaliacao, relogio.agora());
    decisoes.salvar(decisao);
    avisos.programar();
  }

  @Override
  public List<DecisaoEmPauta> decisoes() {
    var agora = relogio.agora();
    var regras = combinados.regras();
    return decisoes.todas().stream()
        .map(decisao -> DecisaoEmPauta.de(decisao, regras, agora))
        .sorted(
            Comparator.comparing(DecisaoEmPauta::fase)
                .thenComparing(pauta -> pauta.decisao().quando(), Comparator.reverseOrder()))
        .collect(Collectors.toList());
  }

  @Override
  public Optional<DecisaoEmPauta> buscar(Id decisao) {
    return decisoes
        .buscar(decisao)
        .map(achada -> DecisaoEmPauta.de(achada, combinados.regras(), relogio.agora()));
  }

  @Override
  public void excluir(Id decisao) {
    decisoes.excluir(decisao);
    avisos.programar();
  }

  @Override
  public void registrarPausa() {
    historico.registrar(Registro.de(TipoDeRegistro.PAUSA, "", relogio.agora()));
  }

  private Decisao exigir(Id id) {
    return decisoes
        .buscar(id)
        .orElseThrow(() -> new RegraVioladaException(Frase.ERRO_DECISAO_SUMIU));
  }
}
