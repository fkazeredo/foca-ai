package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.application.port.out.SessaoDeFocoRepositoryPort;
import com.fksoftwares.focaai.domain.foco.Alvo;
import com.fksoftwares.focaai.domain.foco.Cronometro;
import com.fksoftwares.focaai.domain.foco.Instante;
import com.fksoftwares.focaai.domain.foco.MetodoDeFoco;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.util.Optional;

public final class SessaoDeFocoRoomAdapter implements SessaoDeFocoRepositoryPort {
  private final Banco banco;

  public SessaoDeFocoRoomAdapter(Banco banco) {
    this.banco = banco;
  }

  @Override
  public Optional<SessaoDeFoco> aberta() {
    return Optional.ofNullable(banco.foco().sessao()).map(this::paraDominio);
  }

  @Override
  public void salvar(SessaoDeFoco sessao) {
    var cronometro = sessao.cronometro();
    var linha = new Tabelas.SessaoLinha();
    linha.titulo = sessao.titulo();
    linha.alvo = sessao.alvo().tipo().name();
    linha.item = Colunas.texto(sessao.alvo().item().orElse(null));
    linha.dia = Colunas.texto(sessao.alvo().dia().orElse(null));
    linha.metodo = sessao.metodo().codigo();
    linha.descanso = sessao.descanso();
    linha.bloco = sessao.bloco();
    linha.epoch = cronometro.referencia().epoch();
    linha.monotonico = cronometro.referencia().monotonico();
    linha.acumulado = cronometro.acumulado();
    linha.duracao = cronometro.duracao();
    linha.pausada = cronometro.pausado();
    banco.foco().gravar(linha);
  }

  @Override
  public void limpar() {
    banco.foco().limparSessao();
  }

  private SessaoDeFoco paraDominio(Tabelas.SessaoLinha linha) {
    return new SessaoDeFoco(
        new Titulo(linha.titulo),
        alvo(linha),
        MetodoDeFoco.de(linha.metodo),
        linha.descanso,
        linha.bloco,
        new Cronometro(
            new Instante(linha.epoch, linha.monotonico),
            linha.acumulado,
            linha.duracao,
            linha.pausada));
  }

  private Alvo alvo(Tabelas.SessaoLinha linha) {
    switch (Alvo.Tipo.valueOf(linha.alvo)) {
      case TAREFA:
        return Alvo.tarefa(Id.de(linha.item));
      case ROTINA:
        return Alvo.rotina(Id.de(linha.item), Colunas.data(linha.dia));
      default:
        return Alvo.livre();
    }
  }
}
