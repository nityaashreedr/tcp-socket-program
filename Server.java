
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

public class Server {

    static final int PORT = 8080;
    static final int SERVICE_TIME = 5;

    static int tokenCounter = 100;
    static int currentServing = 0;

    static final Queue<Integer> waitingQueue = new ArrayDeque<>();
    static final Set<ClientHandler> clients =
            ConcurrentHashMap.newKeySet();

    static final Object lock = new Object();

    // Broadcast messages to all connected clients
    static void broadcast(String message) {
        for (ClientHandler client : clients) {
            client.send(message);
        }
    }

    // Generate current queue information
    static String queueStatus() {
        synchronized (lock) {
            return "Currently Serving: " + currentServing
                    + " | People Waiting: " + waitingQueue.size()
                    + " | Estimated Wait: "
                    + (waitingQueue.size() * SERVICE_TIME)
                    + " minutes";
        }
    }

    // Serve the next customer
    static void serveNext() {

        int next;

        synchronized (lock) {
            if (waitingQueue.isEmpty()) {
                System.out.println("No customers waiting.");
                return;
            }

            next = waitingQueue.poll();
            currentServing = next;
        }

        String message = "NOW SERVING TOKEN: " + next;

        System.out.println(message);
        broadcast(message);
        broadcast(queueStatus());
    }

    // Handle individual client connections
    static class ClientHandler implements Runnable {

        private final Socket socket;
        private final Object outputLock = new Object();

        private volatile PrintWriter out;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        // Send message safely to this client
        void send(String message) {
            PrintWriter writer = out;

            if (writer != null) {
                synchronized (outputLock) {
                    writer.println(message);
                }
            }
        }

        @Override
        public void run() {

            try (
                BufferedReader in = new BufferedReader(
                    new InputStreamReader(
                        socket.getInputStream(),
                        StandardCharsets.UTF_8));

                PrintWriter writer = new PrintWriter(
                    new OutputStreamWriter(
                        socket.getOutputStream(),
                        StandardCharsets.UTF_8), true)
            ) {

                out = writer;

                send("Welcome to QueueFlow!");
                send("Commands: TOKEN, STATUS, CHECK <token>, EXIT");

                String command;

                while ((command = in.readLine()) != null) {

                    command = command.trim().toUpperCase();

                    if (command.equals("TOKEN")) {

                        int token;

                        synchronized (lock) {
                            token = ++tokenCounter;
                            waitingQueue.add(token);
                        }

                        send("YOUR TOKEN NUMBER: " + token);
                        send(queueStatus());

                        broadcast("QUEUE UPDATED: " + queueStatus());

                    } else if (command.equals("STATUS")) {

                        send(queueStatus());

                    } else if (command.startsWith("CHECK ")) {

                        try {
                            int requestedToken =
                                    Integer.parseInt(
                                        command.substring(6).trim());

                            synchronized (lock) {

                                if (requestedToken == currentServing
                                        && currentServing != 0) {

                                    send("Your token is currently being served.");

                                } else if (waitingQueue.contains(requestedToken)) {

                                    int position = 1;

                                    for (int token : waitingQueue) {
                                        if (token == requestedToken) {
                                            break;
                                        }
                                        position++;
                                    }

                                    send("Your Position: " + position
                                            + " | Estimated Wait: "
                                            + ((position - 1) * SERVICE_TIME)
                                            + " minutes");

                                } else {
                                    send("Token not found or already served.");
                                }
                            }

                        } catch (NumberFormatException e) {
                            send("Invalid token number.");
                        }

                    } else if (command.equals("EXIT")) {

                        send("Disconnected from QueueFlow.");
                        break;

                    } else {

                        send("Invalid command. Use TOKEN, STATUS, CHECK <token>, EXIT.");
                    }
                }

            } catch (IOException e) {

                System.out.println("Client disconnected.");

            } finally {

                clients.remove(this);

                try {
                    socket.close();
                } catch (IOException e) {
                    System.out.println("Connection close error.");
                }
            }
        }
    }

    public static void main(String[] args) {

        try (ServerSocket server = new ServerSocket(PORT)) {

            System.out.println("================================");
            System.out.println("        QUEUEFLOW SERVER");
            System.out.println("================================");
            System.out.println("Server running on port " + PORT);
            System.out.println("Waiting for clients...");

            // Admin console
            Thread admin = new Thread(() -> {

                try (Scanner sc = new Scanner(System.in)) {

                    while (!server.isClosed()) {

                        if (!sc.hasNextLine()) {
                            break;
                        }

                        String input = sc.nextLine()
                                .trim().toUpperCase();

                        switch (input) {

                            case "NEXT":
                                serveNext();
                                break;

                            case "STATUS":
                                System.out.println(queueStatus());
                                break;

                            case "STOP":

                                try {
                                    server.close();
                                } catch (IOException e) {
                                    System.out.println(
                                            "Server shutdown error.");
                                }

                                break;

                            default:
                                System.out.println(
                                        "Use NEXT, STATUS or STOP.");
                        }
                    }

                } catch (IllegalStateException e) {
                    System.out.println("Admin console closed.");
                }
            });

            admin.setDaemon(true);
            admin.start();

            // Accept multiple client connections
            while (!server.isClosed()) {

                try {
                    Socket socket = server.accept();

                    ClientHandler handler =
                            new ClientHandler(socket);

                    clients.add(handler);

                    System.out.println(
                            "New client connected: "
                                    + socket.getInetAddress());

                    new Thread(handler).start();

                } catch (SocketException e) {

                    if (!server.isClosed()) {
                        System.out.println(
                                "Socket error: " + e.getMessage());
                    }
                }
            }

            System.out.println("QueueFlow server stopped.");

        } catch (IOException e) {

            System.out.println("Server Error: " + e.getMessage());
        }
    }
}
