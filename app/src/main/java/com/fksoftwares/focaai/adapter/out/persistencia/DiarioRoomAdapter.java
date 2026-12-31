package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.DiarioRepositoryPort;
import com.fksoftwares.focaai.domain.diario.Observacao;
import com.fksoftwares.focaai.domain.diario.RegistroDoDia;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;
import java.util.stream.Collectors;

public final class DiarioRoomAdapter implements DiarioRepositoryPort {
  private final Banco banco;

  public DiarioRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public List<RegistroDoDia> dias() {
    return banco.diario().dias().stream()
        .map(
            linha ->
                new RegistroDoDia(
                    Colunas.data(linha.dia),
                    nivel(linha.humor),
                    nivel(linha.energia),
                    linha.sono,
                    linha.nota))
        .collect(Collectors.toList());
  }

  @Override
  public void salvar(RegistroDoDia registro) {
    var linha = new Tabelas.DiarioLinha();
    linha.dia = registro.dia().toString();
    linha.humor = Colunas.texto(registro.humor().orElse(null));
    linha.energia = Colunas.texto(registro.energia().orElse(null));
    var sono = registro.minutosDeSono();
    linha.sono = sono.isPresent() ? Integer.valueOf(sono.getAsInt()) : null;
    linha.nota = registro.nota();
    banco.diario().gravar(linha);
  }

  @Override
  public List<Observacao> observacoes() {
    return banco.diario().observacoes().stream()
        .map(linha -> new Observacao(Id.de(linha.id), Colunas.data(linha.dia), linha.texto))
        .collect(Collectors.toList());
  }

  @Override
  public void salvar(Observacao observacao) {
    var linha = new Tabelas.ObservacaoLinha();
    linha.id = observacao.id().valor();
    linha.dia = observacao.dia().toString();
    linha.texto = observacao.texto();
    banco.diario().gravar(linha);
  }

  @Override
  public void excluirObservacao(Id id) {
    banco.diario().excluirObservacao(id.valor());
  }

  private RegistroDoDia.Nivel nivel(String coluna) {
    return coluna == null ? null : RegistroDoDia.Nivel.valueOf(coluna);
  }
}
