package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.alarme.Alarme;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalTime;

public final class ListasViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<Listas> estado = new MutableLiveData<>();
  private final MutableLiveData<Alarme> alarme = new MutableLiveData<>();

  ListasViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<Listas> estado() {
    return estado;
  }

  public LiveData<Alarme> alarme() {
    return alarme;
  }

  public void carregar() {
    ambiente.ler(
        () ->
            new Listas(
                casos.tarefas.listar(),
                casos.rotinas.listar(),
                casos.alarmes.listar(),
                casos.compras.listar(),
                casos.desejos.esperando(),
                casos.foco.distracoes()),
        estado::postValue);
  }

  public void concluirTarefa(Id id) {
    mudar(() -> casos.tarefas.concluir(id));
  }

  public void reabrirTarefa(Id id) {
    mudar(() -> casos.tarefas.reabrir(id));
  }

  public void abrirAlarme(Id id) {
    alarme.setValue(null);
    ambiente.ler(() -> casos.alarmes.buscar(id).orElse(null), alarme::postValue);
  }

  public void salvarAlarme(
      Id id, String titulo, LocalTime hora, Recorrencia recorrencia, Runnable aoSalvar) {
    ambiente.fazer(
        () -> casos.alarmes.salvar(id, new Titulo(titulo), hora, recorrencia), aoSalvar);
  }

  public void ligarAlarme(Id id, boolean ligado) {
    mudar(() -> casos.alarmes.ligar(id, ligado));
  }

  public void excluirAlarme(Id id, Runnable aoConseguir) {
    ambiente.fazer(() -> casos.alarmes.excluir(id), aoConseguir);
  }

  public void incluirCompra(String nome) {
    mudar(() -> casos.compras.incluir(new Titulo(nome)));
  }

  public void alternarCompra(Id id) {
    mudar(() -> casos.compras.alternar(id));
  }

  public void tirarComprados() {
    mudar(casos.compras::tirarComprados);
  }

  public void guardarDesejo(String nome, Dinheiro preco, int horas, Runnable aoSalvar) {
    ambiente.fazer(() -> casos.desejos.guardar(new Titulo(nome), preco, horas), aoSalvar);
  }

  public void adiarDesejo(Id id, int horas) {
    mudar(() -> casos.desejos.adiar(id, horas));
  }

  public void desistirDoDesejo(Id id) {
    mudar(() -> casos.desejos.desistir(id));
  }

  public void comprarDesejo(Id id) {
    mudar(() -> casos.desejos.comprar(id));
  }

  public void registrarPausa() {
    ambiente.fazer(casos.desejos::registrarPausa, () -> {});
  }

  public void virarTarefa(Id distracao) {
    mudar(() -> casos.foco.virarTarefa(distracao));
  }

  public void descartarDistracao(Id distracao) {
    mudar(() -> casos.foco.descartarDistracao(distracao));
  }

  private void mudar(Runnable acao) {
    ambiente.fazer(acao, this::carregar);
  }
}
