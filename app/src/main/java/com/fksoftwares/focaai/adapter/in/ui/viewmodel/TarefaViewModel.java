package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.tarefa.PlanoDeTarefa;
import com.fksoftwares.focaai.domain.tarefa.Tarefa;

public final class TarefaViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<Tarefa> tarefa = new MutableLiveData<>();

  TarefaViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<Tarefa> tarefa() {
    return tarefa;
  }

  public void abrir(Id id) {
    tarefa.setValue(null);
    recarregar(id);
  }

  private void recarregar(Id id) {
    ambiente.ler(() -> casos.tarefas.buscar(id).orElse(null), tarefa::postValue);
  }

  public void salvar(Id id, PlanoDeTarefa plano, Runnable aoSalvar) {
    ambiente.fazer(() -> casos.tarefas.salvar(id, plano), aoSalvar);
  }

  public void alternarEtapa(Id id, int indice) {
    ambiente.fazer(() -> casos.tarefas.alternarEtapa(id, indice), () -> recarregar(id));
  }

  public void fixar(Id id, boolean fixada) {
    ambiente.fazer(() -> casos.tarefas.fixar(id, fixada), () -> recarregar(id));
  }

  public void comecarPor(Id id, String passo, Runnable aoConseguir) {
    ambiente.fazer(() -> casos.tarefas.comecarPor(id, passo), aoConseguir);
  }

  public void concluir(Id id, Runnable aoConseguir) {
    ambiente.fazer(
        () -> casos.tarefas.concluir(id),
        () -> {
          aoConseguir.run();
          ambiente.avisar(
              "Tarefa concluída", () -> ambiente.fazer(() -> casos.tarefas.reabrir(id), aoConseguir));
        });
  }

  public void reabrir(Id id) {
    ambiente.fazer(() -> casos.tarefas.reabrir(id), () -> recarregar(id));
  }

  public void excluir(Id id, Runnable aoConseguir) {
    ambiente.fazer(() -> casos.tarefas.excluir(id), aoConseguir);
  }

  public void ajustarEstimativa(Id id, int minutos, Runnable aoConseguir) {
    ambiente.fazer(() -> casos.tarefas.ajustarEstimativa(id, minutos), aoConseguir);
  }
}
