package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.DiaAberto;
import com.fksoftwares.focaai.application.port.in.EscolhasDoDia;
import com.fksoftwares.focaai.application.port.in.PersonalizarDiaPort;
import com.fksoftwares.focaai.application.port.in.ProgramarAvisosPort;
import com.fksoftwares.focaai.application.port.out.FeriadoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.HistoricoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TransacaoPort;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.shared.Feriado;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public final class PersonalizarDiaUseCase implements PersonalizarDiaPort {
  private final FeriadoRepositoryPort feriados;
  private final RotinaRepositoryPort rotinas;
  private final ItemRepositoryPort itens;
  private final HistoricoRepositoryPort historico;
  private final RelogioPort relogio;
  private final TransacaoPort transacao;
  private final ProgramarAvisosPort avisos;

  public PersonalizarDiaUseCase(
      FeriadoRepositoryPort feriados,
      RotinaRepositoryPort rotinas,
      ItemRepositoryPort itens,
      HistoricoRepositoryPort historico,
      RelogioPort relogio,
      TransacaoPort transacao,
      ProgramarAvisosPort avisos) {
    this.feriados = feriados;
    this.rotinas = rotinas;
    this.itens = itens;
    this.historico = historico;
    this.relogio = relogio;
    this.transacao = transacao;
    this.avisos = avisos;
  }

  @Override
  public DiaAberto consultar(LocalDate dia) {
    var ativas =
        rotinas.todas().stream()
            .filter(rotina -> !rotina.terminou(dia))
            .collect(Collectors.toList());
    return new DiaAberto(dia, feriados.em(dia).orElse(null), ativas, itens.todos());
  }

  @Override
  public EscolhasDoDia salvar(LocalDate dia, EscolhasDoDia escolhas) {
    var antes = consultar(dia).escolhas();
    transacao.executar(
        () -> {
          escolhas.mudancas().forEach(this::mudarDeDia);
          escolhas.feriado().ifPresentOrElse(this::marcar, () -> feriados.excluir(dia));
          for (var rotina : rotinas.todas()) {
            rotina.ligarEm(dia, escolhas.rotinas().contains(rotina.id()));
            rotinas.salvar(rotina);
          }
          for (var item : consultar(dia).itensCom(escolhas.rotinas()))
            aplicar(item.item(), dia, escolhas);
        });
    avisos.programar();
    return new EscolhasDoDia(
        antes.feriado().orElse(null),
        antes.rotinas(),
        antes.fora(),
        antes.horas(),
        devolucoes(escolhas.mudancas(), dia));
  }

  private static Map<Id, LocalDate> devolucoes(Map<Id, LocalDate> mudancas, LocalDate dia) {
    var devolucoes = new HashMap<Id, LocalDate>();
    for (var item : mudancas.keySet()) devolucoes.put(item, dia);
    return devolucoes;
  }

  private void mudarDeDia(Id id, LocalDate para) {
    itens
        .buscar(id)
        .ifPresent(
            item -> {
              item.mudarDeDia(para);
              itens.salvar(item);
              historico.registrar(
                  item.registro(TipoDeRegistro.MUDOU_DE_DIA, para, relogio.agora()));
            });
  }

  private void aplicar(Item item, LocalDate dia, EscolhasDoDia escolhas) {
    boolean jaEstavaFora = item.fora(dia);
    item.voltarAoDia(dia);
    var hora = escolhas.horas().get(item.id());
    if (!item.horaDesteDia(dia).equals(Optional.ofNullable(hora)))
      if (hora != null || item.horaDesteDia(dia).isPresent()) item.mudarAHora(dia, hora);
    if (escolhas.fora().contains(item.id())) {
      var registro = item.tirarDoDia(dia, relogio.agora());
      if (!jaEstavaFora) historico.registrar(registro);
    }
    itens.salvar(item);
  }

  @Override
  public void marcarFeriado(Feriado feriado) {
    transacao.executar(() -> marcar(feriado));
  }

  @Override
  public void desmarcarFeriado(LocalDate dia) {
    transacao.executar(
        () -> {
          for (var rotina : rotinas.todas()) {
            rotina.comoDeCostume(dia);
            rotinas.salvar(rotina);
          }
          for (var item : itens.todos())
            if (item.cabeEm(dia)) {
              item.comoDeCostume(dia);
              itens.salvar(item);
            }
          feriados.excluir(dia);
        });
    avisos.programar();
  }

  private void marcar(Feriado feriado) {
    if (feriados.em(feriado.dia()).equals(Optional.of(feriado))) return;
    feriados.salvar(feriado);
    historico.registrar(
        Registro.de(TipoDeRegistro.FERIADO, feriado.nome(), relogio.agora())
            .doDia(feriado.dia()));
  }
}
