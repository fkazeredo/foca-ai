package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.application.port.in.Hoje;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.item.Acao;
import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.shared.Id;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public final class HojeViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<Hoje> estado = new MutableLiveData<>();

  HojeViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<Hoje> estado() {
    return estado;
  }

  public void carregar() {
    ambiente.ler(
        () -> {
          casos.dias.fechar();
          return casos.hoje.consultar();
        },
        estado::postValue);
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

  /** @param compras de cada remédio, quantos de cada tamanho */
  public void comprar(Map<String, Map<BigDecimal, Integer>> compras) {
    ambiente.fazer(() -> compras.forEach(casos.estoque::comprar), this::carregar);
  }

  public void religar(Rotina rotina, LocalDate dia) {
    ambiente.fazer(() -> casos.rotinas.ligarEm(rotina.id(), dia, true), this::carregar);
  }

  public void mover(Id tarefa, LocalDate dia, LocalDate anterior, Runnable aoMudar) {
    ambiente.fazer(
        () -> casos.itens.mudarDeDia(tarefa, dia),
        () -> {
          aoMudar.run();
          ambiente.avisar(
              () -> ambiente.fazer(() -> casos.itens.mudarDeDia(tarefa, anterior), aoMudar),
              R.string.dia_alterado);
        });
  }

  public void mostrarTudo() {
    ambiente.fazer(
        () -> casos.preferencias.salvar(casos.preferencias.ler().comPoucaEnergiaEm(null)),
        this::carregar);
  }
}
