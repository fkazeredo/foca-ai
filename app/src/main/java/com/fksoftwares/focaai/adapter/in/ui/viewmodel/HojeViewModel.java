package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.application.port.in.Hoje;
import com.fksoftwares.focaai.application.port.in.Replanejamento;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.item.Acao;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;

public final class HojeViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<Hoje> estado = new MutableLiveData<>();
  private final MutableLiveData<Replanejamento> replanejamento = new MutableLiveData<>();

  HojeViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<Hoje> estado() {
    return estado;
  }

  public LiveData<Replanejamento> replanejamento() {
    return replanejamento;
  }

  public void carregar() {
    ambiente.ler(casos.hoje::consultar, estado::postValue);
    ambiente.ler(casos.replanejar::avaliar, replanejamento::postValue);
  }

  /** Refaz tudo do zero, quando a pessoa puxa a tela: os avisos programados e o que aparece. */
  public void atualizar() {
    ambiente.fazer(casos.programarAvisos::programar, this::carregar);
  }

  public void concluir(ItemDoDia item) {
    ambiente.item.concluir(item, this::carregar);
  }

  public void adiar(ItemDoDia item, Acao acao, @StringRes int recado) {
    ambiente.item.adiar(item, acao, recado, this::carregar);
  }

  public void religar(Rotina rotina, LocalDate dia) {
    ambiente.fazer(() -> casos.rotinas.ligarEm(rotina.id(), dia, true), this::carregar);
  }

  public void mover(Id tarefa, LocalDate dia, LocalDate anterior) {
    ambiente.fazer(
        () -> casos.replanejar.mover(tarefa, dia),
        () -> {
          carregar();
          ambiente.avisar(
              () -> ambiente.fazer(() -> casos.replanejar.mover(tarefa, anterior), this::carregar),
              R.string.dia_alterado);
        });
  }

  public void mostrarTudo() {
    ambiente.fazer(
        () -> casos.preferencias.salvar(casos.preferencias.ler().comPoucaEnergiaEm(null)),
        this::carregar);
  }
}
