package com.fksoftwares.focaai.domain.item;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Tudo o que a pessoa escolhe ao anotar. Só o tipo e o título são obrigatórios. */
public final class PlanoDeItem {
  private final TipoDeItem tipo;
  private final Titulo titulo;
  private final Quando quando;
  private final Id rotina;
  private final Antecedencia antecedencia;
  private final Detalhes detalhes;
  private final List<String> etapas;

  private PlanoDeItem(
      TipoDeItem tipo,
      Titulo titulo,
      Quando quando,
      Id rotina,
      Antecedencia antecedencia,
      Detalhes detalhes,
      List<String> etapas) {
    this.tipo = Objects.requireNonNull(tipo);
    this.titulo = Objects.requireNonNull(titulo);
    this.quando = Objects.requireNonNull(quando);
    this.rotina = rotina;
    this.antecedencia = Objects.requireNonNull(antecedencia);
    this.detalhes = Objects.requireNonNull(detalhes);
    this.etapas = tipo.temEtapas() ? List.copyOf(etapas) : List.of();
  }

  public static PlanoDeItem de(TipoDeItem tipo, Titulo titulo) {
    return new PlanoDeItem(
        tipo,
        titulo,
        Quando.semData(),
        null,
        tipo.antecedenciaInicial(Antecedencia.padrao()),
        Detalhes.nenhum(),
        List.of());
  }

  public PlanoDeItem quando(Quando novo) {
    return new PlanoDeItem(tipo, titulo, novo, rotina, antecedencia, detalhes, etapas);
  }

  /** Acontece em todos os dias da rotina, a partir do dia escolhido. Nulo tira da rotina. */
  public PlanoDeItem naRotina(Id nova) {
    return new PlanoDeItem(tipo, titulo, quando, nova, antecedencia, detalhes, etapas);
  }

  public PlanoDeItem avisando(Antecedencia nova) {
    return new PlanoDeItem(tipo, titulo, quando, rotina, nova, detalhes, etapas);
  }

  public PlanoDeItem com(Detalhes novos) {
    return new PlanoDeItem(tipo, titulo, quando, rotina, antecedencia, novos, etapas);
  }

  public PlanoDeItem comEtapas(List<String> novas) {
    return new PlanoDeItem(tipo, titulo, quando, rotina, antecedencia, detalhes, novas);
  }

  /** O mesmo plano nos dias de outro: o tipo, a rotina, o começo e a repetição são os dele. */
  public PlanoDeItem nosDiasDe(PlanoDeItem outro) {
    return new PlanoDeItem(
        outro.tipo,
        titulo,
        quando.nosDiasDe(outro.quando),
        outro.rotina,
        antecedencia,
        detalhes,
        etapas);
  }

  void validar() {
    if (rotina != null) validarNaRotina();
    exigir(!tipo.ocupaTempo() || quando.hora().isPresent(), Frase.ERRO_DIA_E_HORA);
    exigir(!tipo.exigeHora() || quando.hora().isPresent(), Frase.ERRO_HORARIO);
    exigir(!tipo.temHoraDeParar() || detalhes.minutos() > 0, Frase.ERRO_LAZER_SEM_DURACAO);
    exigir(tipo != TipoDeItem.CONTA || quando.dia().isPresent(), Frase.ERRO_VENCIMENTO);
    exigir(tipo != TipoDeItem.HABITO || repete(), Frase.ERRO_REPETIR);
    exigir(!tipo.exigeDia() || quando.dia().isPresent(), Frase.ERRO_QUANDO_REVER);
  }

  private void validarNaRotina() {
    exigir(tipo.cabeEmRotina(), Frase.ERRO_NAO_CABE_NA_ROTINA);
    exigir(quando.dia().isPresent(), Frase.ERRO_INICIO_NA_ROTINA);
    exigir(!quando.recorrencia().repete(), Frase.ERRO_ROTINA_DEFINE_OS_DIAS);
  }

  /**
   * O que é novo nunca nasce no passado: se a hora de hoje já foi, começa na próxima vez. Uma
   * rotina criada de madrugada não chama para a noite que está acabando, a menos que seja um
   * remédio.
   */
  public PlanoDeItem estreando(LocalDateTime agora) {
    var hoje = agora.toLocalDate();
    var hora = quando.hora().orElse(null);
    boolean passou = hora != null && hora.isBefore(agora.toLocalTime());
    if (rotina != null && quando.madrugada())
      return desde(!passou && tipo == TipoDeItem.REMEDIO ? hoje.minusDays(1) : hoje);
    if (rotina != null) return desde(passou ? hoje.plusDays(1) : hoje);
    boolean comecaHoje = quando.dia().equals(Optional.of(hoje));
    boolean atrasaria = passou && comecaHoje && !quando.madrugada();
    return atrasaria && podeEsperarAmanha() ? desde(hoje.plusDays(1)) : this;
  }

  /** Um vencimento ou um aniversário continua sendo hoje, mesmo anotado à tarde. */
  private boolean podeEsperarAmanha() {
    return quando.recorrencia().porDiaDaSemana() || (tipo.exigeHora() && !tipo.ocupaTempo());
  }

  /** Quem já fazia parte da rotina continua desde o mesmo dia. */
  PlanoDeItem comecandoComo(PlanoDeItem antes) {
    boolean continua = rotina != null && rotina().equals(antes.rotina());
    return continua ? desde(antes.quando.dia().orElseThrow()) : this;
  }

  PlanoDeItem desde(LocalDate dia) {
    return quando(quando.desde(dia));
  }

  public boolean repete() {
    return rotina != null || quando.recorrencia().repete();
  }

  public TipoDeItem tipo() {
    return tipo;
  }

  public Titulo titulo() {
    return titulo;
  }

  public Quando quando() {
    return quando;
  }

  public Optional<Id> rotina() {
    return Optional.ofNullable(rotina);
  }

  public Antecedencia antecedencia() {
    return antecedencia;
  }

  public Detalhes detalhes() {
    return detalhes;
  }

  public List<String> etapas() {
    return etapas;
  }

  @Override
  public boolean equals(Object outro) {
    if (!(outro instanceof PlanoDeItem)) return false;
    var plano = (PlanoDeItem) outro;
    return tipo == plano.tipo
        && titulo.equals(plano.titulo)
        && quando.equals(plano.quando)
        && Objects.equals(rotina, plano.rotina)
        && antecedencia.equals(plano.antecedencia)
        && detalhes.equals(plano.detalhes)
        && etapas.equals(plano.etapas);
  }

  @Override
  public int hashCode() {
    return Objects.hash(tipo, titulo, quando, rotina, antecedencia, detalhes, etapas);
  }
}
