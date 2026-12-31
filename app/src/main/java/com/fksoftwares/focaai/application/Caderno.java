package com.fksoftwares.focaai.application;

import com.fksoftwares.focaai.domain.*;
import java.time.*;
import java.util.*;

public final class Caderno implements com.fksoftwares.focaai.application.port.entrada.GerirFoco {
  public static final class Registro {
    private final String dia;
    private final String tipo;
    private final String detalhe;
    private final long valor;

    public Registro(String dia, String tipo, String detalhe, long valor) {
      this.dia = dia;
      this.tipo = tipo;
      this.detalhe = detalhe;
      this.valor = valor;
    }

    public String dia() {
      return dia;
    }

    public String tipo() {
      return tipo;
    }

    public String detalhe() {
      return detalhe;
    }

    public long valor() {
      return valor;
    }

    @Override
    public boolean equals(Object other) {
      return other instanceof Registro that
          && java.util.Objects.equals(dia, that.dia)
          && java.util.Objects.equals(tipo, that.tipo)
          && java.util.Objects.equals(detalhe, that.detalhe)
          && java.util.Objects.equals(valor, that.valor);
    }

    @Override
    public int hashCode() {
      return java.util.Objects.hash(dia, tipo, detalhe, valor);
    }
  }

  private final Agenda agenda = new Agenda();
  private final List<Registro> registros = new ArrayList<>();
  private final Map<String, String> preferencias = new HashMap<>();
  private Foco foco;
  private String alvo = "", dia = "", titulo = "", modo = "";

  public Agenda agenda() {
    return agenda;
  }

  public void sincronizar(long agora, long monotono, boolean reiniciado) {
    if (foco != null) foco = foco.sincronizar(agora, monotono, reiniciado);
  }

  public void vincular(String id, String nome, int minutos) {
    if (agenda.buscar(id) == null || minutos < 0 || minutos > 1440)
      throw new IllegalArgumentException();
    configurar("apos" + id, nome.trim());
    configurar("espera" + id, Integer.toString(minutos));
  }

  public void concluir(String id, LocalDate d, LocalDateTime agora) {
    var t = agenda.buscar(id);
    if (t == null || !t.pendente(d)) return;
    t.alternar(d);
    String nome = opcao("apos" + id, "");
    String chave = "gerada" + id + d;
    if (!nome.isEmpty() && opcao(chave, "").isEmpty()) {
      var alvo =
          agora.plusMinutes(Long.parseLong(opcao("espera" + id, "0"))).withSecond(0).withNano(0);
      if (!alvo.isAfter(agora)) alvo = alvo.plusMinutes(1);
      var proxima =
          new Item(
              nome,
              "Rotina",
              alvo.toLocalDate().toString(),
              alvo.toLocalTime().toString(),
              0,
              Recorrencia.UNICA,
              0,
              0,
              "B",
              "",
              true);
      agenda.adicionar(proxima);
      configurar(chave, proxima.id());
    }
  }

  public Foco foco() {
    return foco;
  }

  public String titulo() {
    return titulo;
  }

  public String modo() {
    return modo;
  }

  public String alvo() {
    return alvo;
  }

  public String dia() {
    return dia;
  }

  public String opcao(String chave, String padrao) {
    return preferencias.getOrDefault(chave, padrao);
  }

  public void configurar(String chave, String valor) {
    preferencias.put(chave, valor);
  }

  public List<Registro> registros() {
    return new ArrayList<>(registros);
  }

  public void anotar(String tipo, String detalhe, long valor) {
    registros.add(new Registro(LocalDate.now().toString(), tipo, detalhe, valor));
  }

  public void apagar(Registro r) {
    registros.remove(r);
  }

  public void iniciar(String nome, String id, String data, String tipo, long agora, long segundos) {
    if (foco != null) throw new IllegalStateException("Encerre o bloco anterior");
    titulo = nome;
    alvo = id;
    dia = data;
    modo = tipo;
    foco = Foco.iniciar(agora, segundos);
  }

  public void alternar(long agora) {
    if (foco != null) foco = foco.pausado() ? foco.retomar(agora) : foco.pausar(agora);
  }

  public void encerrar(long agora, boolean salvar) {
    if (foco == null) return;
    if (salvar)
      anotar(modo.equals("Intervalo") ? "Intervalo" : "Foco", titulo, foco.decorrido(agora));
    foco = null;
  }
}
