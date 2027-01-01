package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.regra.Momento;
import com.fksoftwares.focaai.domain.saida.Orcamento;
import com.fksoftwares.focaai.domain.saida.Saida;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalTime;
import java.util.Optional;

public final class RuaViewModel {
  /** A saída aberta e, para repetir a configuração, a última encerrada. */
  public static final class Estado {
    public final Optional<Saida> aberta;
    public final Optional<Saida> ultima;

    Estado(Optional<Saida> aberta, Optional<Saida> ultima) {
      this.aberta = aberta;
      this.ultima = ultima;
    }
  }

  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<Estado> estado = new MutableLiveData<>();

  RuaViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<Estado> estado() {
    return estado;
  }

  public void carregar() {
    ambiente.ler(
        () -> new Estado(casos.saidas.atual(), casos.saidas.ultima()), estado::postValue);
  }

  public void iniciar(
      long limite, long reserva, LocalTime volta, String combinado, int minutosEntreLembretes) {
    mudar(
        () ->
            casos.saidas.iniciar(
                new Orcamento(Dinheiro.centavos(limite), Dinheiro.centavos(reserva)),
                volta,
                combinado,
                minutosEntreLembretes));
  }

  public void gastar(String recibo, long centavos) {
    ambiente.fazer(
        () -> casos.saidas.gastar(Id.de(recibo), Dinheiro.centavos(centavos)),
        () -> {
          carregar();
          conferirLimite(centavos);
          ambiente.avisar(
              () -> ambiente.fazer(casos.saidas::desfazerUltimoGasto, this::carregar),
              R.string.gasto_anotado);
        });
  }

  /** O gasto já aconteceu e fica anotado. Passou do limite, a regra aparece. */
  private void conferirLimite(long centavos) {
    ambiente.ler(
        () ->
            casos
                .saidas
                .atual()
                .filter(saida -> saida.orcamento().temLimite() && saida.disponivel().negativo())
                .isPresent(),
        passou -> {
          if (passou)
            ambiente.naTela(
                () ->
                    ambiente.freio.antes(
                        Momento.GASTAR_MAIS,
                        impulso -> impulso.custando(Dinheiro.centavos(centavos)),
                        null,
                        () -> {}));
        });
  }

  public void encerrar(Runnable aoEncerrar) {
    ambiente.fazer(casos.saidas::encerrar, aoEncerrar);
  }

  private void mudar(Runnable acao) {
    ambiente.fazer(acao, this::carregar);
  }
}
