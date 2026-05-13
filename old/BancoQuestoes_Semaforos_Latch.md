# Banco de Questões - Grupo II: Semáforos e CountDownLatch
## ISKahoot PCD 2025/2026

Exercícios práticos focados em `java.util.concurrent.Semaphore` e `java.util.concurrent.CountDownLatch`.

---

### Questão 1: Limite de Jogadores por Equipa (Semaphore) [7 valores]

Cada equipa no ISKahoot pode ter no máximo **4 jogadores** ligados ao mesmo tempo. Se um 5º jogador tentar entrar na equipa, deve ficar bloqueado à espera que alguém saia.

Implemente a classe `TeamAccessControl` que deve ser usada por cada Equipa.

**Requisitos:**
- `enterTeam(String player)`: Bloqueia se a equipa estiver cheia.
- `leaveTeam(String player)`: Liberta um lugar.

**Solução:**

```java
import java.util.concurrent.Semaphore;

public class TeamAccessControl {
    // 4 permissões = 4 vagas
    // fair = true garante que o primeiro a chegar à fila espera é o próximo a entrar
    private final Semaphore slots = new Semaphore(4, true);

    public void enterTeam(String player) throws InterruptedException {
        System.out.println(player + " a tentar entrar...");
        slots.acquire(); // Bloqueia se 0 vagas
        System.out.println(player + " entrou na equipa!");
    }

    public void leaveTeam(String player) {
        System.out.println(player + " saiu da equipa.");
        slots.release(); // Incrementa vagas, acorda quem espera
    }
}
```

---

### Questão 2: Sincronização de Download de Imagens (CountDownLatch) [7 valores]

A próxima pergunta tem uma imagem pesada. O servidor envia a imagem a todos os jogadores (N).
A ronda **não pode começar** enquanto **todos** os jogadores não tiverem confirmado que descarregaram a imagem com sucesso (`ackDownload()`).
Se demorar mais de 10 segundos, a ronda começa na mesma com quem estiver pronto.

Implemente a classe `MediaSynchronizer`.

**Solução:**

```java
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class MediaSynchronizer {
    private final CountDownLatch latch;

    public MediaSynchronizer(int totalPlayers) {
        // Inicializamos o contador com o número de jogadores
        this.latch = new CountDownLatch(totalPlayers);
    }

    public void ackDownload(String username) {
        System.out.println(username + " download completo.");
        latch.countDown(); // Decrementa 1
    }

    public boolean waitForAllDownloads() throws InterruptedException {
        // Bloqueia até chegar a zero OU passarem 10 segundos
        // Retorna true se todos chegaram, false se foi timeout
        return latch.await(10, TimeUnit.SECONDS);
    }
}
```

---

### Questão 3: Acesso Exclusivo à Base de Dados (Semaphore como Lock) [7 valores]

O ISKahoot usa um ficheiro JSON como base de dados. Apenas **uma** thread pode escrever no ficheiro de cada vez.
No entanto, queremos usar um `Semaphore` (com 1 permissão) em vez de `synchronized` ou `Lock` para implementar esta exclusividade, adicionando uma funcionalidade extra: `trySave()`.

Se o save demorar muito, outras threads podem desistir imediatamente (`trySave`) em vez de bloquear.

Implemente a classe `DatabaseGuard`.

**Solução:**

```java
import java.util.concurrent.Semaphore;

public class DatabaseGuard {
    private final Semaphore mutex = new Semaphore(1);

    public void save(String data) throws InterruptedException {
        mutex.acquire();
        try {
            writeToFile(data);
        } finally {
            mutex.release();
        }
    }

    public boolean trySave(String data) {
        if (mutex.tryAcquire()) { // Tenta apanhar, retorna logo false se falhar
            try {
                writeToFile(data);
                return true;
            } finally {
                mutex.release();
            }
        } else {
            return false; // Estava ocupado, desisti
        }
    }

    private void writeToFile(String data) {
        // Simulação de escrita lenta
        try { Thread.sleep(100); } catch (Exception e) {}
    }
}
```

---

### Questão 4: Disparo de Início de Torneio (CountDownLatch Invertido) [7 valores]

Num torneio com várias salas (`GameSessions`), todas devem começar exatamente ao mesmo tempo.
O Servidor Central cria um objeto `StartGun`.
- Cada Sessão chama `waitForStartSignal()` e fica bloqueada.
- O Servidor chama `fire()` e todas desbloqueiam instantaneamente.

Use `CountDownLatch`. (Dica: Quantas "permissões" precisamos para disparar o sinal?)

**Solução:**

```java
import java.util.concurrent.CountDownLatch;

public class StartGun {
    // Contador a 1. Funciona como um portão fechado.
    private final CountDownLatch latch = new CountDownLatch(1);

    public void waitForStartSignal() throws InterruptedException {
        // Todas as threads (N sessões) aguardam que o contador chegue a zero
        latch.await(); 
        System.out.println("Sessão iniciada!");
    }

    public void fire() {
        System.out.println("3, 2, 1... GO!");
        latch.countDown(); // Passa de 1 para 0. Todos os awaits desbloqueiam.
    }
}
```
