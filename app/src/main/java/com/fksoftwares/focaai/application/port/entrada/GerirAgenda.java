package com.fksoftwares.focaai.application.port.entrada;

import com.fksoftwares.focaai.domain.Item;
import java.time.LocalDate;
import java.util.List;

public interface GerirAgenda {
  void adicionar(Item item);

  void remover(String id);

  Item buscar(String id);

  List<Item> dia(LocalDate data);

  void mover(String id, LocalDate destino);
}
