# Arquitetura

O Foca Aí é um monólito Android com um módulo Gradle. A organização acontece nos pacotes, com arquitetura hexagonal e DDD tático. Java 17 em tudo, Kotlin somente nas telas em Compose.

```text
com.fksoftwares.focaai
├── domain                 regras de negócio, sem Android
│   ├── item               tarefa, compromisso, lembrete e os outros tipos
│   ├── rotina  foco  saida  decisao  regra  diario
│   ├── dia                visão de um dia inteiro
│   ├── aviso              o que avisar e quando
│   ├── historico          fatos que já aconteceram e o plano de cada dia
│   ├── relatorio          o que os fatos e o plano dizem de um período
│   ├── preferencia
│   └── shared             objetos de valor comuns
├── application
│   ├── port.in            o que o app sabe fazer
│   ├── port.out           do que o app precisa
│   └── usecase            coordena domínio e portas
├── adapter
│   ├── in                 ui, aviso, widget, atalho
│   ├── out                persistencia, aviso, arquivo, preferencia, relogio, texto, memoria
│   └── shared             como um aviso viaja pelo Android e como um texto vira idioma
└── configuration          liga portas a adaptadores
```

## Nomes

| Sufixo | Significado | Exemplo |
| --- | --- | --- |
| `Port` | Interface na borda da aplicação | `GerenciarItensPort`, `ItemRepositoryPort` |
| `UseCase` | Implementa uma porta de entrada e coordena a operação | `ConduzirFocoUseCase` |
| `Service` | Regra de domínio que não pertence a um único agregado | `ProximaAcaoService` |
| `Adapter` | Implementa uma porta de saída com uma tecnologia | `ItemRoomAdapter` |
| `ViewModel` | Estado de uma tela, fala só com portas de entrada | `HojeViewModel` |

## Domínio

- Os agregados são `Item`, `Rotina`, `SessaoDeFoco`, `Saida`, `Decisao` e `Regra`. O estado só muda por métodos com nome de negócio, como `concluir`, `adiar` e `liberarApos`.
- `Item` é um agregado só para todos os tipos. `TipoDeItem` diz quais campos e comportamentos cada um tem. Os que se fazem de novo e de novo, como hábito, academia e refeição, são uma `atividade`: têm nome, ícone e campos próprios, e o app chama e pergunta do mesmo jeito. `Andamento` guarda o que aconteceu em cada dia.
- `Rotina` é um conjunto com nome e dias. O item aponta para ela; a rotina não conhece os itens. `GerenciarRotinasPort.salvar` recebe a rotina com seus itens e grava tudo na mesma transação.
- `Relevancia` diz por que uma tarefa vem antes de outra. A ordem da enumeração é a ordem na tela, e o motivo é mostrado para a pessoa.
- `MetodoDeFoco` descreve foco, pausa e blocos. A tarefa pode ter o seu; sem ele, vale o das preferências.
- `Decisao` vai da espera até a pergunta "valeu a pena?". `Reflexao` guarda os fatos e as respostas, e `ParecerService` junta tudo ao `Contexto`: os `Termos` da regra, o limite do Modo Rua e o `Retrospecto`. As mesmas respostas dão sempre o mesmo `Parecer`. Um fato grave basta para "não agora".
- Uma compra é uma `Decisao`, nunca um `Item`. `Decisao` guarda as regras da espera: pelo menos um dia, só aumenta, some de Hoje enquanto dura e se encerra sozinha sem resposta em uma semana. `EsperaDeCompra` sugere o tempo pelo preço, `ComprasEmEspera` guarda o limite, e `FecharDiasPort` encerra as esquecidas. `Interpretacao.compra` diz se o texto é um desejo, se é para perguntar ou se não fala de comprar.
- `Regra` guarda os `Termos` de hoje e, se houver, os de amanhã: afrouxar só vale no dia seguinte. As regras de fábrica existem sem estar no banco e só são gravadas quando a pessoa muda uma delas.
- `FreioService` recebe um `Impulso` e devolve uma `Freada`, com a saída que ainda existe. `SugestaoService` procura padrões nas `Ocorrencias`. Um impulso passa sempre por `AntesDeAgirPort`, venha da tela ou da notificação.
- O dia é o do calendário. Quem diz que uma hora é a madrugada do fim do dia é a pessoa, e isso fica em `Quando.madrugada`: o item pertence a um dia e `Quando.momento` cai no seguinte. A tela sugere, o domínio não adivinha. O que sobrou da noite anterior só aparece como `ProximaAcao`, com o motivo `FIM_DA_NOITE`.
- `Planos` diz o que vale em cada dia de um item: o plano de agora, os que valeram antes dele e o que mudou em um dia só. Para o que acontece em um dia, leia sempre `Item.plano(dia)` ou `ItemDoDia.plano()`; `Item.plano()` é o da série, para listas e formulários. Todos os planos de um item têm o mesmo tipo: mudar de tipo dali em diante encerra a série e começa outro item.
- `Dia` é a única fonte do que acontece em uma data. Hoje, Agenda, conflitos, avisos e relatórios partem dele. `ItemDoDia.semRepetir` junta o mesmo item trazido por duas rotinas, e `ItemDoDia.todos` devolve o grupo: quem edita, exclui ou reorganiza muda todos, para eles continuarem iguais. Uma resposta fica só no que aparece, e o histórico conta uma vez.
- Editar e excluir o que se repete têm um `Alcance`. `Item.encerrar` e `Rotina.encerrar` guardam o último dia em vez de apagar, e é isso que mantém o passado na Agenda. `excluir` devolve um `Runnable` que desfaz.
- `Item.avisosContamAte` diz de que hora os avisos antes são descontados: a de parar em um lazer, a de sair com trajeto ou a de começar.
- O remédio que falta comprar é só um nome, em `RemedioEmFaltaRepositoryPort`. Não é um item: não tem dia nem hora, e dura até a pessoa dizer que comprou.
- `SobreposicaoService` encontra os pares que batem, ficam perto ou são a mesma coisa em horas diferentes. `Conflito` junta os pares com itens em comum, e cada item aparece uma vez. `Resolucao` guarda o que a pessoa decidiu sobre um par: está certo assim ou avisos juntos. `Sobreposicao.chave` junta os dois itens e as horas: dizer que está certo assim vale enquanto as horas não mudarem.
- `Guardados` é o que não pertence a um dia: listas, ideias, o que está sem data, as anotações do foco e as compras em espera. Cada `Parte` tem um botão fixo em Hoje, e `Parte.de` diz onde um item novo vai ficar. `ConsultarAgendaPort.procurar` acha pelo nome em todos os dias.
- `Hoje.dias` traz de ontem até três semanas à frente, e a tela só passa de um para o outro. `Hoje.naLinhaDoTempo` e `Hoje.horaDoRemedio` dizem o que aparece e onde; `Dia.livreAntesDe` calcula os intervalos.
- `PlanoDeItem.estreando` diz o primeiro dia do que é novo. Nada nasce no passado, e editar não muda o começo.
- `PersonalizarDiaPort` muda uma data só: rotinas ligadas, itens fora do dia, horas e mudanças de data, tudo em `EscolhasDoDia` e em uma transação. Ele devolve as escolhas anteriores, e é com elas que a tela desfaz. Reorganizar e Feriado usam a mesma porta. Um `Feriado` é um dia marcado com um nome.
- `Andamento` guarda o que vale para um dia. `FORA` tira o item dele sem contar como pulado.
- `Ritmo` junta as horas em que começam a manhã e a noite e o intervalo das perguntas. Ele vem das preferências.
- `Fase` diz em que ponto a decisão está, e a ordem da enumeração é a de quem aparece primeiro em Hoje.
- `PrimeiroPassoService` escolhe o passo de **Preciso de ajuda** pela etapa aberta ou pelo verbo do título, que `Vocabulario` reconhece.
- Uma mudança que vira história devolve um `Registro`. O caso de uso grava os dois na mesma transação. Tudo é gravado, mesmo o que nenhuma tela mostra ainda: `TipoDeRegistro.aparece` separa o que vai para o Histórico.
- `Registro.doDia` é o dia a que o fato pertence, que pode não ser aquele em que aconteceu.
- Os objetos de valor recusam valores inválidos ao nascer. A recusa é uma `RegraVioladaException`, com um `Texto` que a tela pode mostrar.
- Os objetos de valor são classes finais em vez de `record`, porque o build de depuração do Android não empacota a classe de apoio dos records.

## Avisos

`ProgramacaoDeAvisosService` calcula todos os próximos avisos a partir do estado atual. Cada mudança refaz a programação inteira. Na hora da entrega, a conta é refeita: se o plano mudou, o aviso antigo é descartado.

`Antecedencia` guarda quantos minutos antes a notificação e o alarme chegam, até um ano. Com deslocamento, a conta parte da hora de sair. O que se repete entra com as duas próximas ocorrências e, das seguintes, só com os avisos que chegam antes da próxima conta. `Tempo` diz uma quantidade de minutos em palavras. Responder ao aviso antes marca o dia como combinado e dispensa o alarme antes. A hora escolhida não depende de nada disso: `ProgramacaoDeAvisosService` sempre a entrega com intensidade de alarme e nunca a adia por causa de um compromisso.

`Chamadas` define quando procurar a pessoa e `ConversaService` define o que dizer e quais respostas oferecer em cada `Passo`. A notificação, o alarme e o cartão mostram a mesma conversa e devolvem a resposta para `ResponderAvisosPort`.

O remédio que falta comprar gera um alarme de manhã, às 14:00 e à noite, todos os dias, com todos os nomes juntos. A manhã e a noite são as do `Ritmo`.

Depois de montar a lista, o serviço junta em um `Aviso` só os que a pessoa pediu para avisar junto e que caem no mesmo minuto. Ele fica com a intensidade do mais forte e leva os outros em `Aviso.juntos`. `Conversa.deVarios` só oferece responder por todos quando a resposta serve para cada item.

`Silencio` é o Não perturbe. `ResponderAvisosUseCase.mostrar` é por onde todo aviso passa, e é o único lugar que o consulta: enquanto vale, o aviso sai `calado`. A programação não muda. `SilenciarAvisosPort` liga, desliga e diz o que ficará sem som, e `NotificadorPort.calar` para o que já toca. Com hora para terminar, `FIM_DO_SILENCIO` conta o que passou sem resposta.

Cada som de alarme tem um canal próprio, porque o Android não deixa mudar o som de um canal que já existe.

## Dados

O Room guarda tudo em `foca-itens.db`. Cada versão do banco tem a sua migração em `Migracoes`, e `BancoTest` abre um banco da versão anterior para conferir que nada se perde. `RetratoDoBanco` é o backup: o formato acompanha o banco e continua lendo os anteriores, com as mesmas correções.

Toda gravação feita pela tela passa por `Ambiente.fazer`, que também recarrega Hoje.

## Relatórios

Um relatório compara o plano com os fatos. O plano de um dia muda junto com as rotinas, então `FecharDiasPort` grava em `planejado` o de cada dia que termina, antes de qualquer mudança: `Ambiente.fazer`, Hoje, Relatórios e os receptores chamam `fechar` primeiro. Os dias anteriores à primeira gravação não têm plano, e o relatório não inventa um.

`Relatorio` faz as contas, `RedatorDoRelatorio` escolhe as palavras e devolve um `Documento`. A tela, a prévia e o PDF desenham o mesmo `Documento`. `Secao.reservada` marca o que é pessoal e só sai do app quando a pessoa escolhe.

## Textos e idiomas

O domínio não escreve frases. Ele devolve um `Texto`, que junta uma chave de `Frase` aos valores dela. `Textos`, em `adapter.shared`, procura o recurso `frase_<nome>` no idioma do aparelho.

| Arquivo em `res/values` | O que tem |
| --- | --- |
| `frases.xml` | O que o domínio diz: notificações, perguntas e respostas de Decidir com calma, recusas |
| `palavras.xml` | O que o app reconhece ao anotar: tipos, dias, hora e primeiros passos |
| `textos.xml` | O que as telas dizem, com idioma, moeda, formatos de data e o arquivo do manual |

Para incluir um idioma:

1. copie os três arquivos para `res/values-<idioma>` e traduza, inclusive `idioma`, `moeda`, os formatos e as palavras;
2. traduza o manual e aponte para ele em `arquivo_do_manual`.

Nenhuma classe muda. A hora aparece sempre em 24 horas.

O seletor de idioma do Android lista o que existe em `res`. `TextosTest` quebra o build quando falta o texto de uma frase ou de um grupo de palavras e quando o código tem texto fixo.

## Demonstração e manual

A demonstração usa as telas reais com `PortasEmMemoria`. Nada do que ela mostra chega ao banco, às notificações ou aos arquivos. Cada `Passo` declara o `Quadro` que fica atrás dele, com rota e momento do exemplo. O quadro se monta do zero, e é isso que permite voltar. O relógio do exemplo é parado.

O manual do app é `docs/manual.md`, copiado para o APK durante o build. `Manual` entende só o Markdown que o arquivo usa, e `ManualTest` quebra o build se sobrar marca na tela ou se a versão não for a que está sendo entregue.

## Verificação

`ArquiteturaTest` quebra o build quando uma dependência aponta para fora, um sufixo é usado no lugar errado, contextos do domínio dependem em círculo ou o app pede acesso à agenda do aparelho.
