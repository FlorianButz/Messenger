package server;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import gui.Messenger;
import server.messages.ServerMsg;

public class ChatServer {

	public static void main(String[] args) {
		new ChatServer(Messenger.DEFAULT_PORT);
	}

	private ServerSocket serverSocket;
	private List<ClientHandler> clients;
	
	public ChatServer(int port) {
		clients = new CopyOnWriteArrayList<ClientHandler>();
		
		try {
			serverSocket = new ServerSocket(port);
			System.out.println("Started chat server on port " + port);
			System.out.println("IP: " + serverSocket.getInetAddress().getHostName());
			
			new Thread(new Runnable() {
				@Override
				public void run() {
					broadcastServerPresence();
				}
			}).start();

			while(true) {				
				Socket connectionToClient = serverSocket.accept();
				ClientHandler client = new ClientHandler(this, connectionToClient);
				clients.add(client);
				
				System.out.println("Accepted new client");
			}
		}
		catch (IOException e) {
			e.printStackTrace();
		}
		finally {
			try {
				if(serverSocket != null)
					serverSocket.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}
	
	public void broadcastServerPresence() {
		DatagramSocket socket = null;
		try {			
			socket = new DatagramSocket();
			socket.setBroadcast(true);
			
			String message = "FM_SERVER_BROADCAST";
			byte[] buffer = message.getBytes();
			
			DatagramPacket packet = new DatagramPacket(
			    buffer, buffer.length,
			    InetAddress.getByName("255.255.255.255"), 8888
			);
			
			while (true) {
				socket.send(packet);
				Thread.sleep(1000); // every second
			}
		}
		catch(Exception e) {
			e.printStackTrace();
		}
		finally {
			if(socket != null)
				socket.close();
		}
	}

	public void sendMessage(ServerMsg message) {
		if(message.receiverIP.isBlank()) {			
			for(ClientHandler client : clients) {
				client.sendMessage(message);
			}
		}else {
			for(ClientHandler client : clients) {
				if(client.ipAddress == message.receiverIP)
					client.sendMessage(message);
			}
		}
	}

	public void removeClient(ClientHandler clientHandler) {
		clients.remove(clientHandler);
	}
}
