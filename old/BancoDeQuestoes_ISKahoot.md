# Banco de Questões - ISKahoot PCD 2025/2026

Este documento contém um conjunto de questões modelo focadas na implementação específica do projeto ISKahoot.

---
## Grupo I: Questões Teóricas
*Responda brevemente (max 100 palavras).*

1. **[1,5 valores] Gestão de Sessões (Singleton)**
   Analise a classe `server.GameSessionManager`. Esta classe utiliza o padrão **Singleton** (método `getInstance()`).
   Explique qual o objetivo deste padrão neste contexto específico. O que aconteceria à consistência dos dados (ex: registo de usernames, identificação de sessões) se criássemos múltiplas instâncias desta classe no mesmo servidor?

2. **[1,5 valores] Visibilidade de Variáveis (Volatile)**
   Na classe `server.GameSession`, as variáveis `gameStarted` e `gameEnded` são declaradas como `volatile`.
   Explique para que serve a keyword `volatile` em Java. Se a removêssemos nestas variáveis, que problema poderia ocorrer quando uma thread (ex: `ClientThread`) tentasse ler o estado do jogo alterado por outra (ex: `GameSession` main loop)?

3. **[1,5 valores] Gestão de Recursos de Rede**
   No método `main` da classe `ServerMain`, o `ServerSocket` é instanciado dentro de um bloco *try-with-resources* (`try (ServerSocket ss = ...) { ... }`).
   Qual a vantagem desta construção em comparação com um bloco `try-catch` tradicional? O que garante o Java em relação à porta 12345 quando o servidor termina (mesmo que por erro)?

4. **[1,5 valores] Serialização de Objetos**
   O projeto utiliza `ObjectOutputStream` para trocar mensagens (`Message`). Se tentarmos enviar a mesma instância de um objeto `Question` duas vezes para o mesmo cliente, mas alterarmos o texto da pergunta entre os dois envios, o cliente receberá a versão atualizada na segunda vez? Justifique com base no funcionamento do *cache* de referências do `ObjectOutputStream`.

---
## Grupo II: Concorrência

5. **[7 valores] Funcionalidade "Vote to Skip" (Votação para Saltar Pergunta)**
   
   Pretende-se implementar uma funcionalidade onde, se a maioria dos jogadores (> 50%) votar para saltar a pergunta atual, o temporizador da ronda termina imediatamente.
   
   Considere que existe um objeto partilhado `SkipManager` na `GameSession`.
   
   Implemente a classe `SkipManager` com os seguintes requisitos:
   - Deve saber o número total de jogadores ativos.
   - Deve ter um método `voteToSkip(String username)` que regista o voto.
   - Quando a maioria for atingida, deve "acordar" a thread principal do jogo que está à espera no temporizador.
   - Deve ser *Thread-Safe*.
   
   **Sugestão:** Utilize o método `wait/notify` ou `CountDownLatch`. Lembre-se que o método `handleIndividualRound` na `GameSession` está bloqueado num `Latch.await()`. Como poderia adaptar isto para ser interrompido pelos votos?

   **Solução (Esboço):**
   ```java
   public class SkipManager {
       private final int totalPlayers;
       private Set<String> voters = new HashSet<>();
       private ModifiedCountdownLatch roundLatch; // Referência para o latch da ronda atual

       public SkipManager(int totalPlayers, ModifiedCountdownLatch roundLatch) {
           this.totalPlayers = totalPlayers;
           this.roundLatch = roundLatch;
       }

       public synchronized void voteToSkip(String username) {
           if (voters.contains(username)) return;
           
           voters.add(username);
           int votesNeeded = (totalPlayers / 2) + 1;
           
           System.out.println("Voto Skip: " + voters.size() + "/" + votesNeeded);

           if (voters.size() >= votesNeeded) {
               System.out.println("Maioria atingida. Saltando pergunta...");
               // Força o latch a chegar a zero, desbloqueando a GameSession
               while (roundLatch.getCount() > 0) {
                   roundLatch.countdown();
               }
           }
       }
   }
   ```

6. **[1,5 valores] Race Condition na Pontuação**
   Considere a classe `Player`. Se tivermos dois tipos de eventos a ocorrer simultaneamente que dão pontos:
   1. Responder corretamente (Thread do Jogo).
   2. Apanhar um "PowerUp" aleatório (Thread de Eventos assíncronos).
   
   Se o método `addScore(int points)` for:
   ```java
   public void addScore(int points) {
       this.currentScore += points;
   }
   ```
   Indique uma sequência de execução onde pontos, podem ser perdidos. Reescreva o método para corrigir o problema sem usar locks explícitos (dic: `synchronized`).

---
## Grupo III: Programação em Rede

7. **[7 valores] Sistema de Chat de Equipa (Team Chat)**
   
   Implemente uma funcionalidade que permita aos jogadores enviarem mensagens de texto apenas para os membros da sua equipa.
   
   **Requisitos Servidor:**
   - Adicionar suporte a um novo tipo de mensagem: `TeamChatMessage(String sender, String content)`.
   - Quando o servidor recebe esta mensagem de um cliente, deve identificar a equipa desse cliente.
   - Deve reencaminhar a mensagem **apenas** para as `ClientConnection` dos outros membros dessa mesma equipa.

   **Implemente o método na classe `GameSession`:**
   ```java
   public void handleTeamChat(String username, String content);
   ```
   *Assuma que tem acesso aos mapas `players` e `clientConnections`.*

   **Solução:**
   ```java
   public void handleTeamChat(String senderUsername, String content) {
       Player sender = players.get(senderUsername);
       if (sender == null) return;

       String teamId = sender.getTeamId();
       Team team = teams.get(teamId);
       
       if (team != null) {
           TeamChatMessage msg = new TeamChatMessage(senderUsername, content);
           
           synchronized(this) { // Proteção para acesso a clientConnections
                for (Player p : team.getPlayers()) {
                    // Não enviar para o próprio (opcional)
                    if (p.getUsername().equals(senderUsername)) continue;

                    ClientConnection conn = clientConnections.get(p.getUsername());
                    if (conn != null && conn.isRunning()) {
                        try {
                            conn.send(msg);
                        } catch (Exception e) {
                            System.err.println("Falha ao enviar chat para " + p.getUsername());
                        }
                    }
                }
           }
       }
   }
   ```

8. **[7 valores] Reconexão de Cliente (Robustez)**
   
   Atualmente, se um cliente perde a conexão, é removido. Desenhe (não precisa implementar tudo, apenas a lógica) um protocolo de **Reconexão**.
   
   1. O que deve o cliente enviar ao reconectar para provar que é ele (ex: `ReconnectMessage(token)`)?
   2. O que deve o servidor guardar para permitir isto (ex: não remover logo o `Player` da sessão, apenas marcar como `offline`)?
   3. Esboce as alterações no método `ServerMain` ou `ClientThread` para lidar com um pedido de reconexão em vez de um novo login.

   **Resposta Tópica:**
   - **Protocolo:** Cliente gera um UUID no primeiro login. Se a net falhar, tenta nova socket e envia `ReconnectMessage(UUID)`.
   - **Servidor:** Mantém `Map<String, GameSession> disconnectedPlayers`. Se receber `ReconnectMessage` válido, restaura a `ClientConnection` na `GameSession` existente em vez de criar novo jogador.
   - **Fluxo:** Recebe Socket -> Lê primeira mensagem. Se for `JoinMessage` -> Novo fluxo. Se for `ReconnectMessage` -> Busca sessão antiga e reconecta streams.
