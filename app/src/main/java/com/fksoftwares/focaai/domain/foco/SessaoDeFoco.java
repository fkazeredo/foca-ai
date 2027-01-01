package com.fksoftwares.focaai.domain.foco;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Objects;
import java.util.Optional;

/** Um bloco de foco ou de descanso. Só existe uma sessão aberta por vez. */
public final class SessaoDeFoco {
  private static final long MINIMO_PARA_REGISTRAR = 10;

  private final Titulo titulo;
  private final Alvo alvo;
  private final MetodoDeFoco metodo;
  private final boolean descanso;
  private final int bloco;
  private Cronometro cronometro;
  private boolean encerrada;

  public SessaoDeFoco(
      Titulo titulo,
      Alvo alvo,
      MetodoDeFoco metodo,
      boolean descanso,
      int bloco,
      Cronometro cronometro) {
    this.titulo = Objects.requireNonNull(titulo);
    this.alvo = Objects.requireNonNull(alvo);
    this.metodo = Objects.requireNonNull(metodo);
    this.descanso = descanso;
    this.bloco = bloco;
    this.cronometro = Objects.requireNonNull(cronometro);
  }

  public static SessaoDeFoco iniciar(
      Titulo titulo, Alvo alvo, MetodoDeFoco metodo, Instante agora) {
    return new SessaoDeFoco(
        titulo, alvo, metodo, false, 1, Cronometro.iniciar(metodo.minutos() * 60L, agora));
  }

  public void pausar(Instante agora) {
    exigirAberta();
    exigir(!cronometro.pausado(), Frase.ERRO_JA_PAUSADA);
    cronometro = cronometro.pausar(agora);
  }

  public void continuar(Instante agora) {
    exigirAberta();
    exigir(cronometro.pausado(), Frase.ERRO_JA_EM_ANDAMENTO);
    cronometro = cronometro.continuar(agora);
  }

  public void estender(int minutos, Instante agora) {
    exigirAberta();
    exigir(cronometro.temLimite(), Frase.ERRO_SEM_LIMITE);
    cronometro = cronometro.estender(minutos * 60L, agora);
  }

  /** Encerra e devolve o que entra no histórico. Um toque acidental não vira registro. */
  public Optional<Registro> encerrar(Instante agora) {
    exigirAberta();
    encerrada = true;
    long segundos = cronometro.medir(agora);
    if (segundos < MINIMO_PARA_REGISTRAR) return Optional.empty();
    var registro =
        Registro.de(
                descanso ? TipoDeRegistro.DESCANSO : TipoDeRegistro.FOCO,
                titulo(),
                civil(agora.epoch()))
            .durando(segundos);
    var doAlvo = alvo.item().map(registro::sobre).orElse(registro);
    return Optional.of(alvo.dia().map(doAlvo::doDia).orElse(doAlvo));
  }

  public SessaoDeFoco descansar(Instante agora) {
    exigir(!descanso, Frase.ERRO_JA_DESCANSANDO);
    long segundos = metodo.pausaApos(cronometro.medir(agora), bloco) * 60L;
    return new SessaoDeFoco(
        titulo, alvo, metodo, true, bloco, Cronometro.iniciar(segundos, agora));
  }

  public SessaoDeFoco proximoBloco(Instante agora) {
    exigir(descanso, Frase.ERRO_TERMINE_O_BLOCO);
    return new SessaoDeFoco(
        titulo,
        alvo,
        metodo,
        false,
        bloco + 1,
        Cronometro.iniciar(metodo.minutos() * 60L, agora));
  }

  public void sincronizar(Instante agora) {
    cronometro = cronometro.sincronizar(agora);
  }

  public void sincronizarAposReinicio(Instante agora) {
    cronometro = cronometro.sincronizarAposReinicio(agora);
  }

  private void exigirAberta() {
    exigir(!encerrada, Frase.ERRO_JA_ENCERRADA);
  }

  public boolean acabou(Instante agora) {
    return cronometro.temLimite() && cronometro.restante(agora) <= 0;
  }

  public long restante(Instante agora) {
    return cronometro.restante(agora);
  }

  public long decorrido(Instante agora) {
    return cronometro.medir(agora);
  }

  /** Hora civil do fim, quando existe um fim marcado e a contagem está correndo. */
  public Optional<LocalDateTime> terminaEm() {
    if (!cronometro.temLimite() || cronometro.pausado()) return Optional.empty();
    long falta = (cronometro.duracao() - cronometro.acumulado()) * 1000;
    return Optional.of(civil(cronometro.referencia().epoch() + falta));
  }

  private static LocalDateTime civil(long epoch) {
    return LocalDateTime.ofInstant(Instant.ofEpochMilli(epoch), ZoneId.systemDefault());
  }

  public String titulo() {
    return titulo.texto();
  }

  public Alvo alvo() {
    return alvo;
  }

  public MetodoDeFoco metodo() {
    return metodo;
  }

  public boolean descanso() {
    return descanso;
  }

  public int bloco() {
    return bloco;
  }

  public boolean pausada() {
    return cronometro.pausado();
  }

  public boolean temLimite() {
    return cronometro.temLimite();
  }

  public Cronometro cronometro() {
    return cronometro;
  }
}
