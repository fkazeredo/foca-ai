package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.ConduzirFocoPort;
import com.fksoftwares.focaai.application.port.in.ProgramarAvisosPort;
import com.fksoftwares.focaai.application.port.out.DistracaoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.HistoricoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.NotificadorPort;
import com.fksoftwares.focaai.application.port.out.PreferenciasPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.SessaoDeFocoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TarefaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TransacaoPort;
import com.fksoftwares.focaai.domain.foco.Alvo;
import com.fksoftwares.focaai.domain.foco.Distracao;
import com.fksoftwares.focaai.domain.foco.Instante;
import com.fksoftwares.focaai.domain.foco.MetodoDeFoco;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

public final class ConduzirFocoUseCase implements ConduzirFocoPort {
  private final SessaoDeFocoRepositoryPort sessoes;
  private final DistracaoRepositoryPort distracoes;
  private final TarefaRepositoryPort tarefas;
  private final RotinaRepositoryPort rotinas;
  private final HistoricoRepositoryPort historico;
  private final PreferenciasPort preferencias;
  private final NotificadorPort notificador;
  private final RelogioPort relogio;
  private final TransacaoPort transacao;
  private final ProgramarAvisosPort avisos;

  public ConduzirFocoUseCase(
      SessaoDeFocoRepositoryPort sessoes,
      DistracaoRepositoryPort distracoes,
      TarefaRepositoryPort tarefas,
      RotinaRepositoryPort rotinas,
      HistoricoRepositoryPort historico,
      PreferenciasPort preferencias,
      NotificadorPort notificador,
      RelogioPort relogio,
      TransacaoPort transacao,
      ProgramarAvisosPort avisos) {
    this.sessoes = sessoes;
    this.distracoes = distracoes;
    this.tarefas = tarefas;
    this.rotinas = rotinas;
    this.historico = historico;
    this.preferencias = preferencias;
    this.notificador = notificador;
    this.relogio = relogio;
    this.transacao = transacao;
    this.avisos = avisos;
  }

  @Override
  public Optional<SessaoDeFoco> atual() {
    return sessoes.aberta();
  }

  @Override
  public Instante agora() {
    return relogio.instante();
  }

  @Override
  public void iniciar(Titulo titulo, Alvo alvo, MetodoDeFoco metodo) {
    RegraVioladaException.exigir(sessoes.aberta().isEmpty(), "Encerre a sessão atual primeiro");
    preferencias.salvar(preferencias.ler().comMetodo(metodo));
    abrir(SessaoDeFoco.iniciar(titulo, alvo, metodo, relogio.instante()));
  }

  @Override
  public void pausar() {
    alterar(sessao -> sessao.pausar(relogio.instante()));
  }

  @Override
  public void continuar() {
    alterar(sessao -> sessao.continuar(relogio.instante()));
  }

  @Override
  public void estender(int minutos) {
    alterar(sessao -> sessao.estender(minutos, relogio.instante()));
  }

  @Override
  public void encerrar(String pista) {
    transacao.executar(
        () -> {
          var sessao = exigir();
          if (!pista.isBlank()) deixarPista(sessao.alvo(), pista);
          registrarFim(sessao);
          sessoes.limpar();
        });
    atualizarAvisos();
  }

  @Override
  public void descartar() {
    sessoes.limpar();
    atualizarAvisos();
  }

  @Override
  public void descansar() {
    trocar(sessao -> sessao.descansar(relogio.instante()));
  }

  @Override
  public void proximoBloco() {
    trocar(sessao -> sessao.proximoBloco(relogio.instante()));
  }

  @Override
  public void anotar(String texto) {
    var distracao = Distracao.anotar(new Titulo(texto), relogio.agora());
    transacao.executar(
        () -> {
          distracoes.salvar(distracao);
          historico.registrar(distracao.registro());
        });
  }

  @Override
  public List<Distracao> distracoes() {
    return distracoes.todas().stream()
        .filter(distracao -> !distracao.resolvida())
        .collect(Collectors.toList());
  }

  @Override
  public void virarTarefa(Id id) {
    transacao.executar(
        () -> {
          var distracao = exigirDistracao(id);
          tarefas.salvar(distracao.virarTarefa());
          distracoes.salvar(distracao);
        });
  }

  @Override
  public void descartarDistracao(Id id) {
    var distracao = exigirDistracao(id);
    distracao.descartar();
    distracoes.salvar(distracao);
  }

  @Override
  public void sincronizar(boolean aparelhoReiniciou) {
    if (sessoes.aberta().isEmpty()) return;
    alterar(
        sessao -> {
          if (aparelhoReiniciou) sessao.sincronizarAposReinicio(relogio.instante());
          else sessao.sincronizar(relogio.instante());
        });
  }

  private void deixarPista(Alvo alvo, String pista) {
    var item = alvo.item().orElse(null);
    if (alvo.tipo() == Alvo.Tipo.TAREFA)
      tarefas
          .buscar(item)
          .ifPresent(
              tarefa -> {
                tarefa.guardarPista(pista);
                tarefas.salvar(tarefa);
              });
    if (alvo.tipo() == Alvo.Tipo.ROTINA)
      rotinas
          .buscar(item)
          .ifPresent(
              rotina -> {
                rotina.guardarPista(alvo.dia().orElseThrow(), pista);
                rotinas.salvar(rotina);
              });
  }

  private void trocar(UnaryOperator<SessaoDeFoco> proxima) {
    transacao.executar(
        () -> {
          var sessao = exigir();
          var nova = proxima.apply(sessao);
          registrarFim(sessao);
          sessoes.salvar(nova);
        });
    atualizarAvisos();
  }

  private void registrarFim(SessaoDeFoco sessao) {
    sessao.encerrar(relogio.instante()).ifPresent(historico::registrar);
  }

  private void alterar(Consumer<SessaoDeFoco> mudanca) {
    var sessao = exigir();
    mudanca.accept(sessao);
    abrir(sessao);
  }

  private void abrir(SessaoDeFoco sessao) {
    sessoes.salvar(sessao);
    atualizarAvisos();
  }

  private void atualizarAvisos() {
    notificador.acompanhar(sessoes.aberta());
    avisos.programar();
  }

  private SessaoDeFoco exigir() {
    return sessoes.aberta().orElseThrow(() -> new RegraVioladaException("Nenhuma sessão aberta"));
  }

  private Distracao exigirDistracao(Id id) {
    return distracoes
        .buscar(id)
        .orElseThrow(() -> new RegraVioladaException("Essa anotação não existe mais"));
  }
}
