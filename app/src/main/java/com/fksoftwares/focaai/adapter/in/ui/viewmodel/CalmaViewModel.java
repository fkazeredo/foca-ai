package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.application.port.in.DecisaoEmPauta;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.decisao.Avaliacao;
import com.fksoftwares.focaai.domain.decisao.Parecer;
import com.fksoftwares.focaai.domain.decisao.PlanoSeVoltar;
import com.fksoftwares.focaai.domain.decisao.Reflexao;
import com.fksoftwares.focaai.domain.decisao.Regra;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;

/** Decidir com calma: as perguntas, as decisões guardadas e as regras da pessoa. */
public final class CalmaViewModel {
  /** O que a aba Apoio mostra sobre decisões. */
  public static final class Painel {
    public final List<DecisaoEmPauta> decisoes;
    public final List<Regra> regras;

    Painel(List<DecisaoEmPauta> decisoes, List<Regra> regras) {
      this.decisoes = decisoes;
      this.regras = regras;
    }
  }

  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<Painel> painel = new MutableLiveData<>();
  private final MutableLiveData<DecisaoEmPauta> aberta = new MutableLiveData<>();
  private final MutableLiveData<Parecer> parecer = new MutableLiveData<>();
  private final MutableLiveData<Dinheiro> regraSugerida = new MutableLiveData<>();

  CalmaViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<Painel> painel() {
    return painel;
  }

  public LiveData<DecisaoEmPauta> aberta() {
    return aberta;
  }

  public LiveData<Parecer> parecer() {
    return parecer;
  }

  /** O valor de uma regra que teria ajudado. Nulo quando não há o que sugerir. */
  public LiveData<Dinheiro> regraSugerida() {
    return regraSugerida;
  }

  public void sugestaoVista() {
    regraSugerida.setValue(null);
  }

  public void carregar() {
    ambiente.ler(
        () -> new Painel(casos.decisoes.decisoes(), casos.decisoes.regras()), painel::postValue);
  }

  public void abrir(Id decisao) {
    aberta.setValue(null);
    ambiente.ler(() -> casos.decisoes.buscar(decisao).orElse(null), aberta::postValue);
  }

  /** O parecer de uma decisão nunca aparece na seguinte. */
  public void esquecerParecer() {
    parecer.setValue(null);
  }

  /** @param decisao nula quando é uma decisão nova */
  public void avaliar(Id decisao, Reflexao reflexao) {
    parecer.setValue(null);
    ambiente.ler(() -> casos.decisoes.avaliar(decisao, reflexao), parecer::postValue);
  }

  public void esperar(
      String envio,
      Id decisao,
      Reflexao reflexao,
      int horas,
      PlanoSeVoltar plano,
      Runnable depois) {
    ambiente.umaVez(
        envio,
        () -> casos.decisoes.esperar(decisao, reflexao, horas, plano),
        avisando(R.string.decisao_em_espera, depois));
  }

  public void naoFazer(String envio, Id decisao, Reflexao reflexao, Runnable depois) {
    ambiente.umaVez(
        envio,
        () -> casos.decisoes.naoFazer(decisao, reflexao),
        avisando(R.string.decisao_guardada, depois));
  }

  public void fazer(
      String envio, Id decisao, Reflexao reflexao, String razao, Runnable depois) {
    ambiente.umaVez(
        envio,
        () -> casos.decisoes.fazer(decisao, reflexao, razao),
        avisando(R.string.decisao_guardada, depois));
  }

  public void desistir(Id decisao, Runnable depois) {
    ambiente.fazer(
        () -> casos.decisoes.desistir(decisao), avisando(R.string.decisao_guardada, depois));
  }

  public void responder(Id decisao, Avaliacao avaliacao, Runnable depois) {
    ambiente.fazer(
        () -> casos.decisoes.responder(decisao, avaliacao).ifPresent(regraSugerida::postValue),
        avisando(R.string.resposta_guardada, depois));
  }

  private Runnable avisando(@StringRes int recado, Runnable depois) {
    return () -> {
      ambiente.avisar(recado);
      depois.run();
    };
  }

  public void excluir(Id decisao, Runnable depois) {
    ambiente.fazer(() -> casos.decisoes.excluir(decisao), depois);
  }

  public void salvarRegra(Id regra, long centavos, int dias, Runnable depois) {
    ambiente.fazer(
        () -> casos.decisoes.salvarRegra(regra, Dinheiro.centavos(centavos), dias), depois);
  }

  public void excluirRegra(Id regra, Runnable depois) {
    ambiente.fazer(() -> casos.decisoes.excluirRegra(regra), depois);
  }

  public void registrarPausa() {
    ambiente.fazer(casos.decisoes::registrarPausa, () -> {});
  }
}
