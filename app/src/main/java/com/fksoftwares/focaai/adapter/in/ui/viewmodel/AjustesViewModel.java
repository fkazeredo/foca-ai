package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.preferencia.Preferencias;
import com.fksoftwares.focaai.domain.shared.ModoDeAviso;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDateTime;
import java.util.function.UnaryOperator;

public final class AjustesViewModel {
  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<Preferencias> preferencias = new MutableLiveData<>();

  AjustesViewModel(Ambiente ambiente, CasosDeUso casos) {
    this.ambiente = ambiente;
    this.casos = casos;
    preferencias.postValue(casos.preferencias.ler());
  }

  public LiveData<Preferencias> preferencias() {
    return preferencias;
  }

  /** Leitura imediata, para o primeiro quadro já sair no tema certo. */
  public Preferencias atuais() {
    return casos.preferencias.ler();
  }

  public void mudar(UnaryOperator<Preferencias> mudanca) {
    var visiveis = preferencias.getValue();
    preferencias.setValue(mudanca.apply(visiveis == null ? atuais() : visiveis));
    ambiente.fazer(
        () -> casos.preferencias.salvar(mudanca.apply(casos.preferencias.ler())), () -> {});
  }

  public void criarCopia(String destino, String senha) {
    ambiente.fazer(
        () -> casos.copia.criar(destino, senha.toCharArray()),
        () -> ambiente.avisar("Cópia salva"));
  }

  public void restaurarCopia(String origem, String senha) {
    ambiente.fazer(
        () -> casos.copia.restaurar(origem, senha.toCharArray()),
        () -> ambiente.avisar("Dados restaurados"));
  }

  /** Um lembrete de verdade no próximo minuto, com todos os jeitos de chamar. */
  public void testarAviso() {
    var hora = LocalDateTime.now().plusMinutes(1);
    ambiente.fazer(
        () ->
            casos.itens.salvar(
                null,
                PlanoDeItem.de(TipoDeItem.LEMBRETE, new Titulo("Teste de aviso"))
                    .quando(
                        Quando.em(
                            hora.toLocalDate(), hora.toLocalTime().withSecond(0).withNano(0)))
                    .avisando(ModoDeAviso.OS_DOIS, true)),
        () -> ambiente.avisar("Bloqueie a tela. O aviso toca no próximo minuto."));
  }
}
