package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.application.port.in.Ajuda;
import com.fksoftwares.focaai.application.port.in.RemedioParaComprar;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.item.Antecedencia;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/** "O que você precisa agora?": cada caminho termina em algo feito, não em uma dica. */
public final class ApoioViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<Ajuda> ajuda = new MutableLiveData<>();
  private final MutableLiveData<List<RemedioParaComprar>> remedios = new MutableLiveData<>();

  ApoioViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<Ajuda> ajuda() {
    return ajuda;
  }

  public void carregar() {
    ambiente.ler(casos.ajuda::consultar, ajuda::postValue);
    carregarRemedios();
  }

  public LiveData<List<RemedioParaComprar>> remedios() {
    return remedios;
  }

  public void carregarRemedios() {
    ambiente.ler(casos.remedios::listar, remedios::postValue);
  }

  /** @param falta falso quando a marca foi engano */
  public void marcarRemedio(String nome, boolean falta) {
    ambiente.fazer(
        () -> {
          if (falta) casos.remedios.marcar(new Titulo(nome));
          else casos.remedios.desmarcar(nome);
        },
        this::carregarRemedios);
  }

  public void excluirRemedio(String nome) {
    var desfazer = new AtomicReference<Runnable>();
    ambiente.fazer(
        () -> desfazer.set(casos.remedios.desmarcar(nome)),
        () -> {
          carregarRemedios();
          ambiente.avisar(
              () -> ambiente.fazer(desfazer.get(), this::carregarRemedios),
              R.string.x_saiu_das_compras,
              nome);
        });
  }

  public void compreiRemedio(String nome) {
    var desfazer = new AtomicReference<Runnable>();
    ambiente.fazer(
        () -> desfazer.set(casos.remedios.comprei(nome)),
        () ->
            ambiente.avisar(
                () -> ambiente.fazer(desfazer.get(), () -> {}), R.string.comprado_x, nome));
  }

  public void comecar(ItemDoDia tarefa, String passo, Runnable abrirFoco) {
    ambiente.item.comecarPor(
        tarefa,
        passo,
        () -> ambiente.foco.comecar(tarefa, MetodoDeFoco.INICIO_CURTO, abrirFoco));
  }

  /** Volta ao foco aberto ou abre outro na tarefa que ficou pela metade. */
  public void retomar(ItemDoDia tarefa, boolean emFoco, Runnable abrirFoco) {
    if (emFoco) abrirFoco.run();
    else
      ambiente.foco.comecar(
          tarefa,
          tarefa.plano().detalhes().metodo().orElse(casos.preferencias.ler().metodo()),
          abrirFoco);
  }

  public void escolher(ItemDoDia tarefa, Runnable depois) {
    ambiente.fazer(
        () -> casos.itens.porEmPrimeiro(tarefa.id(), tarefa.dia(), true),
        () -> {
          ambiente.avisar(R.string.vem_primeiro_hoje);
          depois.run();
        });
  }

  /** Uma pausa com fim: um lembrete chama de volta. */
  public void descansar(int minutos, String titulo, Runnable depois) {
    ambiente.fazer(
        () -> {
          var volta =
              casos.hoje.consultar().agora().plusMinutes(minutos).withSecond(0).withNano(0);
          casos.itens.salvar(
              null,
              PlanoDeItem.de(TipoDeItem.LEMBRETE, new Titulo(titulo))
                  .quando(Quando.em(volta.toLocalDate(), volta.toLocalTime()))
                  .avisando(Antecedencia.nenhuma()));
          casos.decisoes.registrarPausa();
        },
        () -> {
          ambiente.avisar(R.string.pausa_marcada_eu_chamo_voce);
          depois.run();
        });
  }

  public void poucaEnergia(boolean sim, Runnable depois) {
    ambiente.fazer(
        () -> {
          var hoje = casos.hoje.consultar().dia().data();
          casos.preferencias.salvar(
              casos.preferencias.ler().comPoucaEnergiaEm(sim ? hoje : null));
        },
        depois);
  }

  /** Encerra o foco e o lazer que estiverem abertos. */
  public void pararTudo(Runnable depois) {
    ambiente.fazer(
        () -> {
          var agora = casos.ajuda.consultar();
          if (agora.sessao().isPresent()) casos.foco.encerrar("");
          for (var lazer : new ArrayList<>(agora.lazer()))
            casos.itens.concluir(lazer.id(), lazer.dia());
        },
        () -> {
          ambiente.avisar(R.string.encerrado);
          depois.run();
        });
  }
}
