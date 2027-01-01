package com.fksoftwares.focaai.domain.estoque;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Frase;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

/** Com quantos dias de sobra avisar que um remédio está acabando, e em que horas tocar. */
public final class AvisoDeEstoque {
  public static final int MAXIMO_DE_DIAS = 60;
  public static final int MAXIMO_DE_HORARIOS = 6;

  private final int dias;
  private final List<LocalTime> horarios;

  /** @param horarios sem nenhum, o aviso fica só em Hoje */
  public AvisoDeEstoque(int dias, List<LocalTime> horarios) {
    exigir(dias >= 1 && dias <= MAXIMO_DE_DIAS, Frase.ERRO_DIAS_DO_ESTOQUE);
    exigir(horarios.size() <= MAXIMO_DE_HORARIOS, Frase.ERRO_HORARIOS_DO_ESTOQUE);
    this.dias = dias;
    this.horarios = horarios.stream().distinct().sorted().collect(Collectors.toUnmodifiableList());
  }

  public static AvisoDeEstoque padrao() {
    return new AvisoDeEstoque(
        7, List.of(LocalTime.of(9, 0), LocalTime.of(14, 0), LocalTime.of(19, 0)));
  }

  public int dias() {
    return dias;
  }

  public List<LocalTime> horarios() {
    return horarios;
  }
}
