package com.fksoftwares.focaai.domain.item;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.ModoDeAviso;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Tudo o que a pessoa escolhe ao anotar. Só o tipo e o título são obrigatórios. */
public final class PlanoDeItem {
  private final TipoDeItem tipo;
  private final Titulo titulo;
  private final Quando quando;
  private final Id rotina;
  private final boolean todaVez;
  private final ModoDeAviso aviso;
  private final boolean naoPodeFaltar;
  private final Detalhes detalhes;
  private final List<String> etapas;

  private PlanoDeItem(
      TipoDeItem tipo,
      Titulo titulo,
      Quando quando,
      Id rotina,
      boolean todaVez,
      ModoDeAviso aviso,
      boolean naoPodeFaltar,
      Detalhes detalhes,
      List<String> etapas) {
    this.tipo = Objects.requireNonNull(tipo);
    this.titulo = Objects.requireNonNull(titulo);
    this.quando = Objects.requireNonNull(quando);
    this.rotina = rotina;
    this.todaVez = todaVez;
    this.aviso = Objects.requireNonNull(aviso);
    this.naoPodeFaltar = naoPodeFaltar;
    this.detalhes = Objects.requireNonNull(detalhes);
    this.etapas = tipo.temEtapas() ? List.copyOf(etapas) : List.of();
  }

  public static PlanoDeItem de(TipoDeItem tipo, Titulo titulo) {
    return new PlanoDeItem(
        tipo,
        titulo,
        Quando.semData(),
        null,
        false,
        tipo.avisoInicial(),
        tipo == TipoDeItem.REMEDIO,
        Detalhes.nenhum(),
        List.of());
  }

  public PlanoDeItem quando(Quando novo) {
    return new PlanoDeItem(
        tipo, titulo, novo, rotina, todaVez, aviso, naoPodeFaltar, detalhes, etapas);
  }

  /** Vale só naquele dia, mas aparece junto da rotina. */
  public PlanoDeItem juntoDe(Id novaRotina) {
    return new PlanoDeItem(
        tipo, titulo, quando, novaRotina, false, aviso, naoPodeFaltar, detalhes, etapas);
  }

  /** Acontece em todos os dias da rotina, a partir do dia escolhido. */
  public PlanoDeItem sempreEm(Id novaRotina) {
    return new PlanoDeItem(
        tipo,
        titulo,
        quando,
        Objects.requireNonNull(novaRotina),
        true,
        aviso,
        naoPodeFaltar,
        detalhes,
        etapas);
  }

  public PlanoDeItem avisando(ModoDeAviso modo, boolean insistir) {
    return new PlanoDeItem(
        tipo, titulo, quando, rotina, todaVez, modo, insistir, detalhes, etapas);
  }

  public PlanoDeItem com(Detalhes novos) {
    return new PlanoDeItem(
        tipo, titulo, quando, rotina, todaVez, aviso, naoPodeFaltar, novos, etapas);
  }

  public PlanoDeItem comEtapas(List<String> novas) {
    return new PlanoDeItem(
        tipo, titulo, quando, rotina, todaVez, aviso, naoPodeFaltar, detalhes, novas);
  }

  void validar() {
    exigir(!todaVez || quando.dia().isPresent(), "Escolha quando começa a valer na rotina");
    exigir(!todaVez || !quando.recorrencia().repete(), "A rotina já define os dias");
    exigir(!tipo.ocupaTempo() || quando.hora().isPresent(), "Escolha o dia e a hora");
    exigir(tipo != TipoDeItem.REMEDIO || quando.hora().isPresent(), "Escolha o horário");
    exigir(tipo != TipoDeItem.CONTA || quando.dia().isPresent(), "Escolha o vencimento");
    exigir(tipo != TipoDeItem.DESEJO || quando.dia().isPresent(), "Escolha quando rever");
  }

  public boolean repete() {
    return todaVez || quando.recorrencia().repete();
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

  public boolean todaVez() {
    return todaVez;
  }

  public ModoDeAviso aviso() {
    return aviso;
  }

  public boolean naoPodeFaltar() {
    return naoPodeFaltar;
  }

  public Detalhes detalhes() {
    return detalhes;
  }

  public List<String> etapas() {
    return etapas;
  }
}
