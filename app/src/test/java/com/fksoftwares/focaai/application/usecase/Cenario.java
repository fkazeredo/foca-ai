package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.Leitura;
import com.fksoftwares.focaai.adapter.out.memoria.*;
import com.fksoftwares.focaai.application.port.out.*;
import com.fksoftwares.focaai.configuration.*;
import com.fksoftwares.focaai.domain.aviso.*;
import com.fksoftwares.focaai.domain.foco.Instante;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.item.Passo;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.*;
import java.util.*;

/** Aplicação inteira em memória, com relógio controlado. */
final class Cenario implements RelogioPort, AgendadorDeAvisosPort, NotificadorPort {
  LocalDateTime agora = LocalDateTime.of(2026, 12, 31, 10, 0);
  final List<Aviso> programados = new ArrayList<>();
  final List<Mensagem> mostrados = new ArrayList<>();
  final List<Aviso> naTela = new ArrayList<>();
  final Set<Id> retirados = new HashSet<>();
  boolean calou;
  final CasosDeUso app = new CasosDeUso(portas());

  private Portas portas() {
    return PortasEmMemoria.com(
        this, this, this, new Idioma(Leitura::ler, Leitura.vocabulario()));
  }

  void avancar(long minutos) {
    agora = agora.plusMinutes(minutos);
  }

  Aviso programado(TipoDeAviso tipo) {
    return programados.stream().filter(aviso -> aviso.tipo() == tipo).findFirst().orElseThrow();
  }

  boolean temProgramado(TipoDeAviso tipo) {
    return programados.stream().anyMatch(aviso -> aviso.tipo() == tipo);
  }

  Optional<Aviso> chamada(Id item, Passo passo) {
    return programados.stream()
        .filter(aviso -> aviso.item().equals(Optional.of(item)))
        .filter(aviso -> aviso.passo().equals(Optional.of(passo)))
        .findFirst();
  }

  /** O tempo passa e tudo que estava programado chega, na ordem. */
  void ate(LocalTime hora) {
    var fim = agora.toLocalDate().atTime(hora);
    while (!programados.isEmpty() && !programados.get(0).quando().isAfter(fim)) {
      var proximo = programados.get(0);
      agora = proximo.quando();
      app.responderAvisos.entregar(proximo);
    }
    agora = fim;
  }

  Mensagem ultima() {
    return mostrados.get(mostrados.size() - 1);
  }

  String titulo() {
    return Leitura.ler(ultima().titulo());
  }

  String texto() {
    return Leitura.ler(ultima().texto());
  }

  void tocar(String rotulo) {
    var aviso = naTela.get(naTela.size() - 1);
    var resposta =
        ultima().respostas().stream()
            .filter(opcao -> Leitura.ler(opcao.rotulo()).equals(rotulo))
            .findFirst()
            .orElseThrow(() -> new AssertionError(rotulo + " não está em " + titulo()));
    app.responderAvisos.responder(aviso, resposta);
  }

  @Override
  public LocalDateTime agora() {
    return agora;
  }

  @Override
  public Instante instante() {
    long epoch = agora.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    return new Instante(epoch, epoch - 1_000_000);
  }

  @Override
  public void reprogramar(List<Aviso> avisos) {
    programados.clear();
    programados.addAll(avisos);
  }

  @Override
  public void mostrar(Aviso aviso, Mensagem mensagem) {
    mostrados.add(mensagem);
    naTela.add(aviso);
  }

  @Override
  public void calar() {
    calou = true;
  }

  @Override
  public void retirar(Id item) {
    retirados.add(item);
  }

  @Override
  public void retirar(TipoDeAviso tipo) {}

  @Override
  public void acompanhar(Optional<SessaoDeFoco> sessao) {}
}
