# Manual do Foca Aí

Este manual descreve a versão 1.2.0, em construção nesta branch. Rotina, Avisos, Hoje e Agenda já trazem o comportamento novo.

O Foca Aí organiza um dia por vez. A **rotina** desenha o que se repete, **compromissos** e **tarefas** ocupam os espaços, e os **avisos** chamam você na hora de cada parte. Tudo fica no aparelho, sem cadastro e sem internet.

## Onde colocar cada coisa

| O que é | Onde colocar | Exemplo |
| --- | --- | --- |
| Repete igual em certos dias | Atividade de uma rotina | Almoço às 12:30, de segunda a sexta |
| Tem data, trajeto ou outras pessoas | Compromisso | Dentista na quinta, às 15:00 |
| Acaba quando você faz | Tarefa | Enviar o orçamento |
| Só precisa chamar você em uma hora | Aviso avulso | Tirar o bolo do forno às 18:20 |
| Pode esperar uns dias | Compra para pensar | Um fone novo |

## Rotina

A rotina é o modelo de um dia. Ela tem um nome, os dias da semana em que vale e uma lista de **atividades**, cada uma com a própria hora e os próprios avisos.

### Montar uma rotina

1. Abra **Listas**, depois **Rotinas**, e toque em **Nova rotina**.
2. Escolha um modelo pronto, como **Dia de trabalho**, ou comece em branco.
3. Marque os dias da semana.
4. Toque em um horário livre e preencha a atividade. **Salvar e criar outra** já abre a próxima.
5. Toque em **Pronto**. Os avisos passam a valer na hora.

### O que uma atividade tem

Só o nome é obrigatório.

| Campo | Para que serve |
| --- | --- |
| Nome | O que você vai fazer |
| Hora | Quando acontece. Sem hora, aparece em **Quando der** e não avisa |
| Duração | Vazia para algo rápido. Preenchida, ocupa espaço na agenda |
| Avisos | Quantos você quiser, cada um como push, alarme ou os dois |
| Não pode faltar | Insiste até você responder e continua valendo no Modo Essencial |
| Acompanhar | Anda junto com outra atividade quando ela atrasa |
| Etapas | Uma lista curta para marcar, como chaves, carteira e celular |
| Ao tocar, abrir | Leva direto ao Foco, às Compras, ao Modo Rua ou ao Diário |
| Mostrar o nome no aviso | Desligado, a tela bloqueada mostra só a hora |

### Atividades que acompanham outra

Uma atividade pode acompanhar outra e manter a distância entre as duas. Se **Acordar** é às 6:40 e **Café da manhã** às 7:10, marcar Acordar às 7:00 leva o café para 7:30. Se você não marcar nada, vale a hora planejada.

### Rotinas que se somam

Um dia pode ter mais de uma rotina. O dia final é a soma de todas as que valem naquele dia da semana.

Separe o que acontece sempre do que depende do trabalho. Em um feriado, você desliga só a rotina **Trabalho** naquele dia, e a rotina **Todo dia** continua avisando.

### Mudar um dia sem mudar a rotina

Na **Agenda**, abra o dia.

- Toque em uma atividade para **Pular hoje** ou **Mudar a hora só hoje**.
- Toque no nome de uma rotina, no topo do dia, para desligá-la só naquele dia.
- Toque em um espaço livre para colocar uma tarefa ou um compromisso.

Editar a atividade dentro da rotina muda todos os dias a partir de hoje. O que já passou fica como foi.

### Madrugada

O dia vira às 4:00, e não à meia-noite. Uma atividade à 0:30 em uma rotina de segunda a sexta acontece na madrugada seguinte e ainda pertence ao dia que começou de manhã. A de sexta toca na madrugada de sábado. A hora da virada pode ser mudada em **Ajustes**.

### Um dia completo

Rotina **Todo dia**:

| Hora | Atividade | Avisos |
| --- | --- | --- |
| 19:30 | Dar comida ao gato | Os dois, não pode faltar |
| 0:30 | Dormir | Push à 0:30 e alarme à 1:00, se ainda não marcou |

Rotina **Trabalho**, de segunda a sexta:

| Hora | Atividade | Avisos |
| --- | --- | --- |
| 6:40 | Acordar | Alarme |
| 7:10 | Café da manhã, 30 min | Push, acompanha Acordar |
| 8:30 | Começar a trabalhar | Push |
| 10:15 | Reunião da equipe, 30 min | Push 5 min antes |
| 12:30 | Almoço, 1 h | Push |
| 18:00 | Encerrar o trabalho | Push |

Entre a reunião e o almoço sobra 1 h 45 min. É em espaços assim que o app sugere tarefas.

## Avisos

Rotina, tarefa, compromisso e aviso avulso usam o mesmo sistema de avisos.

### Push, alarme ou os dois

| Tipo | O que acontece |
| --- | --- |
| Push | Toca uma vez e fica na barra de notificações até você responder |
| Alarme | Abre em tela cheia e toca até você responder |
| Os dois | Toca como alarme. Se você só parar o som, a push continua na barra |

Cada item aceita quantos avisos você quiser: antes, na hora ou depois. Um aviso marcado para depois só toca se o item ainda não foi feito.

### Responder a um aviso

| Resposta | O que acontece |
| --- | --- |
| Feito | Registra a hora no histórico e cancela os avisos que faltavam |
| Adiar 10 min | Chama de novo em 10 minutos |
| Parar o som | Silencia. O item continua sem confirmação |
| Pular hoje | Sai do dia sem contar como feito |

### Não pode faltar

Um item marcado como **Não pode faltar** insiste. Sem resposta, ele chama de novo depois de 10, 20 e 30 minutos. O intervalo e o número de vezes podem ser mudados.

O aviso repetido pergunta **Já fez?** em vez de mandar fazer. Isso evita repetir algo que você fez e esqueceu de marcar.

### Vários ao mesmo tempo

Itens do mesmo minuto tocam em um alarme só. A tela lista todos, com **Feito** para cada um e **Feito para todos**.

### A lista de avisos

**Listas**, na aba **Avisos**, mostra tudo o que vai tocar, em ordem, com a origem de cada aviso. É também onde ficam os avisos avulsos.

### O que pode impedir um aviso

- **Permissão desligada:** o app avisa ao salvar e mostra o botão para permitir.
- **Não Perturbe:** a push fica em silêncio. O alarme passa, a menos que você o bloqueie nas configurações do aparelho.
- **Celular desligado ou sem bateria:** nada toca. Ao ligar, o app refaz os avisos que ainda estão por vir.

Nenhum aplicativo garante um aviso em qualquer condição. Para o que é realmente crítico, tenha um segundo lembrete fora do celular.

## Hoje

### Agora

O cartão azul mostra uma coisa só. A ordem de escolha é:

1. o foco que está correndo;
2. a atividade que chegou na hora há menos de 30 minutos e ainda não foi marcada;
3. a atividade que está acontecendo, como uma reunião;
4. a tarefa que você deixou em Agora;
5. uma tarefa que cabe antes do próximo horário;
6. o tempo livre até o próximo horário.

### O resto da tela

- **A seguir** mostra os próximos três horários. O dia inteiro fica na Agenda.
- **Falta confirmar** reúne o que passou sem resposta. Na virada do dia, vai para o histórico como **Sem resposta** e sai da tela.
- **Quando der** lista tarefas e atividades sem hora.

O **Modo Essencial**, em Ajustes, deixa só compromissos, tarefas essenciais e o que não pode faltar.

## Agenda

**Dia** mostra rotina, compromissos e tarefas em escala, com os espaços livres. **Semana** e **Mês** servem para achar um dia.

Um compromisso tem começo, fim, trajeto e preparo. Com trajeto ou preparo, o app também avisa a hora de se arrumar e a hora de sair.

Quando um compromisso cai em cima de uma atividade, o app mostra o conflito e oferece **Mudar a hora só hoje** ou **Pular hoje**.

## Tarefas

Só o título é obrigatório. Dia, hora, duração, prioridade, etapas e avisos são opcionais.

- **Começar** inicia um bloco de foco na tarefa.
- **Deixar em Agora** prende a tarefa no cartão azul.
- **Estou travado** pede um primeiro movimento pequeno e começa cinco minutos de foco.
- A **pista** guarda onde você parou e aparece quando você volta.

A duração serve para encaixar a tarefa nos espaços livres. Com tempo registrado em pelo menos três dias, o Histórico compara a duração estimada com a real e sugere outra quando a diferença é de 25% ou mais.

## Foco

| Método | Foco | Pausa |
| --- | --- | --- |
| Pomodoro | 25 min | 5 min, e 15 min a cada quatro blocos |
| Curto | 15 min | 5 min |
| Só 5 min | 5 min | 5 min |
| Longo | 50 min | 10 min |
| Flowtime | Sem limite | 1 min para cada 5 de foco |
| Livre | Sem limite | 5 min |
| Meu tempo | Você escolhe | Você escolhe |

O relógio continua com a tela apagada. A tela mostra o próximo horário do dia, seja da rotina ou de um compromisso.

**Lembrou de outra coisa?** guarda uma anotação sem parar o tempo. Ela fica em **Listas**, na aba **Tarefas**. Ao parar, você pode deixar uma pista e marcar o item como feito. Blocos com menos de 10 segundos não entram no histórico.

## Compras

A **Lista de compras** é para marcar no mercado. **Quero pensar antes** guarda a compra e pergunta de novo em 1 dia, 2 dias, 3 dias ou 1 semana.

## Modo Rua

Antes de sair, combine quanto pode gastar, quanto guardar para a volta, a hora de voltar e um combinado com você. Na rua, toque no valor que gastou e veja quanto ainda dá.

Os lembretes aparecem no intervalo escolhido e perto da volta: 30 minutos antes, 15 minutos antes e na hora. Eles nunca falam de dinheiro nem do combinado. Os avisos da rotina continuam.

## Um minuto

Uma pausa antes de decidir. Escolha **Só quero uma pausa** ou conte o que está acontecendo e responda a uma pergunta por vez. Dá para pular as perguntas.

## Quando o dia sai do plano

- **Estou travado** oferece uma orientação para cada situação, como não conseguir começar ou ter perdido o foco.
- **Meu dia mudou** mostra quanto tempo livre resta até o próximo horário e o que cabe nele. O que tem hora marcada fica onde está. O resto você decide, um por um.

## Histórico

Mostra, por dia, semana ou mês, o tempo de foco, o que foi feito, o que foi adiado e cada registro com a hora. As atividades da rotina mostram a hora planejada e a hora em que você marcou.

No menu do canto, exporte em PDF ou planilha, ou abra **Diário e observações**. O diário guarda humor, energia, sono e uma nota. As observações podem ser escolhidas e exportadas em PDF.

## Ajustes

- **Aparência:** tema claro, escuro ou automático, e as cores do papel de parede.
- **O dia vira às:** 4:00, se você não mudar.
- **Avisos:** permissões, nome nos avisos, dicas às 9:00, 14:00 e 19:00, e o teste de alarme.
- **Proteger a tela:** esconde o app na lista de recentes e bloqueia prints.
- **Cópia de segurança:** um arquivo protegido por uma senha de pelo menos 10 caracteres. Sem a senha, não há como abrir. Cópias feitas na versão 1.1.0 continuam valendo.
- **Ver o tour de novo.**

O widget mostra o que está em Agora e abre **Criar** e **Um minuto**. Segurar o ícone do app mostra atalhos para **Criar**, **Um minuto** e **Vou sair**.

## Como as partes conversam

| Quando você | O app |
| --- | --- |
| marca uma atividade como feita | cancela os avisos dela, registra no histórico e move o que a acompanha |
| cria um compromisso | desconta do tempo livre e mostra o conflito com a rotina |
| dá uma duração a uma tarefa | só a sugere nos espaços em que ela cabe |
| começa um foco | mostra o próximo horário e segura as dicas |
| termina um foco | oferece marcar a tarefa ou a atividade como feita |
| desliga uma rotina no dia | cancela só os avisos dela e libera o espaço |
| reinicia o celular ou muda o fuso | recalcula todos os avisos |

## Regras que não mudam

- Agenda e alarmes são do próprio app. Ele não lê nem escreve no calendário ou no relógio do aparelho.
- Hora, data, duração e dinheiro são escolhidos por toque.
- O app lembra e registra. Ele não cobra, não dá nota e não decide por você.
- O que passou sem resposta não se acumula no dia seguinte.

## Próxima versão

A 1.3.0 liga o resto do app ao dia:

- **Modo Rua** mostra, antes de sair, o que da rotina cai enquanto você estiver fora.
- **Meu dia mudou** empurra o que pode mudar de hora e mantém compromissos e o que não pode faltar.
- **Diário** sugere as horas de sono a partir de Acordar e Dormir.
- **Widget** ganha o botão Feito.
