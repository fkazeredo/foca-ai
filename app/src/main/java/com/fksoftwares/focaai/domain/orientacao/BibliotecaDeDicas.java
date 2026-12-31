package com.fksoftwares.focaai.domain.orientacao;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Orientações curtas, cada uma com algo que dá para fazer agora. */
public final class BibliotecaDeDicas {
  private static final Map<Situacao, List<Dica>> DICAS = new EnumMap<>(Situacao.class);

  static {
    guardar(
        Situacao.COMECAR,
        "Abra só o arquivo necessário.",
        "Escreva o que precisa ficar pronto.",
        "Separe o primeiro material.",
        "Escolha uma ação que caiba em cinco minutos.",
        "Faça uma versão de rascunho.",
        "Comece pela pergunta mais simples.",
        "Deixe o documento aberto na seção certa.",
        "Leia apenas o primeiro pedido.",
        "Escolha uma etapa que dependa só de você.",
        "Dê um nome concreto ao próximo passo.",
        "Prepare a mesa para uma única tarefa.",
        "Reserve alguns minutos para localizar o material.",
        "Se a etapa parece longa, corte pela metade.",
        "Escreva a primeira linha antes de revisar.",
        "Defina onde é seguro parar.");
    guardar(
        Situacao.PRIORIDADES,
        "Confira o próximo compromisso fixo.",
        "Veja o que vence hoje.",
        "Qual atraso teria maior consequência?",
        "Separe datas de entrega de datas de início.",
        "Reserve tempo para se preparar.",
        "Marque uma prioridade antes de abrir mensagens.",
        "Deixe espaço entre dois compromissos.",
        "Confira se precisa esperar uma resposta.",
        "Dê uma data de revisão ao que está pendente.",
        "Agrupe tarefas que usam o mesmo material.",
        "Separe o que pode ficar para amanhã.",
        "Escolha uma tarefa para tirar do plano.",
        "Confira se duas atividades disputam o mesmo horário.",
        "Se o tempo encurtou, preserve o compromisso fixo.",
        "Reserve também um intervalo sem tarefas.");
    guardar(
        Situacao.DISTRACAO,
        "Anote a ideia em poucas palavras.",
        "Deixe só a janela em uso visível.",
        "Silencie um aviso opcional por um bloco.",
        "Volte à última linha que lembra de ler.",
        "Guarde a pesquisa paralela para o intervalo.",
        "Registre o assunto que surgiu e retome a etapa.",
        "Feche uma aba que já terminou de usar.",
        "Afaste o objeto que está chamando sua atenção.",
        "Releia o objetivo da sessão.",
        "Combine um horário para responder mensagens.",
        "Se perdeu o fio, abra a última anotação.",
        "Escolha um lugar com menos interrupções, se puder.",
        "Anote uma dúvida antes de trocar de tarefa.",
        "Deixe o próximo passo à vista.",
        "Confira se a atividade atual ainda serve ao objetivo.");
    guardar(
        Situacao.IMPULSO,
        "Você já queria isso antes de ver a oferta?",
        "Guarde o produto e reveja amanhã.",
        "O que muda se esperar uma hora?",
        "Confira quanto sobra depois da volta.",
        "Veja se já tem algo que faça o mesmo.",
        "Feche a página antes de comparar opções.",
        "Escreva o motivo da compra em uma frase.",
        "O preço cabe no combinado de hoje?",
        "Confira o custo total além da parcela.",
        "Você escolheria isso sem o desconto?",
        "Se puder, mude de ambiente antes de decidir.",
        "Deixe a mensagem em rascunho por alguns minutos.",
        "Lembre-se do que planejou para a manhã seguinte.",
        "Consulte o horário escolhido para voltar.",
        "Você pode pedir tempo para responder.",
        "Note a vontade e observe se ela muda.",
        "Releia um combinado que fez consigo.",
        "Confira a lista antes de passar no caixa.",
        "Se quiser companhia, procure alguém de confiança.",
        "Guarde o link fora do carrinho.");
    guardar(
        Situacao.ROTINA,
        "Retome a rotina pela etapa atual.",
        "Escolha só o essencial para esta manhã.",
        "Deixe as chaves no lugar de saída.",
        "Prepare hoje o primeiro item de amanhã.",
        "Use o fim de uma tarefa para lembrar a próxima.",
        "Quando terminar o almoço, confira o próximo horário.",
        "Adapte uma etapa que sempre acaba adiada.",
        "Repita uma sequência curta antes de ampliá-la.",
        "Depois de alguns dias fora, confira os prazos reais.",
        "Deixe uma atividade opcional para outra ocasião.",
        "Marque o que já foi feito hoje.",
        "Confira se o horário da rotina ainda funciona.",
        "Faça uma versão curta da rotina em dias cheios.",
        "Use uma lista para separar objetos antes de sair.",
        "Escolha um horário para encerrar a rotina.");
    guardar(
        Situacao.TEMPO,
        "Desconte o trajeto do tempo livre.",
        "Confira a duração da última tentativa.",
        "Reserve uma margem para guardar o material.",
        "Um cronômetro livre pode ajudar a estimar a duração.",
        "Confira a hora antes de abrir outra tarefa.",
        "Se faltam poucos minutos, escolha uma etapa curta.",
        "Defina um aviso antes da hora de parar.",
        "Inclua a preparação na sua estimativa.",
        "Se o compromisso mudou, confira o restante do dia.",
        "Escolha quanto tempo pode dedicar agora.");
    guardar(
        Situacao.PAUSA,
        "Você pode deixar este intervalo livre.",
        "Se for confortável, mude de posição.",
        "Afaste os olhos da tela por um instante.",
        "Observe se precisa de água.",
        "Escolha a hora de voltar antes de pausar.",
        "Use uma pausa curta para se movimentar, se puder.",
        "Experimente descansar sem abrir outra lista.",
        "Faça uma pausa antes de decidir continuar.",
        "Confira sua energia antes de outro bloco.",
        "Reserve um momento sem notificações opcionais.");
    guardar(
        Situacao.NOITE,
        "Escolha a última tarefa da noite.",
        "Salve o ponto em que vai continuar amanhã.",
        "Confira o primeiro compromisso da manhã.",
        "Guarde o material que já terminou de usar.",
        "Programe o encerramento antes de começar outra atividade.",
        "Se surgir uma pendência à noite, anote para amanhã.",
        "Deixe o necessário para a manhã em um lugar visível.",
        "Confira o despertador uma vez.",
        "Reserve um intervalo para desacelerar.",
        "Silencie dicas que chegam perto do seu descanso.");
    guardar(
        Situacao.RETOMADA,
        "Anote o nome do arquivo antes de fechar.",
        "Guarde o número da página e a próxima pergunta.",
        "Escreva o que ainda falta conferir.",
        "Ao voltar, procure a primeira etapa aberta.",
        "Corrija um bilhete que ficou desatualizado.",
        "Se mudou de objetivo, registre o próximo ponto de retorno.",
        "Deixe um verbo no começo da próxima ação.",
        "Salve o trecho antes de atender outra demanda.",
        "Ao concluir, confira o resultado esperado.",
        "Se o plano mudou, escolha um ponto novo para recomeçar.");
  }

  private BibliotecaDeDicas() {}

  private static void guardar(Situacao situacao, String... textos) {
    DICAS.put(
        situacao,
        Stream.of(textos).map(texto -> new Dica(situacao, texto)).collect(Collectors.toList()));
  }

  public static List<Dica> sobre(Situacao situacao) {
    return DICAS.get(situacao);
  }
}
