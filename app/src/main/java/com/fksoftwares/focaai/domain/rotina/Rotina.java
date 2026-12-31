package com.fksoftwares.focaai.domain.rotina;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.shared.Etapas;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/** Sequência que se repete. Raiz de agregado das execuções de cada dia. */
public final class Rotina {
  private final Id id;
  private PlanoDeRotina plano;
  private boolean pausada;
  private final Map<LocalDate, Execucao> execucoes = new TreeMap<>();

  public Rotina(Id id, PlanoDeRotina plano, boolean pausada, Collection<Execucao> execucoes) {
    this.id = Objects.requireNonNull(id);
    this.plano = Objects.requireNonNull(plano);
    this.pausada = pausada;
    for (var execucao : execucoes) this.execucoes.put(execucao.dia(), execucao);
  }

  public static Rotina nova(PlanoDeRotina plano) {
    return new Rotina(Id.novo(), plano, false, List.of());
  }

  public boolean acontece(LocalDate dia) {
    var execucao = execucoes.get(dia);
    if (execucao != null && execucao.estado() != Execucao.Estado.ABERTA)
      return execucao.estado() == Execucao.Estado.CONCLUIDA;
    return !pausada && plano.recorrencia().ocorre(plano.inicio(), dia);
  }

  public boolean pendente(LocalDate dia) {
    return acontece(dia) && noDia(dia).estado() == Execucao.Estado.ABERTA;
  }

  public Registro concluir(LocalDate dia, LocalDateTime agora) {
    exigirPendente(dia);
    guardar(noDia(dia).em(Execucao.Estado.CONCLUIDA));
    return Registro.de(TipoDeRegistro.ROTINA_CONCLUIDA, titulo(), agora).sobre(id);
  }

  public void reabrir(LocalDate dia) {
    exigir(noDia(dia).estado() == Execucao.Estado.CONCLUIDA, "A rotina já está aberta");
    guardar(noDia(dia).em(Execucao.Estado.ABERTA));
  }

  public void pular(LocalDate dia) {
    exigirPendente(dia);
    guardar(noDia(dia).em(Execucao.Estado.PULADA));
  }

  public void alternarEtapa(LocalDate dia, int indice) {
    exigirPendente(dia);
    guardar(noDia(dia).com(noDia(dia).etapas().alternar(indice)));
  }

  public void guardarPista(LocalDate dia, String texto) {
    guardar(noDia(dia).comPista(texto));
  }

  public void pausar() {
    pausada = true;
  }

  public void continuar() {
    pausada = false;
  }

  /** Dias concluídos mantêm o roteiro que tinham; os abertos seguem o novo. */
  public void revisar(PlanoDeRotina novo) {
    exigir(!novo.gatilho().dependeDe(id), "A rotina não pode esperar por ela mesma");
    for (var execucao : List.copyOf(execucoes.values()))
      if (execucao.estado() == Execucao.Estado.ABERTA)
        guardar(execucao.com(execucao.etapas().trocarPor(novo.etapas())));
    plano = novo;
  }

  /** Marca a hora de hoje quando a atividade anterior termina. Vale uma vez por dia. */
  public boolean liberarApos(Id atividade, LocalDateTime conclusao) {
    if (!plano.gatilho().dependeDe(atividade)) return false;
    var comeco = conclusao.plusMinutes(plano.gatilho().minutosDepois()).withSecond(0).withNano(0);
    var execucao = noDia(comeco.toLocalDate());
    if (!pendente(comeco.toLocalDate()) || execucao.liberadaPara().isPresent()) return false;
    guardar(execucao.liberada(comeco));
    return true;
  }

  private Execucao noDia(LocalDate dia) {
    var execucao = execucoes.get(dia);
    return execucao == null ? Execucao.aberta(dia, Etapas.de(plano.etapas())) : execucao;
  }

  private void guardar(Execucao execucao) {
    execucoes.put(execucao.dia(), execucao);
  }

  private void exigirPendente(LocalDate dia) {
    exigir(pendente(dia), "A rotina não está aberta nesse dia");
  }

  public Optional<LocalTime> horario(LocalDate dia) {
    return noDia(dia).liberadaPara().map(LocalDateTime::toLocalTime).or(plano.gatilho()::hora);
  }

  public Etapas etapas(LocalDate dia) {
    return noDia(dia).etapas();
  }

  public String pista(LocalDate dia) {
    return noDia(dia).pista();
  }

  public Optional<String> proximoPasso(LocalDate dia) {
    return pista(dia).isEmpty() ? etapas(dia).proxima() : Optional.of(pista(dia));
  }

  public Id id() {
    return id;
  }

  public String titulo() {
    return plano.titulo().texto();
  }

  public PlanoDeRotina plano() {
    return plano;
  }

  public boolean pausada() {
    return pausada;
  }

  public List<Execucao> execucoes() {
    return new ArrayList<>(execucoes.values());
  }
}
