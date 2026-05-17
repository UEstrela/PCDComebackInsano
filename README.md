## Membros

Hugo Serra 105054<br>
Tiago Estrela 123285<br>

## Descrição do Projeto

ISKahoot é um jogo de perguntas e respostas no estilo Kahoot, desenvolvido em Java como projeto de Programação Concorrente e Distribuída (PCD). Implementa arquitetura cliente-servidor com múltiplas threads, sincronização avançada e comunicação via sockets.

## Estrutura do Projeto

O projeto segue uma arquitetura **Cliente-Servidor** e está organizado nos seguintes pacotes:

```
src/
├── client/                    # Aplicação Cliente (Jogadores)
│   ├── ClientMain.java        # Ponto de entrada do cliente console
│   ├── GUIClient.java         # Cliente com interface gráfica
│   ├── ServerConnection.java  # Lógica de conexão e comunicação com servidor
│   ├── GameScreenPanel.java   # Painel do jogo (Swing)
│   ├── WaitingRoomPanel.java  # Painel de sala de espera
│   ├── ScoreBoardPanel.java   # Painel do placar
│   ├── LogoPanel.java         # Painel do logo
│   └── handlers/              # Handlers para mensagens do cliente
│       ├── ConnectedHandler.java
│       └── GamePacketHandler.java
│
├── server/                    # Servidor (Controlo do Jogo)
│   ├── ServerMain.java        # Ponto de entrada do servidor
│   ├── ClientThread.java      # Thread dedicada por cliente
│   ├── GameSession.java       # Gestão de uma sessão de jogo
│   ├── GameSessionManager.java # Gestão de múltiplas sessões
│   ├── ServerConsoleThread.java # Interface de consola do servidor
│   ├── ClientConnection.java  # Conexão de cliente no servidor
│   ├── ThreadPool.java        # Pool de threads personalizado
│   ├── handlers/              # Handlers para mensagens do servidor
│   │   ├── JoinHandler.java
│   │   ├── AnswerHandler.java
│   │   └── DisconnectHandler.java
│   └── sync/                  # Mecanismos de sincronização próprios
│       ├── ModifiedCountdownLatch.java
│       ├── TeamBarrier.java
│       ├── CustomTeamBarrier.java
│       └── BarrierAction.java
│
├── model/                     # Entidades e Estrutura de Dados
│   ├── GameState.java         # Estado central do jogo
│   ├── Player.java            # Dados de um jogador
│   ├── Team.java              # Dados de uma equipa
│   ├── Question.java          # Representação de uma pergunta
│   ├── Quiz.java              # Conjunto de perguntas
│   └── QuizRoot.java          # Raiz do JSON de perguntas
│
├── shared/                    # Classes compartilhadas cliente/servidor
│   ├── Message.java           # Classe base para mensagens
│   ├── MessageDispatcher.java # Dispatcher de mensagens
│   ├── MessageHandler.java    # Interface para handlers
│   ├── JoinMessage.java       # Mensagem de join
│   ├── AnswerMessage.java     # Mensagem de resposta
│   ├── QuestionMessage.java   # Mensagem de pergunta
│   ├── ScoreboardMessage.java # Mensagem do placar
│   ├── GameOverMessage.java   # Mensagem de fim de jogo
│   ├── StartGameMessage.java  # Mensagem de início
│   ├── ConnectedMessage.java  # Mensagem de conexão
│   ├── DisconnectMessage.java # Mensagem de desconexão
│   ├── ErrorMessage.java      # Mensagem de erro
│   ├── WelcomeMessage.java    # Mensagem de boas-vindas
│   └── PlayerScore.java       # Dados do placar
│

```

## Como Correr

### Pré-requisitos

- Java 11 ou superior
- Ficheiro `gson-2.8.6.jar` na raiz do projeto (já incluído)
- Ficheiro `quizzes.json` na raiz do projeto (já incluído)

---

### 1. Compilar

A partir da raiz do projeto:

```bash
javac -encoding UTF-8 -cp "gson-2.8.6.jar" -sourcepath src -d out $(find src -name "*.java")
```

**Windows (PowerShell):**
```powershell
javac -encoding UTF-8 -cp "gson-2.8.6.jar" -sourcepath src -d out (Get-ChildItem -Recurse src -Filter "*.java" | Select-Object -ExpandProperty FullName)
```

---

### 2. Lançar o Servidor

O servidor não recebe argumentos. Fica à escuta na **porta 12345**.

```bash
java -cp "out;gson-2.8.6.jar" server.ServerMain
```

> No Linux/macOS usar `:` em vez de `;` no classpath:
> ```bash
> java -cp "out:gson-2.8.6.jar" server.ServerMain
> ```

O servidor apresenta uma **TUI (interface de texto)** com os seguintes comandos:

| Comando | Descrição |
|---------|-----------|
| `new <numEquipas> <jogadoresPorEquipa> <numPerguntas>` | Cria um novo jogo e gera um código |
| `list` | Lista os jogos ativos e o seu estado |
| `exit` | Encerra o servidor |

**Exemplo:**
```
> new 2 1 5
Created game: 1
Waiting for 2 players to join...
```

---

### 3. Lançar os Clientes

Cada jogador corre o cliente com os seguintes argumentos:

```
java -cp "out;gson-2.8.6.jar" client.GUIClient <IP> <Porto> <CódigoJogo> <IdEquipa> <Username>
```

| Argumento | Descrição |
|-----------|-----------|
| `IP` | Endereço do servidor (ex: `localhost`) |
| `Porto` | Porto do servidor (`12345`) |
| `CódigoJogo` | Código gerado pelo comando `new` (ex: `1`) |
| `IdEquipa` | Número da equipa (ex: `1` ou `2`) |
| `Username` | Nome único do jogador |

**Exemplo — 2 jogadores (um por equipa):**
```bash
# Jogador A — Equipa 1
java -cp "out;gson-2.8.6.jar" client.GUIClient localhost 12345 1 1 PlayerA

# Jogador B — Equipa 2
java -cp "out;gson-2.8.6.jar" client.GUIClient localhost 12345 1 2 PlayerB
```

O jogo começa **automaticamente** assim que todos os jogadores previstos entrarem.

---

### Exemplo completo passo a passo

```
# Terminal 1 — Servidor
java -cp "out;gson-2.8.6.jar" server.ServerMain
> new 2 1 5          ← cria jogo com 2 equipas, 1 jogador por equipa, 5 perguntas
Created game: 1

# Terminal 2 — Jogador A
java -cp "out;gson-2.8.6.jar" client.GUIClient localhost 12345 1 1 Alice

# Terminal 3 — Jogador B  (o jogo começa quando este entra)
java -cp "out;gson-2.8.6.jar" client.GUIClient localhost 12345 1 2 Bob
```
