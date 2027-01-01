package com.fksoftwares.focaai.adapter.out.preferencia;

import android.content.Context;
import android.content.SharedPreferences;
import com.fksoftwares.focaai.application.port.out.PreferenciasPort;
import com.fksoftwares.focaai.domain.estoque.AvisoDeEstoque;
import com.fksoftwares.focaai.domain.item.Antecedencia;
import com.fksoftwares.focaai.domain.preferencia.Preferencias;
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco;
import com.fksoftwares.focaai.domain.shared.Ritmo;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class PreferenciasAndroidAdapter implements PreferenciasPort {
  private final SharedPreferences dados;

  public PreferenciasAndroidAdapter(Context contexto) {
    dados = contexto.getSharedPreferences("preferencias", Context.MODE_PRIVATE);
  }

  @Override
  public Preferencias ler() {
    var padrao = Preferencias.iniciais();
    var lidas =
        padrao
            .comTema(
                Preferencias.Tema.valueOf(dados.getString("tema", padrao.tema().name())))
            .comCoresDoAparelho(dados.getBoolean("coresDoAparelho", padrao.coresDoAparelho()))
            .comPoucaEnergiaEm(data("poucaEnergiaEm"))
            .comTitulosNosAvisos(
                dados.getBoolean("titulosNosAvisos", padrao.titulosNosAvisos()))
            .comTelaProtegida(dados.getBoolean("telaProtegida", padrao.telaProtegida()))
            .comMetodo(MetodoDeFoco.de(dados.getString("metodo", padrao.metodo().codigo())))
            .comSom(dados.getString("som", padrao.som()))
            .comAntecedencia(
                Antecedencia.de(
                    dados.getInt("notificacaoAntes", padrao.antecedencia().notificacao()),
                    dados.getInt("alarmeAntes", padrao.antecedencia().alarme())))
            .comRitmo(
                new Ritmo(
                    hora("manha", padrao.ritmo().manha()),
                    hora("noite", padrao.ritmo().noite()),
                    dados.getInt("intervalo", padrao.ritmo().intervalo()),
                    dados.getInt("vezes", padrao.ritmo().vezes())))
            .comAvisoDeEstoque(
                new AvisoDeEstoque(
                    dados.getInt("estoqueDias", padrao.avisoDeEstoque().dias()),
                    horarios("estoqueHorarios", padrao.avisoDeEstoque().horarios())))
            .comBackupEm(data("ultimoBackup"));
    return dados.getBoolean("tourVisto", padrao.tourVisto()) ? lidas.comTourVisto() : lidas;
  }

  private LocalDate data(String nome) {
    var texto = dados.getString(nome, null);
    return texto == null ? null : LocalDate.parse(texto);
  }

  private List<LocalTime> horarios(String nome, List<LocalTime> padrao) {
    var texto = dados.getString(nome, null);
    if (texto == null) return padrao;
    return Stream.of(texto.split(","))
        .filter(hora -> !hora.isEmpty())
        .map(LocalTime::parse)
        .collect(Collectors.toList());
  }

  private LocalTime hora(String nome, LocalTime padrao) {
    return LocalTime.parse(dados.getString(nome, padrao.toString()));
  }

  @Override
  public void salvar(Preferencias preferencias) {
    dados
        .edit()
        .putString("tema", preferencias.tema().name())
        .putBoolean("coresDoAparelho", preferencias.coresDoAparelho())
        .putString(
            "poucaEnergiaEm",
            preferencias.poucaEnergiaEm().map(LocalDate::toString).orElse(null))
        .putBoolean("titulosNosAvisos", preferencias.titulosNosAvisos())
        .putBoolean("telaProtegida", preferencias.telaProtegida())
        .putBoolean("tourVisto", preferencias.tourVisto())
        .putString("metodo", preferencias.metodo().codigo())
        .putString("som", preferencias.som())
        .putInt("notificacaoAntes", preferencias.antecedencia().notificacao())
        .putInt("alarmeAntes", preferencias.antecedencia().alarme())
        .putString("manha", preferencias.ritmo().manha().toString())
        .putString("noite", preferencias.ritmo().noite().toString())
        .putInt("intervalo", preferencias.ritmo().intervalo())
        .putInt("vezes", preferencias.ritmo().vezes())
        .putInt("estoqueDias", preferencias.avisoDeEstoque().dias())
        .putString(
            "estoqueHorarios",
            preferencias.avisoDeEstoque().horarios().stream()
                .map(LocalTime::toString)
                .collect(Collectors.joining(",")))
        .putString(
            "ultimoBackup", preferencias.ultimoBackup().map(LocalDate::toString).orElse(null))
        .apply();
  }
}
