package com.fksoftwares.focaai.application.port.out;

import java.util.Set;

/** O que a pessoa já disse que está certo assim. */
public interface SobreposicaoRepositoryPort {
  Set<String> aceitas();

  void aceitar(String chave);
}
