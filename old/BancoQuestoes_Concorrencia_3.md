# Banco de Questões - Grupo II: Concorrência (Parte 3)
## ISKahoot PCD 2025/2026 - Teste de Conhecimentos

Exercícios para praticar `ReentrantLock`, `ReadWriteLock` e `Condition`.

---

### Questão 9: Chat Global com Histórico (ReadWriteLock) [7 valores]

O ISKahoot tem um chat global.
- O método `getHistory()` retorna uma cópia das últimas 50 mensagens. É chamado **frequentemente** por todos os clientes.
- O método `addMessage(String msg)` adiciona uma nova mensagem. É chamado quando alguém escreve.

**Objetivo:** Usar `ReadWriteLock` para permitir que vários clientes descarreguem o histórico ao mesmo tempo sem bloquear.

Implemente a classe `ChatHistory`.

**Solução:**

```java
import java.util.*;
import java.util.concurrent.locks.*;

public class ChatHistory {
    private final List<String> messages = new ArrayList<>();
    private final ReadWriteLock rwLock = new ReentrantReadWriteLock();
    // TODO: Defina os locks de leitura e escrita
    private final Lock rLock = rwLock.readLock();
    private final Lock wLock = rwLock.writeLock();

    public void addMessage(String msg) {
        // TODO: Implementar escrita segura
        wLock.lock();
        try {
            messages.add(msg);
            if (messages.size() > 50) {
                messages.remove(0); // Mantém só as ultimas 50
            }
        } finally {
            wLock.unlock();
        }
    }

    public List<String> getHistory() {
        // TODO: Implementar leitura eficiente
        rLock.lock();
        try {
            // Retornar cópia para evitar ConcurrentModificationException fora do lock
            return new ArrayList<>(messages); 
        } finally {
            rLock.unlock();
        }
    }
}
```

---

### Questão 10: Pausa e Retoma (ReentrantLock + Condition) [7 valores]

O admin pode "Pausar" o jogo a qualquer momento.
- Se o jogo estiver pausado, qualquer chamada a `waitForResume()` deve bloquear.
- Se o jogo estiver a correr, `waitForResume()` passa direto.
- `pauseGame()` e `resumeGame()` controlam o estado.

**Diferença para o wait/notify:** Use `Lock` e `Condition` (o equivalente moderno).

Implemente a classe `GamePauser`.

**Solução:**

```java
import java.util.concurrent.locks.*;

public class GamePauser {
    private boolean isPaused = false;
    private final Lock lock = new ReentrantLock();
    private final Condition resumed = lock.newCondition();

    public void pauseGame() {
        lock.lock();
        try {
            isPaused = true;
        } finally {
            lock.unlock();
        }
    }

    public void resumeGame() {
        lock.lock();
        try {
            isPaused = false;
            resumed.signalAll(); // Acorda quem estava à espera
        } finally {
            lock.unlock();
        }
    }

    public void waitForResume() throws InterruptedException {
        lock.lock();
        try {
            while (isPaused) {
                resumed.await(); // Liberta o lock e dorme
            }
        } finally {
            lock.unlock();
        }
    }
}
```

---

### Questão 11: O Barco do Tesouro (Barreira com Lógica Extra) [7 valores]

Uma equipa tem de subir para um barco (`boardBoat()`).
- O barco só sai quando estiverem **exatamente 3** pessoas a bordo.
- Se chegarem 4, o quarto tem de esperar pelo próximo barco.
- Quando o barco sai (3 pessoas), a thread do "Capitão" (a 3ª pessoa) deve imprimir "Barco saiu!".

Use `wait/notify` ou `Lock/Condition`. Tente não usar CyclicBarrier pronta para treinar a lógica.

**Solução:**

```java
public class BoatSimple {
    private int onboard = 0;

    public synchronized void boardBoat(String player) throws InterruptedException {
        // Enquanto o barco estiver cheio (a sair), esperamos que esvazie/reinicie
        // (Simplificação: assumimos que reseta instantaneamente para o próximo grupo)
        
        onboard++;
        System.out.println(player + " entrou. Total: " + onboard);

        if (onboard == 3) {
            System.out.println("CAPITÃO " + player + ": O barco vai sair!");
            notifyAll(); // Acorda os outros 2 passageiros
            onboard = 0; // Reset para o próximo grupo
        } else {
            // Se não sou o capitão (3º), espero
            while (onboard != 0) { 
                wait();
            }
            System.out.println(player + ": Cheguei ao destino!");
        }
    }
}
```

---

### Questão 12: Cache com Validade (ReadWriteLock avançado) [7 valores]

Tens uma cache de perguntas `QuestionCache`.
- `getQuestion(id)`: Devolve a pergunta. Rápido e concorrente.
- `invalidate(id)`: Apaga a pergunta. Exclusivo.

Desafio: Se a pergunta não estiver na cache, o `getQuestion` deve, **sem soltar o lock de leitura se possível** (ou com upgrade de lock), ir buscar à BD e guardar.
*Nota: ReadWriteLock não permite upgrade (Leitura -> Escrita) direto. Tens de soltar leitura e ganhar escrita.*

Complete o código.

**Solução:**

```java
public class QuestionCache {
    private Map<String, String> cache = new HashMap<>();
    private ReentrantReadWriteLock rwl = new ReentrantReadWriteLock();
    private Lock r = rwl.readLock();
    private Lock w = rwl.writeLock();

    public String getQuestion(String id) {
        r.lock();
        try {
            String q = cache.get(id);
            if (q != null) return q;
        } finally {
            r.unlock(); // Temos de soltar para poder escrever
        }

        // Se chegámos aqui, é "Cache Miss". Precisamos de escrever.
        w.lock();
        try {
            // Verificação Dupla (Double check)
            // Outra thread pode ter escrito enquanto trocávamos de lock!
            if (cache.containsKey(id)) {
                return cache.get(id);
            }
            
            String q = "Pergunta da BD..."; // Simulando fetch
            cache.put(id, q);
            return q;
        } finally {
            w.unlock();
        }
    }
}
```
