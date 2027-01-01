package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.AntesDeAgirPort;
import com.fksoftwares.focaai.application.port.in.GerenciarItensPort;
import com.fksoftwares.focaai.application.port.in.ResponderAvisosPort;
import com.fksoftwares.focaai.application.port.out.NotificadorPort;
import com.fksoftwares.focaai.application.port.out.PreferenciasPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.domain.aviso.Aviso;
import com.fksoftwares.focaai.domain.aviso.Intensidade;
import com.fksoftwares.focaai.domain.aviso.Mensagem;
import com.fksoftwares.focaai.domain.aviso.TipoDeAviso;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.item.Acao;
import com.fksoftwares.focaai.domain.item.ConversaService;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.Passo;
import com.fksoftwares.focaai.domain.item.Resposta;
import com.fksoftwares.focaai.domain.item.Vocabulario;
import com.fksoftwares.focaai.domain.item.Conversa;
import com.fksoftwares.focaai.domain.item.Conversa.Porta;
import com.fksoftwares.focaai.domain.regra.Freada;
import com.fksoftwares.focaai.domain.regra.Impulso;
import com.fksoftwares.focaai.domain.regra.Momento;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class ResponderAvisosUseCase implements ResponderAvisosPort {
  /** A partir daqui, uma pergunta só no lugar de várias. */
  private static final int MUITAS_PERGUNTAS = 3;

  private final ProgramarAvisosUseCase programacao;
  private final GerenciarItensPort itens;
  private final AntesDeAgirPort antesDeAgir;
  private final RotinaRepositoryPort rotinas;
  private final PreferenciasPort preferencias;
  private final NotificadorPort notificador;
  private final RelogioPort relogio;
  private final ConversaService conversas;

  public ResponderAvisosUseCase(
      ProgramarAvisosUseCase programacao,
      GerenciarItensPort itens,
      AntesDeAgirPort antesDeAgir,
      RotinaRepositoryPort rotinas,
      PreferenciasPort preferencias,
      NotificadorPort notificador,
      RelogioPort relogio,
      Vocabulario vocabulario) {
    this.programacao = programacao;
    this.itens = itens;
    this.antesDeAgir = antesDeAgir;
    this.rotinas = rotinas;
    this.preferencias = preferencias;
    this.notificador = notificador;
    this.relogio = relogio;
    this.conversas = new ConversaService(vocabulario);
  }

  @Override
  public void entregar(Aviso aviso) {
    if (aindaPrevisto(aviso)) {
      if (aviso.tipo() == TipoDeAviso.FIM_DO_SILENCIO) contarOQuePassou();
      else if (!resumir(aviso)) mostrar(aviso);
    }
    programacao.programar();
  }

  /** Só fala quando há algo: o que chegou a hora durante o silêncio e continua sem resposta. */
  private void contarOQuePassou() {
    var silencio = preferencias.ler().silencio().orElseThrow();
    var nomes =
        doDia().itens().stream()
            .filter(item -> item.aberto() && item.comeca().filter(silencio::cobre).isPresent())
            .map(ItemDoDia::titulo)
            .distinct()
            .collect(Collectors.joining(", "));
    if (!nomes.isEmpty())
      mostrar(
          Aviso.geral(TipoDeAviso.FIM_DO_SILENCIO, nomes, agora(), Intensidade.LEMBRETE));
  }

  /** Refaz a conta no instante do aviso: se o plano mudou, ele não aparece mais. */
  private boolean aindaPrevisto(Aviso aviso) {
    return programacao.previstos(aviso.quando().minusSeconds(1)).stream()
        .anyMatch(previsto -> previsto.chave().equals(aviso.chave()));
  }

  private boolean resumir(Aviso aviso) {
    if (!aviso.passo().equals(Optional.of(Passo.PERGUNTA))) return false;
    if (aviso.intensidade() == Intensidade.ALARME) return false;
    var esperando = esperandoResposta();
    if (esperando.size() < MUITAS_PERGUNTAS) return false;
    for (var item : esperando) notificador.retirar(item.id());
    mostrar(
        Aviso.geral(
            TipoDeAviso.VARIOS,
            String.valueOf(esperando.size()),
            relogio.agora(),
            Intensidade.LEMBRETE));
    return true;
  }

  private List<ItemDoDia> esperandoResposta() {
    var agora = relogio.agora();
    return doDia().itens().stream()
        .filter(item -> item.aberto() && item.tipo().pedeResposta())
        .filter(item -> item.comeca().filter(hora -> hora.isBefore(agora)).isPresent())
        .collect(Collectors.toList());
  }

  private Dia doDia() {
    return Dia.deAgora(
        agora(),
        itens.listar(),
        new Rotinas(rotinas.todas()),
        preferencias.ler().ritmo().manha());
  }

  @Override
  public Optional<Mensagem> conversar(Aviso aviso) {
    boolean mostrarTitulos = preferencias.ler().titulosNosAvisos();
    if (aviso.item().isEmpty()) return Optional.of(Mensagem.de(aviso, mostrarTitulos));
    return (aviso.juntos().isEmpty() ? conversa(aviso) : conversaDeVarios(aviso))
        .map(conversa -> Mensagem.de(conversa, mostrarTitulos));
  }

  private Optional<Conversa> conversa(Aviso aviso) {
    return aberto(aviso)
        .map(
            item ->
                conversas
                    .sobre(
                        item,
                        aviso.dia().orElseThrow(),
                        aviso.passo().orElse(Passo.ABERTURA),
                        relogio.agora(),
                        preferencias.ler().ritmo())
                    .sob(resposta -> porta(item, aviso.dia().orElseThrow(), resposta.acao())));
  }

  /** Só os que ainda esperam resposta. */
  private Optional<Conversa> conversaDeVarios(Aviso aviso) {
    var abertos = abertos(aviso);
    if (abertos.isEmpty()) return Optional.empty();
    return Optional.of(
        conversas.sobreVarios(
            abertos.stream().map(este -> aberto(este).orElseThrow()).collect(Collectors.toList()),
            aviso.dia().orElseThrow(),
            abertos.stream().flatMap(este -> conversa(este).stream()).collect(Collectors.toList())));
  }

  private List<Aviso> abertos(Aviso aviso) {
    return aviso.separados().stream()
        .filter(este -> aberto(este).isPresent())
        .collect(Collectors.toList());
  }

  /** Com regra, o botão abre o app. Sem exceção, pedir mais tempo deixa de existir. */
  private Porta porta(Item item, LocalDate dia, Acao acao) {
    var freada = impulso(item, dia, acao).flatMap(antesDeAgir::avaliar);
    if (freada.isEmpty()) return Porta.LIVRE;
    var momento = freada.get().termos().momento();
    boolean fecha =
        freada.get().saida() == Freada.Saida.NENHUMA
            && (momento == Momento.LAZER || momento == Momento.DORMIR);
    return fecha ? Porta.FECHADA : Porta.COM_REGRA;
  }

  private Optional<Impulso> impulso(Item item, LocalDate dia, Acao acao) {
    return item.tipo()
        .impulso(acao)
        .map(momento -> antesDeAgir.impulso(momento).sobre(item.id(), dia));
  }

  private Optional<Item> aberto(Aviso aviso) {
    return aviso
        .item()
        .flatMap(itens::buscar)
        .filter(item -> item.aberto(aviso.dia().orElseThrow()));
  }

  @Override
  public void responder(Aviso aviso, Resposta resposta) {
    if (!aviso.juntos().isEmpty()) {
      responderPorTodos(aviso, resposta.acao());
      return;
    }
    if (aberto(aviso).isEmpty()) {
      aviso.item().ifPresent(notificador::retirar);
      return;
    }
    if (resposta.proximo().isPresent()) {
      mostrar(aviso.em(resposta.proximo().get(), agora(), Intensidade.CONVERSA));
      return;
    }
    var dia = aviso.dia().orElseThrow();
    var impulso = impulso(aberto(aviso).orElseThrow(), dia, resposta.acao());
    if (impulso.flatMap(antesDeAgir::avaliar).isPresent()) {
      mostrar(
          aviso.em(aviso.passo().orElse(Passo.ABERTURA), agora(), Intensidade.CONVERSA));
      return;
    }
    impulso.ifPresent(antesDeAgir::passar);
    notificador.retirar(aviso.item().orElseThrow());
    if (resposta.acao() != Acao.NENHUMA)
      itens.responder(
          aviso.item().orElseThrow(), aviso.dia().orElseThrow(), resposta.acao());
  }

  private void responderPorTodos(Aviso aviso, Acao acao) {
    notificador.retirar(aviso.item().orElseThrow());
    for (var este : abertos(aviso))
      if (acao == Acao.UMA_POR_VEZ)
        mostrar(este.em(este.passo().orElse(Passo.ABERTURA), agora(), Intensidade.CONVERSA));
      else itens.responder(este.item().orElseThrow(), este.dia().orElseThrow(), acao);
  }

  /** Parar o som não é responder: a notificação fica na barra. */
  @Override
  public void pararSom(Aviso aviso) {
    if (aviso.item().isEmpty()) {
      notificador.retirar(aviso.tipo());
      return;
    }
    notificador.retirar(aviso.item().get());
    if (!abertos(aviso).isEmpty())
      mostrar(aviso.em(aviso.passo().orElse(Passo.ABERTURA), agora(), Intensidade.DISCRETO));
  }

  private LocalDateTime agora() {
    return relogio.agora();
  }

  /** Tudo o que chega à pessoa passa por aqui: é onde o Não perturbe vale. */
  private void mostrar(Aviso aviso) {
    boolean emSilencio = preferencias.ler().silencio(agora()).isPresent();
    var entregue = emSilencio ? aviso.calado() : aviso;
    conversar(entregue).ifPresent(mensagem -> notificador.mostrar(entregue, mensagem));
  }
}
