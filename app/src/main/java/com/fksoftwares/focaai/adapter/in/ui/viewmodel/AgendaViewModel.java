package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.application.port.in.Achado;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.Sobreposicao;
import com.fksoftwares.focaai.domain.historico.Periodo;
import java.util.List;

public final class AgendaViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<List<Dia>> dias = new MutableLiveData<>();
  private final MutableLiveData<List<Sobreposicao>> sobreposicoes = new MutableLiveData<>();
  private final MutableLiveData<List<Achado>> achados = new MutableLiveData<>(List.of());
  private volatile Periodo aberto;

  AgendaViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<List<Dia>> dias() {
    return dias;
  }

  public LiveData<List<Sobreposicao>> sobreposicoes() {
    return sobreposicoes;
  }

  public LiveData<List<Achado>> achados() {
    return achados;
  }

  public void procurar(String nome) {
    ambiente.ler(() -> casos.agenda.procurar(nome), achados::postValue);
  }

  public void carregar(Periodo periodo) {
    aberto = periodo;
    ambiente.ler(() -> casos.agenda.consultar(periodo), dias::postValue);
    ambiente.ler(() -> casos.sobreposicoes.em(periodo), sobreposicoes::postValue);
  }

  /** Depois de qualquer mudança, para a aba não ficar parada no tempo. */
  void recarregar() {
    if (aberto != null) carregar(aberto);
  }
}
