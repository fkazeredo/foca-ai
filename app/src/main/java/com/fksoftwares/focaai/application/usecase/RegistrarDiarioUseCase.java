package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.in.RegistrarDiarioPort;
import com.fksoftwares.focaai.application.port.out.ArquivoPort;
import com.fksoftwares.focaai.application.port.out.DiarioRepositoryPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.application.port.out.TextosPort;
import com.fksoftwares.focaai.domain.diario.Observacao;
import com.fksoftwares.focaai.domain.diario.RegistroDoDia;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class RegistrarDiarioUseCase implements RegistrarDiarioPort {
  private final DiarioRepositoryPort diario;
  private final ArquivoPort arquivo;
  private final RelogioPort relogio;
  private final TextosPort textos;

  public RegistrarDiarioUseCase(
      DiarioRepositoryPort diario, ArquivoPort arquivo, RelogioPort relogio, TextosPort textos) {
    this.diario = diario;
    this.arquivo = arquivo;
    this.relogio = relogio;
    this.textos = textos;
  }

  @Override
  public List<RegistroDoDia> dias() {
    return diario.dias();
  }

  @Override
  public void salvar(RegistroDoDia registro) {
    diario.salvar(registro);
  }

  @Override
  public List<Observacao> observacoes() {
    return diario.observacoes();
  }

  @Override
  public void observar(String texto) {
    diario.salvar(Observacao.nova(relogio.agora().toLocalDate(), texto));
  }

  @Override
  public void excluirObservacao(Id id) {
    diario.excluirObservacao(id);
  }

  @Override
  public void exportar(Set<Id> escolhidas, String destino) {
    RegraVioladaException.exigir(!escolhidas.isEmpty(), Frase.ERRO_SEM_OBSERVACAO);
    var texto =
        diario.observacoes().stream()
            .filter(observacao -> escolhidas.contains(observacao.id()))
            .map(observacao -> textos.ler(Texto.de(Frase.DATA, observacao.dia())) + "\n" + observacao.texto())
            .collect(Collectors.joining("\n\n"));
    arquivo.gravarPdf(destino, texto);
  }
}
