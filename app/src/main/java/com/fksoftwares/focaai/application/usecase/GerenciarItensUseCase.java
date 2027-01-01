package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.GerenciarItensPort;
import com.fksoftwares.focaai.application.port.in.ProgramarAvisosPort;
import com.fksoftwares.focaai.application.port.out.HistoricoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.application.port.out.NotificadorPort;
import com.fksoftwares.focaai.application.port.out.PreferenciasPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TextosPort;
import com.fksoftwares.focaai.application.port.out.TransacaoPort;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.item.Acao;
import com.fksoftwares.focaai.domain.item.AdiamentoService;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import com.fksoftwares.focaai.domain.shared.Alcance;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import com.fksoftwares.focaai.domain.shared.Texto;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class GerenciarItensUseCase implements GerenciarItensPort {
  private final ItemRepositoryPort itens;
  private final RotinaRepositoryPort rotinas;
  private final HistoricoRepositoryPort historico;
  private final RelogioPort relogio;
  private final TransacaoPort transacao;
  private final ProgramarAvisosPort avisos;
  private final TextosPort textos;
  private final PreferenciasPort preferencias;
  private final NotificadorPort notificador;
  private final AdiamentoService adiamento = new AdiamentoService();

  public GerenciarItensUseCase(
      ItemRepositoryPort itens,
      RotinaRepositoryPort rotinas,
      HistoricoRepositoryPort historico,
      RelogioPort relogio,
      TransacaoPort transacao,
      ProgramarAvisosPort avisos,
      TextosPort textos,
      PreferenciasPort preferencias,
      NotificadorPort notificador) {
    this.itens = itens;
    this.rotinas = rotinas;
    this.historico = historico;
    this.relogio = relogio;
    this.transacao = transacao;
    this.avisos = avisos;
    this.textos = textos;
    this.preferencias = preferencias;
    this.notificador = notificador;
  }

  @Override
  public List<Item> listar() {
    var hoje = hoje();
    return itens.todos().stream()
        .filter(item -> !item.terminou(hoje))
        .collect(Collectors.toList());
  }

  @Override
  public Optional<Item> buscar(Id id) {
    return itens.buscar(id);
  }

  @Override
  public Id salvar(Id id, PlanoDeItem escolhido) {
    boolean comeca = id == null || escolhido.rotina().isPresent();
    var plano = comeca ? escolhido.estreando(relogio.agora()) : escolhido;
    var item = id == null ? Item.novo(plano) : exigir(id);
    if (id != null) item.revisar(plano);
    transacao.executar(
        () -> {
          itens.salvar(item);
          anotar(item, id == null ? TipoDeRegistro.CRIADO : TipoDeRegistro.ALTERADO, hoje());
        });
    avisos.programar();
    return item.id();
  }

  @Override
  public Optional<ItemDoDia> noDia(Id id, LocalDate dia) {
    return new Dia(dia, itens.todos(), new Rotinas(rotinas.todas()))
        .com(id)
        .or(() -> itens.buscar(id).map(item -> new ItemDoDia(item, dia)));
  }

  @Override
  public void editar(Id id, LocalDate dia, Alcance alcance, PlanoDeItem plano) {
    transacao.executar(
        () -> {
          for (var item : juntos(id, dia)) {
            boolean escolhido = item.id().equals(id);
            if (escolhido || plano.repete())
              editar(item, dia, alcance, escolhido ? plano : plano.nosDiasDe(item.plano()));
            else tirar(item, dia, alcance);
          }
          historico.registrar(
              Registro.de(TipoDeRegistro.ALTERADO, plano.titulo().texto(), relogio.agora())
                  .sobre(id)
                  .doDia(dia)
                  .sobreUm(plano.tipo().name()));
        });
    avisos.programar();
  }

  private void editar(Item item, LocalDate dia, Alcance alcance, PlanoDeItem plano) {
    if (alcance == Alcance.SO_ESTE_DIA) item.revisarSoEm(dia, plano);
    else if (alcance == Alcance.TODOS || !item.temAntesDe(dia))
      item.revisar(plano.rotina().isPresent() ? plano.estreando(relogio.agora()) : plano);
    else if (item.continuaCom(plano)) item.revisarAPartirDe(dia, plano);
    else {
      item.encerrar(dia, relogio.agora());
      itens.salvar(Item.novo(plano));
    }
    itens.salvar(item);
  }

  /** O item e os iguais a ele: para a pessoa, são um só. */
  private List<Item> juntos(Id id, LocalDate dia) {
    return noDia(id, dia)
        .orElseThrow(() -> new RegraVioladaException(Frase.ERRO_ITEM_SUMIU))
        .todos();
  }

  @Override
  public void concluir(Id id, LocalDate dia) {
    var agora = relogio.agora();
    var marcos = juntos(id, dia).stream().map(Item::id).collect(Collectors.toList());
    transacao.executar(
        () -> {
          registrar(id, item -> item.concluir(dia, agora));
          var todas = new Rotinas(rotinas.todas());
          for (var outro : itens.todos())
            for (var marco : marcos)
              if (outro.liberarApos(marco, dia, agora, todas)) itens.salvar(outro);
        });
    tirarDaBarra(marcos, dia);
    avisos.programar();
  }

  @Override
  public void reabrir(Id id, LocalDate dia) {
    transacao.executar(
        () -> {
          var item = exigir(id);
          var respondido = item.respondidoEm(dia).map(LocalDateTime::toLocalDate).orElse(dia);
          item.reabrir(dia);
          itens.salvar(item);
          historico.sobre(id).stream()
              .filter(registro -> resposta(registro.tipo()))
              .filter(registro -> registro.quando().toLocalDate().equals(respondido))
              .forEach(registro -> historico.excluir(registro.id()));
          anotar(item, TipoDeRegistro.DESMARCADO, dia);
        });
    avisos.programar();
  }

  private boolean resposta(TipoDeRegistro tipo) {
    return tipo.encerra();
  }

  @Override
  public void responder(Id id, LocalDate dia, Acao acao) {
    var item = exigir(id);
    var agora = relogio.agora();
    var novaHora = adiamento.novaHora(acao, item, agora, preferencias.ler().ritmo());
    if (acao == Acao.FEITO) concluir(id, dia);
    else if (adiamento.pedeMaisTempo(acao) && item.passandoDaHora(dia, agora))
      responder(() -> registrar(id, i -> i.darMaisTempo(dia, novaHora.get(), agora)));
    else if (novaHora.isPresent())
      responder(() -> registrar(id, i -> i.adiar(dia, novaHora.get(), agora)));
    else if (acao == Acao.VOU_AGORA || acao == Acao.FOCO)
      responder(() -> registrar(id, i -> i.assumir(dia, agora)));
    else if (acao == Acao.COMBINADO) responder(() -> alterar(id, i -> i.combinar(dia)));
    else if (acao == Acao.PULAR) responder(() -> registrar(id, i -> i.pular(dia, agora)));
    else if (acao == Acao.SOLTAR) responder(() -> soltar(item));
    else if (acao == Acao.REMARCAR) responder(() -> remarcar(item, dia));
    if (acao != Acao.NENHUMA) tirarDaBarra(List.of(id), dia);
  }

  /** O que foi resolvido dentro do app para de tocar e sai das notificações. O futuro não avisou. */
  private void tirarDaBarra(List<Id> resolvidos, LocalDate dia) {
    if (!dia.isAfter(hoje())) resolvidos.forEach(notificador::retirar);
  }

  private void responder(Runnable mudanca) {
    transacao.executar(mudanca);
    avisos.programar();
  }

  private void remarcar(Item item, LocalDate dia) {
    var agora = relogio.agora();
    var titulo = textos.ler(Texto.de(Frase.REMARCAR_ITEM, item.titulo()));
    itens.salvar(
        Item.paraRemarcar(new Titulo(titulo), agora.toLocalDate().plusDays(1).atTime(preferencias.ler().ritmo().manha())));
    if (item.repete()) registrar(item.id(), i -> i.pular(dia, agora));
    else soltar(item);
  }

  private void soltar(Item item) {
    historico.registrar(item.soltar(relogio.agora()));
    itens.excluir(item.id());
  }

  @Override
  public void mudarDeDia(Id id, LocalDate dia) {
    transacao.executar(
        () -> {
          alterar(id, item -> item.mudarDeDia(dia));
          anotar(exigir(id), TipoDeRegistro.MUDOU_DE_DIA, dia);
        });
    avisos.programar();
  }

  @Override
  public Runnable excluir(Id id) {
    return excluir(id, hoje(), Alcance.TODOS);
  }

  @Override
  public Runnable excluir(Id id, LocalDate dia, Alcance alcance) {
    var juntos = juntos(id, dia);
    var antes = juntos.stream().map(Item::copia).collect(Collectors.toList());
    var tipo =
        alcance == Alcance.SO_ESTE_DIA ? TipoDeRegistro.FORA_DO_DIA : TipoDeRegistro.EXCLUIDO;
    var registro = exigir(id).registro(tipo, dia, relogio.agora());
    transacao.executar(
        () -> {
          for (var item : juntos) tirar(item, dia, alcance);
          historico.registrar(registro);
        });
    tirarDaBarra(
        juntos.stream().map(Item::id).collect(Collectors.toList()),
        alcance == Alcance.TODOS ? hoje() : dia);
    avisos.programar();
    return () -> desfazer(antes, registro);
  }

  private void tirar(Item item, LocalDate dia, Alcance alcance) {
    var agora = relogio.agora();
    if (alcance == Alcance.SO_ESTE_DIA) item.tirarDoDia(dia, agora);
    else if (alcance == Alcance.ESTE_E_OS_PROXIMOS && item.temAntesDe(dia))
      item.encerrar(dia, agora);
    else {
      itens.excluir(item.id());
      return;
    }
    itens.salvar(item);
  }

  private void desfazer(List<Item> antes, Registro registro) {
    transacao.executar(
        () -> {
          antes.forEach(itens::salvar);
          historico.excluir(registro.id());
        });
    avisos.programar();
  }

  @Override
  public void alternarEtapa(Id id, LocalDate dia, int indice) {
    transacao.executar(
        () -> {
          alterar(id, item -> item.alternarEtapa(dia, indice));
          var item = exigir(id);
          if (item.etapas(dia).todas().get(indice).feita())
            anotar(item, TipoDeRegistro.ETAPA_FEITA, dia);
        });
  }

  @Override
  public void comecarPor(Id id, LocalDate dia, String passo) {
    alterar(id, item -> item.comecarPor(dia, passo));
  }

  @Override
  public void guardarPista(Id id, LocalDate dia, String pista) {
    alterar(id, item -> item.guardarPista(dia, pista));
  }

  @Override
  public void ajustarEstimativa(Id id, int minutos) {
    alterar(id, item -> item.ajustarEstimativa(minutos));
  }

  @Override
  public void escolherMetodo(Id id, MetodoDeFoco metodo) {
    alterar(id, item -> item.escolherMetodo(metodo));
  }

  @Override
  public void porEmPrimeiro(Id id, LocalDate dia, boolean sim) {
    transacao.executar(
        () -> {
          for (var item : itens.todos())
            if (item.primeiraEm(dia)) alterar(item.id(), era -> era.porEmPrimeiro(dia, false));
          if (sim) alterar(id, item -> item.porEmPrimeiro(dia, true));
        });
  }

  /** O que mudou no plano. Nenhuma tela mostra, mas explica depois o que aconteceu. */
  private void anotar(Item item, TipoDeRegistro tipo, LocalDate dia) {
    historico.registrar(item.registro(tipo, dia, relogio.agora()));
  }

  private LocalDate hoje() {
    return relogio.agora().toLocalDate();
  }

  private void registrar(Id id, Function<Item, Registro> mudanca) {
    alterar(id, item -> historico.registrar(mudanca.apply(item)));
  }

  private void alterar(Id id, Consumer<Item> mudanca) {
    var item = exigir(id);
    mudanca.accept(item);
    itens.salvar(item);
  }

  private Item exigir(Id id) {
    return itens.buscar(id).orElseThrow(() -> new RegraVioladaException(Frase.ERRO_ITEM_SUMIU));
  }
}
