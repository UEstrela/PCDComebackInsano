# Exame Modelo Prático - Programação Concorrente e Distribuída
## ISKahoot 2025/2026 (Foco na Implementação)

**(Duração: 120 minutos)**

Este exame foca-se na análise crítica e extensão do código existente do projeto ISKahoot.

---

### Primeira parte: Análise de Código e Concorrência (Aplicação Prática)

1. **[2,5 valores] Análise de Thread Safety no `ThreadPool`**
   
   Analise a classe `server.ThreadPool` existente no projeto. O campo `activeTasks` é declarado como `volatile`, mas é incrementado (`activeTasks++`) dentro das tasks dos workers.
   
   **Código relevante (`ThreadPool.java`):**
   ```java
   private volatile int activeTasks = 0;
   // ...
   Thread worker = new Thread(() -> {
       while (true) {
           Runnable task = getTask();
           if (task != null) {
               activeTasks++; // Linha problemática
               task.run();
               activeTasks--; // Linha problemática
           }
       }
   });
   ```

   **a)** Explique porque é que o uso de `volatile` **não** é suficiente para garantir a consistência de `activeTasks` neste caso específico, identificando o tipo de condição de corrida que ocorre.
   
   **b)** Reescreva o bloco de código do worker (ou sugira alterações na declaração da variável) para corrigir este problema de forma thread-safe, sem usar `synchronized` excessivo que bloqueie a execução das tarefas.

   > **Dica:** Considere o pacote `java.util.concurrent.atomic`.

2. **[2,5 valores] Consistência de Estado no `GameSession`**

   Na classe `GameSession`, o método `addPlayer` é sincronizado (`synchronized`), protegendo o mapa `players`. No entanto, o método `getScoreboard` **não** é sincronizado e itera sobre `players.values()`.

   **Código relevante (`GameSession.java`):**
   ```java
   // Thread 1 (ClientHandler) chama isto:
   public synchronized boolean addPlayer(Player player) {
       players.put(player.getUsername(), player);
       // ...
   }

   // Thread 2 (Main Loop do Jogo) chama isto (indiretamente via broadcast):
   private List<PlayerScore> getScoreboard() {
       List<PlayerScore> scores = new ArrayList<>();
       for (Player player : players.values()) { // Iteração perigosa
           scores.add(new PlayerScore(...));
       }
       return scores;
   }
   ```

   Explique o que acontecerá (qual a exceção ou comportamento) se um jogador se tentar conectar (`addPlayer`) no exato momento em que o jogo está a enviar a classificação (`getScoreboard`). Apresente uma solução que corrija o problema permitindo leitura concorrente eficiente.

---

### Segunda parte: Implementação de Concorrência

3. **[7 valores] Implementação de `CategoryVotingBarrier`**

   Imagine uma nova funcionalidade no ISKahoot onde, antes de começar o jogo, as equipas devem votar na categoria das perguntas (ex: Desporto, História, Ciência). O jogo só avança quando **todos** os membros de uma equipa votarem, ou quando o tempo expirar. A categoria mais votada da equipa ganha.

   Implemente a classe `CategoryVotingBarrier`.

   **Requisitos:**
   - Deve bloquear a thread de cada jogador até que todos os membros da equipa votem ou ocorra timeout.
   - Deve contabilizar os votos.
   - Quando a barreira quebra, deve calcular a categoria vencedora e retorná-la a todas as threads.
   
   **API Esperada:**
   ```java
   public class CategoryVotingBarrier {
       public CategoryVotingBarrier(int totalMembers);
       
       // Regista o voto e bloqueia.
       // Retorna a categoria vencedora da equipa.
       // Em caso de timeout, retorna "Random".
       public String voteAndAwait(String category, long timeoutMs) throws InterruptedException;
   }
   ```

   **Solução (Esboço):**
   ```java
   public class CategoryVotingBarrier {
       private final int totalMembers;
       private final Map<String, Integer> votes = new HashMap<>(); // Categoria -> Contagem
       private int votersCount = 0;
       private String winningCategory = null;
       private boolean isTimeout = false;

       public CategoryVotingBarrier(int totalMembers) {
           this.totalMembers = totalMembers;
       }

       public synchronized String voteAndAwait(String category, long timeoutMs) throws InterruptedException {
           // 1. Registar voto
           votes.put(category, votes.getOrDefault(category, 0) + 1);
           votersCount++;

           // 2. Verificar se todos votaram
           if (votersCount >= totalMembers) {
               calculateWinner();
               notifyAll();
           } else {
               // 3. Esperar com timeout
               long endTime = System.currentTimeMillis() + timeoutMs;
               while (votersCount < totalMembers && !isTimeout) {
                   long waitTime = endTime - System.currentTimeMillis();
                   if (waitTime <= 0) {
                       isTimeout = true;
                       winningCategory = "Random"; // Fallback
                       notifyAll(); // Acordar todos em caso de timeout
                       break;
                   }
                   wait(waitTime);
               }
           }
           
           return winningCategory;
       }

       private void calculateWinner() {
           String winner = "Random";
           int maxVotes = -1;
           
           for (Map.Entry<String, Integer> entry : votes.entrySet()) {
               if (entry.getValue() > maxVotes) {
                   maxVotes = entry.getValue();
                   winner = entry.getKey();
               }
           }
           winningCategory = winner;
       }
   }
   ```

---

### Terceira parte: Programação em Rede

4. **[8 valores] Implementação de Expulsão de Jogadores ("Kick")**

   Como administrador do servidor, pretende ter o poder de expulsar jogadores que tenham nomes impróprios. Implemente a lógica necessária no servidor para processar uma mensagem `KickPlayerMessage`.

   **Cenário:**
   - O `ServerMessageHandlers` recebe uma mensagem `KickPlayerMessage(String targetUsername)`.
   - Deve aceder à `GameSession` para remover o jogador.
   - Deve fechar a conexão TCP desse jogador específico.
   - Deve notificar todos os outros jogadores que "Fulaninho foi expulso".

   **Tarefas:**
   
   **a) (3 val)** Atualize a classe `GameSession` (adicionando o método `kickPlayer`) para remover o jogador das estruturas de dados (`players`, `teams`) e fechar a sua `ClientConnection`.

   **b) (5 val)** Implemente o handler no `ServerMessageHandlers` que utiliza o método acima e faz o broadcast da notificação.

   **Solução (Esboço):**

   **a) No `GameSession.java`:**
   ```java
   public synchronized void kickPlayer(String username) {
       // 1. Remover do mapa de jogadores
       Player p = players.remove(username);
       if (p != null) {
           Team t = teams.get(p.getTeamId());
           if (t != null) t.removePlayer(p);
       }
       
       // 2. Fechar conexão
       ClientConnection conn = clientConnections.remove(username);
       if (conn != null) {
           // Enviar mensagem de aviso antes de fechar 
           try {
               conn.send(new ErrorMessage("Foste expulso do jogo."));
               conn.disconnect(); 
           } catch (Exception e) { e.printStackTrace(); }
       }
   }
   ```

   **b) No `ServerMessageHandlers.java`:**
   ```java
   // Dentro do switch message type
   if (message instanceof KickPlayerMessage) {
       KickPlayerMessage kickMsg = (KickPlayerMessage) message;
       String payload = kickMsg.getTargetUsername();
       
       // Assumindo que temos acesso a 'session' neste contexto
       // (Dependendo da arquitetura, pode ser via parametro ou Singleton)
       // Exemplo:
       // GameSession session = this.gameSession; 
       
       if (session != null) {
           // Executar o kick
           session.kickPlayer(payload);
           
           // Notificar restantes via broadcast
           // (O metodo broadcast envia para todos os conectados no mapa clientConnections)
           session.broadcast(new NotificationMessage("O jogador " + payload + " foi expulso."));
       }
   }
   ```
