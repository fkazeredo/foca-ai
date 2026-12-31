package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.SaidaRepositoryPort;
import com.fksoftwares.focaai.domain.saida.Gasto;
import com.fksoftwares.focaai.domain.saida.Orcamento;
import com.fksoftwares.focaai.domain.saida.Saida;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.ArrayList;
import java.util.Optional;
import java.util.stream.Collectors;

public final class SaidaRoomAdapter implements SaidaRepositoryPort {
  private static final int ABERTA = 1;
  private static final int ULTIMA = 2;
  private final Banco banco;

  public SaidaRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public Optional<Saida> aberta() {
    return ler(ABERTA);
  }

  @Override
  public Optional<Saida> ultima() {
    return ler(ULTIMA);
  }

  @Override
  public void salvar(Saida saida) {
    banco.runInTransaction(() -> gravar(saida, ABERTA));
  }

  @Override
  public void encerrar(Saida saida) {
    banco.runInTransaction(
        () -> {
          banco.saidas().excluir(ABERTA);
          banco.saidas().excluirGastos(ABERTA);
          gravar(saida, ULTIMA);
        });
  }

  private Optional<Saida> ler(int posicao) {
    return Optional.ofNullable(banco.saidas().buscar(posicao)).map(this::paraDominio);
  }

  private Saida paraDominio(Tabelas.SaidaLinha linha) {
    var gastos =
        banco.saidas().gastos(linha.id).stream()
            .map(gasto -> new Gasto(Id.de(gasto.recibo), Dinheiro.centavos(gasto.centavos)))
            .collect(Collectors.toList());
    return new Saida(
        new Orcamento(Dinheiro.centavos(linha.limite), Dinheiro.centavos(linha.reserva)),
        Colunas.instante(linha.inicio),
        Colunas.instante(linha.volta),
        linha.combinado,
        linha.intervalo,
        gastos);
  }

  private void gravar(Saida saida, int posicao) {
    var linha = new Tabelas.SaidaLinha();
    linha.id = posicao;
    linha.limite = saida.orcamento().limite().emCentavos();
    linha.reserva = saida.orcamento().reserva().emCentavos();
    linha.inicio = saida.inicio().toString();
    linha.volta = saida.volta().toString();
    linha.combinado = saida.combinado();
    linha.intervalo = saida.minutosEntreLembretes();
    banco.saidas().gravar(linha);
    banco.saidas().excluirGastos(posicao);
    var gastos = new ArrayList<Tabelas.GastoLinha>();
    for (var gasto : saida.gastos()) {
      var linhaDoGasto = new Tabelas.GastoLinha();
      linhaDoGasto.recibo = gasto.recibo().valor();
      linhaDoGasto.saida = posicao;
      linhaDoGasto.posicao = gastos.size();
      linhaDoGasto.centavos = gasto.valor().emCentavos();
      gastos.add(linhaDoGasto);
    }
    banco.saidas().gravar(gastos);
  }
}
