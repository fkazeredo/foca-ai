package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Reúne os ViewModels de uma execução do app: a real ou a demonstração. */
public final class Ambiente extends ViewModel {
  private final Executor segundoPlano;
  private final Executor telaPrincipal;
  private final MutableLiveData<Recado> recado = new MutableLiveData<>();

  public final HojeViewModel hoje;
  public final AgendaViewModel agenda;
  public final ListasViewModel listas;
  public final TarefaViewModel tarefa;
  public final RotinaViewModel rotina;
  public final FocoViewModel foco;
  public final RuaViewModel rua;
  public final HistoricoViewModel historico;
  public final AjustesViewModel ajustes;

  public Ambiente(CasosDeUso casos, Executor segundoPlano, Executor telaPrincipal) {
    this.segundoPlano = segundoPlano;
    this.telaPrincipal = telaPrincipal;
    hoje = new HojeViewModel(this, casos);
    agenda = new AgendaViewModel(this, casos);
    listas = new ListasViewModel(this, casos);
    tarefa = new TarefaViewModel(this, casos);
    rotina = new RotinaViewModel(this, casos);
    foco = new FocoViewModel(this, casos);
    rua = new RuaViewModel(this, casos);
    historico = new HistoricoViewModel(this, casos);
    ajustes = new AjustesViewModel(this, casos);
  }

  public LiveData<Recado> recado() {
    return recado;
  }

  public void recadoVisto() {
    recado.setValue(null);
  }

  void avisar(String texto) {
    recado.postValue(new Recado(texto, null));
  }

  void avisar(String texto, Runnable desfazer) {
    recado.postValue(new Recado(texto, desfazer));
  }

  /** Grava fora da tela. Em caso de recusa, explica e não chama o passo seguinte. */
  void fazer(Runnable acao, Runnable aoConseguir) {
    segundoPlano.execute(
        () -> {
          try {
            acao.run();
          } catch (RegraVioladaException recusa) {
            avisar(recusa.getMessage());
            return;
          } catch (RuntimeException falha) {
            avisar("Não consegui salvar. Tente de novo.");
            return;
          }
          telaPrincipal.execute(aoConseguir);
        });
  }

  <T> void ler(Supplier<T> consulta, Consumer<T> destino) {
    segundoPlano.execute(() -> destino.accept(consulta.get()));
  }
}
