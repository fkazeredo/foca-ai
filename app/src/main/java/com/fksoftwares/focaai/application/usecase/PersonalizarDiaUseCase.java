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
import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.shared.Feriado;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
            aplicar(item, escolhas);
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

  /** A escolha vale para todos os iguais. O histórico conta uma vez. */
  private void aplicar(ItemDoDia escolhido, EscolhasDoDia escolhas) {
    boolean fora = escolhas.fora().contains(escolhido.id());
    var hora = Optional.ofNullable(escolhas.horas().get(escolhido.id()));
    if (fora && !escolhido.item().fora(escolhido.dia()))
      historico.registrar(
          escolhido
              .item()
              .registro(TipoDeRegistro.FORA_DO_DIA, escolhido.dia(), relogio.agora()));
    for (var item : escolhido.todos()) aplicar(item, escolhido.dia(), fora, hora);
  }

  private void aplicar(Item item, LocalDate dia, boolean fora, Optional<LocalDateTime> hora) {
    if (!item.aberto(dia) && !item.fora(dia)) return;
    item.voltarAoDia(dia);
    if (!item.horaDesteDia(dia).equals(hora)) item.mudarAHora(dia, hora.orElse(null));
    if (fora) item.tirarDoDia(dia, relogio.agora());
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
