package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.application.port.in.Guardados;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.item.Acao;
import com.fksoftwares.focaai.domain.item.Impedimento;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.PrimeiroPassoService;
import com.fksoftwares.focaai.domain.shared.Alcance;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** Um item aberto na tela e o que dá para fazer com ele. */
public final class ItemViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<ItemDoDia> aberto = new MutableLiveData<>();
  private final MutableLiveData<List<String>> juntos = new MutableLiveData<>();
  private final MutableLiveData<Cadastro> cadastro = new MutableLiveData<>();

  ItemViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<ItemDoDia> aberto() {
    return aberto;
  }

  /** Os nomes de quem avisa junto com o item aberto. */
  public LiveData<List<String>> juntos() {
    return juntos;
  }

  public void separarAvisos(ItemDoDia item) {
    ambiente.fazer(
        () -> casos.sobreposicoes.separarAvisos(item.id()),
        () -> recarregar(item.id(), item.dia()));
  }

  public LiveData<Cadastro> cadastro() {
    return cadastro;
  }

  public void abrir(Id id, LocalDate dia) {
    aberto.setValue(null);
    recarregar(id, dia);
  }

  private void recarregar(Id id, LocalDate dia) {
    ambiente.ler(() -> casos.itens.noDia(id, dia).orElse(null), aberto::postValue);
    ambiente.ler(
        () ->
            casos.sobreposicoes.avisamJuntoCom(id).stream()
                .map(Item::titulo)
                .distinct()
                .collect(Collectors.toList()),
        juntos::postValue);
  }

  /** @param id nulo para anotar algo novo */
  public void prepararCadastro(Id id) {
    ambiente.ler(
        () ->
            new Cadastro(
                id == null ? null : casos.itens.buscar(id).orElse(null),
                casos.rotinas.listar(),
                casos.hoje.consultar(),
                casos.preferencias.ler(),
                casos.vocabulario),
        cadastro::postValue);
  }

  /** Por onde começar esta tarefa, conforme o que está impedindo a pessoa. */
  public List<Texto> primeirosPassos(ItemDoDia tarefa, Impedimento impedimento) {
    return new PrimeiroPassoService(casos.vocabulario)
        .sugerir(tarefa.item(), tarefa.dia(), impedimento);
  }

  /** A próxima anotação começa do zero. */
  public void fecharCadastro() {
    cadastro.setValue(null);
  }

  /** Os planos são montados na hora de gravar: uma recusa vira recado, e não uma falha. */
  public void salvar(
      String envio,
      Id id,
      Supplier<List<PlanoDeItem>> planos,
      Runnable aoSalvar) {
    var salvos = new AtomicReference<List<PlanoDeItem>>();
    ambiente.umaVez(
        envio,
        () -> {
          salvos.set(planos.get());
          salvos.get().forEach(plano -> casos.itens.salvar(id, plano));
        },
        () -> {
          dizerOndeFicou(salvos.get().get(0));
          aoSalvar.run();
        });
  }

  /** O que tem dia já aparece nele. O resto fica atrás de um botão de Hoje, e o recado diz qual. */
  private void dizerOndeFicou(PlanoDeItem plano) {
    Guardados.Parte.de(plano.tipo(), plano.quando().dia().isPresent())
        .ifPresentOrElse(
            parte -> ambiente.avisar(guardadoEm(parte), "guardados/" + parte),
            () -> ambiente.avisar(R.string.salvo));
  }

  @StringRes
  private static int guardadoEm(Guardados.Parte parte) {
    switch (parte) {
      case LISTAS:
        return R.string.guardado_em_listas;
      case IDEIAS:
        return R.string.guardado_em_ideias;
      default:
        return R.string.guardado_em_sem_data;
    }
  }

  /** O que se repete muda até onde a pessoa escolheu. */
  public void editar(
      String envio,
      Id id,
      LocalDate dia,
      Alcance alcance,
      Supplier<List<PlanoDeItem>> planos,
      Runnable aoSalvar) {
    ambiente.umaVez(
        envio,
        () -> casos.itens.editar(id, dia, alcance, planos.get().get(0)),
        () -> {
          ambiente.avisar(R.string.salvo);
          aoSalvar.run();
        });
  }

  public void concluir(ItemDoDia item, Runnable depois) {
    responder(item, Acao.FEITO, depois, R.string.feito_x, item.titulo());
  }

  public void pular(ItemDoDia item, Runnable depois) {
    comRegra(
        item,
        Acao.PULAR,
        () -> responder(item, Acao.PULAR, depois, R.string.pulado_so_hoje));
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
    comRegra(
        item,
        acao,
        () ->
            ambiente.fazer(
                () -> casos.itens.responder(item.id(), item.dia(), acao),
                () -> {
                  depois.run();
                  ambiente.avisar(recado);
                }));
  }

  /** Sai do dia: o que se repete pula hoje, o resto deixa de existir. */
  public void desistir(ItemDoDia item, Runnable depois) {
    adiar(
        item,
        item.item().repete() ? Acao.PULAR : Acao.SOLTAR,
        R.string.resposta_guardada,
        depois);
  }

  /** O botão da notificação que tem regra: a resposta continua dentro do app. */
  public void responderPeloAviso(Id id, LocalDate dia, Acao acao, Runnable depois) {
    ambiente.ler(
        () -> casos.itens.noDia(id, dia).orElse(null),
        item -> {
          if (item != null && item.aberto())
            ambiente.naTela(() -> adiar(item, acao, R.string.resposta_guardada, depois));
        });
  }

  /** Se a resposta é um impulso, a regra da pessoa vem antes. */
  private void comRegra(ItemDoDia item, Acao acao, Runnable agir) {
    item.tipo()
        .impulso(acao)
        .ifPresentOrElse(
            momento ->
                ambiente.freio.antes(
                    momento, impulso -> impulso.sobre(item.id(), item.dia()), null, agir),
            agir);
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

  public void excluir(ItemDoDia item, Alcance alcance, Runnable depois) {
    ambiente.excluir(() -> casos.itens.excluir(item.id(), item.dia(), alcance), depois);
  }
}
