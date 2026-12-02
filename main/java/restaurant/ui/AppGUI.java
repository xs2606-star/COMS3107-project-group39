package restaurant.ui;

import restaurant.common.Inspection;
import restaurant.common.RestaurantSummary;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Graphical user interface for the restaurant app (Part 2.3).
 *
 * This class is in the UI tier: it only reads what the user typed, calls the
 * RestaurantProcessor, and shows the result. It supports the three original
 * features and the four new features from Part 2.1, with the same error
 * handling as the text menu in UI.
 */
public class AppGUI {

    static final String NO_DATA = "No data found";
    static final String NO_RESTAURANTS = "No restaurants found";
    static final String INVALID = "Invalid selection";

    // Index of each feature in FEATURES. The order matches the text menu (1-7).
    static final int INSPECTION = 0;
    static final int RESTAURANT_INFO = 1;
    static final int IN_NEIGHBORHOOD = 2;
    static final int NEIGHBORHOOD_AND_CUISINE = 3;
    static final int BEST_BY_CUISINE = 4;
    static final int BY_PRICE_LEVEL = 5;
    static final int BY_CUISINE = 6;

    private static final String[] FEATURES = {
            "1: Show inspection for restaurant",
            "2: Show restaurant info",
            "3: Get restaurants in neighborhood",
            "4: Search by neighborhood and cuisine",
            "5: Best restaurants by cuisine in neighborhood",
            "6: Restaurants by price level in neighborhood",
            "7: Restaurants by cuisine"
    };

    // Labels of the two input fields for each feature. null means the second field is not used.
    private static final String[][] FIELD_LABELS = {
            {"Restaurant name:", null},
            {"Restaurant name:", null},
            {"Neighborhood:", null},
            {"Neighborhood:", "Cuisine type:"},
            {"Neighborhood:", null},
            {"Neighborhood:", "Price level (1-4):"},
            {"Cuisine type:", null}
    };

    private final RestaurantProcessor processor;

    private JFrame frame;
    private JComboBox<String> featureBox;
    private JLabel firstLabel;
    private JLabel secondLabel;
    private JTextField firstField;
    private JTextField secondField;
    private JLabel messageLabel;
    private JTextArea outputArea;

    public AppGUI(RestaurantProcessor processor) {
        this.processor = processor;
    }

    /** Builds the window and shows it. Must be called on the Swing event thread. */
    public void show() {
        featureBox = new JComboBox<>(FEATURES);
        firstLabel = new JLabel();
        secondLabel = new JLabel();
        firstField = new JTextField(28);
        secondField = new JTextField(28);
        messageLabel = new JLabel(" ");
        outputArea = new JTextArea(22, 100);
        outputArea.setEditable(false);
        outputArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        JButton searchButton = new JButton("Search");
        JButton clearButton = new JButton("Clear");

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 6, 12));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0; c.gridy = 0;
        form.add(new JLabel("Feature:"), c);
        c.gridx = 1; c.gridwidth = 2;
        form.add(featureBox, c);
        c.gridwidth = 1;

        c.gridx = 0; c.gridy = 1;
        form.add(firstLabel, c);
        c.gridx = 1;
        form.add(firstField, c);

        c.gridx = 0; c.gridy = 2;
        form.add(secondLabel, c);
        c.gridx = 1;
        form.add(secondField, c);

        JPanel buttons = new JPanel();
        buttons.add(searchButton);
        buttons.add(clearButton);
        c.gridx = 1; c.gridy = 3;
        form.add(buttons, c);

        c.gridx = 0; c.gridy = 4; c.gridwidth = 3;
        form.add(messageLabel, c);

        featureBox.addActionListener(e -> updateFields());
        searchButton.addActionListener(e -> search());
        clearButton.addActionListener(e -> clear());
        // pressing Enter in either text field is the same as clicking Search
        firstField.addActionListener(e -> search());
        secondField.addActionListener(e -> search());

        frame = new JFrame("NYC Restaurants");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());
        frame.add(form, BorderLayout.NORTH);
        frame.add(new JScrollPane(outputArea), BorderLayout.CENTER);

        updateFields();
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    /** Shows the right labels for the selected feature and hides the second field if it isn't needed. */
    private void updateFields() {
        String[] labels = FIELD_LABELS[featureBox.getSelectedIndex()];
        firstLabel.setText(labels[0]);
        boolean needsSecond = labels[1] != null;
        secondLabel.setText(needsSecond ? labels[1] : "");
        secondLabel.setVisible(needsSecond);
        secondField.setVisible(needsSecond);
        clear();
    }

    private void clear() {
        firstField.setText("");
        secondField.setText("");
        outputArea.setText("");
        showMessage(" ", Color.DARK_GRAY);
        firstField.requestFocusInWindow();
    }

    /** Runs the selected feature with what the user typed and shows the result or an error message. */
    private void search() {
        int feature = featureBox.getSelectedIndex();
        String first = firstField.getText().trim();
        String second = secondField.getText().trim();

        // Feature 6: the price level has to be an int between 1 and 4. If it isn't,
        // show the error and put the cursor back in that field so the user can try again.
        if (feature == BY_PRICE_LEVEL && !isValidPriceLevel(second)) {
            outputArea.setText("");
            showMessage(INVALID, Color.RED);
            secondField.requestFocusInWindow();
            secondField.selectAll();
            return;
        }

        String result;
        try {
            result = runFeature(feature, first, second);
        } catch (IllegalArgumentException | IllegalStateException e) {
            // the processor rejected the input; nothing to show
            result = feature <= IN_NEIGHBORHOOD ? NO_DATA : NO_RESTAURANTS;
        }

        if (result.equals(NO_DATA) || result.equals(NO_RESTAURANTS)) {
            outputArea.setText("");
            showMessage(result, Color.RED);
        } else {
            outputArea.setText(result);
            outputArea.setCaretPosition(0);
            showMessage(" ", Color.DARK_GRAY);
        }
    }

    private void showMessage(String text, Color color) {
        messageLabel.setForeground(color);
        messageLabel.setText(text);
    }

    /** True if the text is an int between 1 and 4. */
    static boolean isValidPriceLevel(String text) {
        try {
            int level = Integer.parseInt(text.trim());
            return level >= 1 && level <= 4;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Calls the processor for the given feature and returns the text to display,
     * or NO_DATA / NO_RESTAURANTS if there is nothing to show.
     * For BY_PRICE_LEVEL, second must already be a valid price level.
     */
    String runFeature(int feature, String first, String second) {
        boolean originalFeature = feature <= IN_NEIGHBORHOOD;
        String nothingFound = originalFeature ? NO_DATA : NO_RESTAURANTS;

        if (first.isEmpty() || (feature == NEIGHBORHOOD_AND_CUISINE && second.isEmpty())) {
            return nothingFound;
        }

        if (feature == INSPECTION) {
            Optional<Inspection> inspection = processor.getInspectionForRestaurant(first);
            return inspection.isPresent() ? inspection.get().toString() : nothingFound;
        }
        if (feature == RESTAURANT_INFO) {
            Optional<RestaurantSummary> summary = processor.getRestaurantInfo(first);
            return summary.isPresent() ? summary.get().toString() : nothingFound;
        }
        if (feature == BY_CUISINE) {
            Map<String, List<RestaurantSummary>> byNeighborhood = processor.getRestaurantsByCuisine(first);
            if (byNeighborhood.isEmpty()) {
                return nothingFound;
            }
            StringBuilder text = new StringBuilder();
            for (Map.Entry<String, List<RestaurantSummary>> entry : byNeighborhood.entrySet()) {
                text.append(entry.getKey()).append(":\n");
                for (RestaurantSummary r : entry.getValue()) {
                    text.append("    ").append(r).append("\n");
                }
            }
            return text.toString();
        }

        List<RestaurantSummary> list;
        if (feature == IN_NEIGHBORHOOD) {
            list = processor.getRestaurantsInNeighborhood(first);
        } else if (feature == NEIGHBORHOOD_AND_CUISINE) {
            list = processor.getRestaurantsByNeighborhoodAndCuisine(first, second);
        } else if (feature == BEST_BY_CUISINE) {
            list = processor.getBestRestaurantsByCuisine(first);
        } else {
            list = processor.getRestaurantsByPriceLevel(first, Integer.parseInt(second.trim()));
        }

        if (list.isEmpty()) {
            return nothingFound;
        }
        StringBuilder text = new StringBuilder();
        for (RestaurantSummary r : list) {
            text.append(r).append("\n");
        }
        return text.toString();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            RestaurantProcessor processor;
            try {
                // same three files as restaurant.Main; they are read from the working directory
                InspectionReader ir = new InspectionReader("inspections.csv");
                RatingReader rr = new RatingReader("ratings.csv");
                ZipCodeReader zcr = new ZipCodeReader("nyc-zip-codes.csv");
                processor = new RestaurantProcessor(rr, ir, zcr);
            } catch (RuntimeException e) {
                JOptionPane.showMessageDialog(null,
                        "Could not load the data files: " + e.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            new AppGUI(processor).show();
        });
    }
}
