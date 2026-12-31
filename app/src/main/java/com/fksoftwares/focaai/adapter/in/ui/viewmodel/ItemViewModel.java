package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.item.Acao;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.util.List;

/** Um item aberto na tela e o que dá para fazer com ele. */
public final class ItemViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<ItemDoDia> aberto = new MutableLiveData<>();
  private final MutableLiveData<Cadastro> cadastro = new MutableLiveData<>();

  ItemViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<ItemDoDia> aberto() {
    return aberto;
  }

  public LiveData<Cadastro> cadastro() {
    return cadastro;
  }

  public void abrir(Id id, LocalDate dia) {
    aberto.setValue(null);
    recarregar(id, dia);
  }

  private void recarregar(Id id, LocalDate dia) {
    ambiente.ler(
        () -> casos.itens.buscar(id).map(item -> new ItemDoDia(item, dia)).orElse(null),
        aberto::postValue);
  }

  /** @param id nulo para anotar algo novo */
  public void prepararCadastro(Id id) {
    ambiente.ler(
        () ->
            new Cadastro(
                id == null ? null : casos.itens.buscar(id).orElse(null),
                casos.rotinas.listar(),
                casos.hoje.consultar(),
                casos.preferencias.ler().metodo()),
        cadastro::postValue);
  }

  /** A próxima anotação começa do zero. */
  public void fecharCadastro() {
    cadastro.setValue(null);
  }

  public void salvar(Id id, List<PlanoDeItem> planos, @StringRes int recado, Runnable aoSalvar) {
    ambiente.fazer(
        () -> planos.forEach(plano -> casos.itens.salvar(id, plano)),
        () -> {
          ambiente.avisar(recado);
          aoSalvar.run();
        });
  }

  public void concluir(ItemDoDia item, Runnable depois) {
    responder(item, Acao.FEITO, depois, R.string.feito_x, item.titulo());
  }

  public void pular(ItemDoDia item, Runnable depois) {
    responder(item, Acao.PULAR, depois, R.string.pulado_so_hoje);
  }

  private void responder(
      ItemDoDia item, Acao acao, Runnable depois, @StringRes int recado, Object... argumentos) {
    ambiente.fazer(
        () -> casos.itens.responder(item.id(), item.dia(), acao),
        () -> {
          depois.run();
          ambiente.avisar(() -> reabrir(item, depois), recado, argumentos);
        });
  }

  /** Uma resposta que não encerra o item. */
  public void adiar(ItemDoDia item, Acao acao, @StringRes int recado, Runnable depois) {
    ambiente.fazer(
        () -> casos.itens.responder(item.id(), item.dia(), acao),
        () -> {
          depois.run();
          ambiente.avisar(recado);
        });
  }

  public void reabrir(ItemDoDia item, Runnable depois) {
    ambiente.fazer(() -> casos.itens.reabrir(item.id(), item.dia()), depois);
  }

  public void alternarEtapa(ItemDoDia item, int indice) {
    ambiente.fazer(
        () -> casos.itens.alternarEtapa(item.id(), item.dia(), indice),
        () -> recarregar(item.id(), item.dia()));
  }

  public void comecarPor(ItemDoDia item, String passo, Runnable depois) {
    ambiente.fazer(() -> casos.itens.comecarPor(item.id(), item.dia(), passo), depois);
  }

  public void porEmPrimeiro(ItemDoDia item, boolean sim) {
    ambiente.fazer(
        () -> casos.itens.porEmPrimeiro(item.id(), item.dia(), sim),
        () -> recarregar(item.id(), item.dia()));
  }

  public void excluir(Id id, Runnable depois) {
    ambiente.fazer(() -> casos.itens.excluir(id), depois);
  }

  public void guardarDesejo(String nome, Dinheiro preco, int horas, Runnable aoSalvar) {
    ambiente.fazer(() -> casos.decisoes.guardar(new Titulo(nome), preco, horas), aoSalvar);
  }

  public void registrarPausa() {
    ambiente.fazer(casos.decisoes::registrarPausa, () -> {});
  }
}
