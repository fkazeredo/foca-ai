package com.fksoftwares.focaai.domain.decisao;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.regra.Termos;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** Junta as respostas ao que o app já sabe e diz se é hora. Os mesmos fatos dão o mesmo parecer. */
public final class ParecerService {
  private static final int NAO_AGORA = 3;
  private static final int UM_DIA = 24 * 60;
  private static final int COM_PRAZO = 60;

  public Parecer avaliar(Reflexao reflexao, Contexto contexto) {
    exigir(reflexao.terminou() && !reflexao.naoEstaBem(), Frase.ERRO_FALTAM_PERGUNTAS);
    var motivos = motivos(reflexao, contexto);
    var veredito = veredito(motivos, contexto);
    return new Parecer(
        veredito,
        Texto.de(Frase.valueOf(reflexao.dilema().caminho() + "_" + veredito)),
        textos(motivos, true),
        textos(motivos, false),
        veredito == Veredito.NAO_AGORA ? conclusao(reflexao) : null,
        contexto.regraAberta().map(Termos::texto).orElse(null),
        contexto.retrospecto.texto().orElse(null),
        minutos(reflexao, contexto),
        minimo(reflexao, contexto));
  }

  private List<Motivo> motivos(Reflexao reflexao, Contexto contexto) {
    var motivos = new ArrayList<Motivo>();
    contexto
        .disponivelNaRua
        .map(disponivel -> disponivel.subtrair(reflexao.dilema().valor()))
        .filter(sobra -> reflexao.dilema().caminho().envolveDinheiro() && sobra.negativo())
        .map(falta -> Texto.de(Frase.PASSA_DO_LIMITE, Dinheiro.ZERO.subtrair(falta)))
        .ifPresent(texto -> motivos.add(new Motivo(texto, Peso.CONTRA)));
    if (reflexao.dilema().semPreco())
      motivos.add(new Motivo(Texto.de(Frase.PRECO_DESCONHECIDO), Peso.CONTRA));
    for (var resposta : reflexao.respostas())
      if (resposta.peso() != Peso.NEUTRO) motivos.add(resposta.motivo());
    if (contexto.jaEsperou())
      motivos.add(new Motivo(Texto.de(Frase.JA_ESPEROU_E_AINDA_QUER), Peso.A_FAVOR));
    return motivos;
  }

  /** Uma regra aberta ou um histórico ruim nunca deixam passar direto. */
  private Veredito veredito(List<Motivo> motivos, Contexto contexto) {
    int soma = motivos.stream().mapToInt(motivo -> motivo.peso().valor()).sum();
    if (contexto.retrospecto.pesaContra()) soma++;
    boolean grave = motivos.stream().anyMatch(motivo -> motivo.peso() == Peso.GRAVE);
    if (grave || soma >= NAO_AGORA) return Veredito.NAO_AGORA;
    return soma > 0 || contexto.regraAberta().isPresent() ? Veredito.ESPERE : Veredito.FAZ_SENTIDO;
  }

  private List<Texto> textos(List<Motivo> motivos, boolean contra) {
    return motivos.stream()
        .filter(motivo -> motivo.peso().contra() == contra)
        .sorted(Comparator.comparing(Motivo::peso).reversed())
        .map(Motivo::texto)
        .collect(Collectors.toList());
  }

  private Texto conclusao(Reflexao reflexao) {
    switch (reflexao.dilema().caminho()) {
      case COMPRAR:
        boolean podeFicarSem =
            reflexao.tem(Alternativa.TENHO_E_FUNCIONA)
                || reflexao.tem(Alternativa.ESPERAR_NAO_MUDA);
        return podeFicarSem ? Texto.de(Frase.VONTADE_NAO_NECESSIDADE) : null;
      case GASTAR_MAIS:
        return Texto.de(Frase.COMBINADO_EXISTE_PARA_ISSO);
      case RESPONDER:
        return Texto.de(Frase.MENSAGEM_NAO_VOLTA);
      default:
        return reflexao.tem(Alternativa.FATO_NOVO) ? null : Texto.de(Frase.FALTA_MOTIVO_NOVO);
    }
  }

  /**
   * Uma compra espera conforme o preço; o que tem prazo, uma hora; o resto, um dia. Se a regra pedir
   * mais, vale a regra.
   */
  private int minutos(Reflexao reflexao, Contexto contexto) {
    var dilema = reflexao.dilema();
    if (dilema.caminho() == Caminho.COMPRAR)
      return Math.max(EsperaDeCompra.sugeridaPara(dilema.valor()), minimo(reflexao, contexto));
    if (reflexao.tem(Alternativa.TEM_PRAZO)) return COM_PRAZO;
    return contexto.regraAberta().map(Termos::espera).orElse(UM_DIA);
  }

  /** Uma compra espera pelo menos um dia ou, se for mais, o que a regra da pessoa pede. */
  public int minimo(Reflexao reflexao, Contexto contexto) {
    if (reflexao.dilema().caminho() != Caminho.COMPRAR) return 0;
    return Math.max(
        EsperaDeCompra.UM_DIA, contexto.regraAberta().map(Termos::espera).orElse(0));
  }
}
