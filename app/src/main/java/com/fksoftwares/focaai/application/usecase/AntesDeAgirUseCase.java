package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.AntesDeAgirPort;
import com.fksoftwares.focaai.application.port.in.GerenciarItensPort;
import com.fksoftwares.focaai.application.port.out.RegraRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.TextosPort;
import com.fksoftwares.focaai.domain.regra.Freada;
import com.fksoftwares.focaai.domain.regra.FreioService;
import com.fksoftwares.focaai.domain.regra.Impulso;
import com.fksoftwares.focaai.domain.regra.Momento;
import com.fksoftwares.focaai.domain.regra.Ocorrencia;
import com.fksoftwares.focaai.domain.regra.Ocorrencia.Desfecho;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import java.util.Optional;

public final class AntesDeAgirUseCase implements AntesDeAgirPort {
  private final RegraRepositoryPort repositorio;
  private final Combinados combinados;
  private final GerenciarItensPort itens;
  private final RelogioPort relogio;
  private final FreioService freio = new FreioService();

  public AntesDeAgirUseCase(
      RegraRepositoryPort repositorio,
      TextosPort textos,
      GerenciarItensPort itens,
      RelogioPort relogio) {
    this.repositorio = repositorio;
    this.combinados = new Combinados(repositorio, relogio, textos);
    this.itens = itens;
    this.relogio = relogio;
  }

  @Override
  public Impulso impulso(Momento momento) {
    return Impulso.de(momento, relogio.agora());
  }

  @Override
  public Optional<Freada> avaliar(Impulso impulso) {
    return freio.avaliar(impulso, combinados.regras(), combinados.ocorrencias());
  }

  @Override
  public void passar(Impulso impulso) {
    repositorio.registrar(Ocorrencia.de(impulso, null, Desfecho.LIVRE, ""));
  }

  @Override
  public void seguir(Impulso impulso) {
    registrar(impulso, exigir(impulso), Desfecho.SEGUIDA, "");
    if (impulso.momento() == Momento.LAZER || impulso.momento() == Momento.DORMIR)
      impulso.item().ifPresent(item -> itens.concluir(item, impulso.dia().orElseThrow()));
  }

  @Override
  public void abrirExcecao(Impulso impulso, String motivo) {
    var freada = exigir(impulso);
    RegraVioladaException.exigir(
        freada.saida() != Freada.Saida.NENHUMA, Frase.ERRO_SEM_EXCECAO);
    registrar(
        impulso,
        freada,
        freada.saida() == Freada.Saida.EXCECAO ? Desfecho.EXCECAO : Desfecho.FORA,
        motivo);
  }

  @Override
  public void relatarImprevisto(Impulso impulso, String oQueHouve) {
    var freada = exigir(impulso);
    RegraVioladaException.exigir(
        freada.aceitaImprevisto() && !oQueHouve.isBlank(), Frase.ERRO_IMPREVISTO_SEM_RELATO);
    registrar(impulso, freada, Desfecho.IMPREVISTO, oQueHouve);
  }

  private void registrar(Impulso impulso, Freada freada, Desfecho desfecho, String nota) {
    repositorio.registrar(Ocorrencia.de(impulso, freada.regra(), desfecho, nota));
  }

  private Freada exigir(Impulso impulso) {
    return avaliar(impulso)
        .orElseThrow(() -> new RegraVioladaException(Frase.ERRO_REGRA_SUMIU));
  }
}
