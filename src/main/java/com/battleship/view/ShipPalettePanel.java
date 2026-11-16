package com.battleship.view;
import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.Map;

public class ShipPalettePanel extends JPanel {
    private String selectedShipType = "BATTLESHIP";
    private boolean isHorizontal = true;

    // Counters of remaining ships according to specification (10 total)
    private final Map<String, Integer> shipCounts = new HashMap<>();
    private final Map<String, JButton> shipButtons = new HashMap<>();

    private JButton rotateButton;
    private JButton resetButton;
    private JButton readyButton;
    private JLabel statusLabel;

    public ShipPalettePanel(Runnable onReset, Runnable onReady) {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createTitledBorder("Ship Placement Controls (함선 배치)"));

        initCounts();

        // Top: Ship selection buttons
        JPanel shipsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        addShipButton(shipsPanel, "BATTLESHIP", "Battleship (4)", 4);
        addShipButton(shipsPanel, "CRUISER", "Cruiser (3)", 3);
        addShipButton(shipsPanel, "DESTROYER", "Destroyer (2)", 2);
        addShipButton(shipsPanel, "SUBMARINE", "Submarine (1)", 1);

        // Bottom: Controls (Turn, Reset, Ready)
        JPanel controlsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));

        rotateButton = new JButton("Direction: HORIZONTAL");
        rotateButton.addActionListener(e -> toggleDirection());

        resetButton = new JButton("Reset Fleet");
        resetButton.addActionListener(e -> {
            resetPalette();
            if (onReset != null) onReset.run();
        });

        readyButton = new JButton("READY (준비 완료)");
        readyButton.setEnabled(false); // Activates only when all 10 ships are deployed.
        readyButton.setBackground(new Color(46, 204, 113));
        readyButton.setForeground(Color.WHITE);
        readyButton.addActionListener(e -> {
            if (onReady != null) onReady.run();
        });

        controlsPanel.add(rotateButton);
        controlsPanel.add(resetButton);
        controlsPanel.add(readyButton);

        statusLabel = new JLabel("Select a ship and click on 'MY FLEET' grid to place it.", SwingConstants.CENTER);
        statusLabel.setForeground(new Color(44, 62, 80));

        add(shipsPanel, BorderLayout.NORTH);
        add(controlsPanel, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        updateButtonStyles();
    }

    private void initCounts() {
        shipCounts.put("BATTLESHIP", 1);
        shipCounts.put("CRUISER", 2);
        shipCounts.put("DESTROYER", 3);
        shipCounts.put("SUBMARINE", 4);
    }

    private void addShipButton(JPanel panel, String type, String label, int size) {
        JButton btn = new JButton(label + " [x" + shipCounts.get(type) + "]");
        btn.addActionListener(e -> {
            if (shipCounts.get(type) > 0) {
                selectedShipType = type;
                updateButtonStyles();
            }
        });
        shipButtons.put(type, btn);
        panel.add(btn);
    }

    private void toggleDirection() {
        isHorizontal = !isHorizontal;
        rotateButton.setText(isHorizontal ? "Direction: HORIZONTAL" : "Direction: VERTICAL");
    }

    public void decrementShipCount(String type) {
        int current = shipCounts.getOrDefault(type, 0);
        if (current > 0) {
            shipCounts.put(type, current - 1);
            updateButtonLabels();

            // If the current type is exhausted, we automatically select the next available one
            if (shipCounts.get(type) == 0) {
                selectedShipType = null;
                for (Map.Entry<String, Integer> entry : shipCounts.entrySet()) {
                    if (entry.getValue() > 0) {
                        selectedShipType = entry.getKey();
                        break;
                    }
                }
            }
            updateButtonStyles();
            checkAllPlaced();
        }
    }

    private void updateButtonLabels() {
        shipButtons.get("BATTLESHIP").setText("Battleship (4) [x" + shipCounts.get("BATTLESHIP") + "]");
        shipButtons.get("CRUISER").setText("Cruiser (3) [x" + shipCounts.get("CRUISER") + "]");
        shipButtons.get("DESTROYER").setText("Destroyer (2) [x" + shipCounts.get("DESTROYER") + "]");
        shipButtons.get("SUBMARINE").setText("Submarine (1) [x" + shipCounts.get("SUBMARINE") + "]");
    }

    private void updateButtonStyles() {
        for (Map.Entry<String, JButton> entry : shipButtons.entrySet()) {
            String type = entry.getKey();
            JButton btn = entry.getValue();
            int count = shipCounts.get(type);

            btn.setEnabled(count > 0);
            if (type.equals(selectedShipType) && count > 0) {
                btn.setBackground(new Color(52, 152, 219));
                btn.setForeground(Color.WHITE);
            } else {
                btn.setBackground(UIManager.getColor("Button.background"));
                btn.setForeground(Color.BLACK);
            }
        }
    }

    private void checkAllPlaced() {
        boolean allPlaced = shipCounts.values().stream().allMatch(count -> count == 0);
        readyButton.setEnabled(allPlaced);
        if (allPlaced) {
            setStatus("All 10 ships placed! Click READY to start.", new Color(39, 174, 96));
        }
    }

    public void resetPalette() {
        initCounts();
        selectedShipType = "BATTLESHIP";
        isHorizontal = true;
        rotateButton.setText("Direction: HORIZONTAL");
        readyButton.setEnabled(false);
        updateButtonLabels();
        updateButtonStyles();
        setStatus("Fleet reset. Select a ship to place.", new Color(44, 62, 80));
    }

    public void setStatus(String message, Color color) {
        statusLabel.setText(message);
        statusLabel.setForeground(color);
    }

    public String getSelectedShipType() {
        return selectedShipType;
    }

    public int getSelectedShipSize() {
        if (selectedShipType == null) return 0;
        switch (selectedShipType) {
            case "BATTLESHIP": return 4;
            case "CRUISER": return 3;
            case "DESTROYER": return 2;
            case "SUBMARINE": return 1;
            default: return 0;
        }
    }

    public boolean isHorizontal() {
        return isHorizontal;
    }
}