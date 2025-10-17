package server;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInput;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import server.messages.ServerMsg;

public class Serializer {
	public static byte[] serialize(final ServerMsg obj) {
	    ByteArrayOutputStream bos = new ByteArrayOutputStream();

	    try (ObjectOutputStream out = new ObjectOutputStream(bos)) {
	        out.writeObject(obj);
	        out.flush();
	        return bos.toByteArray();
	    } catch (Exception ex) {
	        throw new RuntimeException(ex);
	    }
	}

	public static ServerMsg deserialize(byte[] bytes) {
	    ByteArrayInputStream bis = new ByteArrayInputStream(bytes);

	    try (ObjectInput in = new ObjectInputStream(bis)) {
	        return (ServerMsg) in.readObject();
	    } catch (Exception ex) {
	        throw new RuntimeException(ex);
	    }
	}
}
