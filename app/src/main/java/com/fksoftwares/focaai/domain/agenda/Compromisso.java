package com.fksoftwares.focaai.domain.agenda;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/** Horário assumido, com começo e fim. */
public final class Compromisso {
  private final Id id;
  private PlanoDeCompromisso plano;
  private final Set<LocalDate> cancelados;

  public Compromisso(Id id, PlanoDeCompromisso plano, Collection<LocalDate> cancelados) {
    this.id = Objects.requireNonNull(id);
    this.plano = Objects.requireNonNull(plano);
    this.cancelados = new TreeSet<>(cancelados);
  }

  public static Compromisso novo(PlanoDeCompromisso plano) {
    return new Compromisso(Id.novo(), plano, Set.of());
  }

  public boolean ocorre(LocalDate dia) {
    return !cancelados.contains(dia) && plano.recorrencia().ocorre(plano.dia(), dia);
  }

  public LocalDateTime comecaEm(LocalDate dia) {
    return dia.atTime(plano.comeca());
  }

  /** Um fim antes do começo significa que o compromisso atravessa a meia-noite. */
  public LocalDateTime terminaEm(LocalDate dia) {
    var fim = dia.atTime(plano.termina());
    return fim.isAfter(comecaEm(dia)) ? fim : fim.plusDays(1);
  }

  public LocalDateTime saiEm(LocalDate dia) {
    return comecaEm(dia).minusMinutes(plano.minutosDeTrajeto());
  }

  public LocalDateTime preparaEm(LocalDate dia) {
    return saiEm(dia).minusMinutes(plano.minutosDePreparo());
  }

  public boolean conflitaCom(Compromisso outro, LocalDate dia) {
    return ocorre(dia)
        && outro.ocorre(dia)
        && comecaEm(dia).isBefore(outro.terminaEm(dia))
        && outro.comecaEm(dia).isBefore(terminaEm(dia));
  }

  public void cancelarEm(LocalDate dia) {
    exigir(ocorre(dia), "O compromisso não acontece nesse dia");
    cancelados.add(dia);
  }

  public void revisar(PlanoDeCompromisso novo) {
    plano = Objects.requireNonNull(novo);
  }

  public Id id() {
    return id;
  }

  public String titulo() {
    return plano.titulo().texto();
  }

  public PlanoDeCompromisso plano() {
    return plano;
  }

  public Set<LocalDate> cancelados() {
    return Set.copyOf(cancelados);
  }
}
