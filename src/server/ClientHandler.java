package server;

import java.io.*;
import java.net.Socket;

import server.messages.ConnectMessage;
import server.messages.DisconnectMessage;
import server.messages.ServerMsg;
import server.messages.TextMessage;

public class ClientHandler implements Runnable {
    private ChatServer chatServer;
    private Socket connectionToClient;

    public final String ipAddress;

    private BufferedReader fromClientReader;
    private PrintWriter toClientWriter;

    public ClientHandler(ChatServer chatServer, Socket connectionToClient) {
        this.chatServer = chatServer;
        this.connectionToClient = connectionToClient;

        ipAddress = connectionToClient.getInetAddress().getHostAddress();

        new Thread(this).start();
    }

    @Override
    public void run() {
        try {
            fromClientReader = new BufferedReader(new InputStreamReader(connectionToClient.getInputStream()));
            toClientWriter = new PrintWriter(new OutputStreamWriter(connectionToClient.getOutputStream()));

            chatServer.sendMessage(new ConnectMessage(ipAddress, ""));

            String message = fromClientReader.readLine();
            while (message != null) {
                chatServer.sendMessage(new TextMessage(ipAddress, "", message));
                message = fromClientReader.readLine();
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            chatServer.removeClient(this);
            chatServer.sendMessage(new DisconnectMessage(ipAddress, ""));

            if (fromClientReader != null) {
                try {
                    fromClientReader.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            if (toClientWriter != null) {
                toClientWriter.close();
            }
        }
    }

    public void sendMessage(ServerMsg message) {
    	var serialized = Serializer.serialize(message);
    	String encoded = java.util.Base64.getEncoder().encodeToString(serialized);

        toClientWriter.println(encoded);
        toClientWriter.flush();
    }
}
