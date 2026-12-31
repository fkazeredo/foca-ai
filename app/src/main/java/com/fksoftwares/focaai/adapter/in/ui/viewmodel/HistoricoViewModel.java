package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.diario.Observacao;
import com.fksoftwares.focaai.domain.diario.RegistroDoDia;
import com.fksoftwares.focaai.domain.historico.Panorama;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.historico.SugestaoDeEstimativa;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

public final class HistoricoViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<Panorama> panorama = new MutableLiveData<>();
  private final MutableLiveData<List<SugestaoDeEstimativa>> sugestoes = new MutableLiveData<>();
  private final MutableLiveData<List<RegistroDoDia>> dias = new MutableLiveData<>();
  private final MutableLiveData<List<Observacao>> observacoes = new MutableLiveData<>();

  HistoricoViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<Panorama> panorama() {
    return panorama;
  }

  public LiveData<List<SugestaoDeEstimativa>> sugestoes() {
    return sugestoes;
  }

  public LiveData<List<RegistroDoDia>> dias() {
    return dias;
  }

  public LiveData<List<Observacao>> observacoes() {
    return observacoes;
  }

  public void carregar(Periodo periodo) {
    ambiente.ler(() -> casos.historico.consultar(periodo), panorama::postValue);
    ambiente.ler(casos.historico::sugestoesDeEstimativa, sugestoes::postValue);
  }

  public void usarEstimativa(SugestaoDeEstimativa sugestao, Periodo periodo) {
    ambiente.fazer(
        () -> casos.itens.ajustarEstimativa(sugestao.tarefa(), sugestao.minutosReais()),
        () -> {
          carregar(periodo);
          ambiente.avisar(R.string.estimativa_atualizada);
        });
  }

  public void excluir(Id registro, Periodo periodo) {
    ambiente.fazer(() -> casos.historico.excluir(registro), () -> carregar(periodo));
  }

  public void exportar(Periodo periodo, String destino, boolean pdf) {
    ambiente.fazer(
        () -> {
          if (pdf) casos.historico.exportarPdf(periodo, destino);
          else casos.historico.exportarCsv(periodo, destino);
        },
        () -> ambiente.avisar(R.string.arquivo_salvo));
  }

  public void carregarDiario() {
    ambiente.ler(casos.diario::dias, dias::postValue);
    ambiente.ler(casos.diario::observacoes, observacoes::postValue);
  }

  public void salvarDia(
      Supplier<RegistroDoDia> registro, Runnable aoSalvar) {
    ambiente.fazer(
        () -> casos.diario.salvar(registro.get()),
        () -> {
          carregarDiario();
          aoSalvar.run();
        });
  }

  public void observar(String texto) {
    ambiente.fazer(() -> casos.diario.observar(texto), this::carregarDiario);
  }

  public void excluirObservacao(Id id) {
    ambiente.fazer(() -> casos.diario.excluirObservacao(id), this::carregarDiario);
  }

  public void exportarObservacoes(Set<Id> escolhidas, String destino) {
    ambiente.fazer(
        () -> casos.diario.exportar(escolhidas, destino), () -> ambiente.avisar(R.string.arquivo_salvo));
  }
}
