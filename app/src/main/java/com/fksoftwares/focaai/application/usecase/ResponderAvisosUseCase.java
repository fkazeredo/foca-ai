package com.fksoftwares.focaai.application.usecase;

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
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import com.fksoftwares.focaai.domain.shared.Virada;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class ResponderAvisosUseCase implements ResponderAvisosPort {
  /** A partir daqui, uma pergunta só no lugar de várias. */
  private static final int MUITAS_PERGUNTAS = 3;

  private final ProgramarAvisosUseCase programacao;
  private final GerenciarItensPort itens;
  private final RotinaRepositoryPort rotinas;
  private final PreferenciasPort preferencias;
  private final NotificadorPort notificador;
  private final RelogioPort relogio;
  private final ConversaService conversas;

  public ResponderAvisosUseCase(
      ProgramarAvisosUseCase programacao,
      GerenciarItensPort itens,
      RotinaRepositoryPort rotinas,
      PreferenciasPort preferencias,
      NotificadorPort notificador,
      RelogioPort relogio,
      Vocabulario vocabulario) {
    this.programacao = programacao;
    this.itens = itens;
    this.rotinas = rotinas;
    this.preferencias = preferencias;
    this.notificador = notificador;
    this.relogio = relogio;
    this.conversas = new ConversaService(vocabulario);
  }

  @Override
  public void entregar(Aviso aviso) {
    if (aindaPrevisto(aviso) && !resumir(aviso)) mostrar(aviso);
    programacao.programar();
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
    var dia = new Dia(Virada.dia(agora), itens.listar(), new Rotinas(rotinas.todas()));
    return dia.itens().stream()
        .filter(item -> item.aberto() && item.tipo().pedeResposta())
        .filter(item -> item.comeca().filter(hora -> hora.isBefore(agora)).isPresent())
        .collect(Collectors.toList());
  }

  @Override
  public Optional<Mensagem> conversar(Aviso aviso) {
    boolean mostrarTitulos = preferencias.ler().titulosNosAvisos();
    if (aviso.item().isEmpty()) return Optional.of(Mensagem.de(aviso, mostrarTitulos));
    return aberto(aviso)
        .map(
            item ->
                conversas.sobre(
                    item,
                    aviso.dia().orElseThrow(),
                    aviso.passo().orElse(Passo.ABERTURA),
                    relogio.agora()))
        .map(conversa -> Mensagem.de(conversa, mostrarTitulos));
  }

  private Optional<Item> aberto(Aviso aviso) {
    return aviso
        .item()
        .flatMap(itens::buscar)
        .filter(item -> item.aberto(aviso.dia().orElseThrow()));
  }

  @Override
  public void responder(Aviso aviso, Resposta resposta) {
    if (aberto(aviso).isEmpty()) {
      aviso.item().ifPresent(notificador::retirar);
      return;
    }
    if (resposta.proximo().isPresent()) {
      mostrar(aviso.em(resposta.proximo().get(), agora(), Intensidade.CONVERSA));
      return;
    }
    notificador.retirar(aviso.item().orElseThrow());
    if (resposta.acao() != Acao.NENHUMA)
      itens.responder(
          aviso.item().orElseThrow(), aviso.dia().orElseThrow(), resposta.acao());
  }

  /** Parar o som não é responder: a notificação fica na barra. */
  @Override
  public void pararSom(Aviso aviso) {
    if (aviso.item().isEmpty()) {
      notificador.retirar(aviso.tipo());
      return;
    }
    notificador.retirar(aviso.item().get());
    aberto(aviso)
        .ifPresent(
            item ->
                mostrar(
                    aviso.em(
                        aviso.passo().orElse(Passo.ABERTURA), agora(), Intensidade.DISCRETO)));
  }

  private LocalDateTime agora() {
    return relogio.agora();
  }

  private void mostrar(Aviso aviso) {
    conversar(aviso).ifPresent(mensagem -> notificador.mostrar(aviso, mensagem));
  }
}
