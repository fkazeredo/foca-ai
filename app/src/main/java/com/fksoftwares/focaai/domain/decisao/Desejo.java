package com.fksoftwares.focaai.domain.decisao;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDateTime;

/** Compra que vai esperar um tempo antes de ser decidida. */
public final class Desejo {
  public enum Estado {
    ESPERANDO,
    COMPRADO,
    DESCARTADO
  }

  private final Id id;
  private final Titulo nome;
  private final Dinheiro preco;
  private LocalDateTime reverEm;
  private Estado estado;

  public Desejo(Id id, Titulo nome, Dinheiro preco, LocalDateTime reverEm, Estado estado) {
    exigir(!preco.negativo(), "Use um preço positivo");
    this.id = id;
    this.nome = nome;
    this.preco = preco;
    this.reverEm = reverEm;
    this.estado = estado;
  }

  public static Desejo guardar(Titulo nome, Dinheiro preco, int horas, LocalDateTime agora) {
    return new Desejo(Id.novo(), nome, preco, agora.plusHours(horas), Estado.ESPERANDO);
  }

  public Registro adiar(int horas, LocalDateTime agora) {
    exigirEsperando();
    reverEm = agora.plusHours(horas);
    return registro(TipoDeRegistro.COMPRA_ADIADA, agora);
  }

  /** Deixar de comprar não é tratado como dinheiro economizado. */
  public Registro desistir(LocalDateTime agora) {
    exigirEsperando();
    estado = Estado.DESCARTADO;
    return registro(TipoDeRegistro.COMPRA_DESCARTADA, agora);
  }

  public Registro comprar(LocalDateTime agora) {
    exigirEsperando();
    estado = Estado.COMPRADO;
    return registro(TipoDeRegistro.COMPRA_FEITA, agora).custando(preco);
  }

  private Registro registro(TipoDeRegistro tipo, LocalDateTime agora) {
    return Registro.de(tipo, nome.texto(), agora).sobre(id);
  }

  private void exigirEsperando() {
    exigir(esperando(), "Essa compra já foi decidida");
  }

  public boolean esperando() {
    return estado == Estado.ESPERANDO;
  }

  public boolean prontoParaRever(LocalDateTime agora) {
    return esperando() && !reverEm.isAfter(agora);
  }

  public Id id() {
    return id;
  }

  public Titulo nome() {
    return nome;
  }

  public Dinheiro preco() {
    return preco;
  }

  public LocalDateTime reverEm() {
    return reverEm;
  }

  public Estado estado() {
    return estado;
  }
}
