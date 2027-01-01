package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.item.Acao;
import com.fksoftwares.focaai.domain.regra.Atitude;
import com.fksoftwares.focaai.domain.regra.Freada;
import com.fksoftwares.focaai.domain.regra.Impulso;
import com.fksoftwares.focaai.domain.regra.Momento;
import com.fksoftwares.focaai.domain.regra.Termos;
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/** Põe a regra da pessoa na frente do que ela ia fazer no impulso. */
public final class FreioViewModel {
  /** O que estava para acontecer e a regra que entrou na frente. */
  public static final class Aberto {
    public final Impulso impulso;

    /** Nula quando nenhuma regra vale. */
    public final Freada freada;

    private final String envio = UUID.randomUUID().toString();
    private final Consumer<Termos> aoSeguir;
    private final Runnable aoPassar;

    Aberto(Impulso impulso, Freada freada, Consumer<Termos> aoSeguir, Runnable aoPassar) {
      this.impulso = impulso;
      this.freada = freada;
      this.aoSeguir = aoSeguir;
      this.aoPassar = aoPassar;
    }
  }

  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<Aberto> aberto = new MutableLiveData<>();
  private final MutableLiveData<Aberto> previa = new MutableLiveData<>();

  FreioViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  /** A regra que está na tela agora, por cima de tudo. Nula quando não há nenhuma. */
  public LiveData<Aberto> aberto() {
    return aberto;
  }

  /** O que a regra diz antes das perguntas de Decidir com calma. */
  public LiveData<Aberto> previa() {
    return previa;
  }

  /**
   * Passa pela regra antes de agir. Sem regra, age na hora.
   *
   * @param aoSeguir o que fazer quando a pessoa segue a regra; nulo usa o de sempre
   */
  public void antes(
      Momento momento,
      UnaryOperator<Impulso> detalhe,
      Consumer<Termos> aoSeguir,
      Runnable agir) {
    ambiente.ler(
        () -> {
          var visto = olhar(momento, detalhe, aoSeguir, agir);
          if (visto.freada == null) casos.antesDeAgir.passar(visto.impulso);
          return visto;
        },
        visto -> {
          if (visto.freada == null) ambiente.naTela(agir);
          else aberto.postValue(visto);
        });
  }

  /** Só mostra. Nada é contado até a pessoa escolher. */
  public void consultar(Momento momento, UnaryOperator<Impulso> detalhe) {
    ambiente.ler(
        () -> olhar(momento, detalhe, termos -> {}, () -> {}), previa::postValue);
  }

  public void esquecerPrevia() {
    previa.setValue(null);
  }

  private Aberto olhar(
      Momento momento,
      UnaryOperator<Impulso> detalhe,
      Consumer<Termos> aoSeguir,
      Runnable agir) {
    var impulso = detalhe.apply(casos.antesDeAgir.impulso(momento));
    return new Aberto(
        impulso, casos.antesDeAgir.avaliar(impulso).orElse(null), aoSeguir, agir);
  }

  /** Desiste das duas coisas: nem age, nem conta. */
  public void fechar() {
    aberto.setValue(null);
  }

  /** @param abrirFoco leva ao foco quando a regra pede o primeiro passo */
  public void seguir(Aberto visto, Runnable abrirFoco) {
    ambiente.umaVez(
        visto.envio,
        () -> casos.antesDeAgir.seguir(visto.impulso),
        () -> {
          aberto.setValue(null);
          if (visto.aoSeguir != null) visto.aoSeguir.accept(visto.freada.termos());
          else continuar(visto, abrirFoco);
          ambiente.hoje.carregar();
        });
  }

  private void continuar(Aberto visto, Runnable abrirFoco) {
    boolean pequeno = visto.freada.termos().atitude() == Atitude.PRIMEIRO_PASSO;
    if (pequeno && visto.impulso.item().isPresent()) primeiroPasso(visto.impulso, abrirFoco);
    else ambiente.avisar(R.string.combinado_cumprido);
  }

  private void primeiroPasso(Impulso impulso, Runnable abrirFoco) {
    var id = impulso.item().orElseThrow();
    var dia = impulso.dia().orElseThrow();
    ambiente.ler(
        () -> casos.itens.buscar(id).map(item -> new ItemDoDia(item, dia)).orElseThrow(),
        item ->
            ambiente.naTela(
                () -> {
                  if (item.tipo().aceitaFoco())
                    ambiente.foco.comecar(item, MetodoDeFoco.INICIO_CURTO, abrirFoco);
                  else
                    ambiente.item.adiar(
                        item,
                        Acao.VOU_AGORA,
                        R.string.combinado_volto_em_10_minutos,
                        ambiente.hoje::carregar);
                }));
  }

  public void abrirExcecao(Aberto visto, String motivo) {
    passar(visto, () -> casos.antesDeAgir.abrirExcecao(visto.impulso, motivo));
  }

  public void relatarImprevisto(Aberto visto, String oQueHouve) {
    passar(visto, () -> casos.antesDeAgir.relatarImprevisto(visto.impulso, oQueHouve));
  }

  private void passar(Aberto visto, Runnable registro) {
    ambiente.umaVez(
        visto.envio,
        registro,
        () -> {
          aberto.setValue(null);
          visto.aoPassar.run();
        });
  }
}
