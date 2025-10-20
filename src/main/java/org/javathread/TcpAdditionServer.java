package org.javathread;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class TcpAdditionServer {
    private static final int PORT = 8081;
    private static final int THREAD_POOL_SIZE = 10;

    private static ThreadPoolExecutor threadpool;

    public static void main(String[] args) {
        System.out.println("Starting Addition server on port " + PORT + "...");

        threadpool = new ThreadPoolExecutor(
                THREAD_POOL_SIZE,
                THREAD_POOL_SIZE,
                0L,
                TimeUnit.MILLISECONDS,
                new LinkedBlockingDeque<Runnable>()
        );
        System.out.println("Thread pool created with size " + THREAD_POOL_SIZE);

        try(ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Server is listening for connections...");
            while (true) {
                Socket clientSocket = serverSocket.accept();
                threadpool.submit(new ClientHandler(clientSocket));
            }
        } catch (IOException e) {
            System.out.println("Could not start server or accept connection on port " + PORT);
            e.printStackTrace();
            threadpool.shutdown();
        }

    }
}

class ClientHandler implements Runnable {

    private final Socket clientSocket;

    public ClientHandler(Socket socket) {
        clientSocket = socket;
    }

    public void run() {
        String clientInfo = clientSocket.getInetAddress().getHostAddress() + ":" + clientSocket.getPort();
        System.out.println("Handler assigned to client:" + clientInfo);

        try (
                BufferedReader in  = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true)
                ) {
            String command = in.readLine();
            if(command != null) {
                System.out.println("Received command from " + clientInfo + ": " + command);
                String response = processCommand(command.trim());
                out.println(response);
                System.out.println("Send response to " + clientInfo + ": " + response);
            }
        } catch (IOException e) {
            System.err.println("Error handling client " + clientInfo + ": " + e.getMessage());
        } finally {
            try {
                clientSocket.close();
                System.out.println("Client handler finished for : "+ clientInfo);
            } catch (IOException e) {
                System.out.println("Error closing socket: " + e.getMessage());
            }
        }
    }

    private String processCommand(String command) {
        String[] parts = command.split("\\s+");

        if(parts.length < 3 || !parts[0].equalsIgnoreCase("ADD")) {
            return "Error Invalid command format. Use ADD num1 num2 ...";
        }
        long sum = 0;
        for(int i=1;i<parts.length;i++){
            try {
                long number = Long.parseLong(parts[i]);
                sum += number;
            } catch (NumberFormatException e) {
                return "Error Invalid Number Provided: " + parts[i];
            }
        }

        return "RESULT " + sum;
    }
}
