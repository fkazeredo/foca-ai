package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.decisao.Avaliacao;
import com.fksoftwares.focaai.domain.decisao.ComprasEmEspera;
import com.fksoftwares.focaai.domain.decisao.Parecer;
import com.fksoftwares.focaai.domain.decisao.PlanoSeVoltar;
import com.fksoftwares.focaai.domain.decisao.Reflexao;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;
import java.util.Optional;

/** Pensar antes de agir. Em todas, a decisão nula é uma nova; a outra está sendo repensada. */
public interface DecidirComCalmaPort {
  /** Diz o que os fatos mostram. Não grava nada. */
  Parecer avaliar(Id decisao, Reflexao reflexao);

  /** Em uma compra, vale pelo menos o que a regra da pessoa pede. */
  void esperar(Id decisao, Reflexao reflexao, int minutos, PlanoSeVoltar plano);

  /** Para quando o limite de compras em espera está cheio: uma sai, e esta fica no lugar dela. */
  void trocar(Id sai, Reflexao entra, int minutos, PlanoSeVoltar plano);

  /** Soma dias a uma compra que ainda está em espera. */
  void esperarMais(Id decisao, int dias);

  ComprasEmEspera comprasEmEspera();

  void naoFazer(Id decisao, Reflexao reflexao);

  /** Grava a escolha e marca o dia de perguntar se valeu a pena. */
  void fazer(Id decisao, Reflexao reflexao, String razao);

  /** Desistir sem responder às perguntas outra vez. */
  void desistir(Id decisao);

  /** Guarda se valeu a pena. */
  void responder(Id decisao, Avaliacao avaliacao);

  /** Todas, com as que pedem resposta primeiro e as mais recentes antes. */
  List<DecisaoEmPauta> decisoes();

  Optional<DecisaoEmPauta> buscar(Id decisao);

  void excluir(Id decisao);

  void registrarPausa();
}
