package com.fksoftwares.focaai.domain.regra;

import com.fksoftwares.focaai.domain.regra.Ocorrencia.Desfecho;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Procura um padrão que uma regra resolveria. Uma sugestão por vez, e só quando há padrão. */
public final class SugestaoService {
  private static final int VEZES_DO_PADRAO = 3;
  private static final int DIAS_DO_PADRAO = 7;
  private static final int COMPRAS_RUINS = 2;
  private static final int DIAS_DE_SILENCIO = 14;
  private static final LocalTime NOITE = LocalTime.of(20, 0);
  private static final long PASSO_DO_LIMITE = 5_000;

  private final Exemplos exemplos;

  public SugestaoService(Exemplos exemplos) {
    this.exemplos = exemplos;
  }

  /** @param arrependimentos as compras recentes que não valeram a pena */
  public Optional<Sugestao> sugerir(
      Regras regras, Ocorrencias ocorrencias, Collection<Impulso> arrependimentos) {
    return Stream.concat(
            deCompras(regras, arrependimentos).stream(),
            Stream.concat(
                Arrays.stream(Momento.values())
                    .filter(momento -> !regras.ligada(momento))
                    .flatMap(momento -> dePadrao(momento, ocorrencias).stream()),
                regras.todas().stream()
                    .flatMap(regra -> deTroca(regra, ocorrencias).stream())))
        .filter(sugestao -> !recusada(sugestao, ocorrencias))
        .findFirst();
  }

  private boolean recusada(Sugestao sugestao, Ocorrencias ocorrencias) {
    return !ocorrencias
        .recentes(sugestao.termos().momento(), Desfecho.SUGESTAO_RECUSADA, DIAS_DE_SILENCIO)
        .isEmpty();
  }

  /** Só as compras que nenhuma regra teria segurado. */
  private Optional<Sugestao> deCompras(Regras regras, Collection<Impulso> arrependimentos) {
    var soltas =
        arrependimentos.stream()
            .filter(compra -> regras.para(compra).isEmpty())
            .collect(Collectors.toList());
    if (soltas.size() < COMPRAS_RUINS) return Optional.empty();
    var motivo = Texto.de(Frase.SUGESTAO_COMPRAS_RUINS, soltas.size());
    var termos = Termos.de(Momento.COMPRAR, exemplos.para(Momento.COMPRAR));
    var hora = sempreDepoisDas(soltas.stream().map(Impulso::quando));
    if (hora.isPresent())
      return Optional.of(
          Sugestao.deUsar(
              null,
              termos.depoisDas(hora.get()),
              Texto.junto(List.of(motivo, Texto.de(Frase.SUGESTAO_DEPOIS_DAS, hora.get())))));
    return Optional.of(Sugestao.deUsar(null, termos.acimaDe(limite(soltas)), motivo));
  }

  /** O maior valor redondo que teria segurado todas. */
  private Dinheiro limite(List<Impulso> compras) {
    long menor =
        compras.stream().mapToLong(compra -> compra.valor().emCentavos()).min().orElse(0);
    return Dinheiro.centavos(Math.max(0, menor - 1) / PASSO_DO_LIMITE * PASSO_DO_LIMITE);
  }

  private Optional<Sugestao> dePadrao(Momento momento, Ocorrencias ocorrencias) {
    var vezes = ocorrencias.recentes(momento, Desfecho.LIVRE, DIAS_DO_PADRAO);
    if (vezes.size() < VEZES_DO_PADRAO) return Optional.empty();
    var motivo = Texto.de(Frase.valueOf("SUGESTAO_" + momento.name()), vezes.size());
    var termos = Termos.de(momento, exemplos.para(momento));
    var hora = sempreDepoisDas(vezes.stream().map(Ocorrencia::quando));
    return Optional.of(
        hora.map(
                depois ->
                    Sugestao.deUsar(
                        Regra.idDeFabrica(momento),
                        termos.depoisDas(depois),
                        Texto.junto(
                            List.of(motivo, Texto.de(Frase.SUGESTAO_DEPOIS_DAS, depois)))))
            .orElseGet(() -> Sugestao.deUsar(Regra.idDeFabrica(momento), termos, motivo)));
  }

  /** Se todas foram à noite, a condição sai do próprio padrão. */
  private Optional<LocalTime> sempreDepoisDas(Stream<LocalDateTime> horas) {
    return horas
        .map(LocalDateTime::toLocalTime)
        .min((a, b) -> Integer.compare(Termos.desdeAVirada(a), Termos.desdeAVirada(b)))
        .filter(hora -> Termos.desdeAVirada(hora) >= Termos.desdeAVirada(NOITE))
        .map(hora -> LocalTime.of(hora.getHour(), 0));
  }

  /** Exceções esgotadas em duas semanas seguidas: o que foi combinado não serve. */
  private Optional<Sugestao> deTroca(Regra regra, Ocorrencias ocorrencias) {
    var termos = regra.termos(ocorrencias.hoje()).filter(Termos::ligada);
    if (termos.isEmpty() || termos.get().excecoes() == 0) return Optional.empty();
    boolean esgotou =
        Stream.of(1, 2)
            .map(semanas -> ocorrencias.segunda().minusWeeks(semanas))
            .allMatch(
                semana ->
                    ocorrencias.naSemana(regra.id(), Desfecho.EXCECAO, semana)
                        >= termos.get().excecoes());
    return esgotou
        ? Optional.of(
            Sugestao.deTrocar(
                regra, termos.get(), Texto.de(Frase.SUGESTAO_TROCAR, termos.get().texto())))
        : Optional.empty();
  }
}
