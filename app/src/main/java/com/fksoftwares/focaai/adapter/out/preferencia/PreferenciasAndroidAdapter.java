package com.fksoftwares.focaai.adapter.out.preferencia;

import android.content.Context;
import android.content.SharedPreferences;
import com.fksoftwares.focaai.application.port.out.PreferenciasPort;
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco;
import com.fksoftwares.focaai.domain.preferencia.Preferencias;

public final class PreferenciasAndroidAdapter implements PreferenciasPort {
  private final SharedPreferences dados;

  public PreferenciasAndroidAdapter(Context contexto) {
    dados = contexto.getSharedPreferences("preferencias", Context.MODE_PRIVATE);
  }

  @Override
  public Preferencias ler() {
    var padrao = Preferencias.iniciais();
    return new Preferencias(
        Preferencias.Tema.valueOf(dados.getString("tema", padrao.tema().name())),
        dados.getBoolean("coresDoAparelho", padrao.coresDoAparelho()),
        dados.getBoolean("essencial", padrao.essencial()),
        dados.getBoolean("titulosNosAvisos", padrao.titulosNosAvisos()),
        dados.getBoolean("dicas", padrao.dicas()),
        dados.getBoolean("telaProtegida", padrao.telaProtegida()),
        dados.getBoolean("tourVisto", padrao.tourVisto()),
        MetodoDeFoco.de(dados.getString("metodo", padrao.metodo().codigo())),
        dados.getString("som", padrao.som()));
  }

  @Override
  public void salvar(Preferencias preferencias) {
    dados
        .edit()
        .putString("tema", preferencias.tema().name())
        .putBoolean("coresDoAparelho", preferencias.coresDoAparelho())
        .putBoolean("essencial", preferencias.essencial())
        .putBoolean("titulosNosAvisos", preferencias.titulosNosAvisos())
        .putBoolean("dicas", preferencias.dicas())
        .putBoolean("telaProtegida", preferencias.telaProtegida())
        .putBoolean("tourVisto", preferencias.tourVisto())
        .putString("metodo", preferencias.metodo().codigo())
        .putString("som", preferencias.som())
        .apply();
  }
}
