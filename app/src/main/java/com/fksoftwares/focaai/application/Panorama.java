package com.fksoftwares.focaai.application;

import java.time.*;
import java.util.*;

public final class Panorama {
  private final int feitas;
  private final int previstas;
  private final long segundos;
  private final String texto;

  public Panorama(int feitas, int previstas, long segundos, String texto) {
    this.feitas = feitas;
    this.previstas = previstas;
    this.segundos = segundos;
    this.texto = texto;
  }

  public int feitas() {
    return feitas;
  }

  public int previstas() {
    return previstas;
  }

  public long segundos() {
    return segundos;
  }

  public String texto() {
    return texto;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof Panorama that
        && java.util.Objects.equals(feitas, that.feitas)
        && java.util.Objects.equals(previstas, that.previstas)
        && java.util.Objects.equals(segundos, that.segundos)
        && java.util.Objects.equals(texto, that.texto);
  }

  @Override
  public int hashCode() {
    return java.util.Objects.hash(feitas, previstas, segundos, texto);
  }

  public static long segundosPorTarefa(Caderno c, String titulo, LocalDate fim, int dias) {
    long segundos = 0;
    for (var r : c.registros()) {
      LocalDate d = LocalDate.parse(r.dia());
      if (d.isAfter(fim.minusDays(dias))
          && !d.isAfter(fim)
          && r.tipo().equals("Foco")
          && r.detalhe().equals(titulo)) segundos += r.valor();
    }
    return segundos;
  }

  public static Panorama gerar(Caderno c, LocalDate fim, int dias) {
    int feitas = 0, total = 0, sono = 0, noites = 0, saidas = 0;
    long tempo = 0, gastos = 0;
    var contagem = new TreeMap<String, Integer>();
    var respostas = new ArrayList<String>();
    for (int i = 0; i < dias; i++) {
      var d = fim.minusDays(i);
      for (var t : c.agenda().dia(d)) {
        total++;
        if (!t.pendente(d)) feitas++;
      }
    }
    for (var r : c.registros()) {
      var d = LocalDate.parse(r.dia());
      if (d.isAfter(fim) || !d.isAfter(fim.minusDays(dias))) continue;
      switch (r.tipo()) {
        case "Foco" -> tempo += r.valor();
        case "Retomada" -> respostas.add(r.detalhe());
        case "Diário" -> {
          if (r.valor() >= 0) {
            sono += r.valor();
            noites++;
          }
        }
        case "Saída" -> {
          gastos += r.valor();
          saidas++;
        }
        case "Observação" -> {
          continue;
        }
        default -> {}
      }
      contagem.merge(r.tipo(), 1, Integer::sum);
    }
    StringBuilder b = new StringBuilder("Período de " + fim.minusDays(dias - 1) + " a " + fim);
    b.append("\nItens concluídos · ").append(feitas).append(" de ").append(total);
    b.append("\nMinutos em foco · ").append(tempo / 60);
    b.append("\nPistas úteis · ").append(com.fksoftwares.focaai.domain.Resumo.utilidade(respostas));
    contagem.forEach(
        (k, v) -> {
          if (!k.equals("Diário") && !k.equals("Saída"))
            b.append("\n").append(k).append(" · ").append(v);
        });
    return new Panorama(feitas, total, tempo, b.toString());
  }
}
