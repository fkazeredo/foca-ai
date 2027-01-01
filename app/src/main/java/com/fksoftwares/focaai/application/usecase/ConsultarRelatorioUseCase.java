package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.ConsultarRelatorioPort;
import com.fksoftwares.focaai.application.port.in.FecharDiasPort;
import com.fksoftwares.focaai.application.port.out.ArquivoPort;
import com.fksoftwares.focaai.application.port.out.DecisaoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.DiarioRepositoryPort;
import com.fksoftwares.focaai.application.port.out.HistoricoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.ItemRepositoryPort;
import com.fksoftwares.focaai.application.port.out.PlanejadoRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RegraRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.RotinaRepositoryPort;
import com.fksoftwares.focaai.application.port.out.TextosPort;
import com.fksoftwares.focaai.domain.dia.Dia;
import com.fksoftwares.focaai.domain.dia.PlanejamentoService;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.historico.Planejado;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.relatorio.Documento;
import com.fksoftwares.focaai.domain.relatorio.Relatorio;
import com.fksoftwares.focaai.domain.relatorio.Secao;
import com.fksoftwares.focaai.domain.relatorio.Vivido;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class ConsultarRelatorioUseCase implements ConsultarRelatorioPort {
  private static final int PERIODOS_DA_EVOLUCAO = 6;
  private static final int ANOS_DA_EVOLUCAO = 3;
  private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

  private final FecharDiasPort dias;
  private final PlanejadoRepositoryPort planejados;
  private final HistoricoRepositoryPort historico;
  private final ItemRepositoryPort itens;
  private final RotinaRepositoryPort rotinas;
  private final DiarioRepositoryPort diario;
  private final RegraRepositoryPort regras;
  private final DecisaoRepositoryPort decisoes;
  private final ArquivoPort arquivo;
  private final TextosPort textos;
  private final RelogioPort relogio;
  private final RedatorDoRelatorio redator;
  private final PlanejamentoService planejamento = new PlanejamentoService();

  public ConsultarRelatorioUseCase(
      FecharDiasPort dias,
      PlanejadoRepositoryPort planejados,
      HistoricoRepositoryPort historico,
      ItemRepositoryPort itens,
      RotinaRepositoryPort rotinas,
      DiarioRepositoryPort diario,
      RegraRepositoryPort regras,
      DecisaoRepositoryPort decisoes,
      ArquivoPort arquivo,
      TextosPort textos,
      RelogioPort relogio) {
    this.dias = dias;
    this.planejados = planejados;
    this.historico = historico;
    this.itens = itens;
    this.rotinas = rotinas;
    this.diario = diario;
    this.regras = regras;
    this.decisoes = decisoes;
    this.arquivo = arquivo;
    this.textos = textos;
    this.relogio = relogio;
    this.redator = new RedatorDoRelatorio(textos);
  }

  @Override
  public Documento montar(Periodo periodo, Set<Secao> secoes) {
    return redator.escrever(dados(periodo), secoes);
  }

  @Override
  public void exportarPdf(Periodo periodo, Set<Secao> secoes, String destino) {
    arquivo.gravarRelatorio(destino, montar(periodo, secoes));
  }

  @Override
  public void exportarPlanilha(Periodo periodo, Set<Secao> secoes, String destino) {
    var linhas = new ArrayList<>(List.of("\uFEFF" + ler(Frase.RELATORIO_COLUNAS_DO_PLANO)));
    dados(periodo).atual.vividos().stream()
        .filter(vivido -> cabe(vivido, secoes))
        .map(this::linha)
        .forEach(linhas::add);
    arquivo.gravarTexto(destino, String.join("\n", linhas) + "\n");
  }

  private DadosDoRelatorio dados(Periodo periodo) {
    dias.fechar();
    var periodos = evolucao(periodo);
    var inicio = periodos.get(0).inicio();
    var registros = historico.desde(inicio);
    var desde = planejados.desde();
    var planos = planos(inicio, periodo.fim(), registros);
    return new DadosDoRelatorio(
        periodos.stream()
            .map(parte -> Relatorio.de(parte, planos, registros, desde))
            .collect(Collectors.toList()),
        diario.dias().stream()
            .filter(dia -> periodo.contem(dia.dia()))
            .collect(Collectors.toList()),
        diario.observacoes().stream()
            .filter(observacao -> periodo.contem(observacao.dia()))
            .collect(Collectors.toList()),
        regras.ocorrenciasDesde(periodo.inicio().atStartOfDay()).stream()
            .filter(vez -> periodo.contem(vez.quando().toLocalDate()))
            .collect(Collectors.toList()),
        decisoes.todas().stream()
            .filter(decisao -> decisao.compra() && decisao.avaliacao().isPresent())
            .filter(decisao -> periodo.contem(decisao.quando().toLocalDate()))
            .collect(Collectors.toList()),
        itens.todos(),
        desde);
  }

  private static List<Periodo> evolucao(Periodo atual) {
    var periodos = new ArrayList<Periodo>();
    int quantos =
        atual.tamanho() == Periodo.Tamanho.ANO ? ANOS_DA_EVOLUCAO : PERIODOS_DA_EVOLUCAO;
    for (var parte = atual; periodos.size() < quantos; parte = parte.anterior())
      periodos.add(0, parte);
    return periodos;
  }

  /** Os dias fechados e o de hoje, só com o que já chegou na hora ou já teve resposta. */
  private List<Planejado> planos(LocalDate inicio, LocalDate fim, List<Registro> registros) {
    var agora = relogio.agora();
    var hoje = agora.toLocalDate();
    var fechados = planejados.entre(inicio, fim);
    if (hoje.isBefore(inicio) || hoje.isAfter(fim)) return fechados;
    var todas = new Rotinas(rotinas.todas());
    var deHoje =
        planejamento.doDia(new Dia(hoje, itens.todos(), todas), todas).stream()
            .filter(
                plano ->
                    plano.previsto().filter(hora -> !hora.isAfter(agora)).isPresent()
                        || respondido(plano, registros));
    return Stream.concat(fechados.stream(), deHoje).collect(Collectors.toList());
  }

  private static boolean respondido(Planejado plano, List<Registro> registros) {
    return registros.stream()
        .anyMatch(
            registro ->
                registro.tipo().encerra()
                    && registro.referencia().equals(Optional.of(plano.item()))
                    && registro.doDia().equals(plano.dia()));
  }

  private static boolean cabe(Vivido vivido, Set<Secao> secoes) {
    var assunto = vivido.plano().assunto();
    if (assunto.equals(TipoDeItem.REMEDIO.name())) return secoes.contains(Secao.REMEDIOS);
    boolean sono =
        assunto.equals(TipoDeItem.SONO.name()) || assunto.equals(TipoDeItem.ACORDAR.name());
    return !sono || secoes.contains(Secao.SONO);
  }

  private String linha(Vivido vivido) {
    var plano = vivido.plano();
    return String.join(
        ";",
        plano.dia().toString(),
        plano.previsto().map(HORA::format).orElse(""),
        Celula.de(plano.titulo()),
        plano.assunto().isEmpty() ? "" : ler(Frase.valueOf("TIPO_" + plano.assunto())),
        Celula.de(plano.rotina()),
        redator.nome(vivido.desfecho()),
        vivido.ultimaResposta().map(registro -> HORA.format(registro.quando())).orElse(""),
        "" + vivido.adiamentos(),
        "" + plano.minutos());
  }

  private String ler(Frase frase) {
    return textos.ler(Texto.de(frase));
  }
}
