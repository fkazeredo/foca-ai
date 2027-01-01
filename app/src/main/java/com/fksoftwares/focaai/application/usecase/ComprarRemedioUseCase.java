package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.ComprarRemedioPort;
import com.fksoftwares.focaai.application.port.in.ProgramarAvisosPort;
import com.fksoftwares.focaai.application.port.in.RemedioParaComprar;
import com.fksoftwares.focaai.application.port.out.HistoricoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RemedioEmFaltaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TextosPort;
import com.fksoftwares.focaai.application.port.out.TransacaoPort;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Texto;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.Collectors;

public final class ComprarRemedioUseCase implements ComprarRemedioPort {
  private final RemedioEmFaltaRepositoryPort faltas;
  private final ItemRepositoryPort itens;
  private final HistoricoRepositoryPort historico;
  private final RelogioPort relogio;
  private final TransacaoPort transacao;
  private final ProgramarAvisosPort avisos;
  private final TextosPort textos;

  public ComprarRemedioUseCase(
      RemedioEmFaltaRepositoryPort faltas,
      ItemRepositoryPort itens,
      HistoricoRepositoryPort historico,
      RelogioPort relogio,
      TransacaoPort transacao,
      ProgramarAvisosPort avisos,
      TextosPort textos) {
    this.faltas = faltas;
    this.itens = itens;
    this.historico = historico;
    this.relogio = relogio;
    this.transacao = transacao;
    this.avisos = avisos;
    this.textos = textos;
  }

  /** O mesmo remédio em duas rotinas, ou com outra maiúscula, aparece uma vez só. */
  @Override
  public List<RemedioParaComprar> listar() {
    var hoje = relogio.agora().toLocalDate();
    var nomes = new TreeMap<String, Boolean>(String.CASE_INSENSITIVE_ORDER);
    for (var nome : faltas.todos()) nomes.put(nome, true);
    itens.todos().stream()
        .filter(item -> item.tipo() == TipoDeItem.REMEDIO && !item.terminou(hoje))
        .map(Item::titulo)
        .forEach(nome -> nomes.putIfAbsent(nome, false));
    return nomes.entrySet().stream()
        .map(remedio -> new RemedioParaComprar(remedio.getKey(), remedio.getValue()))
        .collect(Collectors.toList());
  }

  @Override
  public void marcar(Titulo nome) {
    if (faltas.todos().stream().anyMatch(nome.texto()::equalsIgnoreCase)) return;
    faltas.incluir(nome.texto());
    avisos.programar();
  }

  @Override
  public Runnable desmarcar(String nome) {
    faltas.tirar(nome);
    avisos.programar();
    return () -> marcar(new Titulo(nome));
  }

  @Override
  public Runnable comprei(String nome) {
    var comprado =
        Registro.de(
            TipoDeRegistro.FEITO,
            textos.ler(Texto.de(Frase.COMPRAR_X, nome)),
            relogio.agora());
    transacao.executar(
        () -> {
          faltas.tirar(nome);
          historico.registrar(comprado);
        });
    avisos.programar();
    return () -> desfazer(nome, comprado);
  }

  private void desfazer(String nome, Registro comprado) {
    transacao.executar(
        () -> {
          faltas.incluir(nome);
          historico.excluir(comprado.id());
        });
    avisos.programar();
  }
}
