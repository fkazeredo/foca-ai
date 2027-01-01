package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.HistoricoRepositoryPort;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

public final class HistoricoRoomAdapter implements HistoricoRepositoryPort {
  private final Banco banco;

  public HistoricoRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public void registrar(Registro registro) {
    var linha = new Tabelas.RegistroLinha();
    linha.id = registro.id().valor();
    linha.tipo = registro.tipo().name();
    linha.titulo = registro.titulo();
    linha.dia = registro.dia().toString();
    linha.quando = registro.quando().toString();
    linha.referencia = Colunas.texto(registro.referencia().orElse(null));
    linha.segundos = registro.segundos();
    linha.centavos = registro.valor().emCentavos();
    linha.doDia = registro.doDia().toString();
    linha.assunto = registro.assunto();
    banco.historico().gravar(linha);
  }

  @Override
  public List<Registro> de(Periodo periodo) {
    return paraDominio(
        banco.historico().entre(periodo.inicio().toString(), periodo.fim().toString()));
  }

  @Override
  public List<Registro> desde(LocalDate inicio) {
    return paraDominio(banco.historico().desde(inicio.toString()));
  }

  @Override
  public List<Registro> sobre(Id item) {
    return paraDominio(banco.historico().sobre(item.valor()));
  }

  @Override
  public void excluir(Id registro) {
    banco.historico().excluir(registro.valor());
  }

  private List<Registro> paraDominio(List<Tabelas.RegistroLinha> linhas) {
    return linhas.stream()
        .map(
            linha ->
                new Registro(
                    Id.de(linha.id),
                    TipoDeRegistro.valueOf(linha.tipo),
                    linha.titulo,
                    Colunas.instante(linha.quando),
                    linha.referencia == null ? null : Id.de(linha.referencia),
                    linha.segundos,
                    Dinheiro.centavos(linha.centavos),
                    Colunas.data(linha.doDia),
                    linha.assunto))
        .collect(Collectors.toList());
  }
}
