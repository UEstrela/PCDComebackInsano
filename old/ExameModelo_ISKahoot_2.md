# Exame Modelo 2 - Programação Concorrente e Distribuída
## ISKahoot 2025/2026

**(Duração: 120 minutos)**

---

### Primeira parte: Questões Teóricas
*As respostas devem ser breves, não contendo mais de 100 palavras cada.*

1. **[1,5 valores]** Observe a implementação da classe `ThreadPool` no projeto. Se um dos workers lançar uma `RuntimeException` não tratada durante a execução de uma tarefa, o que acontece a essa thread worker? Como é que o Java `ExecutorService` lida tipicamente com esta situação de forma diferente da implementação simples apresentada?

2. **[1,5 valores]** Considere o seguinte excerto de código:
   ```java
   public synchronized void info() { ... }
   public static synchronized void stats() { ... }
   ```
   É possível que duas threads executem simultaneamente o método `info()` e o método `stats()` na mesma instância de objeto? Justifique.

3. **[1,5 valores]** Qual a diferença fundamental entre usar `notify()` e `notifyAll()`? Dê um exemplo prático no contexto do `CustomTeamBarrier` onde usar `notify()` em vez de `notifyAll()` poderia causar um problema de *liveness* (bloqueio eterno).

---

### Segunda parte: Concorrência

4. **[7 valores]** No modo de jogo individual do ISKahoot, pretende-se adicionar um **bónus de rapidez** apenas para o **primeiro** jogador a responder corretamente a cada pergunta.
   
   Implemente a classe `FirstAnswerBuzzer` para gerir esta funcionalidade.
   
   **Requisitos:**
   - O método `tryClaimBonus()` deve ser atómico: apenas o primeiro jogador a chamar este método para uma dada pergunta deve receber `true`; todos os seguintes recebem `false`.
   - O buzzer deve poder ser reiniciado (`reset()`) para a próxima pergunta.
   - A solução deve ser *Thread-Safe*.

   **API da classe `FirstAnswerBuzzer`:**
   ```java
   class FirstAnswerBuzzer {
       // Tenta reclamar o bónus. 
       // Retorna true se for o primeiro a chamar este método desde o último reset.
       boolean tryClaimBonus();
       
       // Reinicia o estado para permitir um novo vencedor.
       void reset();
   }
   ```

   **Integração (Exemplo):**
   ```java
   // Variável partilhada na GameSession
   FirstAnswerBuzzer buzzer = new FirstAnswerBuzzer();

   // No método playerAnswered:
   public void playerAnswered(Player player, boolean isCorrect) {
       if (isCorrect) {
           if (buzzer.tryClaimBonus()) {
               player.addScore(500); // Bónus
               System.out.println("Bónus atribuído a " + player.getUsername());
           }
           // ... lógica normal de pontuação ...
       }
   }
   ```

   **Solução:**
   ```java
   public class FirstAnswerBuzzer {
       private boolean claimed = false;

       public synchronized boolean tryClaimBonus() {
           if (!claimed) {
               claimed = true;
               return true;
           }
           return false;
       }

       public synchronized void reset() {
           claimed = false;
       }
   }
   ```
   *(Nota: Uma solução usando `AtomicBoolean` também é válida e até preferível em cenários reais, mas `synchronized` é suficiente e clássico para esta disciplina.)*

5. **[1,5 valores]** Suponha agora que queremos limitar o tempo de resposta global. Implemente um método `waitForFirstOrTimeout(long timeoutMs)` na classe `FirstAnswerBuzzer` que bloqueia a thread chamadora até que alguém reclame o bónus OU o tempo expire.

   ```java
   public synchronized boolean waitForFirstOrTimeout(long timeoutMs) throws InterruptedException {
       long endTime = System.currentTimeMillis() + timeoutMs;
       
       while (!claimed) {
           long waitTime = endTime - System.currentTimeMillis();
           if (waitTime <= 0) {
               return false; // Timeout, ninguém respondeu rápido
           }
           wait(waitTime);
       }
       return true; // Alguém reclamou o bónus
   }
   // Nota: O método tryClaimBonus teria de chamar notifyAll() ao alterar 'claimed' para true.
   ```

---

### Terceira parte: Programação em Rede

6. **[7 valores]** O administrador do servidor necessita de uma ferramenta para expulsar jogadores ("kick") que estejam a ter comportamento inadequado.
   
   Implemente a lógica de rede para processar um comando de administração especial. O servidor deve escutar numa porta de administração (ex: 9999). Quando recebe uma string com o formato `KICK <username>`, deve desconectar esse jogador imediatamente.

   **Assuma que existe o método:** `server.GameSession.removeClientConnection(String username)` que fecha a socket e remove o jogador.

   Implemente a classe `AdminServerThread` que corre em paralelo no servidor.

   **Solução (Esboço):**

   ```java
   public class AdminServerThread extends Thread {
       private final int ADMIN_PORT = 9999;
       private GameSession session;

       public AdminServerThread(GameSession session) {
           this.session = session;
       }

       @Override
       public void run() {
           try (ServerSocket ss = new ServerSocket(ADMIN_PORT)) {
               System.out.println("Admin console listening on port " + ADMIN_PORT);
               
               while (true) {
                   try (Socket adminSocket = ss.accept();
                        BufferedReader in = new BufferedReader(
                            new InputStreamReader(adminSocket.getInputStream()));
                        PrintWriter out = new PrintWriter(adminSocket.getOutputStream(), true)) {
                       
                       String command = in.readLine();
                       if (command != null && command.startsWith("KICK ")) {
                           String username = command.substring(5).trim();
                           
                           // Verificar se jogador existe (opcional)
                           if (session.getPlayer(username) != null) {
                               session.removeClientConnection(username);
                               // Nota: removeClientConnection deve garantir thread-safety
                               out.println("OK: " + username + " kicked.");
                               System.out.println("Admin kicked player: " + username);
                           } else {
                               out.println("ERROR: Player not found.");
                           }
                       } else {
                           out.println("ERROR: Invalid command.");
                       }
                   } catch (IOException e) {
                       e.printStackTrace();
                   }
               }
           } catch (IOException e) {
               e.printStackTrace();
           }
       }
   }
   ```
