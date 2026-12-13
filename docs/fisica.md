# Física da linha do tempo

## O que volta no tempo

O servidor mantém uma história independente por jogador. A cada tick ele registra posição, rotação, estado de apoio, movimento horizontal estimado, vida, fome, saturação, ar e presença de veneno e Wither. O cliente só pede o intervalo. As coordenadas e a autorização para cancelar a morte vêm do servidor.

O mundo continua avançando. Um bloco quebrado durante os cinco segundos continua quebrado. Isso impede que a volta recrie um item já jogado no chão ou reverta as ações de outra pessoa. Também significa que um ponto antes seguro pode ter deixado de existir.

## Relógio e memória

Com 20 ticks por segundo, a idade de um registro é a diferença entre o tick atual e o tick gravado. Cinco segundos correspondem a 100 ticks e dez a 200. O histórico guarda no máximo 201 amostras por jogador, contando os dois extremos. Repetir um tick substitui a última amostra. Se o relógio retroceder, a sequência anterior é descartada.

A simulação usa o tempo do mundo. Pausar o mundo pausa o histórico. Em servidor lento, 100 ticks podem levar mais de cinco segundos no relógio de parede. Alterar a velocidade da simulação também muda essa relação.

## Como o destino é escolhido

1. Considere apenas a mesma vida do jogador e a mesma dimensão.
2. Comece na idade pedida. Para o resgate automático, comece em 100 ticks.
3. Descarte momentos no ar, na água, na lava, em fogo, dormindo ou em montaria.
4. Confira a área ocupada pelo corpo em pé no mundo atual. Ela precisa estar carregada, dentro da borda, livre de colisão e de fluidos e longe dos blocos perigosos verificados em `Moment.hazard`.
5. Desloque a caixa de colisão 0,05 bloco para baixo. A presença de colisão com blocos confirma apoio, inclusive em lajes.
6. Se o ponto falhar, examine o imediatamente anterior até 200 ticks. Sem resultado, mantenha a situação atual, inclusive uma eventual morte.

**Exemplo.** Há 5 s, o jogador já estava caindo. Há 5,5 s, ainda pisava numa ponte que acabou de explodir. Há 6 s, estava em terra firme. O resgate escolhe o primeiro ponto que continua válido, mesmo que fique entre dois segundos inteiros.

## Inércia e queda

Para um jogador no chão em dois ticks consecutivos, o deslocamento horizontal observado estima a velocidade. Isso evita depender de um vetor de movimento que pode divergir entre cliente e servidor. Um salto maior que um bloco por tick é tratado como descontinuidade de movimento. O impulso reaplicado é limitado a 0,32 bloco por tick, preservando a direção.

No retorno manual, verificamos também os dois próximos pontos projetados com esse impulso. Uma parede ou um vão cancela a inércia. É uma previsão curta e conservadora. O jogador ainda pode se mover, sofrer empurrões ou perder o chão nos ticks seguintes.

No resgate automático, a velocidade é zerada em todos os eixos. Ambas as formas limpam a distância acumulada de queda e sincronizam a velocidade com o cliente. O trajeto aparece como partículas nas posições amostradas, a cada dez ticks. O corpo vai diretamente ao destino para evitar colisões e dano durante a volta.

A vida positiva é restaurada antes de cancelar a morte. Por 40 ticks o servidor bloqueia dano comum. O histórico é consumido para que o mesmo instante não possa salvar o jogador repetidamente. O comando administrativo de morte continua funcionando.

## Limites e testes

- O resgate não avalia a intenção de criaturas próximas, explosões futuras nem todos os blocos adicionados por outros mods.
- Um retorno manual pode restaurar menos vida ou fome. O inventário não muda. Efeitos positivos não são recriados.
- Uma longa permanência fora do chão, uma mudança de dimensão ou uma segunda queda logo após um retorno podem impedir o resgate.
- Os testes unitários cobrem limites, pausas, expiração, trajetórias, isolamento dos históricos e limites do impulso. O teste de servidor da 26.4 usa um jogador de Sobrevivência simulado, insere amostras de 100 e 200 ticks, verifica o chão e uma obstrução, executa o retorno manual, tenta reutilizá-lo e aplica dano fatal de queda. Também confere a proteção após o resgate. O cliente gráfico e outros mods precisam de validação em um mundo de teste.

## Verificação manual recomendada

Em uma cópia descartável, fique dez segundos em uma plataforma larga, ande em linha reta e use R. Verifique o olhar, o movimento horizontal e a ausência de dano residual. Repita com Agachar + R. Depois remova parte da plataforma, confirme o destino com `/voltar status` e teste uma queda. Repita em Hardcore num mundo novo, sem itens de valor. Confirme que não houve duplicação de itens e que a segunda tentativa imediata não reutiliza o histórico.
