# Exame Modelo Sugerido - ISKahoot
## Programação Concorrente e Distribuída 2025/2026

**(Duração Recomendada: 120 minutos)**

---

### Parte I: Questões Teóricas (4,5 valores)
*Responda de forma breve e objetiva (máx. 100 palavras por resposta).*

1. **[1,5 valores - Sincronização]**
   Na classe `CustomTeamBarrier` (ou em qualquer monitor Java), porque é que a operação `wait()` deve ser sempre invocada dentro de um ciclo `while` (ex: `while (!condition) wait();`) em vez de uma simples verificação `if`? Indique duas razões.

2. **[1,5 valores - Networking]**
   No contexto do envio de objetos complexos (ex: `GameState`) através de um `ObjectOutputStream` repetidamente, que problema pode ocorrer se não utilizarmos o método `reset()` ou enviarmos sempre novas instâncias? Como é que o recetor percecionaria os dados?

3. **[1,5 valores - Threads]**
   O servidor ISKahoot utiliza `Executors.newCachedThreadPool()` para gerir os clientes. Qual seria a desvantagem principal de utilizar `Executors.newFixedThreadPool(10)` num cenário onde esperamos ter 50 alunos a ligarem-se simultaneamente para realizar um teste?

---

### Parte II: Concorrência (7,5 valores)

**Cenário:**
No modo de equipas do ISKahoot, queremos implementar um mecanismo de "Votação Rápida" (Quick Vote). Quando uma pergunta aparece, a equipa tem 15 segundos para chegar a um consenso. A resposta final da equipa é determinada assim que **a maioria absoluta (> 50%)** dos membros votar na mesma opção. Se o tempo expirar sem maioria, a resposta é considerada inválida (null).

Implemente a classe `TeamConsensusManager`.

**Requisitos:**
1. O construtor recebe o número de membros da equipa (`teamSize`).
2. O método `vote(String option)` é chamado por cada membro.
3. O método `waitForConsensus(long timeoutMs)` bloqueia até haver maioria ou timeout.
4. A solução deve ser *Thread-Safe*.

```java
public class TeamConsensusManager {
    private final int teamSize;
    // Adicione as variáveis de estado necessárias

    public TeamConsensusManager(int teamSize) {
        this.teamSize = teamSize;
    }

    // Chamado pelos jogadores. Retorna true se o voto contribuiu para uma maioria imediata.
    public boolean vote(String option) {
        // Implementar
    }

    // Retorna a opção vencedora ou null se timeout/sem concenso
    public String waitForConsensus(long timeoutMs) throws InterruptedException {
        // Implementar
    }
}
```

---

### Parte III: Programação em Rede (8,0 valores)

**Cenário:**
O servidor ISKahoot precisa de arquivar todas as conversas do chat global para um ficheiro de log local, mas **sem bloquear** as threads que tratam dos clientes.
Implemente uma classe `AsyncChatLogger` que funciona como um servidor "escuta" interno ou um componente passivo.

Para este exercício, assuma que existe um método `broadcast(String msg)` no servidor que é chamado sempre que alguém envia uma mensagem. Pretendemos alterar esse fluxo para integrar o Logger.

Crie a classe `AsyncChatLogger`.
**Requisitos:**
1. Deve possuir uma fila interna (Queue) thread-safe para armazenar mensagens pendentes.
2. Deve ter uma thread interna (`WriterThread`) que retira mensagens da fila e as escreve num ficheiro de texto (ex: `chat_log.txt`).
3. Deve oferecer um método `log(String msg)` que seja não-bloqueante (apenas coloca na fila).
4. Garanta que a thread de escrita termina graciosamente quando o método `shutdown()` for chamado, escrevendo as mensagens restantes.

```java
import java.io.*;
import java.util.concurrent.*;

public class AsyncChatLogger {
    // Defina as estruturas de dados

    public AsyncChatLogger() {
        // Inicialize e inicie a thread de escrita
    }

    public void log(String message) {
        // Implementar: adicionar à fila
    }

    public void shutdown() {
        // Implementar: sinalizar paragem e aguardar fim
    }
    
    // Implemente a lógica da thread de escrita (classe interna ou método)
}
```

---
---

# Proposta de Resolução

### Parte I: Teóricas

1. **R:** O loop `while` é necessário para:
   1. **Spurious Wakeups:** O sistema operativo pode acordar a thread sem que `notify` tenha sido chamado explicitamente.
   2. **Mudança de Estado:** Entre o momento em que a thread acorda (notify) e re-adquire o lock, outra thread pode ter alterado a condição novamente para falso.

2. **R:** O `ObjectOutputStream` utiliza referências em cache para otimização. Se enviarmos o mesmo objeto (ou um objeto modificado, mas com a mesma referência de memória) sem fazer `reset()`, o recetor receberá a versão original (em cache) do objeto, ignorando as atualizações feitas aos seus atributos.

3. **R:** Com um `FixedThreadPool(10)`, apenas 10 clientes seriam atendidos simultaneamente. Os restantes 40 clientes ficariam em fila de espera (bloqueados) até que uma das 10 conexões ativas terminasse. Num cenário de exame síncrono, isto impediria a maioria dos alunos de participar em tempo real.

---

### Parte II: Concorrência

```java
import java.util.HashMap;
import java.util.Map;

public class TeamConsensusManager {
    private final int teamSize;
    private final Map<String, Integer> votes = new HashMap<>();
    private String winningOption = null;
    private boolean finished = false;

    public TeamConsensusManager(int teamSize) {
        this.teamSize = teamSize;
    }

    public synchronized boolean vote(String option) {
        if (finished) return false;

        int count = votes.getOrDefault(option, 0) + 1;
        votes.put(option, count);

        // Maioria absoluta: > teamSize / 2
        if (count > teamSize / 2) {
            winningOption = option;
            finished = true;
            notifyAll(); // Acordar quem espera no waitForConsensus
            return true;
        }
        return false;
    }

    public synchronized String waitForConsensus(long timeoutMs) throws InterruptedException {
        long endTime = System.currentTimeMillis() + timeoutMs;

        while (!finished) {
            long remaining = endTime - System.currentTimeMillis();
            if (remaining <= 0) {
                finished = true; // Timeout ocorreu
                break; // Sai do loop para retornar null (ou o mais votado se quiséssemos adaptar)
            }
            wait(remaining);
        }
        return winningOption;
    }
}
```

---

### Parte III: Networking

```java
import java.io.*;
import java.util.concurrent.*;

public class AsyncChatLogger {
    private final BlockingQueue<String> messageQueue = new LinkedBlockingQueue<>();
    private final Thread writerThread;
    private volatile boolean running = true;

    public AsyncChatLogger() {
        writerThread = new Thread(this::processQueue);
        writerThread.start();
    }

    public void log(String message) {
        if (running) {
            messageQueue.offer(message); // Non-blocking add
        }
    }

    private void processQueue() {
        try (PrintWriter writer = new PrintWriter(new FileWriter("chat_log.txt", true))) {
            while (running || !messageQueue.isEmpty()) {
                try {
                    // Poll com timeout para verificar flag 'running' periodicamente
                    String msg = messageQueue.poll(1, TimeUnit.SECONDS); 
                    if (msg != null) {
                        writer.println(msg);
                        writer.flush();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void shutdown() {
        running = false;
        try {
            writerThread.join(); // Aguarda que a thread escreva as mensagens restantes
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }
}
```
