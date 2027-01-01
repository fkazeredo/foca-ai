package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.dia.Resolucao;
import java.util.List;

/** O que a pessoa já decidiu sobre os itens que batem. */
public interface SobreposicaoRepositoryPort {
  List<Resolucao> todas();

  /** Uma decisão por par e horas: a nova toma o lugar da anterior. */
  void salvar(Resolucao resolucao);

  void excluir(String chave);
}
