# Exame Modelo - Programação Concorrente e Distribuída
## ISKahoot 2025/2026

**(Duração: 120 minutos)**

---

### Primeira parte: Questões Teóricas
*As respostas devem ser breves, não contendo mais de 100 palavras cada.*

1. **[1,5 valores]** O projeto ISKahoot utiliza uma `ThreadPool` no servidor para gerir tarefas assíncronas. Explique o que é uma ThreadPool, qual a sua principal vantagem em relação à criação de threads por tarefa (`new Thread().start()`), e dê um exemplo de uma situação no jogo onde o seu uso **não** seria adequado.

2. **[1,5 valores]** No contexto da sincronização em Java, descreva o comportamento do método `notify()` quando invocado sobre um objeto monitor. O que acontece se:
   a) Não houver threads à espera?
   b) Houver múltiplas threads em `wait()`?

3. **[1,5 valores]** O método `join()` da classe `Thread` é frequentemente usado para coordenar a terminação de threads. Explique o que acontece à thread que invoca `t.join()`, e como esta recupera a execução.

---

### Segunda parte: Concorrência

4. **[7 valores]** Considere a lógica de jogo do ISKahoot. Durante uma sessão, o servidor deve aguardar que todos os jogadores de uma equipa submetam a sua resposta antes de calcular a pontuação da equipa ou avançar a ronda.
   
   Admita que existe o método `server.GameSession.processTeamAnswers(Team team)`, que deve bloquear até que todos os membros da equipa tenham respondido ou o tempo limite expire.
   
   Implemente este método utilizando um objeto auxiliar `TeamAnswerBarrier` (cuja API se descreve abaixo).
   
   Se não conseguir aplicar a barreira, pode apresentar outra solução que não a use.

   **API da classe `TeamAnswerBarrier`:**
   ```java
   class TeamAnswerBarrier {
       // Regista uma resposta de um jogador.
       // Retorna true se foi a última resposta necessária para quebrar a barreira.
       boolean submitAnswer(String username);
       
       // Bloqueia até que todas as respostas sejam submetidas ou timeout (ms).
       // Lança InterruptedException se interrompido.
       // Retorna true se completou com sucesso, false se houve timeout.
       boolean await(long timeoutMs) throws InterruptedException;
   }
   ```

   **Assuma as seguintes variáveis disponíveis na classe `GameSession`:**
   ```java
   // Mapa de barreiras por equipa
   Map<Team, TeamAnswerBarrier> teamBarriers; 
   ```

   **Solução:**
   ```java
   public void processTeamAnswers(Team team, long roundDuration) {
       TeamAnswerBarrier barrier = teamBarriers.get(team);
       if (barrier == null) return;

       System.out.println("A aguardar respostas da equipa " + team.getName());

       try {
           // O servidor usa o await para esperar pela equipa
           boolean success = barrier.await(roundDuration);
           
           if (success) {
               System.out.println("Todos responderam a tempo!");
               // Lógica de cálculo de pontuação (simplificada)
               calculateScores(team);
           } else {
               System.out.println("Timeout: Nem todos responderam.");
           }
           
       } catch (InterruptedException e) {
           System.err.println("Processamento interrompido.");
           Thread.currentThread().interrupt();
       }
   }
   ```

5. **[1,5 valores]** Implemente a classe `TeamAnswerBarrier` descrita no exercício anterior.
   
   Esta classe deve funcionar como um ponto de sincronização. Deve manter a contagem de quantos jogadores faltam responder e libertar a thread que está no `await()` quando o contador chegar a zero ou o tempo expirar.

   ```java
   public class TeamAnswerBarrier {
       private final int totalMembers;
       private int answersReceived = 0;
       
       public TeamAnswerBarrier(int totalMembers) {
           this.totalMembers = totalMembers;
       }

       public synchronized boolean submitAnswer(String username) {
           answersReceived++;
           if (answersReceived >= totalMembers) {
               notifyAll(); // Acorda quem está à espera no await
               return true;
           }
           return false;
       }

       public synchronized boolean await(long timeoutMs) throws InterruptedException {
           long endTime = System.currentTimeMillis() + timeoutMs;
           
           while (answersReceived < totalMembers) {
               long waitTime = endTime - System.currentTimeMillis();
               if (waitTime <= 0) {
                   return false; // Timeout
               }
               wait(waitTime);
           }
           return true; // Sucesso
       }
   }
   ```

---

### Terceira parte: Programação em Rede

6. **[7 valores]** Implemente uma funcionalidade de **"Modo Espetador"** para o ISKahoot.
   
   O objetivo é permitir que um cliente especial (Espetador) se conecte ao servidor numa porta específica (ex: 9090) e receba atualizações em tempo real do Top 3 equipas.
   
   **Requisitos Servidor (`SpectatorServer`):**
   - Deve aceitar conexões numa thread separada para não bloquear o jogo.
   - Deve manter uma lista de espetadores conectados.
   - Deve ter um método `broadcastTop3(List<TeamScore> scores)` que envia a lista para todos os espetadores.

   **Requisitos Cliente (`SpectatorClient`):**
   - Conecta-se ao servidor e fica num loop infinito a ler a lista de scores.
   - Sempre que recebe a lista, imprime o Top 3 na consola.

   Esboce a implementação das classes `SpectatorServer` e `SpectatorClient`. Assuma que `TeamScore` é serializável.

   **Solução (Esboço):**

   ```java
   // --------- SERVIDOR ---------
   public class SpectatorServer {
       private int port = 9090;
       private List<ObjectOutputStream> clients = Collections.synchronizedList(new ArrayList<>());
       
       public void start() {
           new Thread(() -> {
               try (ServerSocket ss = new ServerSocket(port)) {
                   while (true) {
                       Socket s = ss.accept();
                       ObjectOutputStream out = new ObjectOutputStream(s.getOutputStream());
                       clients.add(out);
                       System.out.println("Novo espetador conectado.");
                   }
               } catch (IOException e) { e.printStackTrace(); }
           }).start();
       }

       public void broadcastTop3(List<TeamScore> scores) {
           synchronized (clients) {
               Iterator<ObjectOutputStream> it = clients.iterator();
               while (it.hasNext()) {
                   try {
                       ObjectOutputStream out = it.next();
                       out.writeObject(scores);
                       out.flush();
                   } catch (IOException e) {
                       it.remove(); // Remove cliente desconectado
                   }
               }
           }
       }
   }

   // --------- CLIENTE ---------
   public class SpectatorClient {
       public static void main(String[] args) {
           try (Socket s = new Socket("localhost", 9090);
                ObjectInputStream in = new ObjectInputStream(s.getInputStream())) {
               
               System.out.println("Conectado ao modo Espetador.");
               
               while (true) {
                   List<TeamScore> scores = (List<TeamScore>) in.readObject();
                   System.out.println("\n--- TOP 3 ---");
                   for (TeamScore score : scores) {
                       System.out.println(score);
                   }
               }
           } catch (Exception e) {
               e.printStackTrace();
           }
       }
   }
   ```
