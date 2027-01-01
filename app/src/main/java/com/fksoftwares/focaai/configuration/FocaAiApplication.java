package com.fksoftwares.focaai.configuration;

import android.app.Application;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import com.fksoftwares.focaai.adapter.out.arquivo.ArquivoAndroidAdapter;
import com.fksoftwares.focaai.adapter.out.aviso.AgendadorAndroidAdapter;
import com.fksoftwares.focaai.adapter.out.aviso.NotificadorAndroidAdapter;
import com.fksoftwares.focaai.adapter.out.persistencia.*;
import com.fksoftwares.focaai.adapter.out.persistencia.RemedioEmFaltaRoomAdapter;
import com.fksoftwares.focaai.adapter.out.persistencia.SobreposicaoRoomAdapter;
import com.fksoftwares.focaai.adapter.out.preferencia.PreferenciasAndroidAdapter;
import com.fksoftwares.focaai.adapter.out.relogio.RelogioAndroidAdapter;
import com.fksoftwares.focaai.adapter.out.texto.TextosAndroidAdapter;
import com.fksoftwares.focaai.adapter.shared.Textos;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/** Raiz de composição: liga cada porta de saída ao seu adaptador Android. */
public final class FocaAiApplication extends Application {
  private final Executor segundoPlano = Executors.newSingleThreadExecutor();
  private final Handler principal = new Handler(Looper.getMainLooper());
  private CasosDeUso casos;

  public static FocaAiApplication de(Context contexto) {
    return (FocaAiApplication) contexto.getApplicationContext();
  }

  @Override
  public void onCreate() {
    super.onCreate();
    casos = new CasosDeUso(portas());
  }

  private Portas portas() {
    var banco = Banco.abrir(this);
    var portas = new Portas();
    portas.itens = new ItemRoomAdapter(banco);
    portas.rotinas = new RotinaRoomAdapter(banco);
    portas.feriados = new FeriadoRoomAdapter(banco);
    portas.faltas = new RemedioEmFaltaRoomAdapter(banco);
    portas.sobreposicoes = new SobreposicaoRoomAdapter(banco);
    portas.sessoes = new SessaoDeFocoRoomAdapter(banco);
    portas.distracoes = new DistracaoRoomAdapter(banco);
    portas.saidas = new SaidaRoomAdapter(banco);
    portas.decisoes = new DecisaoRoomAdapter(banco);
    portas.regras = new RegraRoomAdapter(banco);
    portas.historico = new HistoricoRoomAdapter(banco);
    portas.planejados = new PlanejadoRoomAdapter(banco);
    portas.diario = new DiarioRoomAdapter(banco);
    portas.transacao = new TransacaoRoomAdapter(banco);
    portas.preferencias = new PreferenciasAndroidAdapter(this);
    portas.relogio = new RelogioAndroidAdapter();
    portas.agendador = new AgendadorAndroidAdapter(this);
    portas.notificador =
        new NotificadorAndroidAdapter(this, () -> portas.preferencias.ler().som());
    var idioma = idioma(this);
    portas.textos = idioma.textos;
    portas.vocabulario = idioma.vocabulario;
    portas.arquivo = new ArquivoAndroidAdapter(getContentResolver(), new RetratoDoBanco(banco));
    return portas;
  }

  /** O idioma dos recursos, também para a demonstração e os testes. */
  public static Idioma idioma(Context contexto) {
    return new Idioma(new TextosAndroidAdapter(contexto), Textos.vocabulario(contexto));
  }

  public CasosDeUso casos() {
    return casos;
  }

  /** Uma fila só: duas ações nunca gravam ao mesmo tempo. */
  public Executor segundoPlano() {
    return segundoPlano;
  }

  public Executor telaPrincipal() {
    return principal::post;
  }

  public void executar(Runnable trabalho, Runnable aoTerminar) {
    segundoPlano.execute(
        () -> {
          try {
            trabalho.run();
          } finally {
            aoTerminar.run();
          }
        });
  }
}
