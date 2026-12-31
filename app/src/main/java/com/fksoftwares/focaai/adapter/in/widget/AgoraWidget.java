package com.fksoftwares.focaai.adapter.in.widget;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.widget.RemoteViews;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.adapter.shared.AvisoIntent;
import com.fksoftwares.focaai.configuration.CasosDeUso;
import com.fksoftwares.focaai.configuration.FocaAiApplication;

/** Mostra o que fazer agora e abre as três ações mais usadas. */
public final class AgoraWidget extends AppWidgetProvider {
  @Override
  public void onUpdate(Context contexto, AppWidgetManager gerente, int[] ids) {
    var app = FocaAiApplication.de(contexto);
    var pendente = goAsync();
    app.executar(
        () -> gerente.updateAppWidget(ids, desenhar(contexto, titulo(contexto, app.casos()))),
        pendente::finish);
  }

  private String titulo(Context contexto, CasosDeUso casos) {
    if (!casos.preferencias.ler().titulosNosAvisos())
      return contexto.getString(R.string.abrir_o_foca_ai);
    var hoje = casos.hoje.consultar();
    if (hoje.sessao().isPresent()) return hoje.sessao().get().titulo();
    return hoje.proximaAcao()
        .map(acao -> acao.item().titulo())
        .orElseGet(() -> contexto.getString(R.string.qual_seu_proximo_objetivo));
  }

  private RemoteViews desenhar(Context contexto, String titulo) {
    var tela = new RemoteViews(contexto.getPackageName(), R.layout.widget_agora);
    tela.setTextViewText(R.id.widget_titulo, titulo);
    tela.setOnClickPendingIntent(
        R.id.widget_agora, AvisoIntent.telaPrincipal(contexto, "hoje"));
    tela.setOnClickPendingIntent(R.id.widget_criar, AvisoIntent.telaPrincipal(contexto, "anotar"));
    tela.setOnClickPendingIntent(
        R.id.widget_minuto, AvisoIntent.telaPrincipal(contexto, "minuto"));
    return tela;
  }
}
