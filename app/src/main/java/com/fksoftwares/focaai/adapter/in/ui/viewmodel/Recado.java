package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import android.content.Context;
import com.fksoftwares.focaai.adapter.shared.Textos;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.util.function.Function;

/** Mensagem curta de rodapé, com desfazer quando faz sentido. */
public final class Recado {
  private final Function<Context, String> leitura;
  private final Runnable desfazer;

  private Recado(Function<Context, String> leitura, Runnable desfazer) {
    this.leitura = leitura;
    this.desfazer = desfazer;
  }

  static Recado de(Runnable desfazer, int recurso, Object... argumentos) {
    return new Recado(contexto -> contexto.getString(recurso, argumentos), desfazer);
  }

  static Recado recusa(Texto motivo) {
    return new Recado(contexto -> Textos.ler(contexto, motivo), null);
  }

  /** O texto só é escolhido na hora de mostrar, já no idioma da tela. */
  public String ler(Context contexto) {
    return leitura.apply(contexto);
  }

  public Runnable desfazer() {
    return desfazer;
  }
}
