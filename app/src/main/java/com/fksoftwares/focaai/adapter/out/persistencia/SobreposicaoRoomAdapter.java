package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.SobreposicaoRepositoryPort;
import com.fksoftwares.focaai.domain.dia.Resolucao;
import java.util.List;
import java.util.stream.Collectors;

public final class SobreposicaoRoomAdapter implements SobreposicaoRepositoryPort {
  private final Banco banco;

  public SobreposicaoRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public List<Resolucao> todas() {
    return banco.sobreposicoes().todas().stream()
        .map(linha -> Resolucao.reconstituir(linha.chave, linha.juntos))
        .collect(Collectors.toList());
  }

  @Override
  public void salvar(Resolucao resolucao) {
    var linha = new Tabelas.SobreposicaoLinha();
    linha.chave = resolucao.chave();
    linha.juntos = resolucao.avisosJuntos();
    banco.sobreposicoes().gravar(linha);
  }

  @Override
  public void excluir(String chave) {
    banco.sobreposicoes().excluir(chave);
  }
}
