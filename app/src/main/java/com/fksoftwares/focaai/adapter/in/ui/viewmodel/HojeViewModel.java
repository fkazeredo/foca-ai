package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.application.port.in.Hoje;
import com.fksoftwares.focaai.application.port.in.Replanejamento;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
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

  public void concluir(ItemDoDia item) {
    ambiente.fazer(
        () -> marcar(item, true),
        () -> {
          carregar();
          ambiente.avisar(
              "Feito: " + item.titulo(),
              () -> ambiente.fazer(() -> marcar(item, false), this::carregar));
        });
  }

  private void marcar(ItemDoDia item, boolean feito) {
    boolean tarefa = item.tipo() == ItemDoDia.Tipo.TAREFA;
    if (tarefa && feito) casos.tarefas.concluir(item.id());
    if (tarefa && !feito) casos.tarefas.reabrir(item.id());
    if (!tarefa && feito) casos.rotinas.concluir(item.id(), item.dia());
    if (!tarefa && !feito) casos.rotinas.reabrir(item.id(), item.dia());
  }

  public void concluirTarefa(Id id) {
    ambiente.fazer(
        () -> casos.tarefas.concluir(id),
        () -> {
          carregar();
          ambiente.avisar(
              "Tarefa concluída",
              () -> ambiente.fazer(() -> casos.tarefas.reabrir(id), this::carregar));
        });
  }

  public void mover(Id tarefa, LocalDate dia, LocalDate anterior) {
    ambiente.fazer(
        () -> casos.replanejar.mover(tarefa, dia),
        () -> {
          carregar();
          ambiente.avisar(
              "Dia alterado",
              () -> ambiente.fazer(() -> casos.replanejar.mover(tarefa, anterior), this::carregar));
        });
  }

  public void mostrarTudo() {
    ambiente.fazer(
        () -> casos.preferencias.salvar(casos.preferencias.ler().comEssencial(false)),
        this::carregar);
  }
}
