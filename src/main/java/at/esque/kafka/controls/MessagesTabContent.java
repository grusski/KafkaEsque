package at.esque.kafka.controls;

import at.esque.kafka.JsonUtils;
import at.esque.kafka.SystemUtils;
import at.esque.kafka.alerts.ErrorAlert;
import at.esque.kafka.topics.KafkaMessage;
import com.opencsv.bean.StatefulBeanToCsv;
import com.opencsv.bean.StatefulBeanToCsvBuilder;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.ListChangeListener;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.TablePosition;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.Duration;
import org.apache.commons.lang3.StringUtils;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public class MessagesTabContent extends VBox {

    private static final Pattern SIMPLE_OR_SPLIT_PATTERN = Pattern.compile("(?i)\\s+OR\\s+|\\|");

    @FXML
    private TextField messageSearchTextField;
    @FXML
    private KafkaMessageTableView messageTableView;
    @FXML
    private Tooltip helpIconToolTip;
    @FXML
    private ToggleButton filterModeToggleButton;
    private final StringProperty messageStatistics = new SimpleStringProperty("");

    public MessagesTabContent() {
        FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource(
                "/fxml/controls/messagesTab.fxml"));
        fxmlLoader.setRoot(this);
        fxmlLoader.setController(this);
        fxmlLoader.setClassLoader(getClass().getClassLoader());
        try {
            fxmlLoader.load();
        } catch (IOException exception) {
            throw new RuntimeException(exception);
        }
        setup();
    }

    private void setup() {
        messageSearchTextField.textProperty().addListener((observable, oldValue, newValue) -> applyMessageFilter(newValue));
        filterModeToggleButton.selectedProperty().addListener((observable, oldValue, newValue) -> {
            updateFilterModeControl();
            applyMessageFilter(messageSearchTextField.getText());
        });
        messageTableView.getBaseList().addListener((ListChangeListener<KafkaMessage>) change -> updateMessageStatistics());
        messageTableView.getFilteredMessages().addListener((ListChangeListener<KafkaMessage>) change -> updateMessageStatistics());
        messageTableView.getSelectionModel().getSelectedCells().addListener((ListChangeListener<TablePosition>) change -> updateMessageStatistics());
        messageTableView.setOnKeyPressed(generateMessageTableCopyEventHandler());
        helpIconToolTip.setText(buildToolTip());
        updateFilterModeControl();
        applyMessageFilter(messageSearchTextField.getText());
        helpIconToolTip.setShowDelay(Duration.seconds(1));
        updateMessageStatistics();
    }

    @FXML
    public void exportFileClick(ActionEvent event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save messages to file");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON File (*.json)", "*.json"));
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV File (*.csv)", "*.csv"));
        File selectedFile = fileChooser.showSaveDialog(this.getScene().getWindow());
        if (selectedFile != null) {
            String fileName = selectedFile.getName();
            String fileExtension = fileName.substring(fileName.lastIndexOf(".") + 1);
            try (Writer writer = new FileWriter(selectedFile.getAbsolutePath())) {
                if ("json".equals(fileExtension)) {
                    try {
                        JsonUtils.writeMessageToJsonFile(messageTableView.getItems(), writer);
                    } catch (Exception e) {
                        ErrorAlert.show(e);
                    }
                } else {
                    StatefulBeanToCsv<KafkaMessage> beanToCsv = new StatefulBeanToCsvBuilder<KafkaMessage>(writer).build();
                    messageTableView.getItems().forEach(message -> {
                        try {
                            beanToCsv.write(message);
                        } catch (Exception e) {
                            ErrorAlert.show(e);
                        }
                    });
                }
            } catch (Exception e) {
                ErrorAlert.show(e);
            }
        }
    }

    private EventHandler<? super KeyEvent> generateMessageTableCopyEventHandler() {
        Map<KeyCodeCombination, Function<KafkaMessage, String>> copyCombinations = Map.of(
                new KeyCodeCombination(KeyCode.C, KeyCombination.SHORTCUT_DOWN), KafkaMessage::getValue,
                new KeyCodeCombination(KeyCode.K, KeyCombination.SHORTCUT_DOWN), KafkaMessage::getKey,
                new KeyCodeCombination(KeyCode.O, KeyCombination.SHORTCUT_DOWN), message -> Long.toString(message.getOffset()),
                new KeyCodeCombination(KeyCode.P, KeyCombination.SHORTCUT_DOWN), message -> Integer.toString(message.getPartition()),
                new KeyCodeCombination(KeyCode.T, KeyCombination.SHORTCUT_DOWN), KafkaMessage::getTimestamp
        );

        return SystemUtils.generateTableCopySelectedItemCopyEventHandler(messageTableView, copyCombinations);
    }

    public KafkaMessageTableView getMessageTableView() {
        return messageTableView;
    }

    public StringProperty messageStatisticsProperty() {
        return messageStatistics;
    }

    private String buildToolTip() {
        return String.format("The following KeyCombinations let you copy data from the selected element in the messages table%n" +
                new KeyCodeCombination(KeyCode.C, KeyCombination.SHORTCUT_DOWN).getDisplayText() + " - copy value%n" +
                new KeyCodeCombination(KeyCode.K, KeyCombination.SHORTCUT_DOWN).getDisplayText() + " - copy key%n" +
                new KeyCodeCombination(KeyCode.O, KeyCombination.SHORTCUT_DOWN).getDisplayText() + " - copy offset%n" +
                new KeyCodeCombination(KeyCode.P, KeyCombination.SHORTCUT_DOWN).getDisplayText() + " - copy partition%n" +
                new KeyCodeCombination(KeyCode.T, KeyCombination.SHORTCUT_DOWN).getDisplayText() + " - copy timestamp");
    }

    private void updateFilterModeControl() {
        if (filterModeToggleButton.isSelected()) {
            filterModeToggleButton.setText("ADVANCED");
            filterModeToggleButton.setTooltip(new Tooltip("ADVANCED mode: full regex search"));
        } else {
            filterModeToggleButton.setText("SIMPLE");
            filterModeToggleButton.setTooltip(new Tooltip("SIMPLE mode: supports AND, OR and NOT"));
        }
    }

    private void applyMessageFilter(String filterQuery) {
        String trimmedQuery = StringUtils.trimToNull(filterQuery);
        if (trimmedQuery == null) {
            messageSearchTextField.setStyle("");
            messageTableView.getFilteredMessages().setPredicate(km -> true);
            return;
        }
        if (filterModeToggleButton.isSelected()) {
            applyAdvancedFilter(trimmedQuery);
            return;
        }
        messageSearchTextField.setStyle("");
        messageTableView.getFilteredMessages().setPredicate(km -> matchesSimpleFilter(km, trimmedQuery));
    }

    private void applyAdvancedFilter(String regex) {
        try {
            Pattern pattern = Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
            messageSearchTextField.setStyle("");
            messageTableView.getFilteredMessages().setPredicate(km -> matchesAdvancedFilter(km, pattern));
        } catch (PatternSyntaxException ignored) {
            messageSearchTextField.setStyle("-fx-text-inner-color: #d9534f;");
            messageTableView.getFilteredMessages().setPredicate(km -> false);
        }
    }

    private boolean matchesAdvancedFilter(KafkaMessage kafkaMessage, Pattern pattern) {
        return isMatch(pattern, kafkaMessage.getKey()) || isMatch(pattern, kafkaMessage.getValue());
    }

    private boolean isMatch(Pattern pattern, String value) {
        return value != null && pattern.matcher(value).find();
    }

    private boolean matchesSimpleFilter(KafkaMessage kafkaMessage, String filterQuery) {
        String[] orGroups = SIMPLE_OR_SPLIT_PATTERN.split(filterQuery);
        for (String orGroup : orGroups) {
            if (matchesSimpleAndGroup(kafkaMessage, orGroup)) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesSimpleAndGroup(KafkaMessage kafkaMessage, String orGroup) {
        List<SimpleFilterTerm> terms = parseSimpleFilterTerms(orGroup);
        if (terms.isEmpty()) {
            return false;
        }
        for (SimpleFilterTerm term : terms) {
            boolean termMatches = containsIgnoreCase(kafkaMessage.getKey(), term.value) || containsIgnoreCase(kafkaMessage.getValue(), term.value);
            if (term.negated == termMatches) {
                return false;
            }
        }
        return true;
    }

    private List<SimpleFilterTerm> parseSimpleFilterTerms(String orGroup) {
        String[] tokens = StringUtils.split(orGroup);
        List<SimpleFilterTerm> terms = new ArrayList<>();
        if (tokens == null || tokens.length == 0) {
            return terms;
        }
        boolean pendingNot = false;
        for (String token : tokens) {
            if ("AND".equalsIgnoreCase(token)) {
                continue;
            }
            if ("NOT".equalsIgnoreCase(token)) {
                pendingNot = !pendingNot;
                continue;
            }
            boolean negated = pendingNot;
            pendingNot = false;
            while (StringUtils.isNotEmpty(token) && (token.startsWith("!") || token.startsWith("-"))) {
                negated = !negated;
                token = token.substring(1);
            }
            if (StringUtils.isBlank(token)) {
                continue;
            }
            terms.add(new SimpleFilterTerm(token, negated));
        }
        return terms;
    }

    private boolean containsIgnoreCase(String source, String searchTerm) {
        return source != null && StringUtils.containsIgnoreCase(source, searchTerm);
    }

    private static class SimpleFilterTerm {
        private final String value;
        private final boolean negated;

        private SimpleFilterTerm(String value, boolean negated) {
            this.value = value;
            this.negated = negated;
        }
    }

    private void updateMessageStatistics() {
        int consumedMessages = messageTableView.getBaseList().size();
        int selectedRows = (int) messageTableView.getSelectionModel().getSelectedCells().stream()
                .map(TablePosition::getRow)
                .filter(row -> row >= 0)
                .distinct()
                .count();
        String filterStatistics = "-";
        if (StringUtils.trimToNull(messageSearchTextField.getText()) != null && !messageTableView.getFilteredMessages().isEmpty()) {
            filterStatistics = String.valueOf(messageTableView.getFilteredMessages().size());
        }
        String selectedStatistics = selectedRows > 0 ? String.valueOf(selectedRows) : "-";
        messageStatistics.set(String.format("Messages consumed: %d | filtered: %s | selected: %s",
                consumedMessages,
                filterStatistics,
                selectedStatistics));
    }
}
