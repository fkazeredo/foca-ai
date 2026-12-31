package com.fksoftwares.focaai.domain.saida;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/** Uma ida à rua, com dinheiro e hora de volta combinados antes de sair. */
public final class Saida {
  private final Orcamento orcamento;
  private final LocalDateTime inicio;
  private final LocalDateTime volta;
  private final String combinado;
  private final int minutosEntreLembretes;
  private final List<Gasto> gastos;

  public Saida(
      Orcamento orcamento,
      LocalDateTime inicio,
      LocalDateTime volta,
      String combinado,
      int minutosEntreLembretes,
      Collection<Gasto> gastos) {
    exigir(volta.isAfter(inicio), "A volta precisa ser depois da saída");
    exigir(minutosEntreLembretes >= 10, "Use pelo menos 10 minutos entre os lembretes");
    this.orcamento = orcamento;
    this.inicio = inicio;
    this.volta = volta;
    this.combinado = combinado.trim();
    this.minutosEntreLembretes = minutosEntreLembretes;
    this.gastos = new ArrayList<>(gastos);
  }

  public static Saida iniciar(
      Orcamento orcamento,
      LocalTime horaDeVoltar,
      String combinado,
      int minutosEntreLembretes,
      LocalDateTime agora) {
    var volta = agora.toLocalDate().atTime(horaDeVoltar);
    return new Saida(
        orcamento,
        agora,
        volta.isAfter(agora) ? volta : volta.plusDays(1),
        combinado,
        minutosEntreLembretes,
        List.of());
  }

  /** O recibo identifica o toque: repetir o mesmo recibo não cobra de novo. */
  public void gastar(Id recibo, Dinheiro valor) {
    var gasto = new Gasto(recibo, valor);
    if (gastos.stream().noneMatch(anterior -> anterior.recibo().equals(recibo))) gastos.add(gasto);
  }

  public void desfazerUltimoGasto() {
    exigir(!gastos.isEmpty(), "Nenhum gasto para desfazer");
    gastos.remove(gastos.size() - 1);
  }

  public Dinheiro gasto() {
    return gastos.stream().map(Gasto::valor).reduce(Dinheiro.ZERO, Dinheiro::somar);
  }

  public Dinheiro disponivel() {
    return orcamento.paraGastar().subtrair(gasto());
  }

  public Registro encerrar(LocalDateTime agora) {
    return Registro.de(TipoDeRegistro.SAIDA, "Saída", agora).custando(gasto());
  }

  public List<Lembrete> lembretes(LocalDateTime agora) {
    var lista = new ArrayList<Lembrete>();
    var organizar = volta.minusMinutes(30);
    for (var hora = inicio.plusMinutes(minutosEntreLembretes);
        hora.isBefore(organizar);
        hora = hora.plusMinutes(minutosEntreLembretes))
      lista.add(new Lembrete(Lembrete.Motivo.CONFERIR_PLANO, hora));
    lista.add(new Lembrete(Lembrete.Motivo.ORGANIZAR_VOLTA, organizar));
    lista.add(new Lembrete(Lembrete.Motivo.ORGANIZAR_VOLTA, volta.minusMinutes(15)));
    lista.add(new Lembrete(Lembrete.Motivo.HORA_DE_VOLTAR, volta));
    return lista.stream()
        .filter(lembrete -> lembrete.quando().isAfter(agora))
        .collect(Collectors.toList());
  }

  public Orcamento orcamento() {
    return orcamento;
  }

  public LocalDateTime inicio() {
    return inicio;
  }

  public LocalDateTime volta() {
    return volta;
  }

  public String combinado() {
    return combinado;
  }

  public int minutosEntreLembretes() {
    return minutosEntreLembretes;
  }

  public List<Gasto> gastos() {
    return List.copyOf(gastos);
  }
}
