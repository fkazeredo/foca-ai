package com.fksoftwares.focaai.application.port.out;

import java.util.List;

/** Os nomes dos remédios que a pessoa precisa comprar. */
public interface RemedioEmFaltaRepositoryPort {
  List<String> todos();

  void incluir(String nome);

  void tirar(String nome);
}
