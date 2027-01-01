package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.application.port.in.DiaAberto;
import com.fksoftwares.focaai.application.port.in.EscolhasDoDia;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.shared.Feriado;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/** As escolhas que valem em uma data só, para Reorganizar e Feriado. */
public final class DiaViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;

  DiaViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public void abrir(LocalDate dia, Consumer<DiaAberto> destino) {
    ambiente.ler(
        () -> casos.dia.consultar(dia),
        aberto -> ambiente.naTela(() -> destino.accept(aberto)));
  }

  public void salvar(
      String envio, LocalDate dia, EscolhasDoDia escolhas, Runnable aoConseguir) {
    var antes = new AtomicReference<EscolhasDoDia>();
    ambiente.umaVez(
        envio,
        () -> antes.set(casos.dia.salvar(dia, escolhas)),
        () -> {
          ambiente.avisar(
              () -> ambiente.fazer(() -> casos.dia.salvar(dia, antes.get()), () -> {}),
              R.string.dia_alterado);
          aoConseguir.run();
        });
  }

  public void marcarFeriado(String envio, Feriado feriado, Runnable aoConseguir) {
    ambiente.umaVez(
        envio,
        () -> casos.dia.marcarFeriado(feriado),
        () -> {
          ambiente.avisar(R.string.feriado_marcado);
          aoConseguir.run();
        });
  }

  public void desmarcarFeriado(LocalDate dia, Runnable aoConseguir) {
    ambiente.fazer(() -> casos.dia.desmarcarFeriado(dia), aoConseguir);
  }
}
