package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** O esquema do banco. Datas e horas ficam em ISO-8601; dinheiro, em centavos. */
final class Tabelas {
  private Tabelas() {}

  @Entity(tableName = "tarefa")
  static class TarefaLinha {
    @PrimaryKey @NonNull public String id = "";
    public String titulo;
    public String dia;
    public String hora;
    public int minutos;
    public String prioridade;
    public String aviso;
    public String pista;
    public boolean fixada;
    public String concluidaEm;
  }

  /** Passos de uma tarefa, do roteiro de uma rotina ou de um dia da rotina. */
  @Entity(
      tableName = "etapa",
      primaryKeys = {"dono", "grupo", "posicao"})
  static class EtapaLinha {
    @NonNull public String dono = "";
    @NonNull public String grupo = "";
    public int posicao;
    public String texto;
    public boolean feita;
  }

  @Entity(tableName = "rotina")
  static class RotinaLinha {
    @PrimaryKey @NonNull public String id = "";
    public String titulo;
    public String inicio;
    public String recorrencia;
    public String hora;
    public String aposItem;
    public int aposMinutos;
    public int minutos;
    public String aviso;
    public boolean pausada;
  }

  @Entity(
      tableName = "execucao",
      primaryKeys = {"rotina", "dia"})
  static class ExecucaoLinha {
    @NonNull public String rotina = "";
    @NonNull public String dia = "";
    public String estado;
    public String pista;
    public String liberadaPara;
  }

  @Entity(tableName = "compromisso")
  static class CompromissoLinha {
    @PrimaryKey @NonNull public String id = "";
    public String titulo;
    public String dia;
    public String comeca;
    public String termina;
    public String recorrencia;
    public int preparo;
    public int trajeto;
    public int antecedencia;
    public String aviso;
  }

  @Entity(
      tableName = "cancelamento",
      primaryKeys = {"compromisso", "dia"})
  static class CancelamentoLinha {
    @NonNull public String compromisso = "";
    @NonNull public String dia = "";
  }

  @Entity(tableName = "alarme")
  static class AlarmeLinha {
    @PrimaryKey @NonNull public String id = "";
    public String titulo;
    public String hora;
    public String recorrencia;
    public String inicio;
    public boolean ligado;
    public String sonecaAte;
  }

  @Entity(tableName = "sessao")
  static class SessaoLinha {
    @PrimaryKey public int id = 1;
    public String titulo;
    public String alvo;
    public String item;
    public String dia;
    public String metodo;
    public boolean descanso;
    public int bloco;
    public long epoch;
    public long monotonico;
    public long acumulado;
    public long duracao;
    public boolean pausada;
  }

  @Entity(tableName = "distracao")
  static class DistracaoLinha {
    @PrimaryKey @NonNull public String id = "";
    public String texto;
    public String anotadaEm;
    public boolean resolvida;
  }

  @Entity(tableName = "saida")
  static class SaidaLinha {
    @PrimaryKey public int id;
    public long limite;
    public long reserva;
    public String inicio;
    public String volta;
    public String combinado;
    public int intervalo;
  }

  @Entity(tableName = "gasto")
  static class GastoLinha {
    @PrimaryKey @NonNull public String recibo = "";
    public int saida;
    public int posicao;
    public long centavos;
  }

  @Entity(tableName = "desejo")
  static class DesejoLinha {
    @PrimaryKey @NonNull public String id = "";
    public String nome;
    public long centavos;
    public String reverEm;
    public String estado;
  }

  @Entity(tableName = "compra")
  static class CompraLinha {
    @PrimaryKey @NonNull public String id = "";
    public String nome;
    public boolean noCarrinho;
  }

  @Entity(
      tableName = "registro",
      indices = {@Index("dia"), @Index("referencia")})
  static class RegistroLinha {
    @PrimaryKey @NonNull public String id = "";
    public String tipo;
    public String titulo;
    public String dia;
    public String quando;
    public String referencia;
    public long segundos;
    public long centavos;
  }

  @Entity(tableName = "diario")
  static class DiarioLinha {
    @PrimaryKey @NonNull public String dia = "";
    public String humor;
    public String energia;
    public Integer sono;
    public String nota;
  }

  @Entity(tableName = "observacao")
  static class ObservacaoLinha {
    @PrimaryKey @NonNull public String id = "";
    public String dia;
    public String texto;
  }
}
