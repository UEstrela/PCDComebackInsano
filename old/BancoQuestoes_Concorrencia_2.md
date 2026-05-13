# Banco de Questões - Grupo II: Concorrência (Parte 2)
## ISKahoot PCD 2025/2026

Mais exercícios focados em cenários de sincronização complexa.

---

### Questão 5: Sistema de Vidas Partilhado (Atomicidade) [7 valores]

No modo "Survival", uma equipa partilha um pool de vidas. Começam com 10 vidas. Cada resposta errada de *qualquer* membro da equipa retira uma vida. Se as vidas chegarem a 0, a equipa é eliminada imediatamente.

Implemente a classe `TeamLifeManager`.

**Problema a resolver**:
Se dois jogadores errarem ao mesmo tempo quando faltar apenas 1 vida:
1. Jogador A lê vidas = 1.
2. Jogador B lê vidas = 1.
3. Jogador A subtrai: vidas = 0 -> Elimina Equipa.
4. Jogador B subtrai: vidas = -1 -> Elimina Equipa (Notificação duplicada de Game Over?).

A sua implementação deve garantir que `isAlive` não fica negativo e que o evento de "Game Over" só é disparado **uma única vez**.

```java
public class TeamLifeManager {
    private int lives = 10;
    private boolean gameOverTriggered = false;

    // Retorna true se a equipa ainda estava viva E a vida foi decrementada com sucesso.
    // Retorna false se a equipa já estava morta (não faz nada).
    // Se as vidas chegarem a 0 neste decremento, deve lançar o evento de Game Over.
    public synchronized boolean lostLife() {
        if (lives <= 0) {
            return false;
        }

        lives--;

        if (lives == 0 && !gameOverTriggered) {
            gameOverTriggered = true;
            triggerGameOver();
        }
        return true;
    }

    private void triggerGameOver() {
        System.out.println("Equipa Eliminada!");
        // Notificar servidor...
    }

    public synchronized int getLives() {
        return lives;
    }
}
```

---

### Questão 6: Troca de PowerUps (Exchanger simplificado) [7 valores]

Uma funcionalidade nova permite a dois jogadores trocarem PowerUps. Para a troca acontecer, o Jogador A tem de oferecer o seu e esperar pelo Jogador B. O Jogador B oferece o seu e a troca acontece instantaneamente.

Implemente a classe `PowerUpExchanger`. deve ter o método `exchange(String myPowerUp)`.
O método bloqueia até aparecer um segundo interessado. Quando o segundo aparece, ambos recebem o powerup do outro e desbloqueiam.

**Solução:**

```java
public class PowerUpExchanger {
    private String firstItem = null;
    private boolean hasItem = false;
    
    // Bloqueia até haver par. Retorna o item que recebeu.
    public synchronized String exchange(String myItem) throws InterruptedException {
        // Cenário 1: Sou o primeiro a chegar
        if (!hasItem) {
            firstItem = myItem;
            hasItem = true;
            
            // Espero que alguém chegue e leve o meu item (e deixe outro)
            while (hasItem) { // hasItem serve de flag: enquanto for true, ninguém levou o meu item
                wait();
            }
            
            // Quando acordo, o 'firstItem' contém agora o item do outro (trocado pelo segundo thread)
            String received = firstItem;
            return received;
            
        } else {
            // Cenário 2: Sou o segundo a chegar
            String itemFromFirst = firstItem; // Guardo o que estava lá
            
            firstItem = myItem; // Coloco o meu para o primeiro levar
            hasItem = false;    // Sinalizo que a troca foi feita
            
            notifyAll(); // Acordo o primeiro
            
            return itemFromFirst;
        }
    }
}
```

---

### Questão 7: Fila de Processamento de Respostas (BlockingQueue) [7 valores]

O servidor recebe milhares de respostas por segundo. Processá-las na thread do cliente (`ClientThread`) atrasa a leitura da rede.
Queremos desacoplar:
1. `ClientThread` apenas coloca a resposta numa fila.
2. Um pool de `GameWorkers` retira da fila e calcula pontuações.

Implemente a classe `WaitFreeAnswerQueue` usando `wait/notify` (sem usar java.util.concurrent).
Deve ter um tamanho máximo (ex: 100). Se encher, quem produz deve bloquear. Se vazia, quem consome deve bloquear.

**Solução (Produtor-Consumidor Clássico):**

```java
import java.util.LinkedList;
import java.util.Queue;

public class AnswerQueue {
    private final Queue<AnswerMessage> queue = new LinkedList<>();
    private final int CAPACITY = 100;

    public synchronized void produce(AnswerMessage msg) throws InterruptedException {
        while (queue.size() == CAPACITY) {
            wait(); // Fila cheia, espera consumidor
        }
        
        queue.add(msg);
        notifyAll(); // Avisa consumidores que há trabalho
    }

    public synchronized AnswerMessage consume() throws InterruptedException {
        while (queue.isEmpty()) {
            wait(); // Fila vazia, espera produtor
        }
        
        AnswerMessage msg = queue.poll();
        notifyAll(); // Avisa produtores que há espaço
        return msg;
    }
}
```

---

### Questão 8: Evento "Morte Súbita" (CountDownLatch Unidirecional) [7 valores]

No final do jogo, se houver empate, entra-se em modo "Morte Súbita".
O servidor decide iniciar este modo. **Todas** as threads de jogadores devem ficar bloqueadas num ponto `waitForSuddenDeath()` até que o servidor dê o sinal.
Uma vez dado o sinal, a porta abre para sempre.

Diferença para a CyclicBarrier: Aqui não esperamos pelos jogadores. É o servidor que manda (One-way switch).

```java
public class SuddenDeathGate {
    private boolean isOpen = false;

    public synchronized void waitForSuddenDeath() throws InterruptedException {
        while (!isOpen) { // Lógica idêntica ao await() da pergunta anterior
            wait();
        }
    }

    public synchronized void openGate() {
        isOpen = true;
        notifyAll(); // Liberta TODOS, para sempre
    }
    
    // Opcional: fechar?
    public synchronized void closeGate() {
        isOpen = false;
        // Não precisa notify, quem chegar a seguir bloqueia
    }
}
```
