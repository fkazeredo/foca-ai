package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.application.port.in.DiaDeFeriado;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class AgendaViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<List<Dia>> dias = new MutableLiveData<>();
  private final MutableLiveData<DiaDeFeriado> feriado = new MutableLiveData<>();

  AgendaViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<List<Dia>> dias() {
    return dias;
  }

  public LiveData<DiaDeFeriado> feriado() {
    return feriado;
  }

  public void abrirFeriado(LocalDate dia) {
    ambiente.ler(() -> casos.feriados.consultar(dia), feriado::postValue);
  }

  /** O próximo dia aberto começa do zero. */
  public void fecharFeriado() {
    feriado.setValue(null);
  }

  /** @param rotinas as que valem no feriado, ou nulo para não mudar nada no dia */
  public void marcarFeriado(
      String envio, LocalDate dia, Set<Id> rotinas, Runnable aoConseguir) {
    ambiente.umaVez(
        envio,
        () -> casos.feriados.marcar(dia, Optional.ofNullable(rotinas)),
        () -> {
          ambiente.avisar(R.string.feriado_marcado);
          aoConseguir.run();
        });
  }

  public void desmarcarFeriado(LocalDate dia, Runnable aoConseguir) {
    ambiente.fazer(() -> casos.feriados.desmarcar(dia), aoConseguir);
  }

  public void carregar(Periodo periodo) {
    ambiente.ler(() -> casos.agenda.consultar(periodo), dias::postValue);
  }
}
