package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.foco.Alvo;
import com.fksoftwares.focaai.domain.foco.Distracao;
import com.fksoftwares.focaai.domain.foco.Instante;
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.util.List;
import java.util.Optional;

public interface ConduzirFocoPort {
  Optional<SessaoDeFoco> atual();

  Instante agora();

  void iniciar(Titulo titulo, Alvo alvo, MetodoDeFoco metodo);

  void pausar();

  void continuar();

  void estender(int minutos);

  /** Guarda o tempo e onde parou. A tarefa continua aberta. */
  void encerrar(String pista);

  void descartar();

  void descansar();

  void proximoBloco();

  void anotar(String texto);

  List<Distracao> distracoes();

  void virarTarefa(Id distracao);

  void descartarDistracao(Id distracao);

  void sincronizar(boolean aparelhoReiniciou);
}
