package gui;

import javafx.animation.*;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;
import server.messages.ConnectMessage;
import server.messages.DisconnectMessage;
import server.messages.ServerMsg;
import server.messages.TextMessage;
import util.Tuple;
import util.Utils;
import client.ChatClient;
import client.ClientCallback;

import java.util.Optional;

public class Messenger extends Application {

    public static final int DEFAULT_PORT = 3141;

    private ChatClient client;

    // made scrollPane a field so animation can access it
    private ScrollPane scrollPane;
    private VBox messageContainer;

    public static void main(String[] args) {
        launch(args); // launches JavaFX runtime
    }

    @Override
    public void start(Stage primaryStage) {
        primaryStage.initStyle(StageStyle.UNIFIED);

        client = new ChatClient();

        client.onClientFailedConnection = new ClientCallback<Object>() {
            // Failed connection
            @Override
            public void run(Object value) {
                System.exit(0);
            }
        };

        client.onClientConnected = new ClientCallback<Object>() {
            // Client connected
            @Override
            public void run(Object value) {
                primaryStage.setScene(setupMessageView());
            }
        };

        client.onMessageReceived = value -> Platform.runLater(() -> receivedMessage(value));

        client.searchForConnection(new ClientCallback<String>() {
            // On Found Connection
            @Override
            public void run(String value) {
                client.connect(DEFAULT_PORT, value);
            }
        }, new ClientCallback<Object>() {
            // On Not Found Connection
            @Override
            public void run(Object value) {
                askConnectToServer();
            }
        });

        primaryStage.setScene(setupLoadingView());

        primaryStage.setMinHeight(500);
        primaryStage.setMinWidth(700);

        primaryStage.setTitle("Messenger");
        primaryStage.show();
    }

    private void askConnectToServer() {
        TextInputDialog dialog = new TextInputDialog("127.0.0.1");
        dialog.setTitle("Server verbinden");
        dialog.setHeaderText("Zieladresse:");
        dialog.setContentText("Bitte IP eingeben:");

        dialog.getDialogPane().getStylesheets().add(getClass().getResource("root.css").toExternalForm());
        dialog.getDialogPane().getStyleClass().add("custom-input-dialog");


        Optional<String> result = dialog.showAndWait();
        if (result.isPresent()) {
            client.connect(DEFAULT_PORT, result.get());
        }
        else {
            System.exit(0);
        }
    }

    private Scene setupLoadingView() {
        StackPane root = new StackPane();
        root.setBackground(null);
        root.getStyleClass().add("root");

        Scene scene = new Scene(root, 1000, 600);
        scene.setFill(javafx.scene.paint.Color.TRANSPARENT);
        scene.getStylesheets().add(getClass().getResource("root.css").toExternalForm());

        ImageView view = new ImageView(getClass().getResource("loader.gif").toExternalForm());
        view.setOpacity(0.5);
        view.setFitWidth(50);
        view.setFitHeight(50);
        view.setPreserveRatio(true); // optional, keeps aspect ratio
        root.getChildren().add(view);

        return scene;
    }

    private void receivedMessage(ServerMsg msg) {
        if(msg instanceof TextMessage) {
            var node = msg.senderIP != client.getThisAddress() ? createSenderBubble(((TextMessage)msg).content) : createReceiverBubble(((TextMessage)msg).content);
            addMessageNode(node, msg.senderIP != client.getThisAddress());
        }
        
        if(msg instanceof ConnectMessage || msg instanceof DisconnectMessage) {
        	connectedClientsChanged();
        }
    }
    
    private void connectedClientsChanged() {
    	
    }

    private void sendMessage(String message) {
        client.sendMessageToServer(message);
    }

    private Scene setupMessageView() {
        BorderPane root = new BorderPane();
        root.setBackground(null);
        root.getStyleClass().add("root");

        // Whole message view
        BorderPane messageView = new BorderPane();
        messageView.setBackground(null);
        BorderPane.setMargin(messageView, new Insets(12, 12, 12, 12));
        root.setCenter(messageView);

        // Sidebar
        StackPane sidebar = new StackPane();
        messageView.setLeft(sidebar);
        sidebar.setPrefWidth(200);
        sidebar.getStyleClass().add("outline");
        sidebar.getStyleClass().add("sidebar");

        // Message pane stuff
        BorderPane messagePane = new BorderPane();
        messagePane.setBackground(null);
        messageView.setCenter(messagePane);
        BorderPane.setMargin(messagePane, new Insets(5, 5, 5, 20));

        // Messages container
        messageContainer = new VBox(5);
        messageContainer.setBackground(Background.EMPTY);
        messageContainer.getStyleClass().add("message-container");
        messageContainer.setPadding(new Insets(0, 0, 30, 0)); // bottom padding

        messageContainer.setAlignment(Pos.BOTTOM_LEFT); // <- Align children to bottom

        scrollPane = new ScrollPane();
        messagePane.setCenter(scrollPane);
        scrollPane.setContent(messageContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setBackground(Background.EMPTY);
        scrollPane.getStyleClass().add("scroll-pane");

        scrollPane.viewportBoundsProperty().addListener((obs, oldVal, newVal) -> {
            messageContainer.setMinHeight(newVal.getHeight());
        });

        // Create fade effect
        Region fadeRegion = new Region();
        fadeRegion.setBackground(new Background(new BackgroundFill(
                new LinearGradient(
                        0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                        new Stop(0, Color.web("#1e1e1e")),
                        new Stop(0.05, Color.TRANSPARENT),
                        new Stop(0.95, Color.TRANSPARENT),
                        new Stop(1, Color.web("#1e1e1e"))
                ),
                CornerRadii.EMPTY,
                Insets.EMPTY
        )));

        // Bind size without circular dependency
        fadeRegion.prefWidthProperty().bind(scrollPane.widthProperty());
        fadeRegion.prefHeightProperty().bind(scrollPane.heightProperty());

        // Stack the scrollpane with the fade overlay
        StackPane stackPane = new StackPane(scrollPane, fadeRegion);
        fadeRegion.setMouseTransparent(true); // Allow scroll events to pass through
        messagePane.setCenter(stackPane);

        // remove the immediate snap-to-bottom behavior; we'll animate scroll on add
//        messageContainer.heightProperty().addListener((obs, oldVal, newVal) -> {
//            scrollPane.setVvalue(1.0);
//        });

        // Blurred label in the middle
        Label centerLabel = new Label("This is blurred text");
        centerLabel.setStyle("-fx-font-size: 24px; -fx-text-fill: #333;");
        centerLabel.setEffect(new GaussianBlur(5));

        BorderPane bottomToolbar = new BorderPane();
        bottomToolbar.setPrefHeight(30);
        messagePane.setBottom(bottomToolbar);

        TextField input = new TextField();
        bottomToolbar.setCenter(input);
        BorderPane.setMargin(input, new Insets(0, 0, 0, 5));
        input.setPromptText("Type a message...");
        input.getStyleClass().add("message-input-textfield");
        input.getStyleClass().add("outline");
        input.setOnKeyPressed( event -> {
            if( event.getCode() == KeyCode.ENTER ) {
                sendMessage(input.getText());
                input.setText("");
            }
        });

        Button attachment = new Button("+");
        bottomToolbar.setLeft(attachment);
        BorderPane.setMargin(attachment, new Insets(0, 5, 0, 0));
        attachment.getStyleClass().add("circular-button");
        attachment.getStyleClass().add("outline");
        attachment.setPrefWidth(33);

        Scene scene = new Scene(root, 1000, 600);
        scene.setFill(javafx.scene.paint.Color.TRANSPARENT);
        scene.getStylesheets().add(getClass().getResource("root.css").toExternalForm());

        return scene;
    }

    /**
     * Adds the node to the message container and runs the "iMessage-like" entry animation.
     *
     * @param node the message node container (an HBox containing the bubble)
     * @param incoming true if the message is incoming (sender), false if outgoing (receiver)
     */
    private void addMessageNode(Node node, boolean incoming) {
        // Place initial state for animation
        node.setOpacity(0.0);

        // Slide from left or right
        double initialTranslateX = incoming ? 50 : -50;
        double initialTranslateY = 250;
//        node.setTranslateX(initialTranslateX);
        node.setTranslateY(initialTranslateY);
        node.setScaleX(0.98);
        node.setScaleY(0.98);

        // Add to container
        messageContainer.getChildren().add(node);

        // Fade in
        FadeTransition fade = new FadeTransition(Duration.millis(400), node);
        fade.setFromValue(0.0);
        fade.setToValue(1.0);
        fade.setInterpolator(Interpolator.EASE_OUT);

        // Slide in
        TranslateTransition slide = new TranslateTransition(Duration.millis(500), node);
//        slide.setFromX(initialTranslateX);
        slide.setFromY(initialTranslateY);
//        slide.setToX(0);
        slide.setToY(0);
        slide.setInterpolator(Interpolator.SPLINE(.22,1,.29,.98)); // nice ease

        // small pop
        ScaleTransition pop = new ScaleTransition(Duration.millis(160), node);
        pop.setFromX(0.98);
        pop.setFromY(0.98);
        pop.setToX(1.0);
        pop.setToY(1.0);
        pop.setInterpolator(Interpolator.EASE_OUT);

        ParallelTransition in = new ParallelTransition(fade, slide, pop);
        in.play();

        new Thread() {
        	public void run() {
        		try {
					Thread.sleep(15);
				} catch (InterruptedException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
        		
        		Platform.runLater(() -> {        			
        			// smooth scroll to bottom after small delay so layout settles
        			animateScrollToBottom(Duration.millis(250));
        		});
        	}
        }.run();
    }

    /**
     * Smoothly animates the ScrollPane's vValue property to 1.0 (bottom).
     */
    private void animateScrollToBottom(Duration duration) {
        if (scrollPane == null) return;

        // current and target values
        double from = scrollPane.getVvalue();
        double to = 1.0;

        if (Math.abs(to - from) < 1e-6) {
            scrollPane.setVvalue(to);
            return;
        }

        KeyValue kv = new KeyValue(scrollPane.vvalueProperty(), to, Interpolator.SPLINE(.22,1,.29,.98));
        KeyFrame kf = new KeyFrame(duration, kv);
        Timeline tl = new Timeline(kf);
        tl.play();
    }

    private Tuple<Label, HBox> createBubble(String message, String styleClass) {
    	Label bubble = new Label(message);
    	bubble.setWrapText(true);
    	bubble.setMaxWidth(300); // prevent super-wide messages
    	bubble.setPadding(new Insets(8, 12, 8, 12));

    	// Check if the message is below 4 chars and only contains Emojis
    	if(message.length() <= 3 && Utils.areAllEmojis(message))
    		bubble.getStyleClass().add("emoji-bubble");
    	else
    		bubble.getStyleClass().add(styleClass);
    	
    	HBox container = new HBox(bubble);
    	container.setPadding(new Insets(5, 10, 5, 10));
    	return new Tuple<Label, HBox>(bubble, container);
    }
    
    private Node createSenderBubble(String message) {
    	var bubble = createBubble(message, "sender-bubble");
    	bubble.y.setAlignment(Pos.CENTER_RIGHT);
        return bubble.y;
    }

    private Node createReceiverBubble(String message) {
    	var bubble = createBubble(message, "receiver-bubble");
    	bubble.y.setAlignment(Pos.CENTER_RIGHT);
        return bubble.y;
    }
}
