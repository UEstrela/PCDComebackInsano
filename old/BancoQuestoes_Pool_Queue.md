# Banco de Questões - Grupo II: ThreadPool e BlockingQueue
## ISKahoot PCD 2025/2026

Exercícios avançados sobre o padrão Produtor-Consumidor e gestão de Threads.

---

### Questão 1: Processamento de Posições (BlockingQueue) [7 valores]

O servidor recebe atualizações de posição do rato (`MouseMoved`) dos clientes 60 vezes por segundo. Processar cada uma diretamente na thread de rede sobrecarrega o sistema.

Implemente a classe `PositionProcessor` usando o padrão Produtor-Consumidor.
- **Produtor**: `submitPosition(Position p)` - Chamado pela rede. Deve ser não-bloqueante se possível, ou bloquear se a fila estiver cheia de forma segura.
- **Consumidor**: Uma thread interna (`Worker`) que retira posições e invoca `game.updatePlayer(p)`.
- Use uma fila de tamanho fixo (ex: 50) com `wait/notify`. **Não use** classes de `java.util.concurrent`.

**Solução:**

```java
import java.util.LinkedList;
import java.util.Queue;

public class PositionProcessor extends Thread {
    private final Queue<Position> queue = new LinkedList<>();
    private final int MAX_SIZE = 50;
    private final GameSession game;

    public PositionProcessor(GameSession game) {
        this.game = game;
    }

    public synchronized void submitPosition(Position p) throws InterruptedException {
        while (queue.size() == MAX_SIZE) {
            wait(); // Bloqueia produtor se fila cheia
        }
        queue.add(p);
        notifyAll(); // Acorda consumidor
    }

    @Override
    public void run() {
        while (true) {
            Position p;
            synchronized (this) {
                while (queue.isEmpty()) {
                    try {
                        wait(); // Bloqueia consumidor se fila vazia
                    } catch (InterruptedException e) { return; }
                }
                p = queue.poll();
                notifyAll(); // Acorda produtor
            }
            
            // Processamento fora do bloco synchronized para não bloquear a fila
            game.updatePlayer(p); 
        }
    }
}
```

---

### Questão 2: ThreadPool Elástica [7 valores]

O ISKahoot tem picos de utilizadores. A `ThreadPool` atual (vista nas aulas) tem um número fixo de threads.
Implemente uma `ElasticThreadPool` que:
- Inicia com `minThreads` workers.
- Se a fila de tarefas exceder 100 itens, cria dinamicamente novas threads até ao limite de `maxThreads`.
- (Opcional/Avançado) Se uma thread extra ficar 10 segundos sem trabalho, ela termina.

Para este exercício, foque-se apenas na **criação dinâmica** quando a fila enche. Assuma que tem `taskQueue` e `workers`.

**Solução:**

```java
import java.util.*;

public class ElasticThreadPool {
    private final Queue<Runnable> taskQueue = new LinkedList<>();
    private final List<Thread> workers = new ArrayList<>();
    private final int maxThreads;
    private int currentWorkerCount;

    public ElasticThreadPool(int minThreads, int maxThreads) {
        this.maxThreads = maxThreads;
        this.currentWorkerCount = minThreads;
        
        for (int i = 0; i < minThreads; i++) {
            createWorker();
        }
    }

    public synchronized void execute(Runnable task) {
        taskQueue.add(task);
        notify(); // Acorda um worker disponível

        // Lógica Elástica: Se fila grande E ainda não atingi o máximo -> Crio ajuda
        if (taskQueue.size() > 100 && workers.size() < maxThreads) {
            createWorker();
            System.out.println("Pool expandida para " + workers.size() + " threads.");
        }
    }

    private void createWorker() {
        Thread worker = new Thread(() -> {
            while (true) {
                Runnable task;
                synchronized (this) {
                    while (taskQueue.isEmpty()) {
                        try { wait(); } catch (InterruptedException e) { return; }
                    }
                    task = taskQueue.poll();
                }
                // Executar fora do lock
                try { task.run(); } catch (Exception e) {}
            }
        });
        workers.add(worker);
        worker.start();
    }
}
```

---

### Questão 3: Agendador de Tarefas (DelayQueue Simplificada) [7 valores]

O servidor precisa de agendar o fim de rondas. Em vez de criar um `Timer` por ronda, quer-se uma única thread que gira agendamentos.
Implemente `TaskScheduler`.
- `schedule(Runnable task, long delayMs)`.
- A thread interna deve dormir apenas o tempo necessário até à próxima tarefa mais cedo.

Use `TreeSet` ou `PriorityQueue` para ordenar tarefas por tempo de execução.

**Solução:**

```java
import java.util.*;

public class TaskScheduler extends Thread {
    private static class ScheduledTask implements Comparable<ScheduledTask> {
        Runnable task;
        long timeToRun;
        
        public ScheduledTask(Runnable t, long delay) {
            this.task = t;
            this.timeToRun = System.currentTimeMillis() + delay;
        }
        
        public int compareTo(ScheduledTask other) {
            return Long.compare(this.timeToRun, other.timeToRun);
        }
    }

    private PriorityQueue<ScheduledTask> queue = new PriorityQueue<>();

    public synchronized void schedule(Runnable task, long delayMs) {
        queue.add(new ScheduledTask(task, delayMs));
        notifyAll(); // Acorda a thread para recalcular o tempo de sono
    }

    @Override
    public void run() {
        while (true) {
            Runnable toRun = null;
            synchronized (this) {
                while (queue.isEmpty()) {
                    try { wait(); } catch (Exception e) {}
                }

                ScheduledTask head = queue.peek();
                long now = System.currentTimeMillis();
                long delay = head.timeToRun - now;

                if (delay <= 0) {
                    toRun = queue.poll().task;
                } else {
                    try { wait(delay); } catch (Exception e) {}
                }
            }

            if (toRun != null) {
                toRun.run();
            }
        }
    }
}
```
