package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.item.Antecedencia;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.preferencia.Preferencias;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDateTime;
import java.util.function.UnaryOperator;

public final class AjustesViewModel {
  /** Em que ponto está a volta de um backup. */
  public enum Restauracao {
    EM_ANDAMENTO,
    PRONTA,
    RECUSADA,
  }

  private final Ambiente ambiente;
  private final CasosDeUso casos;
  private final MutableLiveData<Preferencias> preferencias = new MutableLiveData<>();
  private final MutableLiveData<String> copiaConferida = new MutableLiveData<>();
  private final MutableLiveData<Restauracao> restauracao = new MutableLiveData<>();
  private String senhaDaCopia = "";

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
    try {
      preferencias.setValue(mudanca.apply(visiveis == null ? atuais() : visiveis));
    } catch (RegraVioladaException recusa) {
      ambiente.recusar(recusa);
      return;
    }
    ambiente.fazer(
        () -> casos.preferencias.salvar(mudanca.apply(casos.preferencias.ler())), () -> {});
  }

  /** Onde ficou o backup que acabou de ser conferido. Nulo quando não há um. */
  public LiveData<String> copiaConferida() {
    return copiaConferida;
  }

  /** Guarda a senha enquanto o Android pergunta onde salvar: a tela pode ser refeita no meio. */
  public void prepararCopia(String senha) {
    senhaDaCopia = senha;
    copiaConferida.setValue(null);
  }

  /** @param destino nulo quando a pessoa saiu sem escolher onde salvar */
  public void criarCopia(String destino) {
    var senha = senhaDaCopia;
    senhaDaCopia = "";
    if (destino == null) {
      ambiente.avisar(R.string.nenhum_backup_foi_criado);
      return;
    }
    ambiente.fazer(
        () -> casos.copia.criar(destino, senha.toCharArray()),
        () -> {
          preferencias.setValue(atuais());
          copiaConferida.setValue(destino);
        });
  }

  public void restaurarCopia(String origem, String senha) {
    restauracao.setValue(Restauracao.EM_ANDAMENTO);
    ambiente.fazer(
        () -> {
          try {
            casos.copia.restaurar(origem, senha.toCharArray());
          } catch (RuntimeException falha) {
            restauracao.postValue(Restauracao.RECUSADA);
            throw falha;
          }
        },
        () -> {
          preferencias.setValue(atuais());
          restauracao.setValue(Restauracao.PRONTA);
        });
  }

  /** Nulo enquanto nenhum backup foi aberto para restaurar. */
  public LiveData<Restauracao> restauracao() {
    return restauracao;
  }

  /** Outro arquivo foi escolhido: o resultado do anterior sai da tela. */
  public void esquecerRestauracao() {
    restauracao.setValue(null);
  }

  /** Um lembrete de verdade no próximo minuto, com todos os jeitos de chamar. */
  public void testarAviso(String titulo) {
    var hora = LocalDateTime.now().plusMinutes(1);
    ambiente.fazer(
        () ->
            casos.itens.salvar(
                null,
                PlanoDeItem.de(TipoDeItem.LEMBRETE, new Titulo(titulo))
                    .quando(
                        Quando.em(
                            hora.toLocalDate(), hora.toLocalTime().withSecond(0).withNano(0)))
                    .avisando(Antecedencia.nenhuma())),
        () -> ambiente.avisar(R.string.bloqueie_a_tela_o_aviso_toca));
  }
}
