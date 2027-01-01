package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.GuardarCopiaPort;
import com.fksoftwares.focaai.application.port.in.ProgramarAvisosPort;
import com.fksoftwares.focaai.application.port.out.ArquivoPort;
import com.fksoftwares.focaai.application.port.out.PreferenciasPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;

public final class GuardarCopiaUseCase implements GuardarCopiaPort {
  private static final int TAMANHO_DA_SENHA = 10;
  private final ArquivoPort arquivo;
  private final ProgramarAvisosPort avisos;
  private final PreferenciasPort preferencias;
  private final RelogioPort relogio;

  public GuardarCopiaUseCase(
      ArquivoPort arquivo,
      ProgramarAvisosPort avisos,
      PreferenciasPort preferencias,
      RelogioPort relogio) {
    this.arquivo = arquivo;
    this.avisos = avisos;
    this.preferencias = preferencias;
    this.relogio = relogio;
  }

  @Override
  public void criar(String destino, char[] senha) {
    exigirSenha(senha);
    arquivo.criarCopia(destino, senha);
    preferencias.salvar(
        preferencias.ler().comBackupEm(relogio.agora().toLocalDate()));
  }

  @Override
  public void restaurar(String origem, char[] senha) {
    exigirSenha(senha);
    arquivo.restaurarCopia(origem, senha);
    avisos.programar();
  }

  private void exigirSenha(char[] senha) {
    RegraVioladaException.exigir(
        senha.length >= TAMANHO_DA_SENHA, Frase.ERRO_SENHA_CURTA);
  }
}
