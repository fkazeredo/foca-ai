package com.fksoftwares.focaai.configuration;

import com.fksoftwares.focaai.application.port.out.TextosPort;
import com.fksoftwares.focaai.domain.item.Vocabulario;

/** Como o aplicativo fala com a pessoa e como entende o que ela escreve. */
public final class Idioma {
  final TextosPort textos;
  final Vocabulario vocabulario;

  public Idioma(TextosPort textos, Vocabulario vocabulario) {
    this.textos = textos;
    this.vocabulario = vocabulario;
  }
}
