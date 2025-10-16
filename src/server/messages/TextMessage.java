package server.messages;

public class TextMessage extends ServerMsg {

	public TextMessage(String senderIP, String receiverIP, String content) {
		super(senderIP, receiverIP);
		this.content = content;
	}
	
	public final String content;
}
