# Banco de Questões - Grupo II: Concorrência
## ISKahoot PCD 2025/2026

Este documento foca-se exclusivamente em exercícios de **Concorrência**, com soluções completas.

---

### Questão 1: Análise de Deadlock [7 valores]

Considere que na classe `GameSession` e `Player` existem os seguintes métodos sincronizados:

**GameSession.java:**
```java
public synchronized void updateScores() {
    // ... lógica ...
    for (Player p : players.values()) {
        p.sendScoreUpdate(); // Chama método sincronizado de Player
    }
}
```

**Player.java:**
```java
public synchronized void sendScoreUpdate() {
    // ... envia info pela socket ...
    try {
        // Log da pontuação no histórico da Sessão
        session.logPlayerAction(this.username, "Score Updated"); 
    } catch (Exception e) {}
}
```

**GameSession.java (cont):**
```java
public synchronized void logPlayerAction(String username, String action) {
    System.out.println("Log: " + username + " - " + action);
}
```

**a)** Identifique e explique o problema de **Deadlock** que pode ocorrer entre duas threads: T1 (executando `updateScores`) e T2 (executando `sendScoreUpdate` diretamente, por exemplo, após uma resposta).
**b)** Reescreva os métodos necessários para eliminar o Deadlock, mantendo a thread-safety dos dados.

**Solução:**

**a)** O Deadlock ocorre porque temos uma dependência cíclica de locks (Hold and Wait):
1. **T1 (GameSession):** Adquire o lock de `GameSession` (em `updateScores`). Tenta adquirir o lock de `Player` (chamando `p.sendScoreUpdate()`).
2. **T2 (Player):** Adquire o lock de `Player` (em `sendScoreUpdate`). Tenta adquirir o lock de `GameSession` (chamando `session.logPlayerAction()`).
Se T1 e T2 executarem simultaneamente, cruzam-se e ficam bloqueadas eternamente.

**b)** Solução (Open Calls ou Reordenação):
A melhor abordagem é evitar chamar métodos alienígenas (de outros objetos) dentro de blocos sincronizados, ou garantir sempre a mesma ordem. Uma solução simples é usar "Open Calls" (copiar dados e executar fora do bloco synchronized).

```java
// Em GameSession
public void updateScores() {
    List<Player> playersCopy;
    synchronized(this) {
        playersCopy = new ArrayList<>(players.values());
    }
    // Fora do lock da Session
    for (Player p : playersCopy) {
        p.sendScoreUpdate(); 
    }
}

// Em Player
public void sendScoreUpdate() {
    GameSession localSession;
    synchronized(this) {
        // ... lógica de envio ...
        localSession = this.session;
    }
    // Fora do lock do Player
    localSession.logPlayerAction(this.username, "Score Updated");
}
```

---

### Questão 2: Sala de Espera (CyclicBarrier) [7 valores]

Antes de começar o jogo, todos os jogadores ligados devem marcar que estão "Prontos" (`Ready`). O jogo só deve iniciar (o método `waitForAllReady()` deve retornar) quando **todos** os jogadores conectados tiverem sinalizado.

Se um novo jogador se conectar enquanto se espera, o número de jogadores necessários aumenta. Se alguém se desconectar, diminui.

Implemente a classe `LobbyBarrier`.

**Requisitos:**
- `playerReady(String username)`: Marca jogador como pronto.
- `await()`: Bloqueia até que `readyCount == connectedCount`.
- `playerJoined()` / `playerLeft()`: Ajusta o total necessário.
- Deve lidar com *spurious wakeups*.

**Solução:**

```java
public class LobbyBarrier {
    private int connectedCount = 0;
    private Set<String> readyPlayers = new HashSet<>();

    public synchronized void playerJoined() {
        connectedCount++;
        notifyAll(); // Estado mudou, reavaliar condições
    }

    public synchronized void playerLeft(String username) {
        connectedCount--;
        readyPlayers.remove(username);
        notifyAll(); // Pode ter desbloqueado o jogo se era o único que faltava
    }

    public synchronized void playerReady(String username) {
        readyPlayers.add(username);
        notifyAll();
    }

    public synchronized void await() throws InterruptedException {
        // Condição de guarda: Esperar enquanto (há jogadores E nem todos estão prontos)
        // Se não houver jogadores (0), também pode esperar ou arrancar, depende da regra. 
        // Assumimos que precisa de pelo menos 1 jogador.
        while (connectedCount == 0 || readyPlayers.size() < connectedCount) {
            wait();
        }
    }
}
```

---

### Questão 3: Leilão de Pistas (ReadWriteLock) [7 valores]

Durante a pergunta, os jogadores podem consultar a "Dica Atual" (Hint). O servidor só atualiza a dica de x em x segundos.
Muitos jogadores leem a dica (`getHint()`), mas apenas o servidor a escreve (`updateHint()`). 
Para otimizar a performance e evitar bloquear leitores desnecessariamente, use um `ReadWriteLock`.

Implemente a classe `HintManager`.

**Solução:**

```java
import java.util.concurrent.locks.*;

public class HintManager {
    private String currentHint = "Aguarde...";
    private final ReadWriteLock rwLock = new ReentrantReadWriteLock();
    private final Lock connectedLock = rwLock.readLock();
    private final Lock writeLock = rwLock.writeLock();

    public String getHint() {
        connectedLock.lock();
        try {
            return currentHint;
        } finally {
            connectedLock.unlock();
        }
    }

    public void updateHint(String newHint) {
        writeLock.lock();
        try {
            this.currentHint = newHint;
        } finally {
            writeLock.unlock();
        }
    }
}
```

---

### Questão 4: Gestor de Relatórios (Semáforo) [7 valores]

No final do jogo, os utilizadores podem pedir para gerar um PDF com as estatísticas. Esta operação é pesada (`generatePDF()`).
Para não deitar o servidor abaixo, queremos limitar o número de gerações simultâneas a **3**.
Se chegarem mais pedidos, devem ficar em fila de espera até no máximo 10. Se a fila estiver cheia, rejeita-se o pedido imediatamente.

Implemente o método `requestReportGeneration()`.

**Solução:**

```java
import java.util.concurrent.Semaphore;

public class ReportManager {
    // Semáforo com 3 permissões (fairness=true para FIFO)
    private Semaphore semaphore = new Semaphore(3, true);
    
    // Controlo manual da fila de espera (opcional se usássemos tryAcquire com timeout, 
    // mas para rejeição imediata com limite de fila precisamos de contador atómico ou similar)
    // Simplificação: tryAcquire() retorna false se não houver recurso. 
    // Mas o enunciado pede "fila de espera até 10". O Semaphore gere a fila, mas para limitar o tamanho da fila
    // teríamos de verificar getQueueLength().
    
    public void requestReportGeneration() {
        if (semaphore.getQueueLength() >= 10) {
            System.out.println("Servidor sobrecarregado. Tente mais tarde.");
            return;
        }

        try {
            semaphore.acquire(); // Bloqueia se > 3 a executar
            try {
                generatePDF();
            } finally {
                semaphore.release();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void generatePDF() {
        // Simulação de trabalho pesado
        try { Thread.sleep(5000); } catch (Exception e) {}
    }
}
```
