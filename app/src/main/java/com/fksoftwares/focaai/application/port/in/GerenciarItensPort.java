package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.item.Acao;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.shared.Alcance;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface GerenciarItensPort {
  List<Item> listar();

  Optional<Item> buscar(Id id);

  /** Sem identificador, anota algo novo. */
  Id salvar(Id id, PlanoDeItem plano);

  void concluir(Id id, LocalDate dia);

  void reabrir(Id id, LocalDate dia);

  /** Aplica uma resposta dada na notificação, no pop-up ou dentro do aplicativo. */
  void responder(Id id, LocalDate dia, Acao acao);

  void mudarDeDia(Id id, LocalDate dia);

  /** Sai de todos os dias. Devolve como desfazer. */
  Runnable excluir(Id id);

  /** Para o que se repete: só um dia, dele em diante ou todos. Devolve como desfazer. */
  Runnable excluir(Id id, LocalDate dia, Alcance alcance);

  void alternarEtapa(Id id, LocalDate dia, int indice);

  void comecarPor(Id id, LocalDate dia, String passo);

  void guardarPista(Id id, LocalDate dia, String pista);

  void ajustarEstimativa(Id id, int minutos);

  /** Como a pessoa prefere dividir o tempo nessa tarefa. */
  void escolherMetodo(Id id, MetodoDeFoco metodo);

  /** Só uma tarefa vem antes de tudo em cada dia. */
  void porEmPrimeiro(Id id, LocalDate dia, boolean sim);
}
