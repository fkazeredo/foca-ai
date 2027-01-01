package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.aviso.Aviso;
import com.fksoftwares.focaai.domain.preferencia.Silencio;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** O Não perturbe. */
public final class SilencioViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<Optional<Silencio>> atual = new MutableLiveData<>();
  private final MutableLiveData<List<Aviso>> calados = new MutableLiveData<>();

  SilencioViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  /** Nulo enquanto ninguém leu. */
  public LiveData<Optional<Silencio>> atual() {
    return atual;
  }

  public LiveData<List<Aviso>> calados() {
    return calados;
  }

  public void carregar() {
    ambiente.ler(casos.silencio::atual, atual::postValue);
  }

  /** @param ate nulo para "até eu desligar" */
  public void prever(LocalDateTime ate) {
    ambiente.ler(() -> casos.silencio.oQueFicaCalado(ate), calados::postValue);
  }

  public void ligar(LocalDateTime ate, Runnable depois) {
    ambiente.fazer(
        () -> casos.silencio.ligar(ate),
        () -> {
          ambiente.avisar(R.string.nao_perturbe_ligado);
          depois.run();
        });
  }

  public void desligar(Runnable depois) {
    ambiente.fazer(
        casos.silencio::desligar,
        () -> {
          ambiente.avisar(R.string.nao_perturbe_desligado);
          depois.run();
        });
  }
}
