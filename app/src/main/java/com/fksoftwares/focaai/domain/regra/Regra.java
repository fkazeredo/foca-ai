package com.fksoftwares.focaai.domain.regra;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Um combinado da pessoa com ela mesma. Raiz de agregado. Apertar vale na hora; afrouxar, desligar
 * ou apagar só vale no dia seguinte, porque na hora do impulso toda regra parece dura demais.
 */
public final class Regra {
  private static final String DE_FABRICA = "fabrica-";

  private final Id id;
  private Termos atuais;
  private Termos futuros;
  private LocalDate mudaEm;

  /**
   * @param futuros nulos quando não há mudança marcada ou quando a regra acaba em {@code mudaEm}
   * @param mudaEm nula quando não há mudança marcada
   */
  public Regra(Id id, Termos atuais, Termos futuros, LocalDate mudaEm) {
    this.id = Objects.requireNonNull(id);
    this.atuais = Objects.requireNonNull(atuais);
    this.futuros = futuros;
    this.mudaEm = mudaEm;
  }

  public static Regra nova(Termos termos) {
    return new Regra(Id.novo(), termos, null, null);
  }

  public static Id idDeFabrica(Momento momento) {
    return Id.de(DE_FABRICA + momento.name().toLowerCase(Locale.ROOT));
  }

  /** As que já vêm prontas, uma por momento. As mais invasivas nascem desligadas. */
  static List<Regra> deFabrica(Exemplos exemplos) {
    return Arrays.stream(Momento.values())
        .map(
            momento ->
                new Regra(idDeFabrica(momento), termosDeFabrica(momento, exemplos), null, null))
        .collect(Collectors.toList());
  }

  private static Termos termosDeFabrica(Momento momento, Exemplos exemplos) {
    var termos = Termos.de(momento, exemplos.para(momento));
    switch (momento) {
      case COMPRAR:
        return termos.acimaDe(Dinheiro.reais(200));
      case LAZER:
      case DORMIR:
      case ADIAR:
        return termos.naVez(2);
      case DESISTIR:
      case PARAR_FOCO:
        return termos.ligada(false);
      default:
        return termos;
    }
  }

  public boolean deFabrica() {
    return id.valor().startsWith(DE_FABRICA);
  }

  /** Vazio quando a regra já acabou. */
  public Optional<Termos> termos(LocalDate dia) {
    return Optional.ofNullable(mudou(dia) ? futuros : atuais);
  }

  private boolean mudou(LocalDate dia) {
    return mudaEm != null && !dia.isBefore(mudaEm);
  }

  /** O que já está marcado para mudar. Vazio também quando a regra vai acabar. */
  public Optional<Termos> proximos(LocalDate hoje) {
    return mudou(hoje) ? Optional.empty() : Optional.ofNullable(futuros);
  }

  public Optional<LocalDate> mudaEm(LocalDate hoje) {
    return mudou(hoje) ? Optional.empty() : Optional.ofNullable(mudaEm);
  }

  public void mudar(Termos novos, LocalDate hoje) {
    assentar(hoje);
    exigir(novos.momento() == atuais.momento(), Frase.ERRO_REGRA_ATITUDE);
    boolean depois = novos.afrouxa(atuais);
    if (!depois) atuais = novos;
    futuros = depois ? novos : null;
    mudaEm = depois ? hoje.plusDays(1) : null;
  }

  /** A de fábrica não se apaga: desliga. */
  public void apagar(LocalDate hoje) {
    exigir(!deFabrica(), Frase.ERRO_REGRA_DE_FABRICA);
    assentar(hoje);
    futuros = null;
    mudaEm = atuais.ligada() ? hoje.plusDays(1) : hoje;
  }

  /** Desiste da mudança marcada e deixa a regra como está. */
  public void manter(LocalDate hoje) {
    assentar(hoje);
    futuros = null;
    mudaEm = null;
  }

  private void assentar(LocalDate hoje) {
    if (!mudou(hoje)) return;
    exigir(futuros != null, Frase.ERRO_REGRA_SUMIU);
    atuais = futuros;
    futuros = null;
    mudaEm = null;
  }

  public Id id() {
    return id;
  }

  /** O que foi gravado, sem olhar o dia. Para saber o que vale, use {@link #termos}. */
  public Termos atuais() {
    return atuais;
  }

  public Optional<Termos> futuros() {
    return Optional.ofNullable(futuros);
  }

  public Optional<LocalDate> mudancaMarcada() {
    return Optional.ofNullable(mudaEm);
  }
}
