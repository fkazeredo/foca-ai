package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.application.port.in.RegraEmUso;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.regra.Momento;
import com.fksoftwares.focaai.domain.regra.Sugestao;
import com.fksoftwares.focaai.domain.regra.Termos;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;
import java.util.function.Supplier;

public final class RegrasViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<List<RegraEmUso>> lista = new MutableLiveData<>();

  RegrasViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<List<RegraEmUso>> lista() {
    return lista;
  }

  public void carregar() {
    ambiente.ler(casos.regras::regras, lista::postValue);
  }

  /** O que sugerir no lugar do impulso ao criar uma regra. */
  public String exemplo(Momento momento) {
    return casos.regras.exemplos().para(momento);
  }

  /** @param regra nula para criar uma */
  public void salvar(String envio, Id regra, Supplier<Termos> termos, Runnable depois) {
    ambiente.umaVez(
        envio,
        () -> casos.regras.salvar(regra, termos.get()),
        () -> conferirMudanca(regra, depois));
  }

  public void ligar(Id regra, boolean sim) {
    ambiente.fazer(
        () -> casos.regras.ligar(regra, sim), () -> conferirMudanca(regra, this::carregar));
  }

  public void apagar(Id regra, Runnable depois) {
    ambiente.fazer(() -> casos.regras.apagar(regra), () -> conferirMudanca(regra, depois));
  }

  public void manter(Id regra, Runnable depois) {
    ambiente.fazer(() -> casos.regras.manter(regra), depois);
  }

  /** O que afrouxa só vale amanhã, e a pessoa precisa saber disso na hora. */
  private void conferirMudanca(Id regra, Runnable depois) {
    ambiente.ler(
        () ->
            casos.regras.regras().stream()
                .anyMatch(em -> em.id().equals(regra) && em.mudaAmanha()),
        amanha ->
            ambiente.naTela(
                () -> {
                  ambiente.avisar(
                      amanha ? R.string.a_mudanca_vale_a_partir_de : R.string.regra_salva);
                  depois.run();
                }));
  }

  public void aceitar(Sugestao sugestao, Runnable depois) {
    ambiente.fazer(
        () -> casos.regras.aceitar(sugestao),
        () -> {
          ambiente.avisar(R.string.regra_salva);
          depois.run();
        });
  }

  public void recusar(Sugestao sugestao, Runnable depois) {
    ambiente.fazer(() -> casos.regras.recusar(sugestao), depois);
  }
}
