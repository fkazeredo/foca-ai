package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.dia.Conflito;
import com.fksoftwares.focaai.domain.dia.Sobreposicao;
import com.fksoftwares.focaai.domain.historico.Periodo;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public final class SobreposicaoViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<List<Sobreposicao>> lista = new MutableLiveData<>();

  SobreposicaoViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<List<Sobreposicao>> lista() {
    return lista;
  }

  /** @param dia nulo para os próximos dias */
  public void carregar(LocalDate dia) {
    ambiente.ler(
        () ->
            dia == null
                ? casos.sobreposicoes.proximas()
                : casos.sobreposicoes.em(Periodo.dia(dia)),
        lista::postValue);
  }

  /** Resolve o conflito: na mesma hora, chega um aviso só. */
  public void juntarAvisos(Conflito conflito, LocalDate dia) {
    var desfazer = new AtomicReference<Runnable>();
    ambiente.fazer(
        () -> desfazer.set(casos.sobreposicoes.juntarAvisos(conflito)),
        () -> {
          carregar(dia);
          ambiente.avisar(
              () -> ambiente.fazer(desfazer.get(), () -> carregar(dia)),
              R.string.avisos_juntos);
        });
  }

  public void aceitar(Conflito conflito, LocalDate dia) {
    ambiente.fazer(
        () -> conflito.pares().forEach(casos.sobreposicoes::aceitar), () -> carregar(dia));
  }
}
