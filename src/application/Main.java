package application;

import java.util.Hashtable;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class Main extends Application {

    private static final int MIN_ALLOWED = 0;
    private static final int MAX_ALLOWED = 100;
    private static final int MAX_RUNS = 5;

    private final Hashtable<Integer, String> runResults = new Hashtable<>();

    private TextField minField;
    private TextField maxField;
    private TextField quantityField;
    private Button generateButton;
    private Label latestResultLabel;
    private TextArea historyArea;
    private Label statusLabel;

    @Override
    public void start(Stage primaryStage) {
        Label titleLabel = new Label("Quick Pick Lotto");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        GridPane inputGrid = new GridPane();
        inputGrid.setHgap(10);
        inputGrid.setVgap(10);
        inputGrid.setAlignment(Pos.CENTER);

        minField = new TextField();
        minField.setPromptText("0 - 100");
        minField.setPrefWidth(180);

        maxField = new TextField();
        maxField.setPromptText("0 - 100");
        maxField.setPrefWidth(180);

        quantityField = new TextField();
        quantityField.setPromptText("e.g., 6");
        quantityField.setPrefWidth(180);

        inputGrid.add(new Label("Minimum Number:"), 0, 0);
        inputGrid.add(minField, 1, 0);
        inputGrid.add(new Label("Maximum Number:"), 0, 1);
        inputGrid.add(maxField, 1, 1);
        inputGrid.add(new Label("Quantity of Balls:"), 0, 2);
        inputGrid.add(quantityField, 1, 2);

        generateButton = new Button("Generate Lotto Numbers");
        generateButton.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-padding: 8 18;");
        generateButton.setOnAction(e -> handleGenerate());

        Label latestHeader = new Label("Your Lotto Numbers (Latest Result):");
        latestHeader.setStyle("-fx-font-weight: bold;");

        latestResultLabel = new Label("No numbers generated yet.");
        latestResultLabel.setStyle(
                "-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1a4d8f; "
                + "-fx-padding: 8; -fx-background-color: #eef4fb; -fx-border-color: #b8d0eb; -fx-border-radius: 4;");
        latestResultLabel.setMaxWidth(Double.MAX_VALUE);
        latestResultLabel.setAlignment(Pos.CENTER);
        latestResultLabel.setWrapText(true);
        
        Label historyHeader = new Label("Run History (Current Session - Max 5 Runs):");
        historyHeader.setStyle("-fx-font-weight: bold;");

        historyArea = new TextArea();
        historyArea.setEditable(false);
        historyArea.setPrefRowCount(6);
        historyArea.setWrapText(true);
        historyArea.setPromptText("Completed draws will appear here...");

        statusLabel = new Label("Ready. Enter values between 0 and 100.");
        statusLabel.setWrapText(true);
        statusLabel.setStyle("-fx-text-fill: #333333;");

        VBox root = new VBox(12,
                titleLabel,
                inputGrid,
                generateButton,
                latestHeader,
                latestResultLabel,
                historyHeader,
                historyArea,
                statusLabel);
        root.setPadding(new Insets(20));
        root.setAlignment(Pos.TOP_CENTER);

        Scene scene = new Scene(root, 460, 520);
        primaryStage.setTitle("JavaFX Lotto Number Generator");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private void handleGenerate() {
        if (runResults.size() >= MAX_RUNS) {
            setStatus("Maximum limit of 5 runs reached for this session. Restart the application for a new session.", "#c62828");
            return;
        }

        String minText = minField.getText().trim();
        String maxText = maxField.getText().trim();
        String qtyText = quantityField.getText().trim();

        if (minText.isEmpty() || maxText.isEmpty() || qtyText.isEmpty()) {
            setStatus("Validation error: All fields are required.", "#c62828");
            return;
        }

        int minNumber;
        int maxNumber;
        int quantity;
        try {
            minNumber = Integer.parseInt(minText);
            maxNumber = Integer.parseInt(maxText);
            quantity = Integer.parseInt(qtyText);
        } catch (NumberFormatException ex) {
            setStatus("Validation error: Please enter valid whole numbers only.", "#c62828");
            return;
        }

        if (minNumber < MIN_ALLOWED || minNumber > MAX_ALLOWED
                || maxNumber < MIN_ALLOWED || maxNumber > MAX_ALLOWED) {
            setStatus("Validation error: Minimum and maximum numbers must be between 0 and 100.", "#c62828");
            return;
        }

        if (minNumber > maxNumber) {
            setStatus("Validation error: Minimum number cannot be greater than maximum number.", "#c62828");
            return;
        }

        if (quantity <= 0) {
            setStatus("Validation error: Quantity of balls must be a positive whole number.", "#c62828");
            return;
        }

        int availableCount = maxNumber - minNumber + 1;
        if (quantity > availableCount) {
            setStatus("Validation error: Quantity (" + quantity + ") exceeds available unique numbers ("
                    + availableCount + ") in the selected range.", "#c62828");
            return;
        }

        generateButton.setDisable(true);
        setStatus("Generating numbers and saving to database...", "#1565c0");

        LottoGeneratorTask task = new LottoGeneratorTask(
                minNumber,
                maxNumber,
                quantity,
                (formattedNumbers, dbRunId) -> {
                    int runNumber = runResults.size() + 1;
                    runResults.put(runNumber, formattedNumbers);

                    latestResultLabel.setText(formattedNumbers);
                    refreshRunHistory();

                    if (runResults.size() >= MAX_RUNS) {
                        setStatus("Run " + runNumber + "/" + MAX_RUNS + " saved to database (DB ID: " + dbRunId
                                + "). Session limit of 5 runs reached.", "#2e7d32");
                    } else {
                        setStatus("Run " + runNumber + "/" + MAX_RUNS + " saved to database (DB ID: " + dbRunId + ").",
                                "#2e7d32");
                    }
                    generateButton.setDisable(false);
                },
                errorMessage -> {
                    setStatus(errorMessage, "#c62828");
                    generateButton.setDisable(false);
                });

        Thread workerThread = new Thread(task);
        workerThread.setDaemon(true);
        workerThread.start();
    }

    private void refreshRunHistory() {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= runResults.size(); i++) {
            String numbers = runResults.get(i);
            sb.append("Run ").append(i).append(": ").append(numbers).append("\n");
        }
        historyArea.setText(sb.toString());
    }

    private void setStatus(String message, String colorHex) {
        statusLabel.setText(message);
        statusLabel.setStyle("-fx-text-fill: " + colorHex + "; -fx-font-weight: bold;");
    }

    public static void main(String[] args) {
        launch(args);
    }
}