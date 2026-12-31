package com.fksoftwares.focaai.application;

import com.fksoftwares.focaai.domain.*;
import java.time.*;
import java.util.*;

public final class Agenda implements com.fksoftwares.focaai.application.port.entrada.GerirAgenda {
  private final Map<String, Item> itens = new LinkedHashMap<>();
  private Saida saida;
  private long volta;
  private String plano = "";
  private final Set<String> recibos = new HashSet<>();

  public List<Item> todos() {
    return new ArrayList<>(itens.values());
  }

  public Item buscar(String id) {
    return itens.get(id);
  }

  public void adicionar(Item item) {
    itens.put(item.id(), item);
  }

  public void remover(String id) {
    itens.remove(id);
  }

  public void mover(String id, LocalDate destino) {
    adicionar(buscar(id).mover(destino));
  }

  public List<Item> dia(LocalDate d) {
    List<Item> lista = todos();
    lista.removeIf(t -> !t.ocorre(d));
    lista.sort(Comparator.comparing((Item t) -> t.inicio(d)).thenComparing(Item::prioridade));
    return lista;
  }

  public long livres(LocalDateTime agora) {
    for (Item i : dia(agora.toLocalDate())) {
      if (i.hora().isEmpty() || !i.pendente(agora.toLocalDate())) continue;
      var inicio = i.inicio(agora.toLocalDate());
      if (inicio.plusMinutes(Math.max(1, i.minutos())).isAfter(agora))
        return Planejamento.livre(
            Duration.between(agora, inicio).toMinutes(), i.preparo(), i.trajeto());
    }
    return -1;
  }

  public void sair(long limite, long reserva, long volta, String plano) {
    if (saida != null) throw new IllegalStateException();
    saida = new Saida(limite, reserva, 0);
    this.volta = volta;
    this.plano = plano;
    recibos.clear();
  }

  public Saida saida() {
    return saida;
  }

  public String plano() {
    return plano;
  }

  public long volta() {
    return volta;
  }

  public void gastar(String id, long valor) {
    if (recibos.contains(id)) return;
    saida = saida.gastar(valor);
    recibos.add(id);
  }

  public void voltar() {
    saida = null;
    volta = 0;
    plano = "";
    recibos.clear();
  }
}
