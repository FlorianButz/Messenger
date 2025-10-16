package client;

import javax.swing.*;

import gui.Messenger;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.paint.Color;
import server.Serializer;
import server.messages.ServerMsg;
import server.messages.TextMessage;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.io.*;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

public class ChatClient implements Runnable {
	private String address;
	private int port;
	
	private Socket connectionToServer;
	private BufferedReader fromServerReader;
	private PrintWriter toServerWriter;

	public ClientCallback<ServerMsg> onMessageReceived;
	public ClientCallback<Object> onClientFailedConnection;
	public ClientCallback<Object> onClientConnected;
	
	private long clientID = 0;

	public void connect(int port, String address) {
		this.port = port;
		this.address = address;

		new Thread(this).start();
	}
	
	public String getThisAddress() {
		try {
			return InetAddress.getLocalHost().getHostAddress();
		} catch (UnknownHostException e) {
			e.printStackTrace();
			return "";
		}
	}

	public void beginReceiveMessages() {
		try {
			while (true) {
				var message = fromServerReader.readLine();
				
				try {
				    byte[] decoded = java.util.Base64.getDecoder().decode(message);
					ServerMsg servermsg = Serializer.deserialize(decoded);
					
					if(onMessageReceived != null)
						Platform.runLater(() -> onMessageReceived.run(servermsg));
				}
				catch(Exception e) {
					if(onMessageReceived != null)
						Platform.runLater(() -> onMessageReceived.run(new TextMessage("Unknown", "", message)));
				}
			}
		}catch(IOException e) {
			if(onMessageReceived != null)
				Platform.runLater(() -> onClientFailedConnection.run(null));
		}

		if (toServerWriter != null)
			toServerWriter.close();
	}


	public void sendMessageToServer(String message) {
		if (!message.isEmpty()) {
			toServerWriter.println(message);
			toServerWriter.flush();
		}
	}

	public void searchForConnection(ClientCallback<String> onFound, ClientCallback<Object> onNotFound) {
		new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					DatagramSocket socket = new DatagramSocket(8888, InetAddress.getByName("0.0.0.0"));
					socket.setSoTimeout(3000);

					byte[] buffer = new byte[1024];
					DatagramPacket packet = new DatagramPacket(buffer, buffer.length);

					try {
						socket.receive(packet);
						String serverIP = packet.getAddress().getHostAddress();
						System.out.println("Found server at: " + serverIP);

						Platform.runLater(() -> onFound.run(serverIP));

					} catch (SocketTimeoutException e) {
						System.out.println("No server found, ask for IP manually.");

						Platform.runLater(() -> onNotFound.run(null));
					}
				}catch(Exception e) {
					e.printStackTrace();

					Platform.runLater(() -> onNotFound.run(null));
				}	
			}
		}).start();
	}

	@Override
	public void run() {
		try {
			connectionToServer = new Socket(address, port);
			fromServerReader = new BufferedReader(new InputStreamReader(connectionToServer.getInputStream()));
			toServerWriter = new PrintWriter(new OutputStreamWriter(connectionToServer.getOutputStream()));

			if(onClientConnected != null)
				Platform.runLater(() -> onClientConnected.run(null));
			
			beginReceiveMessages();

		}catch (IOException e) {
			Platform.runLater(() -> {
				Alert alert = new Alert(AlertType.ERROR);
				alert.setTitle("Verbindung Fehlgeschlagen");
				alert.setHeaderText(null);
				alert.setContentText( "Verbindung zum Server \"" + address + "\" fehlgeschlagen.");

				alert.getDialogPane().getStylesheets().add(Messenger.class.getResource("root.css").toExternalForm());
				alert.getDialogPane().getStyleClass().add("custom-alert");
				
				alert.showAndWait();
				
				if(onClientFailedConnection != null)
					onClientFailedConnection.run(null);
			});
		} finally {
			try {
				if (connectionToServer != null)
					connectionToServer.close();
				if (fromServerReader != null)
					fromServerReader.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}	
	}
}