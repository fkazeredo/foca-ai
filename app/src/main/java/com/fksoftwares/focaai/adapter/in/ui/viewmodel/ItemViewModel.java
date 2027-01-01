package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.item.Acao;
import com.fksoftwares.focaai.domain.item.Impedimento;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.PrimeiroPassoService;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Alcance;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Um item aberto na tela e o que dá para fazer com ele. */
public final class ItemViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<ItemDoDia> aberto = new MutableLiveData<>();
  private final MutableLiveData<RemedioAberto> remedio = new MutableLiveData<>();
  private final MutableLiveData<Cadastro> cadastro = new MutableLiveData<>();

  ItemViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
  }

  public LiveData<ItemDoDia> aberto() {
    return aberto;
  }

  /** Nulo para o que não é remédio. */
  public LiveData<RemedioAberto> remedio() {
    return remedio;
  }

  public LiveData<Cadastro> cadastro() {
    return cadastro;
  }

  public void abrir(Id id, LocalDate dia) {
    aberto.setValue(null);
    remedio.setValue(null);
    recarregar(id, dia);
  }

  private void recarregar(Id id, LocalDate dia) {
    ambiente.ler(
        () -> casos.itens.buscar(id).map(item -> new ItemDoDia(item, dia)).orElse(null),
        item -> {
          if (item != null && item.tipo() == TipoDeItem.REMEDIO)
            remedio.postValue(
                new RemedioAberto(item, casos.estoque.prever(), ultimosDias(item)));
          aberto.postValue(item);
        });
  }

  private List<ItemDoDia> ultimosDias(ItemDoDia aberto) {
    var hoje = LocalDate.now();
    return Stream.of(hoje, hoje.minusWeeks(1))
        .flatMap(dia -> casos.agenda.consultar(Periodo.semana(dia)).stream())
        .filter(dia -> dia.data().isBefore(hoje) && !dia.data().isBefore(hoje.minusWeeks(1)))
        .flatMap(dia -> dia.itens().stream())
        .filter(item -> item.id().equals(aberto.id()) && !item.dia().equals(aberto.dia()))
        .sorted(Comparator.comparing(ItemDoDia::dia).reversed())
        .collect(Collectors.toList());
  }

  /** Vale este número, para quando a caixa não bate com o app. */
  public void contar(ItemDoDia item, Map<BigDecimal, Integer> quantos) {
    ambiente.fazer(
        () -> casos.estoque.contar(item.titulo(), quantos),
        () -> recarregar(item.id(), item.dia()));
  }

  public void comprar(ItemDoDia item, Map<BigDecimal, Integer> quantos) {
    ambiente.fazer(
        () -> casos.estoque.comprar(item.titulo(), quantos),
        () -> recarregar(item.id(), item.dia()));
  }

  /** @param id nulo para anotar algo novo */
  public void prepararCadastro(Id id) {
    ambiente.ler(
        () ->
            new Cadastro(
                id == null ? null : casos.itens.buscar(id).orElse(null),
                casos.itens.listar(),
                casos.estoque.listar(),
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

  /**
   * Os planos são montados na hora de gravar: uma recusa vira recado, e não uma falha.
   *
   * @param contagens de cada remédio, quantos de cada tamanho; vazio no que a pessoa não mexeu
   */
  public void salvar(
      String envio,
      Id id,
      Supplier<List<PlanoDeItem>> planos,
      Map<String, Map<BigDecimal, Integer>> contagens,
      @StringRes int recado,
      Runnable aoSalvar) {
    ambiente.umaVez(
        envio,
        () -> {
          planos.get().forEach(plano -> casos.itens.salvar(id, plano));
          contagens.forEach(casos.estoque::contar);
        },
        () -> {
          ambiente.avisar(recado);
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
        item.item().plano().repete() ? Acao.PULAR : Acao.SOLTAR,
        R.string.resposta_guardada,
        depois);
  }

  /** O botão da notificação que tem regra: a resposta continua dentro do app. */
  public void responderPeloAviso(Id id, LocalDate dia, Acao acao, Runnable depois) {
    ambiente.ler(
        () -> casos.itens.buscar(id).map(item -> new ItemDoDia(item, dia)).orElse(null),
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
