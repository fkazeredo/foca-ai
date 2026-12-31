# Arquitetura

O Foca Aí é um monólito Android com um módulo Gradle. A organização acontece nos pacotes, com arquitetura hexagonal e DDD tático. Java 17 em tudo, Kotlin somente nas telas em Compose.

```text
com.fksoftwares.focaai
├── domain                 regras de negócio, sem Android
│   ├── tarefa  rotina  agenda  alarme  foco
│   ├── saida  decisao  compra  diario  orientacao
│   ├── dia                visão de um dia inteiro
│   ├── aviso              o que avisar e quando
│   ├── historico          fatos que já aconteceram
│   ├── preferencia
│   └── shared             objetos de valor comuns
├── application
│   ├── port.in            o que o app sabe fazer
│   ├── port.out           do que o app precisa
│   └── usecase            coordena domínio e portas
├── adapter
│   ├── in                 ui, aviso, widget
│   ├── out                persistencia, aviso, arquivo, preferencia, relogio, memoria
│   └── shared             como um aviso viaja pelo Android
└── configuration          liga portas a adaptadores
```

## Nomes

| Sufixo | Significado | Exemplo |
| --- | --- | --- |
| `Port` | Interface na borda da aplicação | `GerenciarTarefasPort`, `TarefaRepositoryPort` |
| `UseCase` | Implementa uma porta de entrada e coordena a operação | `ConduzirFocoUseCase` |
| `Service` | Regra de domínio que não pertence a um único agregado | `ProximaAcaoService` |
| `Adapter` | Implementa uma porta de saída com uma tecnologia | `TarefaRoomAdapter` |
| `ViewModel` | Estado de uma tela, fala só com portas de entrada | `HojeViewModel` |

## Domínio

- Os agregados são `Tarefa`, `Rotina`, `Compromisso`, `Alarme`, `SessaoDeFoco`, `Saida` e `Desejo`. O estado só muda por métodos com nome de negócio, como `concluir`, `adiar` e `liberarApos`.
- Uma mudança que vira história devolve um `Registro`. O caso de uso grava os dois na mesma transação.
- Os objetos de valor recusam valores inválidos ao nascer. A recusa é uma `RegraVioladaException`, com texto que a tela pode mostrar.
- Os objetos de valor são classes finais em vez de `record`, porque o build de depuração do Android não empacota a classe de apoio dos records.

## Avisos

`ProgramacaoDeAvisosService` calcula todos os próximos avisos a partir do estado atual. Cada mudança refaz a programação inteira. Na hora da entrega, a conta é refeita: se o plano mudou, o aviso antigo é descartado.

## Tour

O tour usa as telas reais com `PortasEmMemoria`. Nada do que ele mostra chega ao banco, às notificações ou aos arquivos.

## Verificação

`ArquiteturaTest` quebra o build quando uma dependência aponta para fora, um sufixo é usado no lugar errado, contextos do domínio dependem em círculo ou o app pede acesso à agenda do aparelho.
