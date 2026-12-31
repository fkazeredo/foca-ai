package com.fksoftwares.focaai.adapter.out.texto;

import android.content.Context;
import com.fksoftwares.focaai.adapter.shared.Textos;
import com.fksoftwares.focaai.application.port.out.TextosPort;
import com.fksoftwares.focaai.domain.shared.Texto;

public final class TextosAndroidAdapter implements TextosPort {
  private final Context contexto;

  public TextosAndroidAdapter(Context contexto) {
    this.contexto = contexto;
  }

  @Override
  public String ler(Texto texto) {
    return Textos.ler(contexto, texto);
  }
}
