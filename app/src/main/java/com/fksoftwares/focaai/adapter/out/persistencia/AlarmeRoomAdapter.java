package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.AlarmeRepositoryPort;
import com.fksoftwares.focaai.domain.alarme.Alarme;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class AlarmeRoomAdapter implements AlarmeRepositoryPort {
  private final Banco banco;

  public AlarmeRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public List<Alarme> todos() {
    return banco.alarmes().todos().stream().map(this::paraDominio).collect(Collectors.toList());
  }

  @Override
  public Optional<Alarme> buscar(Id id) {
    return Optional.ofNullable(banco.alarmes().buscar(id.valor())).map(this::paraDominio);
  }

  @Override
  public void salvar(Alarme alarme) {
    var linha = new Tabelas.AlarmeLinha();
    linha.id = alarme.id().valor();
    linha.titulo = alarme.titulo().texto();
    linha.hora = alarme.hora().toString();
    linha.recorrencia = alarme.recorrencia().codigo();
    linha.inicio = alarme.inicio().toString();
    linha.ligado = alarme.ligado();
    linha.sonecaAte = Colunas.texto(alarme.sonecaAte().orElse(null));
    banco.alarmes().gravar(linha);
  }

  @Override
  public void excluir(Id id) {
    banco.alarmes().excluir(id.valor());
  }

  private Alarme paraDominio(Tabelas.AlarmeLinha linha) {
    return new Alarme(
        Id.de(linha.id),
        new Titulo(linha.titulo),
        Colunas.hora(linha.hora),
        Recorrencia.de(linha.recorrencia),
        Colunas.data(linha.inicio),
        linha.ligado,
        Colunas.instante(linha.sonecaAte));
  }
}
