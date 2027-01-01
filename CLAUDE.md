# Manutenção

Este texto existe em dois arquivos, `AGENTS.md` e `CLAUDE.md`, e os dois são sempre iguais. Mude um e mude o outro no mesmo commit: `DocumentosTest` quebra o build se eles divergirem.

## Produto

- `docs/manual.md` é a referência de como o app se comporta. Leia antes de mudar uma funcionalidade e atualize no mesmo commit da mudança.
- O app lembra, pergunta e ajuda a decidir. O que a pessoa precisa lembrar tem notificação e alarme, e os dois são configuráveis.
- Escreva para gente: o nome de um botão ou campo precisa fazer sentido para quem nunca viu o app. Textos em português, diretos, sem jargão e sem cobrança.
- Não troque o nome de nada que já está na tela sem mostrar a proposta e receber um sim. Faça só o que foi pedido.
- Uma ação principal por tela. Hora, data, duração e dinheiro são escolhidos por toque, sem o teclado do aparelho.
- Tempo antes e duração são livres, em dias, horas e minutos. Atalho ajuda, mas nunca é limite, e a tela mostra o efeito antes de salvar.
- Editar ou apagar o que se repete pergunta o alcance e começa pelo menor. Toda exclusão de item ou rotina tem Desfazer.
- A tela se atualiza sozinha depois de uma mudança. Nenhuma ação termina sem um resultado visível.
- O dia vira à meia-noite, como no calendário. Quem diz que uma hora é a madrugada do fim do dia é a pessoa, na caixa que existe de 0:00 a 12:59. O app pode sugerir, nunca decidir.
- Nenhum som ou vibração escapa do Não perturbe. Um jeito novo de avisar passa pelo mesmo lugar que os outros.
- Aviso que se repete precisa ter como ser resolvido ou dispensado na própria tela.
- Tudo o que a pessoa faz, adia, pula ou abandona fica gravado, mesmo que nenhuma tela use ainda.
- Relatório mostra fatos: sem nota, sem causa e sem zero no lugar de dado que falta. O que é pessoal só sai do app quando a pessoa marca.
- Agenda e alarme são do próprio app. Nada lê nem escreve no calendário ou no relógio do aparelho.
- Uma vontade de comprar passa por Decidir com calma e fica em espera. Nenhuma tela junta produtos, soma preços ou convida a comprar.
- O que é guardado sem dia diz onde ficou e tem um caminho visível a partir de Hoje.
- Notificações do Modo Rua não revelam o motivo.

## Código

- Preserve um único módulo Gradle. Java 17 em tudo, Kotlin somente em Compose e nos testes de tela.
- Siga a arquitetura hexagonal e os sufixos de `docs/arquitetura.md`. `Service` é serviço de domínio; `UseCase` implementa uma porta de entrada.
- Regra de negócio fica no agregado. Se um caso de uso ou uma tela está decidindo, mova a decisão para o domínio.
- Nomes de negócio em português. Comentário só explica o porquê.
- Todo texto fica em `res/values`, inclusive as palavras que o app reconhece. O domínio devolve um `Texto`, nunca uma frase pronta.
- O que acontece em uma data vem sempre de `Dia`. Nenhuma tela, aviso ou relatório monta a sua própria lista.
- Prefira mudar o que existe a criar outro caminho para a mesma coisa, e apague o que deixou de ser usado.

## Dados

- O que a pessoa anotou nunca se perde em uma atualização. Mudança no banco tem migração e teste que abre um banco da versão anterior.
- Toda gravação nova chama `FecharDiasPort` antes: o plano do dia que terminou não pode mudar depois.
- Mudança no banco também muda o formato do backup, que continua lendo os anteriores.
- Não use dados pessoais em testes, exemplos, documentos, commits ou logs.
- O repositório é público. Chaves e senhas ficam só nos segredos do GitHub.

## Testes

- Escreva primeiro um teste do comportamento e confirme a falha. Em correções, reproduza o defeito antes.
- Teste limites de tempo, duplicidade e falha de gravação quando fizerem diferença. Não teste acessadores.
- Não diga que algo funciona sem ter visto funcionar. Diga o que não deu para verificar.

## Entrega

- Cada entrega tem a sua versão e a sua branch. Traga a `main` para ela antes de começar e de novo antes de abrir o PR.
- Toda entrega termina com um PR para a `main`, com a descrição listando tudo o que entrou. O merge é de quem mantém o projeto.
- Só considere pronto com o GitHub Actions verde. A APK das entregas sai de lá, assinada.
