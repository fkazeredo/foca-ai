package com.fksoftwares.focaai.application;

import java.time.*;
import java.util.*;

public final class Alertas {
  public static boolean podeAvisar(Caderno c, String id, LocalDate data) {
    return switch (id) {
      case "teste" -> true;
      case "foco" -> c.foco() != null && !c.foco().pausado();
      case "rua" -> c.agenda().saida() != null;
      case "dica" ->
          c.opcao("dicas", "0").equals("1") && c.foco() == null && c.agenda().saida() == null;
      default -> {
        var t = c.agenda().buscar(id);
        yield t != null && t.aviso() && t.pendente(data);
      }
    };
  }

  public static final class Aviso {
    private final String id;
    private final String texto;
    private final LocalDateTime quando;
    private final boolean forte;

    public Aviso(String id, String texto, LocalDateTime quando, boolean forte) {
      this.id = id;
      this.texto = texto;
      this.quando = quando;
      this.forte = forte;
    }

    public String id() {
      return id;
    }

    public String texto() {
      return texto;
    }

    public LocalDateTime quando() {
      return quando;
    }

    public boolean forte() {
      return forte;
    }

    @Override
    public boolean equals(Object other) {
      return other instanceof Aviso that
          && java.util.Objects.equals(id, that.id)
          && java.util.Objects.equals(texto, that.texto)
          && java.util.Objects.equals(quando, that.quando)
          && java.util.Objects.equals(forte, that.forte);
    }

    @Override
    public int hashCode() {
      return java.util.Objects.hash(id, texto, quando, forte);
    }
  }

  public static List<Aviso> proximos(Caderno c, LocalDateTime agora) {
    List<Aviso> lista = new ArrayList<>();
    for (var t : c.agenda().todos()) {
      if (!t.aviso() || t.hora().isBlank()) continue;
      var inicio = LocalDate.parse(t.data());
      var d = inicio.isAfter(agora.toLocalDate()) ? inicio : agora.toLocalDate();
      for (int j = 0; j < 65; j++, d = d.plusDays(1)) {
        if (!t.pendente(d)) continue;
        var h = t.inicio(d);
        if (!h.isAfter(agora)) continue;
        if (t.preparo() > 0 && t.limite(d).isAfter(agora))
          lista.add(new Aviso(t.id(), "Preparar • " + t.titulo(), t.limite(d), false));
        if (t.trajeto() > 0 && h.minusMinutes(t.trajeto()).isAfter(agora))
          lista.add(new Aviso(t.id(), "Sair • " + t.titulo(), h.minusMinutes(t.trajeto()), false));
        lista.add(new Aviso(t.id(), t.titulo(), h, t.tipo().equals("Alarme")));
        break;
      }
    }
    if (c.foco() != null && c.foco().fim() > 0) {
      var fim = local(c.foco().fim());
      if (fim.isAfter(agora)) lista.add(new Aviso("foco", "Fim do bloco", fim, true));
      if (fim.minusMinutes(5).isAfter(agora) && c.foco().duracao() > 600)
        lista.add(new Aviso("foco", "Escolha a última etapa", fim.minusMinutes(5), false));
    }
    if (c.agenda().saida() != null) {
      long intervalo = Long.parseLong(c.opcao("intervalo", "45"));
      var volta = local(c.agenda().volta());
      if (volta.isAfter(agora)) {
        long faltam = Duration.between(agora, volta).toMinutes();
        var prox = volta.minusMinutes((faltam / intervalo) * intervalo);
        if (prox.isAfter(agora)
            && !prox.equals(volta)
            && !prox.equals(volta.minusMinutes(30))
            && !prox.equals(volta.minusMinutes(15)))
          lista.add(new Aviso("rua", "Confira seu planejamento", prox, false));
        for (int n : new int[] {30, 15, 0})
          if (volta.minusMinutes(n).isAfter(agora))
            lista.add(
                new Aviso(
                    "rua",
                    n == 0 ? "Horário combinado" : "Confira a volta",
                    volta.minusMinutes(n),
                    false));
      }
    }
    if (c.opcao("dicas", "0").equals("1")) {
      for (int hora : new int[] {9, 14, 19}) {
        var h = agora.toLocalDate().atTime(hora, 0);
        if (!h.isAfter(agora)) h = h.plusDays(1);
        lista.add(new Aviso("dica", "Tem um minuto?", h, false));
      }
    }
    lista.sort(Comparator.comparing(Aviso::quando));
    return lista;
  }

  public static LocalDateTime local(long ms) {
    return Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDateTime();
  }
}
