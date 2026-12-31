package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.foco.Alvo;
import com.fksoftwares.focaai.domain.foco.Instante;
import com.fksoftwares.focaai.domain.foco.MetodoDeFoco;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.shared.Titulo;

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
        hoje.dia().comHora().stream()
            .filter(item -> item.tipo() == ItemDoDia.Tipo.COMPROMISSO)
            .filter(item -> item.comeca().orElseThrow().isAfter(hoje.agora()))
            .findFirst();
    return new EstadoDoFoco(
        sessao,
        casos.preferencias.ler().metodo(),
        casos.foco.distracoes(),
        sessao == null ? null : passo(sessao),
        proximo.flatMap(ItemDoDia::comeca).orElse(null),
        proximo.map(ItemDoDia::titulo).orElse(null));
  }

  private String passo(SessaoDeFoco sessao) {
    var alvo = sessao.alvo();
    switch (alvo.tipo()) {
      case TAREFA:
        return alvo.item()
            .flatMap(casos.tarefas::buscar)
            .flatMap(tarefa -> tarefa.proximoPasso())
            .orElse(null);
      case ROTINA:
        return alvo.item()
            .flatMap(casos.rotinas::buscar)
            .flatMap(rotina -> rotina.proximoPasso(alvo.dia().orElseThrow()))
            .orElse(null);
      default:
        return null;
    }
  }

  public void iniciar(String titulo, Alvo alvo, MetodoDeFoco metodo, Runnable aoIniciar) {
    ambiente.fazer(
        () -> casos.foco.iniciar(new Titulo(titulo), alvo, metodo),
        () -> {
          carregar();
          aoIniciar.run();
        });
  }

  /** Começa com o último método usado, em um toque. */
  public void comecar(ItemDoDia item, Runnable aoIniciar) {
    var alvo =
        item.tipo() == ItemDoDia.Tipo.TAREFA
            ? Alvo.tarefa(item.id())
            : Alvo.rotina(item.id(), item.dia());
    ambiente.fazer(
        () ->
            casos.foco.iniciar(
                new Titulo(item.titulo()), alvo, casos.preferencias.ler().metodo()),
        () -> {
          carregar();
          aoIniciar.run();
        });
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
          ambiente.avisar("Anotado. Está em Listas, na aba Tarefas.");
        });
  }

  private void mudar(Runnable acao) {
    ambiente.fazer(acao, this::carregar);
  }
}
