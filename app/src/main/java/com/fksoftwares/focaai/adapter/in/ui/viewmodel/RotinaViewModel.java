package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.rotina.PlanoDeRotina;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.util.List;

public final class RotinaViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<Rotina> rotina = new MutableLiveData<>();
  private final MutableLiveData<List<Rotina>> outras = new MutableLiveData<>();

  RotinaViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<Rotina> rotina() {
    return rotina;
  }

  /** Rotinas que podem vir antes desta em uma sequência. */
  public LiveData<List<Rotina>> outras() {
    return outras;
  }

  public void abrir(Id id) {
    rotina.setValue(null);
    recarregar(id);
  }

  public void listarOutras() {
    ambiente.ler(casos.rotinas::listar, outras::postValue);
  }

  private void recarregar(Id id) {
    ambiente.ler(() -> casos.rotinas.buscar(id).orElse(null), rotina::postValue);
  }

  public void salvar(Id id, PlanoDeRotina plano, Runnable aoSalvar) {
    ambiente.fazer(() -> casos.rotinas.salvar(id, plano), aoSalvar);
  }

  public void alternarEtapa(Id id, LocalDate dia, int indice) {
    ambiente.fazer(() -> casos.rotinas.alternarEtapa(id, dia, indice), () -> recarregar(id));
  }

  public void concluir(Id id, LocalDate dia, Runnable aoConseguir) {
    ambiente.fazer(() -> casos.rotinas.concluir(id, dia), aoConseguir);
  }

  public void reabrir(Id id, LocalDate dia) {
    ambiente.fazer(() -> casos.rotinas.reabrir(id, dia), () -> recarregar(id));
  }

  public void pular(Id id, LocalDate dia, Runnable aoConseguir) {
    ambiente.fazer(() -> casos.rotinas.pular(id, dia), aoConseguir);
  }

  public void pausar(Id id, boolean pausada) {
    ambiente.fazer(() -> casos.rotinas.pausar(id, pausada), () -> recarregar(id));
  }

  public void excluir(Id id, Runnable aoConseguir) {
    ambiente.fazer(() -> casos.rotinas.excluir(id), aoConseguir);
  }
}
