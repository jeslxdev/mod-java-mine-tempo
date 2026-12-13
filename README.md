# Tempo • Minecraft Java com Fabric

Volte à sua posição de **5 a 10 segundos atrás** em Sobrevivência ou Hardcore. O servidor também tenta resgatar você no instante de um dano fatal. O retorno também pode fechar crateras de explosões próximas. Marque um ponto pessoal para voltar a ele a qualquer distância na mesma dimensão.

[Ver o teste com o Creeper e o ponto marcado](https://github.com/jeslxdev/mod-java-mine-tempo/releases/download/v1.1.0/Tempo-Ambiente.mp4)

[Resgate automático](https://github.com/jeslxdev/mod-java-mine-tempo/releases/download/v1.1.0/Tempo-01-Resgate.mp4) · [Queda da ponte](https://github.com/jeslxdev/mod-java-mine-tempo/releases/download/v1.1.0/Tempo-02-Queda.mp4) · [Ponto de retorno](https://github.com/jeslxdev/mod-java-mine-tempo/releases/download/v1.1.0/Tempo-03-Ponto.mp4)

> **Hardcore continua tendo morte permanente.** Sem um ponto seguro no intervalo, a morte acontece normalmente. Teste primeiro em um mundo descartável e faça backup do seu mundo.

## Instalação

1. Instale o [Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 ou superior para a versão exata do jogo.
2. Baixe o [Fabric API](https://modrinth.com/mod/fabric-api/versions) e o [Tempo](https://github.com/jeslxdev/mod-java-mine-tempo/releases) para **a mesma versão**. Escolha apenas um JAR do Tempo.
3. Coloque os dois JARs na pasta `mods` da instância. No Windows, o caminho padrão é `%APPDATA%\.minecraft\mods`.
4. Abra o perfil Fabric e permaneça em chão seguro por pelo menos cinco segundos.

No multiplayer, o servidor precisa do Tempo e do Fabric API. Instale também no cliente para usar o atalho. Em um mundo local, a instalação no cliente já inclui o servidor integrado.

| Minecraft Java | Java do jogo | Fabric API usada na compilação |
| --- | --- | --- |
| 26.4 | 25 | 0.169.3+26.4 |
| 26.3 | 25 | 0.169.0+26.3 |
| 26.2 | 25 | 0.161.1+26.2 |
| 26.1.2 | 25 | 0.155.4+26.1.2 |
| 26.1.1 | 25 | 0.145.4+26.1.1 |
| 26.1 | 25 | 0.145.1+26.1 |
| 1.21.11 | 21 | 0.141.7+1.21.11 |
| 1.21.1 | 21 | 0.116.9+1.21.1 |

## Controles

| Ação | Resultado |
| --- | --- |
| **R** ou `/voltar` | Procura primeiro a posição de 5 segundos atrás. |
| **Agachar + R** (Shift por padrão) | Volta 10 segundos. |
| `/voltar 7` | Escolhe um intervalo inteiro de 5 a 10 segundos. |
| **Agachar + V** ou `/voltar marcar` | Grava ou substitui seu único ponto pessoal. |
| **V** ou `/voltar ponto` | Volta ao ponto. Recarga de 5 minutos após o sucesso. |
| `/voltar ponto status` | Mostra coordenadas ou aviso de outra dimensão e a recarga. |
| `/voltar status` | Verifica o destino atual sem gastar o retorno. |
| Dano fatal | Tenta o resgate automático de 5 segundos, sem precisar apertar uma tecla. |

Você pode remapear **R** e **V** em Opções → Controles. Os comandos funcionam sem permissão de operador. O modo Criativo e o Espectador ficam de fora.

O ponto mais recente que atende ao intervalo solicitado tem preferência. Se o de 5 s estiver obstruído, o mod procura um mais antigo até o limite de 10 s. Pedir 10 s exige um ponto válido exatamente nesse limite. As partículas mostram o caminho percorrido. A barra de ação exibe o tempo efetivo.

A volta restaura posição, direção do olhar, vida, fome, saturação e ar. Ela apaga fogo, congelamento e distância de queda. Veneno e decomposição (Wither) adquiridos depois do ponto escolhido são removidos. O jogador recebe dois segundos de proteção contra dano comum.

## Ambiente e ponto pessoal

**R recupera terreno de explosões.** O servidor acompanha os blocos atingidos a até 12 blocos de um jogador. Ao voltar, ele tenta reconstruir o que explodiu depois do instante escolhido. Isso inclui terra, grama, pedra, vidro e vários tipos de madeira. A lista completa fica em [Terrain.java](src/main/java/dev/jeslx/tempo/Terrain.java). Blocos editados depois, locais ocupados por criaturas, minérios, baús, mecanismos e líquidos ficam de fora. Os itens que esses blocos recuperáveis soltariam ficam retidos por até 10 segundos. Restaurar o bloco consome os itens correspondentes.

O efeito no terreno é compartilhado. Outros jogadores veem a cratera fechar. Inventário, experiência, criaturas, blocos minerados ou colocados manualmente e o relógio do mundo seguem normalmente. O Creeper não reaparece. O comando administrativo `/kill` não ativa o resgate.

**V é um teleporte pessoal.** Marque em chão seguro. O ponto guarda posição e direção do olhar por jogador, em cada mundo. O retorno exige a mesma dimensão e destino seguro, zera o impulso e a queda e reinicia o histórico curto. Vida, fome, efeitos e terreno permanecem como estão. O ponto pode ser usado novamente após 5 minutos reais. Remarcar ou reconectar não zera a recarga. Uma tentativa bloqueada não consome o retorno. O ponto marcado não substitui o resgate automático.

Cada retorno apaga o histórico usado. Reentrar, renascer ou mudar de dimensão também reinicia a gravação. Espere pelo menos cinco segundos em chão seguro para voltar de novo. Uma queda longa, mais de dez segundos nadando ou uma plataforma destruída podem deixar você sem destino.

[Como funciona a física da linha do tempo](docs/fisica.md)

## Compilar e validar

Use JDK 25 e Gradle 9.8.0. Por exemplo, para compilar a versão 26.4 e rodar os testes unitários, execute:

```sh
git clone https://github.com/jeslxdev/mod-java-mine-tempo.git
cd mod-java-mine-tempo
gradle clean build -Pmc=26.4
```

O JAR de instalação fica em `build/libs/tempo-1.1.0+26.4.jar`. Troque o valor de `mc` para outra versão da tabela. Use `clean` ao mudar de versão. O CI usa um ambiente separado por versão.

Para executar também o teste de servidor da 26.4, leia a [EULA do Minecraft](https://www.minecraft.net/eula) e, somente se aceitar, acrescente `-PserverTests`. A opção configura o aceite da EULA para o servidor de testes do Fabric.

Para o teste com cliente gráfico, use um ambiente de teste descartável com suporte gráfico e aceite a mesma EULA antes de executar `gradle runClientGameTest -Pmc=1.21.11 -PclientTests`. Defina `GITHUB_WORKSPACE` para o diretório do projeto e crie a pasta `frames`. O código de teste e a gravação ficam fora do JAR distribuído.

Para gerar novamente os três clipes de demonstração, execute manualmente [a série de testes gráficos](https://github.com/jeslxdev/mod-java-mine-tempo/actions/workflows/series.yml) em `master`. O fluxo disponibiliza os MP4 como artefato de teste e preserva as versões publicadas.

Consulte [as execuções do CI](https://github.com/jeslxdev/mod-java-mine-tempo/actions/workflows/build.yml) para conferir os resultados de cada versão.
