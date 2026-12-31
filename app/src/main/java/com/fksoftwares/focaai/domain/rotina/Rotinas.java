package com.fksoftwares.focaai.domain.rotina;

import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** Todas as rotinas da pessoa, para saber quais valem em um dia. */
public final class Rotinas {
  private final List<Rotina> lista;

  public Rotinas(List<Rotina> lista) {
    this.lista = List.copyOf(lista);
  }

  public boolean vale(Id rotina, LocalDate dia) {
    return buscar(rotina).filter(encontrada -> encontrada.vale(dia)).isPresent();
  }

  public Optional<Rotina> buscar(Id rotina) {
    return lista.stream().filter(outra -> outra.id().equals(rotina)).findFirst();
  }

  public List<Rotina> desligadasEm(LocalDate dia) {
    return lista.stream().filter(rotina -> rotina.desligadaEm(dia)).collect(Collectors.toList());
  }

  public List<Rotina> todas() {
    return lista;
  }
}
