package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.GerenciarRegrasPort;
import com.fksoftwares.focaai.application.port.in.RegraEmUso;
import com.fksoftwares.focaai.application.port.out.DecisaoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RegraRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.TextosPort;
import com.fksoftwares.focaai.domain.decisao.Caminho;
import com.fksoftwares.focaai.domain.decisao.Retrospecto;
import com.fksoftwares.focaai.domain.regra.Exemplos;
import com.fksoftwares.focaai.domain.regra.Impulso;
import com.fksoftwares.focaai.domain.regra.Ocorrencia;
import com.fksoftwares.focaai.domain.regra.Ocorrencia.Desfecho;
import com.fksoftwares.focaai.domain.regra.Regra;
import com.fksoftwares.focaai.domain.regra.Sugestao;
import com.fksoftwares.focaai.domain.regra.SugestaoService;
import com.fksoftwares.focaai.domain.regra.Termos;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Virada;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public final class GerenciarRegrasUseCase implements GerenciarRegrasPort {
  private final RegraRepositoryPort repositorio;
  private final Combinados combinados;
  private final DecisaoRepositoryPort decisoes;
  private final RelogioPort relogio;

  public GerenciarRegrasUseCase(
      RegraRepositoryPort repositorio,
      TextosPort textos,
      DecisaoRepositoryPort decisoes,
      RelogioPort relogio) {
    this.repositorio = repositorio;
    this.combinados = new Combinados(repositorio, relogio, textos);
    this.decisoes = decisoes;
    this.relogio = relogio;
  }

  @Override
  public List<RegraEmUso> regras() {
    var ocorrencias = combinados.ocorrencias();
    return combinados.regras().todas().stream()
        .map(regra -> new RegraEmUso(regra, hoje(), ocorrencias))
        .collect(Collectors.toList());
  }

  @Override
  public void salvar(Id id, Termos termos) {
    var regras = combinados.regras();
    if (termos.ligada()) regras.aceitar(id, termos);
    if (id == null) repositorio.salvar(Regra.nova(termos));
    else mudar(id, regra -> regra.mudar(termos, hoje()));
  }

  @Override
  public void ligar(Id id, boolean sim) {
    var termos = combinados.regras().exigirRegra(id).termos(hoje()).orElseThrow();
    salvar(id, termos.ligada(sim));
  }

  @Override
  public void manter(Id id) {
    mudar(id, regra -> regra.manter(hoje()));
  }

  @Override
  public void apagar(Id id) {
    mudar(id, regra -> regra.apagar(hoje()));
  }

  private void mudar(Id id, Consumer<Regra> mudanca) {
    var regra = combinados.regras().exigirRegra(id);
    mudanca.accept(regra);
    repositorio.salvar(regra);
  }

  @Override
  public Optional<Sugestao> sugestao() {
    return new SugestaoService(exemplos())
        .sugerir(
            combinados.regras(),
            combinados.ocorrencias(),
            Retrospecto.de(decisoes.todas(), Caminho.COMPRAR).arrependimentos());
  }

  @Override
  public void aceitar(Sugestao sugestao) {
    salvar(sugestao.regra().orElse(null), sugestao.termos());
  }

  @Override
  public void recusar(Sugestao sugestao) {
    repositorio.registrar(
        Ocorrencia.de(
            Impulso.de(sugestao.termos().momento(), relogio.agora()),
            null,
            Desfecho.SUGESTAO_RECUSADA,
            ""));
  }

  @Override
  public Exemplos exemplos() {
    return combinados.exemplos();
  }

  private LocalDate hoje() {
    return Virada.dia(relogio.agora());
  }
}
