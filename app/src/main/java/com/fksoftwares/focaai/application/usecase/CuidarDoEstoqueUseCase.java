package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.CuidarDoEstoquePort;
import com.fksoftwares.focaai.application.port.in.ProgramarAvisosPort;
import com.fksoftwares.focaai.application.port.out.EstoqueRepositoryPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.application.port.out.PreferenciasPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TransacaoPort;
import com.fksoftwares.focaai.domain.estoque.Estoque;
import com.fksoftwares.focaai.domain.estoque.Previsao;
import com.fksoftwares.focaai.domain.estoque.PrevisaoDeEstoqueService;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class CuidarDoEstoqueUseCase implements CuidarDoEstoquePort {
  private final EstoqueRepositoryPort estoques;
  private final ItemRepositoryPort itens;
  private final RotinaRepositoryPort rotinas;
  private final PreferenciasPort preferencias;
  private final RelogioPort relogio;
  private final TransacaoPort transacao;
  private final ProgramarAvisosPort avisos;
  private final PrevisaoDeEstoqueService previsao = new PrevisaoDeEstoqueService();

  public CuidarDoEstoqueUseCase(
      EstoqueRepositoryPort estoques,
      ItemRepositoryPort itens,
      RotinaRepositoryPort rotinas,
      PreferenciasPort preferencias,
      RelogioPort relogio,
      TransacaoPort transacao,
      ProgramarAvisosPort avisos) {
    this.estoques = estoques;
    this.itens = itens;
    this.rotinas = rotinas;
    this.preferencias = preferencias;
    this.relogio = relogio;
    this.transacao = transacao;
    this.avisos = avisos;
  }

  @Override
  public List<Estoque> listar() {
    return estoques.todos();
  }

  @Override
  public List<Previsao> prever() {
    var todos = estoques.todos();
    if (todos.isEmpty()) return List.of();
    return previsao.prever(todos, itens.todos(), new Rotinas(rotinas.todas()), hoje());
  }

  @Override
  public List<Previsao> acabando() {
    int dias = preferencias.ler().avisoDeEstoque().dias();
    return prever().stream()
        .filter(prevista -> prevista.acabando(hoje(), dias))
        .collect(Collectors.toList());
  }

  @Override
  public void contar(String nome, Map<BigDecimal, Integer> quantos) {
    if (quantos.isEmpty()) return;
    transacao.executar(
        () ->
            quantos.forEach(
                (miligramas, quantidade) ->
                    estoques.salvar(Estoque.contado(nome, miligramas, quantidade, hoje()))));
    avisos.programar();
  }

  @Override
  public void comprar(String nome, Map<BigDecimal, Integer> quantos) {
    transacao.executar(
        () ->
            quantos.forEach(
                (miligramas, quantidade) -> {
                  var tinha = estoques.buscar(Estoque.chave(nome, miligramas));
                  estoques.salvar(
                      tinha
                          .map(estoque -> estoque.comprar(quantidade))
                          .orElseGet(
                              () -> Estoque.contado(nome, miligramas, quantidade, hoje())));
                }));
    avisos.programar();
  }

  private LocalDate hoje() {
    return relogio.agora().toLocalDate();
  }
}
