package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.historico.Periodo;
import java.util.List;

public final class AgendaViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<List<Dia>> dias = new MutableLiveData<>();

  AgendaViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<List<Dia>> dias() {
    return dias;
  }

  public void carregar(Periodo periodo) {
    ambiente.ler(() -> casos.agenda.consultar(periodo), dias::postValue);
  }
}
