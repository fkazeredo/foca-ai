package com.fksoftwares.focaai.adapter.in.atalho;

import android.annotation.SuppressLint;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import com.fksoftwares.focaai.adapter.shared.AvisoIntent;

/** Um bloco no painel rápido do Android: Decidir com calma por cima de qualquer app. */
public final class AntesDeAgirTile extends TileService {
  private static final String DESTINO = "calma";

  @Override
  public void onStartListening() {
    var bloco = getQsTile();
    if (bloco == null) return;
    bloco.setState(Tile.STATE_INACTIVE);
    bloco.updateTile();
  }

  /** O Android 14 trocou o jeito de abrir uma tela a partir do painel. */
  @SuppressLint("StartActivityAndCollapseDeprecated")
  @SuppressWarnings("deprecation")
  @Override
  public void onClick() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
      startActivityAndCollapse(AvisoIntent.telaPrincipal(this, DESTINO));
    else startActivityAndCollapse(AvisoIntent.abrir(this, DESTINO));
  }
}
