package com.fksoftwares.focaai.domain.historico;

import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Compara o tempo que se imagina gastar com o tempo registrado. */
public final class PercepcaoDeTempoService {
  private static final int MINIMO_DE_AMOSTRAS = 3;
  private static final int MAXIMO_DE_AMOSTRAS = 4;
  private static final double DIFERENCA_RELEVANTE = 0.25;

  public Optional<SugestaoDeEstimativa> comparar(
      Id item, String titulo, int minutosEstimados, List<Registro> registros) {
    if (minutosEstimados <= 0) return Optional.empty();
    var amostras = minutosPorDia(item, registros);
    if (amostras.size() < MINIMO_DE_AMOSTRAS) return Optional.empty();
    int real = arredondar(mediana(amostras));
    if (Math.abs(real - minutosEstimados) < minutosEstimados * DIFERENCA_RELEVANTE)
      return Optional.empty();
    return Optional.of(
        new SugestaoDeEstimativa(item, titulo, minutosEstimados, real, amostras.size()));
  }

  private List<Long> minutosPorDia(Id item, List<Registro> registros) {
    var porDia = new TreeMap<LocalDate, Long>(Comparator.reverseOrder());
    for (var registro : registros)
      if (registro.tipo() == TipoDeRegistro.FOCO && registro.referencia().equals(Optional.of(item)))
        porDia.merge(registro.dia(), registro.segundos(), Long::sum);
    return porDia.values().stream()
        .limit(MAXIMO_DE_AMOSTRAS)
        .map(segundos -> segundos / 60)
        .sorted()
        .collect(Collectors.toList());
  }

  private double mediana(List<Long> ordenados) {
    int meio = ordenados.size() / 2;
    return ordenados.size() % 2 == 1
        ? ordenados.get(meio)
        : (ordenados.get(meio - 1) + ordenados.get(meio)) / 2.0;
  }

  private int arredondar(double minutos) {
    return Math.max(5, (int) Math.round(minutos / 5) * 5);
  }
}
