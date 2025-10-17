package server.messages;

import java.io.Serializable;

public abstract class ServerMsg implements Serializable {

	private static final long serialVersionUID = -851597855196667882L;
	
	public final String senderIP;
	public final String receiverIP;
	
	public ServerMsg(String senderIP, String receiverIP) {
		this.senderIP = senderIP;
		this.receiverIP = receiverIP;
	}
}
