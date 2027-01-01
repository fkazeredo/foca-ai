package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.shared.Feriado;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** O que a pessoa quer em um dia só. O resto da rotina continua igual. */
public final class EscolhasDoDia {
  private final Feriado feriado;
  private final Set<Id> rotinas;
  private final Set<Id> fora;
  private final Map<Id, LocalDateTime> horas;
  private final Map<Id, LocalDate> mudancas;

  /**
   * @param feriado nulo em um dia comum
   * @param rotinas as que valem no dia
   * @param fora os itens que não valem no dia
   * @param horas a hora escolhida só para o dia; quem não está aqui fica com a planejada
   * @param mudancas os itens que vão para outro dia
   */
  public EscolhasDoDia(
      Feriado feriado,
      Set<Id> rotinas,
      Set<Id> fora,
      Map<Id, LocalDateTime> horas,
      Map<Id, LocalDate> mudancas) {
    this.feriado = feriado;
    this.rotinas = Set.copyOf(rotinas);
    this.fora = Set.copyOf(fora);
    this.horas = Map.copyOf(horas);
    this.mudancas = Map.copyOf(mudancas);
  }

  public EscolhasDoDia com(Feriado outro) {
    return new EscolhasDoDia(outro, rotinas, fora, horas, mudancas);
  }

  public Optional<Feriado> feriado() {
    return Optional.ofNullable(feriado);
  }

  public Set<Id> rotinas() {
    return rotinas;
  }

  public Set<Id> fora() {
    return fora;
  }

  public Map<Id, LocalDateTime> horas() {
    return horas;
  }

  public Map<Id, LocalDate> mudancas() {
    return mudancas;
  }
}
