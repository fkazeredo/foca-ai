package com.fksoftwares.focaai.domain.preferencia;

import com.fksoftwares.focaai.domain.item.Antecedencia;
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco;
import com.fksoftwares.focaai.domain.shared.Ritmo;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

/** Escolhas de uso. Por fora é imutável: cada mudança gera uma nova versão. */
public final class Preferencias {
  public enum Tema {
    SISTEMA,
    CLARO,
    ESCURO
  }

  private Tema tema = Tema.SISTEMA;
  private boolean coresDoAparelho;
  private LocalDate poucaEnergiaEm;
  private boolean titulosNosAvisos = true;
  private boolean telaProtegida;
  private boolean tourVisto;
  private MetodoDeFoco metodo = MetodoDeFoco.INICIO_CURTO;
  private String som = "";
  private Antecedencia antecedencia = Antecedencia.padrao();
  private Ritmo ritmo = Ritmo.padrao();
  private LocalDate ultimoBackup;
  private Silencio silencio;

  private Preferencias() {}

  private Preferencias(Preferencias outras) {
    tema = outras.tema;
    coresDoAparelho = outras.coresDoAparelho;
    poucaEnergiaEm = outras.poucaEnergiaEm;
    titulosNosAvisos = outras.titulosNosAvisos;
    telaProtegida = outras.telaProtegida;
    tourVisto = outras.tourVisto;
    metodo = outras.metodo;
    som = outras.som;
    antecedencia = outras.antecedencia;
    ritmo = outras.ritmo;
    ultimoBackup = outras.ultimoBackup;
    silencio = outras.silencio;
  }

  public static Preferencias iniciais() {
    return new Preferencias();
  }

  public Preferencias comTema(Tema novo) {
    var novas = new Preferencias(this);
    novas.tema = novo;
    return novas;
  }

  public Preferencias comCoresDoAparelho(boolean sim) {
    var novas = new Preferencias(this);
    novas.coresDoAparelho = sim;
    return novas;
  }

  /** Vale só no dia em que foi ligada. Nula desliga. */
  public Preferencias comPoucaEnergiaEm(LocalDate dia) {
    var novas = new Preferencias(this);
    novas.poucaEnergiaEm = dia;
    return novas;
  }

  public Preferencias comTitulosNosAvisos(boolean sim) {
    var novas = new Preferencias(this);
    novas.titulosNosAvisos = sim;
    return novas;
  }

  public Preferencias comTelaProtegida(boolean sim) {
    var novas = new Preferencias(this);
    novas.telaProtegida = sim;
    return novas;
  }

  public Preferencias comTourVisto() {
    var novas = new Preferencias(this);
    novas.tourVisto = true;
    return novas;
  }

  public Preferencias comMetodo(MetodoDeFoco novo) {
    var novas = new Preferencias(this);
    novas.metodo = novo;
    return novas;
  }

  public Preferencias comSom(String novo) {
    var novas = new Preferencias(this);
    novas.som = novo;
    return novas;
  }

  public Preferencias comAntecedencia(Antecedencia nova) {
    var novas = new Preferencias(this);
    novas.antecedencia = nova;
    return novas;
  }

  public Preferencias comRitmo(Ritmo novo) {
    var novas = new Preferencias(this);
    novas.ritmo = novo;
    return novas;
  }

  public Preferencias comBackupEm(LocalDate dia) {
    var novas = new Preferencias(this);
    novas.ultimoBackup = dia;
    return novas;
  }

  /** Nulo desliga. */
  public Preferencias comSilencio(Silencio novo) {
    var novas = new Preferencias(this);
    novas.silencio = novo;
    return novas;
  }

  public Tema tema() {
    return tema;
  }

  public boolean coresDoAparelho() {
    return coresDoAparelho;
  }

  /** Desliga sozinha quando o dia vira. */
  public boolean poucaEnergia(LocalDate hoje) {
    return hoje.equals(poucaEnergiaEm);
  }

  public Optional<LocalDate> poucaEnergiaEm() {
    return Optional.ofNullable(poucaEnergiaEm);
  }

  public boolean titulosNosAvisos() {
    return titulosNosAvisos;
  }

  public boolean telaProtegida() {
    return telaProtegida;
  }

  public boolean tourVisto() {
    return tourVisto;
  }

  /** Vale para a tarefa que não tem um método próprio. */
  public MetodoDeFoco metodo() {
    return metodo;
  }

  /** O endereço do som dos alarmes. Vazio usa o padrão do aparelho. */
  public String som() {
    return som;
  }

  /** Com quanto tempo antes um item novo nasce avisando. */
  public Antecedencia antecedencia() {
    return antecedencia;
  }

  public Ritmo ritmo() {
    return ritmo;
  }

  public Optional<LocalDate> ultimoBackup() {
    return Optional.ofNullable(ultimoBackup);
  }

  /** O último Não perturbe, mesmo que já tenha terminado. */
  public Optional<Silencio> silencio() {
    return Optional.ofNullable(silencio);
  }

  /** O que vale agora. Com hora marcada, ele se desliga sozinho. */
  public Optional<Silencio> silencio(LocalDateTime agora) {
    return silencio().filter(este -> este.vale(agora));
  }
}
