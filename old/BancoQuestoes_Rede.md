# Banco de Questões - Grupo III: Programação em Rede
## ISKahoot PCD 2025/2026

Exercícios de implementação Cliente-Servidor com Sockets e Streams.

---

### Questão 1: Mensagens Privadas (Whisper) [7 valores]

O sistema de chat atual é global ou de equipa. Pretende-se implementar o envio de mensagens privadas (Whisper) entre dois jogadores quaisquer, sabendo apenas o username.

**Requisitos Servidor (`WhisperServer`):**
- Deve receber mensagens do tipo `WhisperMessage(targetUsername, content)`.
- Deve procurar a conexão do destinatário no `GameSessionManager` ou `GameSession`.
- Se encontrado, envia a mensagem. Se não, envia erro ao remetente.

**Requisitos Cliente (`WhisperClient`):**
- Deve ter um método `sendWhisper(String target, String msg)`.
- Deve tratar a receção de `WhisperMessage` e mostrar na consola algo como `[Privado de Alice]: Olá!`.

**Solução:**

```java
// --------- CLASSES PARTILHADAS ---------
public class WhisperMessage extends Message {
    private String target;
    private String content;
    private String sender; // Preenchido pelo servidor antes de reencaminhar

    public WhisperMessage(String target, String content) {
        this.target = target;
        this.content = content;
    }
    // Getters e Setters...
}

// --------- SERVIDOR (Handler) ---------
public void handleWhisper(WhisperMessage msg, ClientConnection senderConn) {
    String targetUser = msg.getTarget();
    // Assumindo acesso ao mapa global de conexões
    ClientConnection targetConn = session.getClientConnection(targetUser);

    if (targetConn != null && targetConn.isRunning()) {
        msg.setSender(senderConn.getUsername()); // Identifica quem enviou
        try {
            targetConn.send(msg);
        } catch (Exception e) {
            senderConn.send(new ErrorMessage("Erro ao entregar mensagem."));
        }
    } else {
        senderConn.send(new ErrorMessage("Jogador não encontrado ou offline."));
    }
}

// --------- CLIENTE ---------
public void sendWhisper(String target, String msg) {
    try {
        out.writeObject(new WhisperMessage(target, msg));
        out.flush();
    } catch (IOException e) { e.printStackTrace(); }
}

// No loop de leitura do Cliente:
if (received instanceof WhisperMessage) {
    WhisperMessage wm = (WhisperMessage) received;
    System.out.println("[Privado de " + wm.getSender() + "]: " + wm.getContent());
}
```

---

### Questão 2: Download de Logs do Servidor (Transferência de Ficheiros) [7 valores]

Para efeitos de auditoria, um administrador remoto quer descarregar o ficheiro de texto `server_log.txt` que está no servidor.
Dado que o ficheiro pode ser grande, não deve ser enviado como um único Objeto serializado, mas sim via **bytes** ou em **blocos**, ou utilizando uma conexão paralela dedicada.

Para este exercício, assuma uma conexão paralela simples numa porta específica (ex: 5000) dedicada a transferência de ficheiros.

**Requisitos:**
- O Servidor aceita conexão na porta 5000. Lê o ficheiro local e envia os bytes para o socket.
- O Cliente (`LogDownloader`) conecta-se à porta 5000, lê os bytes e grava num ficheiro local `downloaded_log.txt`.

**Solução:**

```java
import java.io.*;
import java.net.*;

// --------- SERVIDOR (LogServer) ---------
public class LogServer extends Thread {
    public void run() {
        try (ServerSocket ss = new ServerSocket(5000)) {
            while (true) {
                Socket s = ss.accept(); // Aceita pedido de download
                new Thread(() -> sendLog(s)).start();
            }
        } catch (IOException e) {}
    }

    private void sendLog(Socket s) {
        try (s; 
             FileInputStream fis = new FileInputStream("server_log.txt");
             OutputStream os = s.getOutputStream()) {
            
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                os.write(buffer, 0, bytesRead);
            }
            os.flush();
            System.out.println("Log enviado com sucesso.");
        } catch (IOException e) { e.printStackTrace(); }
    }
}

// --------- CLIENTE (LogDownloader) ---------
public class LogDownloader {
    public static void downloadLog(String serverHost) {
        try (Socket s = new Socket(serverHost, 5000);
             InputStream is = s.getInputStream();
             FileOutputStream fos = new FileOutputStream("downloaded_log.txt")) {
            
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = is.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
            }
            System.out.println("Download terminado.");
        } catch (IOException e) { e.printStackTrace(); }
    }
}
```

---

### Questão 3: Painel de Configuração Remota (Protocolo Texto) [7 valores]

O Servidor deve aceitar comandos de texto simples via Telnet/Netcat numa porta de gestão (ex: 8888) para alterar configurações do jogo em tempo real.

**Requisitos:**
- Porta 8888.
- Protocolo baseado em linhas de texto (`BufferedReader` / `PrintWriter`).
- Comandos suportados:
    - `SET_ROUND_TIME <segundos>`: Altera o tempo da ronda.
    - `GET_PLAYERS`: Retorna o número de jogadores.
    - `QUIT`: Fecha a conexão.

**Solução:**

```java
// --------- SERVIDOR (ConfigServer) ---------
public class ConfigServer extends Thread {
    private GameSession session; // Referência para o jogo

    public ConfigServer(GameSession session) { this.session = session; }

    public void run() {
        try (ServerSocket ss = new ServerSocket(8888)) {
            while (true) {
                Socket client = ss.accept();
                new ConfigHandler(client, session).start();
            }
        } catch (IOException e) {}
    }
}

class ConfigHandler extends Thread {
    private Socket s;
    private GameSession session;

    public ConfigHandler(Socket s, GameSession session) {
        this.s = s;
        this.session = session;
    }

    public void run() {
        try (s;
             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
             PrintWriter out = new PrintWriter(s.getOutputStream(), true)) {
            
            out.println("Bem-vindo à Consola de Gestão ISKahoot");
            String line;
            while ((line = in.readLine()) != null) {
                String[] parts = line.split(" ");
                String cmd = parts[0].toUpperCase();

                if (cmd.equals("SET_ROUND_TIME") && parts.length > 1) {
                    int time = Integer.parseInt(parts[1]);
                    // session.setRoundTime(time); // Assumir que existe
                    out.println("OK: Tempo alterado para " + time);
                } else if (cmd.equals("GET_PLAYERS")) {
                    out.println("INFO: " + session.getConnectedPlayersCount() + " jogadores.");
                } else if (cmd.equals("QUIT")) {
                    out.println("Bye.");
                    break;
                } else {
                    out.println("ERR: Comando desconhecido.");
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
    }
}
```
