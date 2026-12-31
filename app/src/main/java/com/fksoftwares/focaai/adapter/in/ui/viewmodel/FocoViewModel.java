package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.foco.Alvo;
import com.fksoftwares.focaai.domain.foco.Instante;
import com.fksoftwares.focaai.domain.foco.MetodoDeFoco;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;

public final class FocoViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<EstadoDoFoco> estado = new MutableLiveData<>();

  FocoViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<EstadoDoFoco> estado() {
    return estado;
  }

  public Instante agora() {
    return casos.foco.agora();
  }

  public void carregar() {
    ambiente.ler(this::montar, estado::postValue);
  }

  private EstadoDoFoco montar() {
    var hoje = casos.hoje.consultar();
    var sessao = casos.foco.atual().orElse(null);
    var proximo =
        hoje.daquiParaFrente().stream()
            .filter(item -> item.tipo().ocupaTempo())
            .filter(item -> item.comeca().orElseThrow().isAfter(hoje.agora()))
            .findFirst()
            .orElse(null);
    return new EstadoDoFoco(
        sessao,
        casos.preferencias.ler().metodo(),
        casos.foco.distracoes(),
        sessao == null ? null : item(sessao.alvo()),
        proximo);
  }

  private ItemDoDia item(Alvo alvo) {
    return alvo.item()
        .flatMap(casos.itens::buscar)
        .map(item -> new ItemDoDia(item, alvo.dia().orElseThrow()))
        .orElse(null);
  }

  /** Começar uma tarefa já é entrar em foco. O tempo se ajusta na própria tela. */
  public void comecar(ItemDoDia item, MetodoDeFoco metodo, Runnable aoIniciar) {
    abrir(new Titulo(item.titulo()), Alvo.item(item.id(), item.dia()), metodo, aoIniciar);
  }

  /** Chegou pela notificação, que só conhece o item. */
  public void comecar(Id id, LocalDate dia, Runnable aoIniciar) {
    ambiente.ler(
        () -> casos.itens.buscar(id).filter(item -> item.aberto(dia)),
        achado ->
            achado.ifPresent(
                item -> comecar(new ItemDoDia(item, dia), MetodoDeFoco.INICIO, aoIniciar)));
  }

  /** Troca o método no meio: o tempo já feito entra no histórico. */
  public void trocarMetodo(MetodoDeFoco metodo) {
    ambiente.fazer(
        () -> {
          var atual = casos.foco.atual().orElseThrow();
          casos.foco.encerrar("");
          casos.foco.iniciar(new Titulo(atual.titulo()), atual.alvo(), metodo);
        },
        this::carregar);
  }

  private void abrir(Titulo titulo, Alvo alvo, MetodoDeFoco metodo, Runnable aoIniciar) {
    ambiente.fazer(
        () -> {
          if (casos.foco.atual().isPresent()) casos.foco.encerrar("");
          casos.foco.iniciar(titulo, alvo, metodo);
        },
        () -> {
          carregar();
          aoIniciar.run();
        });
  }

  /** Terminou a tarefa: guarda o tempo e marca como feita. */
  public void terminar(ItemDoDia item, Runnable aoTerminar) {
    ambiente.fazer(
        () -> casos.foco.encerrar(""),
        () -> {
          carregar();
          if (item == null) aoTerminar.run();
          else ambiente.item.concluir(item, aoTerminar);
        });
  }

  public void alternarEtapa(ItemDoDia item, int indice) {
    mudar(() -> casos.itens.alternarEtapa(item.id(), item.dia(), indice));
  }

  public void pausar() {
    mudar(casos.foco::pausar);
  }

  public void continuar() {
    mudar(casos.foco::continuar);
  }

  public void estender(int minutos) {
    mudar(() -> casos.foco.estender(minutos));
  }

  public void descansar() {
    mudar(casos.foco::descansar);
  }

  public void proximoBloco() {
    mudar(casos.foco::proximoBloco);
  }

  public void descartar() {
    mudar(casos.foco::descartar);
  }

  public void encerrar(String pista, Runnable aoEncerrar) {
    ambiente.fazer(
        () -> casos.foco.encerrar(pista),
        () -> {
          carregar();
          aoEncerrar.run();
        });
  }

  public void anotar(String texto) {
    ambiente.fazer(
        () -> casos.foco.anotar(texto),
        () -> {
          carregar();
          ambiente.avisar("Anotado. Está em Tudo, na parte Fazer.");
        });
  }

  private void mudar(Runnable acao) {
    ambiente.fazer(acao, this::carregar);
  }
}
