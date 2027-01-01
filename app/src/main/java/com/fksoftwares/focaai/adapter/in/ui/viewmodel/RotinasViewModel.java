package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.application.port.in.ItemDaRotina;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.shared.Alcance;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;

public final class RotinasViewModel {
  /** As rotinas, com os itens que podem fazer parte delas. */
  public static final class Painel {
    public final LocalDate hoje;
    public final List<Item> itens;
    public final List<Rotina> rotinas;

    Painel(LocalDate hoje, List<Item> itens, List<Rotina> rotinas) {
      this.hoje = hoje;
      this.itens = itens;
      this.rotinas = rotinas;
    }
  }

  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<Painel> painel = new MutableLiveData<>();

  RotinasViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<Painel> painel() {
    return painel;
  }

  public void carregar() {
    ambiente.ler(
        () ->
            new Painel(
                casos.hoje.consultar().dia().data(),
                casos.itens.listar(),
                casos.rotinas.listar()),
        painel::postValue);
  }

  public void salvar(
      String envio,
      Id id,
      String nome,
      Recorrencia dias,
      Supplier<List<ItemDaRotina>> itens,
      Runnable aoSalvar) {
    ambiente.umaVez(
        envio,
        () -> casos.rotinas.salvar(id, new Titulo(nome), dias, itens.get()),
        aoSalvar);
  }

  public void ligar(Id id, LocalDate dia, boolean ligada) {
    ambiente.fazer(() -> casos.rotinas.ligarEm(id, dia, ligada), this::carregar);
  }

  public void excluir(Id id, Alcance alcance, Runnable aoConseguir) {
    ambiente.excluir(
        () ->
            alcance == Alcance.TODOS
                ? casos.rotinas.excluir(id)
                : casos.rotinas.encerrar(id, LocalDate.now()),
        aoConseguir);
  }

  /** Depois de qualquer mudança, para a aba não ficar parada no tempo. */
  void recarregar() {
    if (painel.getValue() != null) carregar();
  }
}
