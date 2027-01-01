package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.application.port.in.Guardados;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.shared.Id;

/** As listas, as ideias e o que está sem data. */
public final class GuardadosViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<Guardados> estado = new MutableLiveData<>();

  GuardadosViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<Guardados> estado() {
    return estado;
  }

  public void carregar() {
    ambiente.ler(casos.guardados::consultar, estado::postValue);
  }

  public void concluir(ItemDoDia item) {
    ambiente.item.concluir(item, this::carregar);
  }

  public void alternar(ItemDoDia lista, int indice) {
    mudar(() -> casos.itens.alternarEtapa(lista.id(), lista.dia(), indice));
  }

  public void virarTarefa(Id distracao) {
    mudar(() -> casos.foco.virarTarefa(distracao));
  }

  public void descartarDistracao(Id distracao) {
    mudar(() -> casos.foco.descartarDistracao(distracao));
  }

  /** Depois de qualquer mudança, para os botões de Hoje não ficarem parados no tempo. */
  void recarregar() {
    if (estado.getValue() != null) carregar();
  }

  private void mudar(Runnable acao) {
    ambiente.fazer(acao, this::carregar);
  }
}
