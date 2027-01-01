package com.fksoftwares.focaai.domain.decisao;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;
import java.util.Optional;

/** Uma decisão tomada com calma, da espera até saber se valeu a pena. Raiz de agregado. */
public final class Decisao {
  public enum Escolha {
    ESPERAR,
    NAO_FAZER,
    FAZER
  }

  /** Quantos dias uma pergunta fica em Hoje antes de se recolher. */
  private static final int DIAS_EM_HOJE = 3;

  /** Quantos dias o app espera pela resposta de uma compra antes de encerrar o assunto. */
  private static final int DIAS_PARA_RESPONDER = 7;

  private static final int DIAS_ATE_AVALIAR = 3;
  private static final int MINUTOS_DE_UM_DIA = 24 * 60;
  private static final LocalTime HORA_DE_AVALIAR = LocalTime.of(19, 0);

  private final Id id;
  private Reflexao reflexao;
  private Escolha escolha;
  private LocalDateTime quando;
  private LocalDateTime voltarEm;
  private PlanoSeVoltar plano;
  private String razao;
  private int diasEsperados;
  private Avaliacao avaliacao;

  /**
   * @param voltarEm o fim da espera ou a hora de avaliar; nulo quando não há mais o que perguntar
   * @param avaliacao nula enquanto a pessoa não respondeu
   */
  public Decisao(
      Id id,
      Reflexao reflexao,
      Escolha escolha,
      LocalDateTime quando,
      LocalDateTime voltarEm,
      PlanoSeVoltar plano,
      String razao,
      int diasEsperados,
      Avaliacao avaliacao) {
    this.id = Objects.requireNonNull(id);
    this.reflexao = Objects.requireNonNull(reflexao);
    this.escolha = Objects.requireNonNull(escolha);
    this.quando = Objects.requireNonNull(quando);
    this.voltarEm = voltarEm;
    this.plano = plano;
    this.razao = razao.trim();
    this.diasEsperados = diasEsperados;
    this.avaliacao = avaliacao;
  }

  /** A pessoa parou para pensar. Até escolher outra coisa, a decisão espera. */
  public static Decisao sobre(Reflexao reflexao, LocalDateTime agora) {
    return new Decisao(
        Id.novo(), reflexao, Escolha.ESPERAR, agora, agora, null, "", 0, null);
  }

  /** As mesmas perguntas outra vez, agora com o tempo que passou. */
  public void refletirDeNovo(Reflexao nova, LocalDateTime agora) {
    exigirAberta();
    exigirQueTenhaEsperado(agora);
    diasEsperados = diasAte(agora);
    reflexao = Objects.requireNonNull(nova);
  }

  /** Quantos dias inteiros a pessoa já esperou por esta decisão. */
  public int diasAte(LocalDateTime agora) {
    return diasEsperados + (int) Math.max(0, Duration.between(quando, agora).toDays());
  }

  /** Quanto a pessoa já esperou, contando as esperas anteriores. */
  public int minutosAte(LocalDateTime agora) {
    long desde = Math.max(0, Duration.between(quando, agora).toMinutes());
    return diasEsperados * MINUTOS_DE_UM_DIA + (int) desde;
  }

  /** Enquanto espera, o que ela escreveu no calor do momento fica fechado. */
  public boolean textoFechado(LocalDateTime agora) {
    return reflexao.dilema().caminho() == Caminho.RESPONDER && fase(agora) == Fase.EM_ESPERA;
  }

  /** Uma compra espera pelo menos um dia. */
  public Registro esperar(int minutos, PlanoSeVoltar novoPlano, LocalDateTime agora) {
    exigirAberta();
    exigir(!compra() || minutos >= EsperaDeCompra.UM_DIA, Frase.ERRO_ESPERA_CURTA);
    quando = agora.withSecond(0).withNano(0);
    voltarEm = quando.plusMinutes(minutos);
    plano = novoPlano;
    return registro(TipoDeRegistro.COMPRA_ADIADA, TipoDeRegistro.DECISAO_ADIADA);
  }

  /** Durante a espera dá para aumentar, e nunca para encurtar. */
  public void esperarMais(int dias, LocalDateTime agora) {
    exigir(compra() && fase(agora) == Fase.EM_ESPERA, Frase.ERRO_ESCOLHA_FEITA);
    exigir(dias > 0, Frase.ERRO_ESPERA_CURTA);
    voltarEm = voltarEm.plusDays(dias);
  }

  /** O fim da espera pergunta uma vez. Sem resposta em uma semana, a vontade passou. */
  public Optional<Registro> deixarPassar(LocalDateTime agora) {
    if (!compraSemResposta()) return Optional.empty();
    var prazo = voltarEm.plusDays(DIAS_PARA_RESPONDER);
    return agora.isBefore(prazo) ? Optional.empty() : Optional.of(naoFazer(prazo));
  }

  public Registro naoFazer(LocalDateTime agora) {
    encerrar(Escolha.NAO_FAZER, agora);
    voltarEm = null;
    return registro(TipoDeRegistro.COMPRA_DESCARTADA, TipoDeRegistro.DECISAO_DESCARTADA);
  }

  /** @param novaRazao por que fazer mesmo assim; pode ficar vazia quando faz sentido */
  public Registro fazer(String novaRazao, LocalDateTime agora) {
    exigirQueTenhaEsperado(agora);
    encerrar(Escolha.FAZER, agora);
    razao = novaRazao.trim();
    voltarEm = agora.toLocalDate().plusDays(DIAS_ATE_AVALIAR).atTime(HORA_DE_AVALIAR);
    return registro(TipoDeRegistro.COMPRA_FEITA, TipoDeRegistro.DECISAO_FEITA)
        .custando(reflexao.dilema().valor());
  }

  private void encerrar(Escolha nova, LocalDateTime agora) {
    exigirAberta();
    escolha = nova;
    quando = agora;
  }

  /** "Ainda não sei" pergunta mais uma vez. Na segunda, o assunto se encerra. */
  public void avaliar(Avaliacao resposta, LocalDateTime agora) {
    exigir(esperaAvaliacao(), Frase.ERRO_SEM_AVALIACAO);
    boolean segundaVez = avaliacao == Avaliacao.AINDA_NAO_SEI;
    avaliacao = resposta;
    voltarEm =
        resposta == Avaliacao.AINDA_NAO_SEI && !segundaVez
            ? agora.toLocalDate().plusDays(DIAS_ATE_AVALIAR).atTime(HORA_DE_AVALIAR)
            : null;
  }

  private boolean esperaAvaliacao() {
    return escolha == Escolha.FAZER && voltarEm != null;
  }

  public Fase fase(LocalDateTime agora) {
    boolean chegou = voltarEm != null && !voltarEm.isAfter(agora);
    if (escolha == Escolha.ESPERAR) return chegou ? Fase.FIM_DA_ESPERA : Fase.EM_ESPERA;
    return chegou && esperaAvaliacao() ? Fase.VALEU_A_PENA : Fase.GUARDADA;
  }

  /**
   * Sem resposta por alguns dias, a pergunta sai de Hoje e fica guardada em Apoio. Uma compra só
   * aparece quando a espera termina: ver o produto todo dia manteria a vontade acesa.
   */
  public boolean apareceEmHoje(LocalDateTime agora) {
    var fase = fase(agora);
    return fase != Fase.GUARDADA
        && !(compra() && fase == Fase.EM_ESPERA)
        && agora.isBefore(voltarEm.plusDays(DIAS_EM_HOJE));
  }

  public boolean compra() {
    return reflexao.dilema().caminho() == Caminho.COMPRAR;
  }

  /** Está esperando, ou a espera acabou e a pessoa ainda não respondeu. */
  public boolean compraSemResposta() {
    return compra() && escolha == Escolha.ESPERAR;
  }

  private void exigirQueTenhaEsperado(LocalDateTime agora) {
    exigir(!compra() || fase(agora) != Fase.EM_ESPERA, Frase.ERRO_COMPRA_EM_ESPERA);
  }

  private void exigirAberta() {
    exigir(escolha == Escolha.ESPERAR, Frase.ERRO_ESCOLHA_FEITA);
  }

  private Registro registro(TipoDeRegistro comDinheiro, TipoDeRegistro semDinheiro) {
    var dilema = reflexao.dilema();
    return Registro.de(
            dilema.caminho().envolveDinheiro() ? comDinheiro : semDinheiro,
            dilema.assunto().texto(),
            quando)
        .sobre(id);
  }

  boolean naoValeu() {
    return avaliacao == Avaliacao.NAO_VALEU;
  }

  public Id id() {
    return id;
  }

  public Reflexao reflexao() {
    return reflexao;
  }

  public Escolha escolha() {
    return escolha;
  }

  /** Quando a última escolha foi feita. */
  public LocalDateTime quando() {
    return quando;
  }

  public Optional<LocalDateTime> voltarEm() {
    return Optional.ofNullable(voltarEm);
  }

  public Optional<PlanoSeVoltar> plano() {
    return Optional.ofNullable(plano);
  }

  public String razao() {
    return razao;
  }

  public int diasEsperados() {
    return diasEsperados;
  }

  /** Só conta quando a pessoa soube responder. */
  public Optional<Avaliacao> avaliacao() {
    return Optional.ofNullable(avaliacao).filter(resposta -> resposta != Avaliacao.AINDA_NAO_SEI);
  }

  /** O que foi respondido, mesmo que tenha sido "ainda não sei". */
  public Optional<Avaliacao> ultimaResposta() {
    return Optional.ofNullable(avaliacao);
  }
}
