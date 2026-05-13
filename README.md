## Membros

Martim Freitas 123306<br>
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

