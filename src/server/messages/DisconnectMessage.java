package server.messages;

public class DisconnectMessage extends ServerMsg {

	public DisconnectMessage(String senderIP, String receiverIP) {
		super(senderIP, receiverIP);
	}
}
