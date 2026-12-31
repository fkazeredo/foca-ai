package com.fksoftwares.focaai.domain.foco;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Titulo;
import com.fksoftwares.focaai.domain.tarefa.PlanoDeTarefa;
import com.fksoftwares.focaai.domain.tarefa.Tarefa;
import java.time.LocalDateTime;

/** Ideia que apareceu no meio de outra coisa e foi guardada para depois. */
public final class Distracao {
  private final Id id;
  private final Titulo texto;
  private final LocalDateTime anotadaEm;
  private boolean resolvida;

  public Distracao(Id id, Titulo texto, LocalDateTime anotadaEm, boolean resolvida) {
    this.id = id;
    this.texto = texto;
    this.anotadaEm = anotadaEm;
    this.resolvida = resolvida;
  }

  public static Distracao anotar(Titulo texto, LocalDateTime agora) {
    return new Distracao(Id.novo(), texto, agora, false);
  }

  public Registro registro() {
    return Registro.de(TipoDeRegistro.DISTRACAO, texto.texto(), anotadaEm).sobre(id);
  }

  public Tarefa virarTarefa() {
    descartar();
    return Tarefa.nova(PlanoDeTarefa.somente(texto));
  }

  public void descartar() {
    exigir(!resolvida, "Essa anotação já foi resolvida");
    resolvida = true;
  }

  public Id id() {
    return id;
  }

  public Titulo texto() {
    return texto;
  }

  public LocalDateTime anotadaEm() {
    return anotadaEm;
  }

  public boolean resolvida() {
    return resolvida;
  }
}
