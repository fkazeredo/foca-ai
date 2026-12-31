package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.agenda.Compromisso;
import com.fksoftwares.focaai.domain.agenda.PlanoDeCompromisso;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.util.List;

public final class AgendaViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<List<Dia>> dias = new MutableLiveData<>();
  private final MutableLiveData<Compromisso> compromisso = new MutableLiveData<>();

  AgendaViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<List<Dia>> dias() {
    return dias;
  }

  public LiveData<Compromisso> compromisso() {
    return compromisso;
  }

  public void carregar(Periodo periodo) {
    ambiente.ler(() -> casos.agenda.consultar(periodo), dias::postValue);
  }

  public void abrir(Id id) {
    compromisso.setValue(null);
    ambiente.ler(() -> casos.agenda.buscar(id).orElse(null), compromisso::postValue);
  }

  public void salvar(Id id, PlanoDeCompromisso plano, Runnable aoSalvar) {
    ambiente.fazer(() -> casos.agenda.salvar(id, plano), aoSalvar);
  }

  public void cancelarEm(Id id, LocalDate dia, Runnable aoConseguir) {
    ambiente.fazer(() -> casos.agenda.cancelarEm(id, dia), aoConseguir);
  }

  public void excluir(Id id, Runnable aoConseguir) {
    ambiente.fazer(() -> casos.agenda.excluir(id), aoConseguir);
  }
}
