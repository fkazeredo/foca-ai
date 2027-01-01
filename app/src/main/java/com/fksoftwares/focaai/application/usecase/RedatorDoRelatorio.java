package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.out.TextosPort;
import com.fksoftwares.focaai.domain.decisao.Avaliacao;
import com.fksoftwares.focaai.domain.diario.RegistroDoDia.Nivel;
import com.fksoftwares.focaai.domain.diario.RegistroDoDia;
import com.fksoftwares.focaai.domain.historico.Periodo;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.regra.Ocorrencia;
import com.fksoftwares.focaai.domain.relatorio.Contagem;
import com.fksoftwares.focaai.domain.relatorio.Desfecho;
import com.fksoftwares.focaai.domain.relatorio.Documento.Barra;
import com.fksoftwares.focaai.domain.relatorio.Documento.Linha;
import com.fksoftwares.focaai.domain.relatorio.Documento.Parte;
import com.fksoftwares.focaai.domain.relatorio.Documento;
import com.fksoftwares.focaai.domain.relatorio.FaixaDeHoras;
import com.fksoftwares.focaai.domain.relatorio.Relatorio;
import com.fksoftwares.focaai.domain.relatorio.Secao;
import com.fksoftwares.focaai.domain.relatorio.Vivido;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Tempo;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Escreve o relatório. Os números vêm do domínio; aqui só se escolhem as palavras. */
final class RedatorDoRelatorio {
  private static final int ITENS_POR_LISTA = 12;
  private static final int MAIS_ADIADOS = 5;
  private static final LocalTime MANHA = LocalTime.of(5, 0);
  private static final LocalTime TARDE = LocalTime.of(12, 0);
  private static final LocalTime NOITE = LocalTime.of(18, 0);

  private final TextosPort textos;

  RedatorDoRelatorio(TextosPort textos) {
    this.textos = textos;
  }

  Documento escrever(DadosDoRelatorio dados, Set<Secao> secoes) {
    var periodo = dados.atual.periodo();
    return new Documento(
        ler(Frase.RELATORIO_TITULO),
        ler(Frase.RELATORIO_PERIODO, periodo.inicio(), periodo.fim()),
        ler(Frase.RELATORIO_RODAPE),
        Arrays.stream(Secao.values())
            .filter(secoes::contains)
            .map(secao -> parte(secao, dados))
            .collect(Collectors.toList()));
  }

  private Parte parte(Secao secao, DadosDoRelatorio dados) {
    switch (secao) {
      case RESUMO:
        return linhas(secao, resumo(dados), apoioDoResumo(dados));
      case PLANEJADO_E_FEITO:
        return barras(secao, porParte(dados.atual), ler(Frase.RELATORIO_LEGENDA));
      case EVOLUCAO:
        return barras(secao, evolucao(dados), ler(Frase.RELATORIO_LEGENDA));
      case DESFECHOS:
        return linhas(secao, desfechos(dados.atual), ler(Frase.RELATORIO_SEM_RESPOSTA_APOIO));
      case ROTINAS:
        return linhas(secao, grupos(dados.atual.porRotina()), "");
      case ITENS:
        return linhas(secao, grupos(dados.atual.porItem()), "");
      case FICOU_PARA_DEPOIS:
        return linhas(secao, adiados(dados.atual), "");
      case PARTES_DO_DIA:
        return linhas(secao, partesDoDia(dados.atual), ler(Frase.RELATORIO_PARTES_APOIO));
      case REMEDIOS:
        return linhas(secao, remedios(dados.atual), ler(Frase.RELATORIO_REMEDIOS_APOIO));
      case SONO:
        return linhas(secao, sono(dados), ler(Frase.RELATORIO_SONO_APOIO));
      case HUMOR_E_ENERGIA:
        return linhas(secao, humor(dados.diario), "");
      case FOCO:
        return linhas(secao, foco(dados), "");
      case DECISOES:
        return linhas(secao, decisoes(dados), "");
      default:
        return linhas(secao, observacoes(dados), "");
    }
  }

  /** Sem nenhum número, a seção diz que não há dados, em vez de mostrar zeros. */
  private Parte linhas(Secao secao, List<Linha> linhas, String apoio) {
    return new Parte(
        secao, titulo(secao), linhas.isEmpty() ? semDados() : apoio, linhas, List.of());
  }

  private Parte barras(Secao secao, List<Barra> barras, String apoio) {
    boolean vazio = barras.stream().allMatch(barra -> barra.contagem().semDados());
    return new Parte(
        secao, titulo(secao), vazio ? semDados() : apoio, List.of(), vazio ? List.of() : barras);
  }

  private List<Linha> resumo(DadosDoRelatorio dados) {
    var linhas = new ArrayList<Linha>();
    var contagem = dados.atual.contagem();
    if (contagem.semDados() && dados.atual.feitos() == 0) return linhas;
    linhas.add(
        contagem.semDados()
            ? Linha.simples(ler(Frase.RELATORIO_FEITO), "" + dados.atual.feitos())
            : proporcao(ler(Frase.RELATORIO_FEITO), contagem, ""));
    if (dados.evolucao.size() > 1) {
      var antes = dados.evolucao.get(dados.evolucao.size() - 2).contagem();
      linhas.add(
          antes.semDados()
              ? Linha.simples(ler(Frase.RELATORIO_ANTERIOR), semDados())
              : proporcao(ler(Frase.RELATORIO_ANTERIOR), antes, ""));
    }
    linhas.add(
        Linha.simples(
            ler(Frase.RELATORIO_DIAS_COM_REGISTRO), "" + dados.atual.diasComRegistro()));
    return linhas;
  }

  private String apoioDoResumo(DadosDoRelatorio dados) {
    var inicio = dados.atual.periodo().inicio();
    return dados
        .desde
        .filter(inicio::isBefore)
        .map(desde -> ler(Frase.RELATORIO_DESDE, desde))
        .orElse(ler(Frase.RELATORIO_RESUMO_APOIO));
  }

  /** Por dia na semana, por semana no mês e por mês no ano. */
  private List<Barra> porParte(Relatorio relatorio) {
    var periodo = relatorio.periodo();
    switch (periodo.tamanho()) {
      case DIA:
      case SEMANA:
        return periodo.dias().stream()
            .map(
                dia ->
                    new Barra(
                        ler(Frase.DATA, dia.getDayOfWeek()), relatorio.contagemDe(dia, dia)))
            .collect(Collectors.toList());
      case MES:
        return trechos(periodo, Periodo::semana, relatorio, this::faixa);
      default:
        return trechos(
            periodo, Periodo::mes, relatorio, mes -> ler(Frase.DATA, mes.inicio().getMonth()));
    }
  }

  private List<Barra> trechos(
      Periodo periodo,
      Function<LocalDate, Periodo> divisao,
      Relatorio relatorio,
      Function<Periodo, String> rotulo) {
    var barras = new ArrayList<Barra>();
    for (var parte = divisao.apply(periodo.inicio());
        !parte.inicio().isAfter(periodo.fim());
        parte = parte.seguinte())
      barras.add(
          new Barra(rotulo.apply(parte), relatorio.contagemDe(parte.inicio(), parte.fim())));
    return barras;
  }

  private String faixa(Periodo semana) {
    return ler(
        Frase.RELATORIO_DIA_E_MES,
        semana.inicio().getDayOfMonth(),
        semana.inicio().getMonthValue());
  }

  private List<Barra> evolucao(DadosDoRelatorio dados) {
    return dados.evolucao.stream()
        .map(relatorio -> new Barra(rotulo(relatorio.periodo()), relatorio.contagem()))
        .collect(Collectors.toList());
  }

  private String rotulo(Periodo periodo) {
    switch (periodo.tamanho()) {
      case MES:
        return ler(Frase.DATA, periodo.inicio().getMonth());
      case ANO:
        return "" + periodo.inicio().getYear();
      default:
        return faixa(periodo);
    }
  }

  private List<Linha> desfechos(Relatorio relatorio) {
    var contagem = relatorio.desfechos();
    int total = relatorio.contagem().planejados();
    if (total == 0) return List.of();
    var linhas = new ArrayList<Linha>();
    for (var desfecho : Desfecho.values()) {
      long quantos = contagem.getOrDefault(desfecho, 0L);
      linhas.add(
          new Linha(nome(desfecho), "" + quantos, "", Math.round(100f * quantos / total)));
    }
    linhas.add(
        Linha.simples(
            ler(Frase.RELATORIO_ADIAMENTOS),
            "" + relatorio.quantos(TipoDeRegistro.ADIAMENTO)));
    return linhas;
  }

  private List<Linha> grupos(Map<String, List<Vivido>> grupos) {
    return grupos.entrySet().stream()
        .limit(ITENS_POR_LISTA)
        .map(
            grupo ->
                proporcao(
                    grupo.getKey(),
                    Relatorio.contagemDe(grupo.getValue()),
                    alemDeFeito(grupo.getValue())))
        .collect(Collectors.toList());
  }

  /** O que houve com o resto: "1 pulado, 2 sem resposta". */
  private String alemDeFeito(Collection<Vivido> itens) {
    var partes = new ArrayList<String>();
    for (var desfecho : Desfecho.values()) {
      int quantos = Relatorio.quantos(itens, desfecho);
      if (desfecho != Desfecho.FEITO && quantos > 0)
        partes.add(ler(Frase.RELATORIO_QUANTOS, quantos, minuscula(nome(desfecho))));
    }
    int adiamentos = Relatorio.adiamentos(itens);
    if (adiamentos > 0) partes.add(ler(Frase.RELATORIO_ADIADO_VEZES, adiamentos));
    return String.join(", ", partes);
  }

  private List<Linha> adiados(Relatorio relatorio) {
    return relatorio.porItem().entrySet().stream()
        .filter(grupo -> paraDepois(grupo.getValue()) > 0)
        .sorted(Comparator.comparing(grupo -> -paraDepois(grupo.getValue())))
        .limit(MAIS_ADIADOS)
        .map(
            grupo ->
                Linha.simples(
                    grupo.getKey(),
                    String.join(
                        ", ",
                        partesAdiadas(
                            Relatorio.adiamentos(grupo.getValue()),
                            Relatorio.quantos(grupo.getValue(), Desfecho.ABANDONADO)))))
        .collect(Collectors.toList());
  }

  private static int paraDepois(Collection<Vivido> itens) {
    return Relatorio.adiamentos(itens) + Relatorio.quantos(itens, Desfecho.ABANDONADO);
  }

  private List<String> partesAdiadas(int adiamentos, int abandonos) {
    var partes = new ArrayList<String>();
    if (adiamentos > 0) partes.add(ler(Frase.RELATORIO_ADIADO_VEZES, adiamentos));
    if (abandonos > 0)
      partes.add(
          ler(Frase.RELATORIO_QUANTOS, abandonos, minuscula(nome(Desfecho.ABANDONADO))));
    return partes;
  }

  private List<Linha> partesDoDia(Relatorio relatorio) {
    var linhas = new ArrayList<Linha>();
    incluir(linhas, Frase.RELATORIO_MANHA, relatorio.contagemEntre(MANHA, TARDE));
    incluir(linhas, Frase.RELATORIO_TARDE, relatorio.contagemEntre(TARDE, NOITE));
    incluir(linhas, Frase.RELATORIO_NOITE, relatorio.contagemEntre(NOITE, LocalTime.MIN));
    incluir(linhas, Frase.RELATORIO_MADRUGADA, relatorio.contagemEntre(LocalTime.MIN, MANHA));
    return linhas;
  }

  private void incluir(List<Linha> linhas, Frase nome, Contagem contagem) {
    if (!contagem.semDados()) linhas.add(proporcao(ler(nome), contagem, ""));
  }

  private List<Linha> remedios(Relatorio relatorio) {
    return relatorio.porItemDe(TipoDeItem.REMEDIO.name()).entrySet().stream()
        .map(
            grupo -> {
              var itens = grupo.getValue();
              var partes = new ArrayList<String>();
              var resto = alemDeFeito(itens);
              if (!resto.isEmpty()) partes.add(resto);
              demoraMedia(itens)
                  .ifPresent(
                      minutos ->
                          partes.add(ler(Frase.RELATORIO_DEMORA, duracao(minutos))));
              return proporcao(
                  grupo.getKey(), Relatorio.contagemDe(itens), String.join(". ", partes));
            })
        .collect(Collectors.toList());
  }

  private static Optional<Long> demoraMedia(Collection<Vivido> itens) {
    var demoras = itens.stream().flatMap(item -> item.demora().stream()).collect(Collectors.toList());
    return demoras.isEmpty()
        ? Optional.empty()
        : Optional.of(
            Math.round(demoras.stream().mapToLong(Long::longValue).average().orElse(0)));
  }

  private List<Linha> sono(DadosDoRelatorio dados) {
    var linhas = new ArrayList<Linha>();
    FaixaDeHoras.de(dados.atual.horasDe(TipoDeItem.SONO.name()))
        .ifPresent(faixa -> linhas.add(horas(Frase.RELATORIO_DEITOU, faixa)));
    FaixaDeHoras.de(dados.atual.horasDe(TipoDeItem.ACORDAR.name()))
        .ifPresent(faixa -> linhas.add(horas(Frase.RELATORIO_LEVANTOU, faixa)));
    var noites =
        dados.diario.stream()
            .filter(dia -> dia.minutosDeSono().isPresent())
            .mapToInt(dia -> dia.minutosDeSono().getAsInt())
            .toArray();
    if (noites.length > 0)
      linhas.add(
          new Linha(
              ler(Frase.RELATORIO_MEDIA_DE_SONO),
              duracao(Math.round(Arrays.stream(noites).average().orElse(0))),
              ler(Frase.RELATORIO_EM_DIAS, noites.length),
              Linha.SEM_BARRA));
    return linhas;
  }

  private Linha horas(Frase nome, FaixaDeHoras faixa) {
    return new Linha(
        ler(nome),
        ler(Frase.DATA, faixa.meio()),
        ler(
            Frase.RELATORIO_ENTRE_HORAS, faixa.primeira(), faixa.ultima(), faixa.quantas()),
        Linha.SEM_BARRA);
  }

  private List<Linha> humor(List<RegistroDoDia> diario) {
    var linhas = new ArrayList<Linha>();
    niveis(linhas, Frase.RELATORIO_HUMOR, diario, RegistroDoDia::humor);
    niveis(linhas, Frase.RELATORIO_ENERGIA, diario, RegistroDoDia::energia);
    return linhas;
  }

  private void niveis(
      List<Linha> linhas,
      Frase nome,
      List<RegistroDoDia> diario,
      Function<RegistroDoDia, Optional<Nivel>> campo) {
    var niveis =
        diario.stream().flatMap(dia -> campo.apply(dia).stream()).collect(Collectors.toList());
    if (niveis.isEmpty()) return;
    linhas.add(
        new Linha(
            ler(nome),
            ler(Frase.RELATORIO_EM_DIAS, niveis.size()),
            ler(
                Frase.RELATORIO_NIVEIS,
                quantos(niveis, Nivel.BAIXO),
                quantos(niveis, Nivel.MEDIO),
                quantos(niveis, Nivel.ALTO)),
            Linha.SEM_BARRA));
  }

  private static long quantos(List<Nivel> niveis, Nivel nivel) {
    return niveis.stream().filter(nivel::equals).count();
  }

  private List<Linha> foco(DadosDoRelatorio dados) {
    var linhas = new ArrayList<Linha>();
    int sessoes = dados.atual.quantos(TipoDeRegistro.FOCO);
    int anotacoes = dados.atual.quantos(TipoDeRegistro.DISTRACAO);
    if (sessoes > 0)
      linhas.add(
          new Linha(
              ler(Frase.RELATORIO_TEMPO_DE_FOCO),
              duracao(dados.atual.segundos(TipoDeRegistro.FOCO) / 60),
              ler(Frase.RELATORIO_SESSOES, sessoes),
              Linha.SEM_BARRA));
    if (anotacoes > 0)
      linhas.add(Linha.simples(ler(Frase.RELATORIO_DISTRACOES), "" + anotacoes));
    var tempos = dados.atual.focoPorItem();
    dados.itens.stream()
        .filter(item -> item.plano().detalhes().minutos() > 0 && tempos.containsKey(item.id()))
        .limit(ITENS_POR_LISTA)
        .forEach(item -> linhas.add(estimativa(item, tempos.get(item.id()))));
    return linhas;
  }

  private Linha estimativa(Item item, long segundos) {
    return new Linha(
        item.titulo(),
        duracao(segundos / 60),
        ler(Frase.RELATORIO_ESTIMADO, duracao(item.plano().detalhes().minutos())),
        Linha.SEM_BARRA);
  }

  private static long valeram(DadosDoRelatorio dados) {
    return dados.compras.stream()
        .filter(compra -> compra.avaliacao().equals(Optional.of(Avaliacao.VALEU)))
        .count();
  }

  private List<Linha> decisoes(DadosDoRelatorio dados) {
    var linhas = new ArrayList<Linha>();
    var relatorio = dados.atual;
    contar(
        linhas,
        Frase.RELATORIO_ESPERAS,
        relatorio.quantos(TipoDeRegistro.COMPRA_ADIADA)
            + relatorio.quantos(TipoDeRegistro.DECISAO_ADIADA));
    contar(
        linhas,
        Frase.RELATORIO_DESISTENCIAS,
        relatorio.quantos(TipoDeRegistro.DECISAO_DESCARTADA));
    contar(
        linhas,
        Frase.RELATORIO_COMPRAS_QUE_PASSARAM,
        relatorio.quantos(TipoDeRegistro.COMPRA_DESCARTADA));
    int compras = relatorio.quantos(TipoDeRegistro.COMPRA_FEITA);
    if (compras > 0)
      linhas.add(
          new Linha(
              ler(Frase.RELATORIO_COMPRAS),
              "" + compras,
              ler(Frase.DATA, relatorio.valor(TipoDeRegistro.COMPRA_FEITA)),
              Linha.SEM_BARRA));
    if (!dados.compras.isEmpty())
      linhas.add(
          Linha.simples(
              ler(Frase.RELATORIO_COMPRAS_QUE_VALERAM),
              ler(Frase.RELATORIO_DE, valeram(dados), dados.compras.size())));
    if (relatorio.quantos(TipoDeRegistro.SAIDA) > 0)
      linhas.add(
          Linha.simples(
              ler(Frase.RELATORIO_GASTO_NA_RUA),
              ler(Frase.DATA, relatorio.valor(TipoDeRegistro.SAIDA))));
    contar(
        linhas, Frase.RELATORIO_REGRAS_SEGUIDAS, vezes(dados, Ocorrencia.Desfecho.SEGUIDA));
    contar(linhas, Frase.RELATORIO_EXCECOES, vezes(dados, Ocorrencia.Desfecho.EXCECAO));
    return linhas;
  }

  private static int vezes(DadosDoRelatorio dados, Ocorrencia.Desfecho desfecho) {
    return (int)
        dados.ocorrencias.stream().filter(vez -> vez.desfecho() == desfecho).count();
  }

  private void contar(List<Linha> linhas, Frase nome, int quantos) {
    if (quantos > 0) linhas.add(Linha.simples(ler(nome), "" + quantos));
  }

  private List<Linha> observacoes(DadosDoRelatorio dados) {
    var linhas = new ArrayList<Linha>();
    for (var dia : dados.diario)
      if (!dia.nota().isBlank())
        linhas.add(new Linha(ler(Frase.DATA, dia.dia()), "", dia.nota(), Linha.SEM_BARRA));
    for (var observacao : dados.observacoes)
      linhas.add(
          new Linha(
              ler(Frase.DATA, observacao.dia()), "", observacao.texto(), Linha.SEM_BARRA));
    return linhas;
  }

  private Linha proporcao(String nome, Contagem contagem, String detalhe) {
    return new Linha(
        nome,
        ler(Frase.RELATORIO_DE, contagem.feitos(), contagem.planejados()),
        detalhe,
        contagem.porcento());
  }

  String nome(Desfecho desfecho) {
    return ler(Frase.valueOf("DESFECHO_" + desfecho.name()));
  }

  private String titulo(Secao secao) {
    return ler(Frase.valueOf("SECAO_" + secao.name()));
  }

  private String semDados() {
    return ler(Frase.RELATORIO_SEM_DADOS);
  }

  private String duracao(long minutos) {
    if (minutos < Tempo.UMA_HORA) return ler(Frase.TEMPO_MINUTOS, minutos);
    return minutos % Tempo.UMA_HORA == 0
        ? ler(Frase.TEMPO_HORAS, minutos / Tempo.UMA_HORA)
        : ler(
            Frase.TEMPO_HORAS_E_MINUTOS,
            minutos / Tempo.UMA_HORA,
            String.format("%02d", minutos % Tempo.UMA_HORA));
  }

  private static String minuscula(String texto) {
    return texto.substring(0, 1).toLowerCase() + texto.substring(1);
  }

  private String ler(Frase frase, Object... partes) {
    return textos.ler(Texto.de(frase, partes));
  }
}
