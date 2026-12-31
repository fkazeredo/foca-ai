package com.fksoftwares.focaai.domain.foco;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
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

  public Item virarTarefa(LocalDate hoje) {
    descartar();
    return Item.novo(
        PlanoDeItem.de(TipoDeItem.TAREFA, texto).quando(Quando.noDia(hoje)));
  }

  public void descartar() {
    exigir(!resolvida, Frase.ERRO_ANOTACAO_RESOLVIDA);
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
