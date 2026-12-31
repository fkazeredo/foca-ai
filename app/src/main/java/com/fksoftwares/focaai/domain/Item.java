package com.fksoftwares.focaai.domain;

import java.time.*;
import java.util.*;

public final class Item {
  private Map<String, String> etapasConcluidas = new HashMap<>();
  private String id = UUID.randomUUID().toString();
  private final String titulo, tipo, data, hora, prioridade, etapas;
  private final int minutos, preparo, trajeto;
  private final Recorrencia regra;
  private final boolean aviso;
  private Set<String> feitas = new HashSet<>(),
      passos = new HashSet<>(),
      omitidas = new HashSet<>();
  private Map<String, String> pistas = new HashMap<>();

  public Item(
      String titulo,
      String tipo,
      String data,
      String hora,
      int minutos,
      Recorrencia regra,
      int preparo,
      int trajeto,
      String prioridade,
      String etapas,
      boolean aviso) {
    if (titulo.trim().isEmpty() || minutos < 0 || preparo < 0 || trajeto < 0)
      throw new IllegalArgumentException("Confira título e duração");
    if ((aviso || "Alarme".equals(tipo)) && hora.isEmpty())
      throw new IllegalArgumentException("Informe a hora do alarme");
    LocalDate.parse(data);
    if (!hora.isEmpty()) LocalTime.parse(hora);
    this.titulo = titulo.trim();
    this.tipo = tipo;
    this.data = data;
    this.hora = hora;
    this.minutos = minutos;
    this.regra = regra;
    this.preparo = preparo;
    this.trajeto = trajeto;
    this.prioridade = prioridade;
    this.etapas = etapas;
    this.aviso = aviso;
  }

  public String id() {
    return id;
  }

  public String titulo() {
    return titulo;
  }

  public String tipo() {
    return tipo;
  }

  public String data() {
    return data;
  }

  public String hora() {
    return hora;
  }

  public int minutos() {
    return minutos;
  }

  public int preparo() {
    return preparo;
  }

  public int trajeto() {
    return trajeto;
  }

  public Recorrencia regra() {
    return regra;
  }

  public String prioridade() {
    return prioridade;
  }

  public String etapas() {
    return etapas;
  }

  public boolean aviso() {
    return aviso;
  }

  public boolean ocorre(LocalDate d) {
    return !omitidas.contains(d.toString()) && regra.ocorre(LocalDate.parse(data), d);
  }

  public boolean pendente(LocalDate d) {
    return ocorre(d) && !feitas.contains(d.toString());
  }

  public void alternar(LocalDate d) {
    if (!ocorre(d)) throw new IllegalStateException("Ocorrência indisponível");
    if (etapasConcluidas == null) etapasConcluidas = new HashMap<>();
    if (feitas.add(d.toString())) etapasConcluidas.putIfAbsent(d.toString(), etapas);
    else feitas.remove(d.toString());
  }

  public void pular(LocalDate d) {
    omitidas.add(d.toString());
  }

  public String[] lista() {
    return etapas.trim().isEmpty() ? new String[0] : etapas.split("\n");
  }

  public String[] lista(LocalDate d) {
    String antiga = etapasConcluidas == null ? null : etapasConcluidas.get(d.toString());
    if (antiga == null) return lista();
    return antiga.isEmpty() ? new String[0] : antiga.split("\n");
  }

  public boolean feita(LocalDate d, int i) {
    return passos.contains(d + "/" + i);
  }

  public void alternarEtapa(LocalDate d, int i) {
    if (i < 0 || i >= lista(d).length || !pendente(d)) throw new IllegalStateException();
    if (!passos.add(d + "/" + i)) passos.remove(d + "/" + i);
  }

  public void lembrar(LocalDate d, String texto) {
    pistas.put(d.toString(), texto);
  }

  public String pista(LocalDate d) {
    return pistas.getOrDefault(d.toString(), "");
  }

  public String proximo(LocalDate d) {
    if (!pista(d).trim().isEmpty()) return pista(d);
    String[] itens = lista(d);
    for (int i = 0; i < itens.length; i++) if (!feita(d, i)) return itens[i];
    return "";
  }

  public LocalDateTime inicio(LocalDate d) {
    return d.atTime(hora.isEmpty() ? LocalTime.MAX : LocalTime.parse(hora));
  }

  public LocalDateTime limite(LocalDate d) {
    return inicio(d).minusMinutes(preparo + trajeto);
  }

  public Item revisar(Item novo) {
    novo.id = id;
    novo.feitas = new HashSet<>(feitas);
    novo.pistas = new HashMap<>(pistas);
    novo.omitidas = new HashSet<>(omitidas);
    if (etapasConcluidas != null) novo.etapasConcluidas.putAll(etapasConcluidas);
    for (String dia : feitas) novo.etapasConcluidas.putIfAbsent(dia, etapas);
    for (String passo : passos) {
      String dia = passo.substring(0, passo.lastIndexOf('/'));
      if (etapas.equals(novo.etapas) || novo.etapasConcluidas.containsKey(dia))
        novo.passos.add(passo);
    }
    return novo;
  }

  public Item mover(LocalDate destino) {
    if (tipo.equals("Evento") || regra != Recorrencia.UNICA || !hora.isEmpty())
      throw new IllegalStateException("Horário protegido");
    var novo =
        new Item(
            titulo,
            tipo,
            destino.toString(),
            hora,
            minutos,
            regra,
            preparo,
            trajeto,
            prioridade,
            etapas,
            aviso);
    LocalDate anterior = LocalDate.parse(data);
    novo.id = id;
    novo.lembrar(destino, pista(anterior));
    for (int i = 0; i < lista().length; i++) if (feita(anterior, i)) novo.alternarEtapa(destino, i);
    return novo;
  }
}
