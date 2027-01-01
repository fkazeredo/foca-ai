# Foca Aí

Organizador pessoal para Android 13 ou posterior: tarefas, rotinas, agenda, lembretes, foco e histórico em um app só. Funciona sem cadastro e sem internet.

## O que ele faz

- **Hoje** é uma linha do tempo: o que já foi feito, uma coisa para fazer agora e o que vem depois. Deslize para ver ontem e as próximas semanas. Listas, ideias, desejos e o que está sem data ficam em botões no alto.
- **Agenda** tem dia, semana e mês, e guarda o que já foi feito, com hora e tempo de foco. A lupa acha qualquer item pelo nome.
- São vinte e um tipos de item, de tarefa e compromisso a academia, refeição, estudo e conta, cada um com seus campos.
- **Rotinas** são conjuntos com dias próprios, montados com seus itens em uma tela só. Várias podem valer no mesmo dia, uma pode nascer da cópia de outra e uma sem dias fica guardada para quando você escolher.
- **Reorganizar o dia** e **Feriado** deixam escolher, em qualquer data, quais rotinas e itens valem e a que horas.
- **Comprar remédio**, em Apoio, marca o que está faltando. Aparece em Hoje e toca um alarme todos os dias, até você comprar.
- Itens na mesma hora, muito perto ou repetidos aparecem em Hoje e na Agenda para você resolver. Dá também para juntar os avisos deles em um só.
- O que se repete pode ser editado ou excluído só em um dia, dali em diante ou em todos.
- **Relatórios** mostra o planejado e o feito por semana, mês e ano, e exporta em PDF ou planilha só o que você marcar.
- **Anotar** aceita texto livre e sugere o tipo. Dentro da tarefa, **Preciso de ajuda** mostra um primeiro passo.
- **Apoio** começa, retoma ou reorganiza o dia em dois toques e reúne o Modo Rua e **Decidir com calma**, que faz perguntas e diz, sem rodeios, se é hora de comprar, responder ou mudar de plano.
- Uma vontade de comprar fica em espera pelo tempo que você escolher, de um dia a um ano, no máximo três por vez. No fim, o app pergunta se você ainda quer.
- **Minhas regras** põe um combinado seu na frente do impulso, com no máximo duas exceções por semana.
- **Foco** deixa escolher a técnica antes de começar, como Pomodoro ou Flowtime, e anota o que surgir no meio.
- Tudo o que tem hora avisa antes, com antecedência editável, e toca na hora. As respostas ficam na própria notificação.
- **Não perturbe** cala tudo pelo tempo que você escolher. Os avisos continuam chegando, sem som e sem vibração.

A agenda e os alarmes são do próprio app. Ele não lê o calendário nem o relógio do aparelho.

## Instalar

O APK de cada build fica nos artefatos do GitHub Actions, com a versão no nome, como `foca_ai_v2_3_1.apk`. Sem a chave de assinatura cadastrada, o arquivo termina em `_sem_chave` e serve apenas para teste. Uma chave diferente impede a atualização por cima.

Os dados ficam no aparelho. Em Ajustes, o backup gera um arquivo protegido por senha.

## Desenvolver

Requer JDK 17, Android SDK Platform 37.0 e Build Tools 36.0.0.

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
./gradlew connectedDebugAndroidTest
```

O segundo comando precisa de um emulador ou aparelho. No Windows, use `gradlew.bat`. A versão é definida em `app/build.gradle.kts`. Os textos ficam em `res/values`, prontos para tradução.

O [manual](docs/manual.md) descreve o comportamento de cada parte do app e pode ser lido dentro dele, em Ajustes. Leia [a arquitetura](docs/arquitetura.md) antes de mudar a estrutura. A fonte Figtree é distribuída sob a licença em `licencas/`.
