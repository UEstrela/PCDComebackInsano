# Banco de Questões - Grupo III: Chat Completo (Server + Client)
## ISKahoot PCD 2025/2026

Exercício integrado de implementação de um sistema de Chat minimalista.

---

### Questão: Mini Chat Room [7 valores]

Implemente um sistema de chat simples onde:
1.  **Servidor**: Aceita conexões na porta 9000 e reencaminha tudo o que recebe de um cliente para todos os outros.
2.  **Cliente**: Conecta-se, inicia uma thread para ler mensagens do servidor (e imprimir), e usa a thread principal para ler do teclado e enviar.

**Objetivo**: Escreva o código de forma **concisa**, utilizando *try-with-resources* para gerir sockets e streams automaticamente.

**Solução:**

```java
import java.io.*;
import java.net.*;
import java.util.*;

public class MiniChat {
    // Lista partilhada de "Writers" para enviar mensagens a todos
    private static final List<PrintWriter> clients = Collections.synchronizedList(new ArrayList<>());

    // ================= SERVIDOR =================
    public static class ChatServer {
        public static void main(String[] args) {
            System.out.println("Servidor ativo na porta 9000...");
            try (ServerSocket ss = new ServerSocket(9000)) {
                while (true) {
                    Socket s = ss.accept();
                    new Thread(() -> handleClient(s)).start(); // Thread por cliente
                }
            } catch (IOException e) { e.printStackTrace(); }
        }

        private static void handleClient(Socket s) {
            // Referência para remover depois
            PrintWriter myOut = null; 
            
            try (s; // Fecha socket automaticamente no fim
                 Scanner in = new Scanner(s.getInputStream());
                 PrintWriter out = new PrintWriter(s.getOutputStream(), true)) {
                
                myOut = out;
                clients.add(out); // Regista cliente
                
                while (in.hasNextLine()) {
                    String msg = in.nextLine();
                    broadcast(msg);
                }
            } catch (IOException e) { 
                // Cliente saiu
            } finally {
                if (myOut != null) {
                    clients.remove(myOut);
                }
            }
        }

        private static void broadcast(String msg) {
            synchronized (clients) {
                for (PrintWriter out : clients) {
                    out.println("MSG: " + msg);
                }
            }
        }
    }

    // ================= CLIENTE =================
    public static class ChatClient {
        public static void main(String[] args) {
            try (Socket s = new Socket("localhost", 9000);
                 // Scanner para ler do Servidor (Input Stream do Socket)
                 Scanner serverIn = new Scanner(s.getInputStream());
                 // PrintWriter para mandar para o Servidor (Output Stream do Socket)
                 PrintWriter serverOut = new PrintWriter(s.getOutputStream(), true);
                 // Scanner para ler do Teclado
                 Scanner keyboard = new Scanner(System.in)) {

                // Thread Secundária: LER do Servidor e imprimir no ecrã
                // É necessário thread separada porque .nextLine() bloqueia
                Thread readerThread = new Thread(() -> {
                    while (serverIn.hasNextLine()) {
                        System.out.println(serverIn.nextLine());
                    }
                });
                readerThread.start();

                // Thread Principal: LER do teclado e enviar para o servidor
                System.out.println("Conectado! Escreve mensagens:");
                while (keyboard.hasNextLine()) {
                    String line = keyboard.nextLine();
                    serverOut.println(line); // Envia
                }
            } catch (IOException e) { e.printStackTrace(); }
        }
    }
}
```
