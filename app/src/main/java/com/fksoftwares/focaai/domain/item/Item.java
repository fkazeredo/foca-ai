package com.fksoftwares.focaai.domain.item;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import com.fksoftwares.focaai.domain.shared.Etapas;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco;
import com.fksoftwares.focaai.domain.shared.Ritmo;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/** Qualquer coisa anotada. Raiz de agregado do que aconteceu com ela em cada dia. */
public final class Item {
  public static final int MINUTOS_DEPOIS_DO_MARCO = 5;

  /** O que não se repete tem um andamento só, que acompanha as mudanças de data. */
  private static final LocalDate UNICO = LocalDate.ofEpochDay(0);

  private final Id id;
  private PlanoDeItem plano;
  private LocalDate primeiraEm;
  private LocalDate ultimoDia;
  private final Map<LocalDate, Andamento> andamentos = new TreeMap<>();

  /**
   * @param primeiraEm o dia em que a pessoa pediu para vir antes de tudo, ou nulo
   * @param ultimoDia quando deixa de se repetir, ou nulo
   */
  public Item(
      Id id,
      PlanoDeItem plano,
      LocalDate primeiraEm,
      LocalDate ultimoDia,
      Collection<Andamento> andamentos) {
    plano.validar();
    this.id = Objects.requireNonNull(id);
    this.plano = plano;
    this.primeiraEm = primeiraEm;
    this.ultimoDia = ultimoDia;
    for (var andamento : andamentos) this.andamentos.put(andamento.dia(), andamento);
  }

  public static Item novo(PlanoDeItem plano) {
    return new Item(Id.novo(), plano, null, null, List.of());
  }

  /** Como está agora, para desfazer o que vier depois. */
  public Item copia() {
    return new Item(id, plano, primeiraEm, ultimoDia, andamentos());
  }

  /** Um item já respondido fica no dia da resposta, mesmo que o plano mude depois. */
  public boolean acontece(LocalDate dia, Rotinas rotinas) {
    if (fora(dia)) return false;
    var andamento = andamentos.get(chave(dia));
    if (andamento != null && andamento.estado() != Andamento.Estado.ABERTO)
      return plano.repete() || diaDaResposta(andamento).equals(dia);
    return cabeEm(dia)
        && plano.rotina().map(rotina -> rotinas.vale(rotina, dia)).orElse(true);
  }

  /** O dia é dele, se a rotina valer. Não olha o que a pessoa já respondeu nem o que tirou. */
  public boolean cabeEm(LocalDate dia) {
    if (terminou(dia)) return false;
    if (plano.rotina().isPresent()) return !dia.isBefore(inicio());
    return plano.quando().dia().isPresent() && plano.quando().recorrencia().ocorre(inicio(), dia);
  }

  /** Deixa de se repetir neste dia. O que já aconteceu antes fica como está. */
  public Registro encerrar(LocalDate dia, LocalDateTime agora) {
    exigir(plano.repete(), Frase.ERRO_NAO_SE_REPETE);
    ultimoDia = dia.minusDays(1);
    andamentos
        .values()
        .removeIf(
            andamento ->
                andamento.estado() == Andamento.Estado.ABERTO && !andamento.dia().isBefore(dia));
    return registro(TipoDeRegistro.EXCLUIDO, dia, agora);
  }

  /** Falso quando tudo começa neste dia ou depois: encerrar não deixaria nada. */
  public boolean temAntesDe(LocalDate dia) {
    return plano.quando().dia().filter(comeco -> comeco.isBefore(dia)).isPresent();
  }

  public boolean terminou(LocalDate dia) {
    return ultimoDia != null && ultimoDia.isBefore(dia);
  }

  public Optional<LocalDate> ultimoDia() {
    return Optional.ofNullable(ultimoDia);
  }

  private LocalDate diaDaResposta(Andamento andamento) {
    return andamento.respondidoEm().orElseThrow().toLocalDate();
  }

  private LocalDate inicio() {
    return plano.quando().dia().orElseThrow();
  }

  public boolean pendente(LocalDate dia, Rotinas rotinas) {
    return aberto(dia) && acontece(dia, rotinas);
  }

  public boolean aberto(LocalDate dia) {
    return noDia(dia).estado() == Andamento.Estado.ABERTO;
  }

  /** Ficou aberto em um dia que já passou. O que se repete não acumula. */
  public boolean atrasado(LocalDate hoje) {
    return !plano.repete()
        && (aberto(hoje) || fora(hoje))
        && plano.tipo().pedeResposta()
        && plano.quando().dia().filter(dia -> dia.isBefore(hoje)).isPresent();
  }

  public boolean fora(LocalDate dia) {
    return noDia(dia).estado() == Andamento.Estado.FORA;
  }

  /** Só neste dia. O que não se repete continua guardado, à espera de outra data. */
  public Registro tirarDoDia(LocalDate dia, LocalDateTime agora) {
    exigirAberto(dia);
    guardar(noDia(dia).fora());
    return registro(TipoDeRegistro.FORA_DO_DIA, dia, agora);
  }

  public void voltarAoDia(LocalDate dia) {
    if (fora(dia)) guardar(noDia(dia).dentro());
  }

  /** Vale só para este dia. Nulo devolve a hora planejada. */
  public void mudarAHora(LocalDate dia, LocalDateTime quando) {
    exigirAberto(dia);
    guardar(noDia(dia).marcado(quando));
  }

  /** A hora escolhida só para este dia, sem contar o que foi adiado. */
  public Optional<LocalDateTime> horaDesteDia(LocalDate dia) {
    return noDia(dia).adiamentos() == 0 ? noDia(dia).marcadoPara() : Optional.empty();
  }

  /** Desfaz o que a pessoa escolheu só para este dia. Respostas e adiamentos ficam. */
  public void comoDeCostume(LocalDate dia) {
    voltarAoDia(dia);
    if (aberto(dia) && horaDesteDia(dia).isPresent()) guardar(noDia(dia).marcado(null));
  }

  public boolean semData() {
    return plano.quando().dia().isEmpty() && aberto(UNICO);
  }

  public Registro concluir(LocalDate dia, LocalDateTime agora) {
    exigirAberto(dia);
    guardar(noDia(dia).respondido(Andamento.Estado.FEITO, agora));
    contarDose();
    var tipo =
        plano.tipo() == TipoDeItem.DESEJO ? TipoDeRegistro.COMPRA_FEITA : TipoDeRegistro.FEITO;
    return registro(tipo, dia, agora).custando(plano.detalhes().valor());
  }

  private void contarDose() {
    int resta = plano.detalhes().quantidade();
    if (plano.tipo() == TipoDeItem.REMEDIO && resta > 0)
      plano = plano.com(plano.detalhes().restando(resta - 1));
  }

  public void reabrir(LocalDate dia) {
    exigir(!aberto(dia), Frase.ERRO_JA_ABERTO);
    if (plano.tipo() == TipoDeItem.REMEDIO
        && noDia(dia).estado() == Andamento.Estado.FEITO
        && plano.detalhes().quantidade() > 0)
      plano = plano.com(plano.detalhes().restando(plano.detalhes().quantidade() + 1));
    guardar(noDia(dia).reaberto());
  }

  /** Vale só para aquele dia. */
  public Registro pular(LocalDate dia, LocalDateTime agora) {
    exigirAberto(dia);
    guardar(noDia(dia).respondido(Andamento.Estado.PULADO, agora));
    return registro(TipoDeRegistro.PULADO, dia, agora);
  }

  /** Desistir também é uma decisão, e entra no histórico. */
  public Registro soltar(LocalDateTime agora) {
    return registro(
        plano.tipo() == TipoDeItem.DESEJO
            ? TipoDeRegistro.COMPRA_DESCARTADA
            : TipoDeRegistro.ABANDONADO,
        plano.repete() ? agora.toLocalDate() : plano.quando().dia().orElse(agora.toLocalDate()),
        agora);
  }

  /** O que fica no lugar de um compromisso que não vai acontecer. */
  public static Item paraRemarcar(Titulo titulo, LocalDateTime quando) {
    return novo(
        PlanoDeItem.de(TipoDeItem.LEMBRETE, titulo)
            .quando(Quando.em(quando.toLocalDate(), quando.toLocalTime())));
  }

  /** A pessoa disse que vai fazer: a próxima conversa é para saber se deu certo. */
  public Registro assumir(LocalDate dia, LocalDateTime agora) {
    exigirAberto(dia);
    if (!tipo().temHoraDeParar()) guardar(noDia(dia).marcado(cheio(agora)));
    return registro(TipoDeRegistro.INICIADO, dia, agora);
  }

  /** A pessoa respondeu ao aviso antes: o alarme antes não precisa mais tocar. */
  public void combinar(LocalDate dia) {
    exigirAberto(dia);
    guardar(noDia(dia).ciente());
  }

  boolean combinado(LocalDate dia) {
    return noDia(dia).combinado();
  }

  public Registro adiar(LocalDate dia, LocalDateTime para, LocalDateTime agora) {
    exigirAberto(dia);
    exigir(para.isAfter(agora), Frase.ERRO_HORA_PASSOU);
    if (!plano.repete()) levarPara(diaDe(para));
    guardar(noDia(dia).adiado(cheio(para)));
    return registro(TipoDeRegistro.ADIAMENTO, dia, agora);
  }

  public boolean passandoDaHora(LocalDate dia, LocalDateTime agora) {
    return tipo().temHoraDeParar()
        && terminaEm(dia).isPresent()
        && !momento(dia).orElseThrow().isAfter(agora);
  }

  /** O começo anda junto, para a duração continuar a mesma. */
  public Registro darMaisTempo(LocalDate dia, LocalDateTime ate, LocalDateTime agora) {
    exigirAberto(dia);
    exigir(ate.isAfter(agora), Frase.ERRO_HORA_PASSOU);
    guardar(noDia(dia).adiado(cheio(ate).minusMinutes(plano.detalhes().minutos())));
    return registro(TipoDeRegistro.ADIAMENTO, dia, agora);
  }

  /** À 1:30, o que é da madrugada continua sendo do dia que está terminando. */
  private LocalDate diaDe(LocalDateTime quando) {
    boolean madrugada = plano.quando().madrugada() && quando.getHour() < 12;
    return quando.toLocalDate().minusDays(madrugada ? 1 : 0);
  }

  public void mudarDeDia(LocalDate novo) {
    exigir(!plano.repete(), Frase.ERRO_REPETIDO_NAO_MUDA);
    voltarAoDia(novo);
    exigirAberto(novo);
    levarPara(novo);
    guardar(noDia(novo).marcado(null));
  }

  private void levarPara(LocalDate novo) {
    if (!plano.quando().dia().equals(Optional.of(novo)))
      plano = plano.quando(plano.quando().noOutroDia(novo));
  }

  /** O marco esperado terminou: a hora deixa de ser previsão. */
  public boolean liberarApos(Id marco, LocalDate dia, LocalDateTime agora, Rotinas rotinas) {
    if (!plano.quando().espera(marco) || !pendente(dia, rotinas)) return false;
    guardar(noDia(dia).marcado(cheio(agora.plusMinutes(MINUTOS_DEPOIS_DO_MARCO))));
    return true;
  }

  public void alternarEtapa(LocalDate dia, int indice) {
    exigirAberto(dia);
    guardar(noDia(dia).com(noDia(dia).etapas().alternar(indice)));
  }

  public void comecarPor(LocalDate dia, String passo) {
    exigirAberto(dia);
    guardar(noDia(dia).com(noDia(dia).etapas().incluirAgora(passo)).comPista(""));
  }

  public void guardarPista(LocalDate dia, String texto) {
    guardar(noDia(dia).comPista(texto));
  }

  /** Pode haver uma por dia: quem coordena é o caso de uso. */
  public void porEmPrimeiro(LocalDate dia, boolean sim) {
    if (sim) primeiraEm = dia;
    else if (primeiraEm(dia)) primeiraEm = null;
  }

  public boolean primeiraEm(LocalDate dia) {
    return dia.equals(primeiraEm);
  }

  public Optional<LocalDate> primeiraEm() {
    return Optional.ofNullable(primeiraEm);
  }

  public void escolherMetodo(MetodoDeFoco metodo) {
    plano = plano.com(plano.detalhes().focando(metodo));
  }

  /** Quantos dias tiveram um "feito", para um hábito mostrar o que já aconteceu. */
  public long feitosEntre(LocalDate de, LocalDate ate) {
    return andamentos.values().stream()
        .filter(andamento -> andamento.estado() == Andamento.Estado.FEITO)
        .filter(andamento -> !andamento.dia().isBefore(de) && !andamento.dia().isAfter(ate))
        .count();
  }

  public void ajustarEstimativa(int minutos) {
    plano = plano.com(plano.detalhes().durando(minutos));
  }

  /** Dias respondidos mantêm o roteiro que tinham; os abertos seguem o novo. */
  public void revisar(PlanoDeItem revisto) {
    var era = plano;
    var novo = revisto.comecandoComo(era);
    novo.validar();
    plano = novo;
    if (!novo.repete()) ultimoDia = null;
    if (era.repete() != novo.repete()) {
      andamentos.values().removeIf(andamento -> andamento.estado() == Andamento.Estado.ABERTO);
      return;
    }
    boolean mudouAHora =
        !era.quando().hora().equals(novo.quando().hora())
            || era.quando().madrugada() != novo.quando().madrugada();
    for (var andamento : List.copyOf(andamentos.values()))
      if (andamento.estado() == Andamento.Estado.ABERTO) {
        var com = andamento.com(andamento.etapas().trocarPor(novo.etapas()));
        guardar(mudouAHora ? com.marcado(null) : com);
      }
  }

  /** A hora combinada por último, ou a planejada. */
  public Optional<LocalDateTime> momento(LocalDate dia) {
    var marcado = noDia(dia).marcadoPara();
    return marcado.isPresent() ? marcado : plano.quando().momento(dia);
  }

  /** Combinar outra hora em cima da hora dispensa o aviso antes. */
  boolean naHoraPlanejada(LocalDate dia) {
    return momento(dia).map(LocalDateTime::toLocalTime).equals(plano.quando().hora());
  }

  public Optional<LocalDateTime> terminaEm(LocalDate dia) {
    int minutos = plano.detalhes().minutos();
    return minutos == 0 ? Optional.empty() : momento(dia).map(m -> m.plusMinutes(minutos));
  }

  public Optional<LocalDateTime> saiEm(LocalDate dia) {
    int trajeto = plano.detalhes().trajeto();
    return trajeto == 0 ? Optional.empty() : momento(dia).map(m -> m.minusMinutes(trajeto));
  }

  /** A hora para a qual contam os avisos antes: a de parar, a de sair ou a de começar. */
  public Optional<LocalDateTime> avisosContamAte(LocalDate dia) {
    var fim = tipo().temHoraDeParar() ? terminaEm(dia) : Optional.<LocalDateTime>empty();
    return fim.or(() -> saiEm(dia)).or(() -> momento(dia));
  }

  public Optional<LocalDateTime> preparaEm(LocalDate dia) {
    int antes = plano.detalhes().trajeto() + plano.detalhes().preparo();
    return antes == 0 ? Optional.empty() : momento(dia).map(m -> m.minusMinutes(antes));
  }

  public List<Chamada> chamadas(LocalDate dia, Ritmo ritmo) {
    return aberto(dia) ? new Chamadas(this, dia, ritmo).todas() : List.of();
  }

  /** Um fato sobre este item, com o dia a que ele pertence. */
  public Registro registro(TipoDeRegistro tipo, LocalDate dia, LocalDateTime agora) {
    return Registro.de(tipo, titulo(), agora).sobre(id).doDia(dia).sobreUm(tipo().name());
  }

  private static LocalDateTime cheio(LocalDateTime instante) {
    return instante.withSecond(0).withNano(0);
  }

  private LocalDate chave(LocalDate dia) {
    return plano.repete() ? dia : UNICO;
  }

  private Andamento noDia(LocalDate dia) {
    var andamento = andamentos.get(chave(dia));
    return andamento == null
        ? Andamento.aberto(chave(dia), Etapas.de(plano.etapas()))
        : andamento;
  }

  private void guardar(Andamento andamento) {
    andamentos.put(andamento.dia(), andamento);
  }

  private void exigirAberto(LocalDate dia) {
    exigir(aberto(dia), Frase.ERRO_JA_RESPONDIDO);
  }

  public boolean feito(LocalDate dia) {
    return noDia(dia).estado() == Andamento.Estado.FEITO;
  }

  public Optional<LocalDateTime> respondidoEm(LocalDate dia) {
    return noDia(dia).respondidoEm();
  }

  public Etapas etapas(LocalDate dia) {
    return noDia(dia).etapas();
  }

  public String pista(LocalDate dia) {
    return noDia(dia).pista();
  }

  public int adiamentos(LocalDate dia) {
    return noDia(dia).adiamentos();
  }

  /** O que fazer ao voltar: a pista deixada ou, sem ela, a primeira etapa aberta. */
  public Optional<String> proximoPasso(LocalDate dia) {
    return pista(dia).isEmpty() ? etapas(dia).proxima() : Optional.of(pista(dia));
  }

  public Id id() {
    return id;
  }

  public TipoDeItem tipo() {
    return plano.tipo();
  }

  public String titulo() {
    return plano.titulo().texto();
  }

  public String descricao() {
    return plano.detalhes().descricao();
  }

  public PlanoDeItem plano() {
    return plano;
  }

  public List<Andamento> andamentos() {
    return new ArrayList<>(andamentos.values());
  }
}
