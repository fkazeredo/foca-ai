package com.fksoftwares.focaai.adapter.out.persistencia;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** O esquema do banco. Datas e horas ficam em ISO-8601; dinheiro, em centavos. */
final class Tabelas {
  private Tabelas() {}

  /** As colunas de um plano, iguais onde quer que ele esteja. */
  static class PlanoLinha {
    public String tipo;
    public String titulo;
    public String dia;
    public String hora;
    public String depoisDe;
    public String recorrencia;
    public String rotina;
    @ColumnInfo(defaultValue = "0")
    public boolean madrugada;

    public int notificacaoAntes;
    public int alarmeAntes;
    public int minutos;
    public int preparo;
    public int trajeto;
    public String nota;
    public String descricao;
    public String prazo;
    public long centavos;
    public String prioridade;
    public String metodo;
  }

  /** O item com o plano que vale de agora em diante. */
  @Entity(tableName = "item")
  static class ItemLinha extends PlanoLinha {
    @PrimaryKey @NonNull public String id = "";
    public String primeiraEm;
    public String ultimoDia;
  }

  /** O plano que valeu até um dia, ou que vale só em um. */
  @Entity(
      tableName = "plano",
      primaryKeys = {"item", "alcance", "valeEm"})
  static class PlanoDeDiasLinha extends PlanoLinha {
    static final String ATE = "ATE";
    static final String SO = "SO";

    @NonNull public String item = "";
    @NonNull public String alcance = "";
    @NonNull public String valeEm = "";

    /** Onde ficam as etapas deste plano. */
    String grupo() {
      return alcance + ":" + valeEm;
    }
  }

  /** O que a pessoa marcou que precisa comprar. */
  @Entity(tableName = "remedio_em_falta")
  static class RemedioEmFaltaLinha {
    @PrimaryKey @NonNull public String nome = "";
  }

  /** O que a pessoa decidiu sobre um par de itens que batem. */
  @Entity(tableName = "sobreposicao")
  static class SobreposicaoLinha {
    @PrimaryKey @NonNull public String chave = "";

    /** Na mesma hora, os dois chegam em um aviso só. */
    @ColumnInfo(defaultValue = "0")
    public boolean juntos;
  }

  /** O que aconteceu com um item em um dia. */
  @Entity(
      tableName = "andamento",
      primaryKeys = {"item", "dia"})
  static class AndamentoLinha {
    @NonNull public String item = "";
    @NonNull public String dia = "";
    public String estado;
    public String respondidoEm;
    public String pista;
    public String marcadoPara;
    public int adiamentos;
    public boolean combinado;
  }

  /** Etapas de um item: o roteiro, com grupo vazio, ou as de um dia. */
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
    public String nome;
    public String dias;
    public String inicio;
    public String ultimoDia;
  }

  /** Um dia em que a rotina foge do combinado. */
  @Entity(
      tableName = "excecao",
      primaryKeys = {"rotina", "dia"})
  static class ExcecaoLinha {
    @NonNull public String rotina = "";
    @NonNull public String dia = "";
    public boolean ligada;
  }

  @Entity(tableName = "feriado")
  static class FeriadoLinha {
    @PrimaryKey @NonNull public String dia = "";

    @ColumnInfo(defaultValue = "")
    @NonNull
    public String nome = "";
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
    public String doDia;

    @ColumnInfo(defaultValue = "")
    @NonNull
    public String assunto = "";
  }

  /** O plano de um dia que já terminou. */
  @Entity(
      tableName = "planejado",
      primaryKeys = {"dia", "item"})
  static class PlanejadoLinha {
    @NonNull public String dia = "";
    @NonNull public String item = "";
    public String titulo;
    public String assunto;
    public String rotina;
    public String previsto;
    public int minutos;
    public boolean repete;
  }

  /** Até que dia o plano já foi guardado, e desde quando. */
  @Entity(tableName = "fechamento")
  static class FechamentoLinha {
    @PrimaryKey public int id = 1;
    public String desde;
    public String ate;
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

  @Entity(tableName = "decisao")
  static class DecisaoLinha {
    @PrimaryKey @NonNull public String id = "";
    public String caminho;
    public String assunto;
    public long centavos;
    public String detalhe;
    public String respostas;
    public String escolha;
    public String quando;
    public String voltarEm;
    public String plano;
    public String razao;
    public int diasEsperados;
    public String avaliacao;
  }

  /** O que a regra diz hoje e, em outra linha, o que passa a dizer em {@code mudaEm}. */
  @Entity(
      tableName = "regra",
      primaryKeys = {"id", "futura"})
  static class RegraLinha {
    @NonNull public String id = "";
    public boolean futura;
    public String momento;
    public long centavos;
    public String depoisDas;
    public int vez;
    public String atitude;
    public int espera;
    public String outraCoisa;
    public int excecoes;
    public boolean ligada;
    public String mudaEm;
  }

  /** Uma vez em que um impulso apareceu e o que a pessoa fez com ele. */
  @Entity(
      tableName = "ocorrencia",
      indices = {@Index("quando")})
  static class OcorrenciaLinha {
    @PrimaryKey @NonNull public String id = "";
    public String regra;
    public String momento;
    public String item;
    public String quando;
    public String desfecho;
    public String nota;
  }
}
