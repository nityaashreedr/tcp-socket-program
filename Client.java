
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class Client {

    static final Object consoleLock = new Object();

    // Display incoming server notifications
    static void display(String message) {
        synchronized (consoleLock) {
            System.out.println("\n[SERVER] " + message);
        }
    }

    public static void main(String[] args) {

        try (
            Socket socket = new Socket("127.0.0.1", 8080);

            BufferedReader in = new BufferedReader(
                new InputStreamReader(
                    socket.getInputStream(),
                    StandardCharsets.UTF_8));

            PrintWriter out = new PrintWriter(
                new OutputStreamWriter(
                    socket.getOutputStream(),
                    StandardCharsets.UTF_8), true);

            Scanner sc = new Scanner(System.in)
        ) {

            System.out.println("================================");
            System.out.println("        QUEUEFLOW CLIENT");
            System.out.println("================================");

            System.out.println("Connected to QueueFlow Server!");

            // Receive messages from server independently
            Thread receiver = new Thread(() -> {

                try {
                    String response;

                    while ((response = in.readLine()) != null) {
                        display(response);
                    }

                } catch (IOException e) {
                    display("Server connection closed.");
                }
            });

            receiver.setDaemon(true);
            receiver.start();

            System.out.println("\nAvailable Commands:");
            System.out.println("TOKEN       - Generate queue token");
            System.out.println("STATUS      - View queue status");
            System.out.println("CHECK <no>  - Check token position");
            System.out.println("EXIT        - Disconnect");

            // Send commands to server
            while (true) {

                System.out.print("\nEnter command: ");

                String command = sc.nextLine().trim();

                if (command.isEmpty()) {
                    continue;
                }

                out.println(command);

                if (command.equalsIgnoreCase("EXIT")) {
                    break;
                }
            }

            System.out.println("\nDisconnected from QueueFlow.");

        } catch (IOException e) {

            System.out.println(
                    "Connection Error: " + e.getMessage());
        }
    }
}
