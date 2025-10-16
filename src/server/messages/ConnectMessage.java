package server.messages;

public class ConnectMessage extends ServerMsg {

	public ConnectMessage(String senderIP, String receiverIP) {
		super(senderIP, receiverIP);
	}
}
