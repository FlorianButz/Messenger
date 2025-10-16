package client;

@FunctionalInterface
public interface ClientCallback<T> {
	void run(T value);
}