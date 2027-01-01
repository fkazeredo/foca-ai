package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.application.port.in.DecisaoEmPauta;
import com.fksoftwares.focaai.application.port.in.Guardados;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.decisao.Avaliacao;
import com.fksoftwares.focaai.domain.decisao.Caminho;
import com.fksoftwares.focaai.domain.decisao.ComprasEmEspera;
import com.fksoftwares.focaai.domain.decisao.Parecer;
import com.fksoftwares.focaai.domain.decisao.PlanoSeVoltar;
import com.fksoftwares.focaai.domain.decisao.Reflexao;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;

/** Decidir com calma: as perguntas e as decisões guardadas. */
public final class CalmaViewModel {
  /** O que a aba Apoio mostra sobre decisões. */
  public static final class Painel {
    public final List<DecisaoEmPauta> decisoes;
    public final ComprasEmEspera compras;

    Painel(List<DecisaoEmPauta> decisoes, ComprasEmEspera compras) {
      this.decisoes = decisoes;
      this.compras = compras;
    }
  }

  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<Painel> painel = new MutableLiveData<>();
  private final MutableLiveData<DecisaoEmPauta> aberta = new MutableLiveData<>();
  private final MutableLiveData<Parecer> parecer = new MutableLiveData<>();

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

  public void carregar() {
    ambiente.ler(
        () -> new Painel(casos.decisoes.decisoes(), casos.decisoes.comprasEmEspera()),
        painel::postValue);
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

  /** @param sai a compra que dá lugar a esta, quando o limite está cheio; nula nos outros casos */
  public void esperar(
      String envio,
      Id decisao,
      Reflexao reflexao,
      int minutos,
      PlanoSeVoltar plano,
      Id sai,
      Runnable depois) {
    ambiente.umaVez(
        envio,
        () -> {
          if (sai == null) casos.decisoes.esperar(decisao, reflexao, minutos, plano);
          else casos.decisoes.trocar(sai, reflexao, minutos, plano);
        },
        () -> {
          if (reflexao.dilema().caminho() == Caminho.COMPRAR)
            ambiente.avisarOndeFicou(Guardados.Parte.DESEJOS);
          else ambiente.avisar(R.string.decisao_em_espera);
          depois.run();
        });
  }

  public void esperarMais(Id decisao, int dias, Runnable depois) {
    ambiente.fazer(
        () -> casos.decisoes.esperarMais(decisao, dias),
        avisando(R.string.resposta_guardada, depois));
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
        () -> casos.decisoes.responder(decisao, avaliacao),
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

  public void registrarPausa() {
    ambiente.fazer(casos.decisoes::registrarPausa, () -> {});
  }
}
