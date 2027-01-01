package com.fksoftwares.focaai.adapter.in.ui.viewmodel;

import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.application.port.in.FecharDiasPort;
import com.fksoftwares.focaai.application.port.in.Guardados;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Reúne os ViewModels de uma execução do app: a real ou a demonstração. */
public final class Ambiente extends ViewModel {
  private final Executor segundoPlano;
  private final Executor telaPrincipal;
  private final FecharDiasPort dias;
  private final Set<String> enviados = ConcurrentHashMap.newKeySet();
  private final MutableLiveData<Recado> recado = new MutableLiveData<>();

  public final HojeViewModel hoje;
  public final AgendaViewModel agenda;
  public final DiaViewModel dia;
  public final RelatorioViewModel relatorio;
  public final SobreposicaoViewModel sobreposicoes;
  public final GuardadosViewModel guardados;
  public final RotinasViewModel rotinas;
  public final ItemViewModel item;
  public final FocoViewModel foco;
  public final CalmaViewModel calma;
  public final RuaViewModel rua;
  public final FreioViewModel freio;
  public final RegrasViewModel regras;
  public final ApoioViewModel apoio;
  public final HistoricoViewModel historico;
  public final AjustesViewModel ajustes;
  public final SilencioViewModel silencio;

  public Ambiente(CasosDeUso casos, Executor segundoPlano, Executor telaPrincipal) {
    this.segundoPlano = segundoPlano;
    this.telaPrincipal = telaPrincipal;
    dias = casos.dias;
    hoje = new HojeViewModel(this, casos);
    agenda = new AgendaViewModel(this, casos);
    dia = new DiaViewModel(this, casos);
    relatorio = new RelatorioViewModel(this, casos);
    sobreposicoes = new SobreposicaoViewModel(this, casos);
    guardados = new GuardadosViewModel(this, casos);
    rotinas = new RotinasViewModel(this, casos);
    item = new ItemViewModel(this, casos);
    foco = new FocoViewModel(this, casos);
    calma = new CalmaViewModel(this, casos);
    rua = new RuaViewModel(this, casos);
    freio = new FreioViewModel(this, casos);
    regras = new RegrasViewModel(this, casos);
    apoio = new ApoioViewModel(this, casos);
    historico = new HistoricoViewModel(this, casos);
    ajustes = new AjustesViewModel(this, casos);
    silencio = new SilencioViewModel(this, casos);
  }

  public LiveData<Recado> recado() {
    return recado;
  }

  public void recadoVisto() {
    recado.setValue(null);
  }

  void avisar(@StringRes int texto) {
    recado.postValue(Recado.de(null, texto));
  }

  void avisar(Runnable desfazer, @StringRes int texto, Object... argumentos) {
    recado.postValue(Recado.de(desfazer, texto, argumentos));
  }

  /** Diz onde o que foi anotado ficou, com o caminho para lá. */
  void avisarOndeFicou(Guardados.Parte parte) {
    recado.postValue(Recado.com("guardados/" + parte, guardadoEm(parte)));
  }

  @StringRes
  private static int guardadoEm(Guardados.Parte parte) {
    switch (parte) {
      case LISTAS:
        return R.string.guardado_em_listas;
      case IDEIAS:
        return R.string.guardado_em_ideias;
      case DESEJOS:
        return R.string.guardado_em_desejos;
      default:
        return R.string.guardado_em_sem_data;
    }
  }

  void recusar(RegraVioladaException recusa) {
    recado.postValue(Recado.recusa(recusa.motivo()));
  }

  /**
   * Guarda o plano dos dias que terminaram, grava fora da tela e atualiza Hoje. Em caso de recusa,
   * explica e não chama o passo seguinte.
   */
  void fazer(Runnable acao, Runnable aoConseguir) {
    segundoPlano.execute(
        () -> {
          try {
            dias.fechar();
            acao.run();
          } catch (RegraVioladaException recusa) {
            recusar(recusa);
            return;
          } catch (RuntimeException falha) {
            avisar(R.string.nao_consegui_salvar_tente_de_novo);
            return;
          }
          telaPrincipal.execute(aoConseguir);
          hoje.carregar();
          agenda.recarregar();
          guardados.recarregar();
          rotinas.recarregar();
        });
  }

  /** @param acao devolve como desfazer, e é isso que o recado oferece */
  void excluir(Supplier<Runnable> acao, Runnable depois) {
    var desfazer = new AtomicReference<Runnable>();
    fazer(
        () -> desfazer.set(acao.get()),
        () -> {
          avisar(() -> fazer(desfazer.get(), () -> {}), R.string.excluido);
          depois.run();
        });
  }

  /**
   * Grava uma vez só, mesmo com dois toques seguidos. Se for recusado, dá para tentar de novo.
   *
   * @param envio identifica a visita à tela que está gravando
   */
  void umaVez(String envio, Runnable acao, Runnable aoConseguir) {
    if (!enviados.add(envio)) return;
    fazer(
        () -> {
          try {
            acao.run();
          } catch (RuntimeException falha) {
            enviados.remove(envio);
            throw falha;
          }
        },
        aoConseguir);
  }

  void naTela(Runnable acao) {
    telaPrincipal.execute(acao);
  }

  <T> void ler(Supplier<T> consulta, Consumer<T> destino) {
    segundoPlano.execute(() -> destino.accept(consulta.get()));
  }
}
