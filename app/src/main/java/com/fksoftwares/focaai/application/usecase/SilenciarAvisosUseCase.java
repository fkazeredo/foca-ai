package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.SilenciarAvisosPort;
import com.fksoftwares.focaai.application.port.out.NotificadorPort;
import com.fksoftwares.focaai.application.port.out.PreferenciasPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.domain.aviso.Aviso;
import com.fksoftwares.focaai.domain.aviso.Intensidade;
import com.fksoftwares.focaai.domain.item.Passo;
import com.fksoftwares.focaai.domain.preferencia.Silencio;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class SilenciarAvisosUseCase implements SilenciarAvisosPort {
  private static final int HORAS_A_MOSTRAR = 24;

  private final PreferenciasPort preferencias;
  private final ProgramarAvisosUseCase programacao;
  private final NotificadorPort notificador;
  private final RelogioPort relogio;

  public SilenciarAvisosUseCase(
      PreferenciasPort preferencias,
      ProgramarAvisosUseCase programacao,
      NotificadorPort notificador,
      RelogioPort relogio) {
    this.preferencias = preferencias;
    this.programacao = programacao;
    this.notificador = notificador;
    this.relogio = relogio;
  }

  @Override
  public Optional<Silencio> atual() {
    return preferencias.ler().silencio(relogio.agora());
  }

  @Override
  public List<Aviso> oQueFicaCalado(LocalDateTime ate) {
    var agora = relogio.agora();
    var limite = ate == null ? agora.plusHours(HORAS_A_MOSTRAR) : ate;
    var porAssunto = new LinkedHashMap<String, Aviso>();
    programacao.previstos(agora).stream()
        .flatMap(aviso -> aviso.separados().stream())
        .filter(aviso -> aviso.intensidade() == Intensidade.ALARME)
        .filter(aviso -> aviso.quando().isBefore(limite))
        .forEach(
            aviso ->
                porAssunto.merge(
                    aviso.item().map(item -> item + "|" + aviso.dia()).orElse(aviso.titulo()),
                    aviso,
                    SilenciarAvisosUseCase::oDaHora));
    return new ArrayList<>(porAssunto.values())
        .stream().sorted(Comparator.comparing(Aviso::quando)).collect(Collectors.toList());
  }

  /** Entre o alarme antes e o da hora, o que diz quando a coisa acontece. */
  private static Aviso oDaHora(Aviso um, Aviso outro) {
    boolean naHora = um.passo().filter(passo -> passo != Passo.ALARME_ANTES).isPresent();
    return naHora || um.item().isEmpty() ? um : outro;
  }

  @Override
  public void ligar(LocalDateTime ate) {
    var novo = Silencio.ligar(relogio.agora(), ate);
    var desde = atual().map(Silencio::desde).orElse(novo.desde());
    guardar(Silencio.reconstituir(desde, ate));
    notificador.calar();
  }

  @Override
  public void desligar() {
    guardar(null);
  }

  private void guardar(Silencio silencio) {
    preferencias.salvar(preferencias.ler().comSilencio(silencio));
    programacao.programar();
  }
}
