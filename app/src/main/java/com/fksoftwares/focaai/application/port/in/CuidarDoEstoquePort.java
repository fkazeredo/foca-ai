package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.estoque.Estoque;
import com.fksoftwares.focaai.domain.estoque.Previsao;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Quantos remédios a pessoa ainda tem e até quando dá. */
public interface CuidarDoEstoquePort {
  List<Estoque> listar();

  /** Um por tamanho em uso, do que acaba antes para o que acaba depois. */
  List<Previsao> prever();

  /** Só os que já pedem reposição, conforme os dias escolhidos em Ajustes. */
  List<Previsao> acabando();

  /** A pessoa contou: vale este número, seja qual for o anterior. */
  void contar(String nome, Map<BigDecimal, Integer> quantos);

  /** Soma ao que já tem. */
  void comprar(String nome, Map<BigDecimal, Integer> quantos);
}
