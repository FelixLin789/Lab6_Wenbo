package application;

import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import javafx.application.Platform;

public class LottoGeneratorTask implements Runnable {

    private final int minNumber;
    private final int maxNumber;
    private final int quantity;
    private final BiConsumer<String, Integer> onSuccess;
    private final Consumer<String> onError;

    public LottoGeneratorTask(
            int minNumber,
            int maxNumber,
            int quantity,
            BiConsumer<String, Integer> onSuccess,
            Consumer<String> onError) {
        this.minNumber = minNumber;
        this.maxNumber = maxNumber;
        this.quantity = quantity;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    public void run() {
        try {
            
            SecureRandom secureRandom = new SecureRandom();
            Set<Integer> uniqueSortedNumbers = new TreeSet<>();
            int range = maxNumber - minNumber + 1;

            while (uniqueSortedNumbers.size() < quantity) {
                int randomNum = minNumber + secureRandom.nextInt(range);
                uniqueSortedNumbers.add(randomNum);
            }

            String formattedNumbers = uniqueSortedNumbers.stream()
                    .map(String::valueOf)
                    .collect(Collectors.joining(", "));

            int dbRunId = DatabaseHelper.saveLottoResult(minNumber, maxNumber, quantity, formattedNumbers);

            Platform.runLater(() -> onSuccess.accept(formattedNumbers, dbRunId));

        } catch (SQLException e) {
            Platform.runLater(() -> onError.accept("Database error: " + e.getMessage()));
        } catch (Exception e) {
            Platform.runLater(() -> onError.accept("Unexpected error: " + e.getMessage()));
        }
    }
}