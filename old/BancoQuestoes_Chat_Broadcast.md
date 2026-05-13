# Banco de Questões - Grupo III: Chat e Broadcast
## ISKahoot PCD 2025/2026

Exercícios focados em difusão de mensagens e gestão de listas de clientes.

---

### Questão 1: Chat Global (Broadcast Simples) [7 valores]

Implemente a funcionalidade de **Chat Global**, onde qualquer mensagem enviada por um jogador é reencaminhada para **todos** os jogadores conectados (incluindo o próprio).

**Requisitos:**
1.  **Classe Mensagem**: Defina `GlobalChatMessage` (se necessário).
2.  **Servidor (`broadcastChat`)**:
    *   Deve percorrer a lista de conexões ativas.
    *   Deve ser *Thread-Safe* (a lista pode estar a ser alterada por logins/logouts).
    *   Deve lidar com clientes que caíram abruptamente durante o envio (remover da lista ou ignorar).

**Solução:**

```java
// Em GameSession.java

// Lista de clientes protegida ou usar synchronized nos métodos
private final List<ClientConnection> clients = new ArrayList<>();

public void handleGlobalChat(String senderName, String text) {
    GlobalChatMessage msg = new GlobalChatMessage(senderName, text);
    broadcast(msg);
}

// O método broadcast geral
public void broadcast(Message msg) {
    List<ClientConnection> deadClients = new ArrayList<>();

    // Bloco sincronizado para iterar a lista sem erros de concorrência
    synchronized (clients) {
        for (ClientConnection client : clients) {
            try {
                if (client.isRunning()) {
                    client.send(msg);
                }
            } catch (Exception e) {
                // Se der erro a enviar, marcamos para remover
                System.out.println("Erro a enviar para " + client.getUsername());
                deadClients.add(client);
            }
        }
        
        // Limpeza (opcional aqui, pode ser feita noutro lado)
        clients.removeAll(deadClients);
    }
}
```

---

### Questão 2: Anúncio de Administrador (Priority Broadcast) [7 valores]

O Administrador quer enviar um aviso importante ("SERVIDORES VÃO REINICIAR EM 5 MIN").
Esta mensagem deve ser enviada para **todas** as sessões de jogo ativas no servidor, não apenas para uma sala.

Assuma que `GameSessionManager` contém um mapa de todas as sessões.

**Requisitos:**
- Método `sendGlobalAnnouncement(String text)` em `GameSessionManager`.
- Deve iterar todas as sessões e chamar o `broadcast` de cada uma.

**Solução:**

```java
// Em GameSessionManager.java

public synchronized void sendGlobalAnnouncement(String text) {
    AnnouncementMessage msg = new AnnouncementMessage("ADMIN: " + text);

    // Iterar sobre todas as sessões ativas
    // Usamos values() para obter as sessões
    for (GameSession session : sessions.values()) {
        // Delegamos o envio para cada sessão
        // Nota: Não precisamos de bloquear a sessão inteira aqui se o broadcast for thread-safe
        session.broadcast(msg);
    }
}
```

---

### Questão 3: Broadcast Filtrado (Spectators Only) [7 valores]

Queremos enviar uma mensagem apenas para os jogadores que já perderam (estão no estado "Spectator").
Implemente o método `broadcastToSpectators(String msg)`.

Assuma que a classe `Player` tem um método `isSpectator()`.

**Solução:**

```java
// Em GameSession.java

public void broadcastToSpectators(String text) {
    SpectatorMessage msg = new SpectatorMessage(text);
    
    // É seguro iterar connections se usarmos cópia ou synchronized
    synchronized (clientConnections) {
        for (ClientConnection conn : clientConnections.values()) {
            String username = conn.getUsername();
            Player p = getPlayer(username);
            
            // Filtro: Só enviamos se o jogador existir E for espetador
            if (p != null && p.isSpectator()) {
                try {
                    conn.send(msg);
                } catch (Exception e) {
                    conn.disconnect();
                }
            }
        }
    }
}
```
