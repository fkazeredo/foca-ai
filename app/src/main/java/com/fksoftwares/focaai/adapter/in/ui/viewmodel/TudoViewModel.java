package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.application.port.in.ItemDaRotina;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.shared.Alcance;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class TudoViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<Tudo> estado = new MutableLiveData<>();

  TudoViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<Tudo> estado() {
    return estado;
  }

  public void carregar() {
    ambiente.ler(
        () ->
            new Tudo(
                casos.hoje.consultar().dia().data(),
                casos.itens.listar(),
                casos.rotinas.listar(),
                casos.foco.distracoes()),
        estado::postValue);
  }

  public void salvarRotina(
      String envio,
      Id id,
      String nome,
      Recorrencia dias,
      Supplier<List<ItemDaRotina>> itens,
      Map<String, Map<BigDecimal, Integer>> contagens,
      Runnable aoSalvar) {
    ambiente.umaVez(
        envio,
        () -> {
          casos.rotinas.salvar(id, new Titulo(nome), dias, itens.get());
          contagens.forEach(casos.estoque::contar);
        },
        aoSalvar);
  }

  public void ligarRotina(Id id, LocalDate dia, boolean ligada) {
    mudar(() -> casos.rotinas.ligarEm(id, dia, ligada));
  }

  public void excluirRotina(Id id, Alcance alcance, Runnable aoConseguir) {
    ambiente.excluir(
        () ->
            alcance == Alcance.TODOS
                ? casos.rotinas.excluir(id)
                : casos.rotinas.encerrar(id, LocalDate.now()),
        aoConseguir);
  }

  public void virarTarefa(Id distracao) {
    mudar(() -> casos.foco.virarTarefa(distracao));
  }

  public void descartarDistracao(Id distracao) {
    mudar(() -> casos.foco.descartarDistracao(distracao));
  }

  /** Depois de qualquer mudança, para a aba não ficar parada no tempo. */
  void recarregar() {
    if (estado.getValue() != null) carregar();
  }

  private void mudar(Runnable acao) {
    ambiente.fazer(acao, this::carregar);
  }
}
