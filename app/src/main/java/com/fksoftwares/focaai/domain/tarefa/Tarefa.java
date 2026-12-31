package com.fksoftwares.focaai.domain.tarefa;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.shared.Etapas;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/** Algo a fazer uma vez. Raiz de agregado: etapas, pista e conclusão só mudam por aqui. */
public final class Tarefa {
  private final Id id;
  private PlanoDeTarefa plano;
  private Etapas etapas;
  private String pista;
  private boolean fixada;
  private LocalDateTime concluidaEm;

  public Tarefa(
      Id id,
      PlanoDeTarefa plano,
      Etapas etapas,
      String pista,
      boolean fixada,
      LocalDateTime concluidaEm) {
    this.id = Objects.requireNonNull(id);
    this.plano = Objects.requireNonNull(plano);
    this.etapas = Objects.requireNonNull(etapas);
    this.pista = pista.trim();
    this.fixada = fixada;
    this.concluidaEm = concluidaEm;
  }

  public static Tarefa nova(PlanoDeTarefa plano) {
    return new Tarefa(Id.novo(), plano, Etapas.de(plano.etapas()), "", false, null);
  }

  public Registro concluir(LocalDateTime agora) {
    exigirAberta();
    concluidaEm = agora;
    fixada = false;
    return Registro.de(TipoDeRegistro.TAREFA_CONCLUIDA, titulo(), agora).sobre(id);
  }

  public void reabrir() {
    exigir(concluidaEm != null, "A tarefa já está aberta");
    concluidaEm = null;
  }

  public void revisar(PlanoDeTarefa novo) {
    etapas = etapas.trocarPor(novo.etapas());
    plano = novo;
  }

  public void reagendar(LocalDate dia) {
    exigirAberta();
    plano = plano.noDia(Objects.requireNonNull(dia));
  }

  public void ajustarEstimativa(int minutos) {
    plano = plano.durando(minutos);
  }

  public void alternarEtapa(int indice) {
    exigirAberta();
    etapas = etapas.alternar(indice);
  }

  public void comecarPor(String passo) {
    exigirAberta();
    etapas = etapas.incluirAgora(passo);
    pista = "";
  }

  public void guardarPista(String texto) {
    pista = texto.trim();
  }

  public void fixar() {
    exigirAberta();
    fixada = true;
  }

  public void soltar() {
    fixada = false;
  }

  private void exigirAberta() {
    exigir(aberta(), "Essa tarefa já foi concluída");
  }

  public boolean aberta() {
    return concluidaEm == null;
  }

  public boolean atrasada(LocalDate hoje) {
    return aberta() && plano.dia().filter(dia -> dia.isBefore(hoje)).isPresent();
  }

  /** O que fazer ao voltar: a pista deixada ou, sem ela, a primeira etapa aberta. */
  public Optional<String> proximoPasso() {
    return pista.isEmpty() ? etapas.proxima() : Optional.of(pista);
  }

  public Id id() {
    return id;
  }

  public String titulo() {
    return plano.titulo().texto();
  }

  public PlanoDeTarefa plano() {
    return plano;
  }

  public Etapas etapas() {
    return etapas;
  }

  public String pista() {
    return pista;
  }

  public boolean fixada() {
    return fixada;
  }

  public Optional<LocalDateTime> concluidaEm() {
    return Optional.ofNullable(concluidaEm);
  }
}
