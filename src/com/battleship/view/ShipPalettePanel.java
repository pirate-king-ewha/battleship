package com.battleship.view;
import battleShip_Enums.Direction;

import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import battleShip_Enums.ShipType;

public class ShipPalettePanel extends JPanel {
    private ShipType selectedShipType = ShipType.BATTLESHIP;
    private Direction currentDirection = Direction.HORIZONTAL;

    // Counters of remaining ships according to specification (10 total)
    private final Map<ShipType, Integer> shipCounts = new LinkedHashMap<>();
    private final Map<ShipType, StyleButton> shipButtons = new LinkedHashMap<>();

    private JButton rotateButton;
    private JButton autoPlaceButton; //add
    private JButton resetButton;
    private JButton readyButton;
    private JLabel statusLabel;

    public ShipPalettePanel(Runnable onAutoPlace, Runnable onReset, Runnable onReady) {
        setLayout(new BorderLayout(8, 4));
        setBackground(BoardThemeHelper.BG_CARD_WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225), 1, true),
                BorderFactory.createEmptyBorder(10, 16, 10, 16)
        ));
        initCounts();

        // Top: Ship selection buttons
        JPanel shipsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 4));
        shipsPanel.setOpaque(false);
        addShipButton(shipsPanel, ShipType.BATTLESHIP, "Battleship (4)");
        addShipButton(shipsPanel, ShipType.CRUISER, "Cruiser (3)");
        addShipButton(shipsPanel, ShipType.DESTROYER, "Destroyer (2)");
        addShipButton(shipsPanel, ShipType.SUBMARINE, "Submarine (1)");

        // Bottom: Controls (Turn, Reset, Ready)
        JPanel controlsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 4));
        controlsPanel.setOpaque(false);

        rotateButton = StyleButton.secondary("Direction: HORIZONTAL");
        BoardThemeHelper.styleActionButton(rotateButton, new Color(241, 245, 249), BoardThemeHelper.TEXT_NAVY);
        rotateButton.addActionListener(e -> toggleDirection());
        
        //add: auto place button
        autoPlaceButton = StyleButton.primary("Auto-Place");
        BoardThemeHelper.styleActionButton(autoPlaceButton, BoardThemeHelper.ACCENT_BLUE, Color.WHITE);
        autoPlaceButton.addActionListener(e -> {
            if (onAutoPlace != null) onAutoPlace.run();
        });

        resetButton = StyleButton.softDanger("Reset Fleet");
        BoardThemeHelper.styleActionButton(resetButton, new Color(254, 226, 226), new Color(185, 28, 28));
        resetButton.addActionListener(e -> {
            resetPalette();
            if (onReset != null) onReset.run();
        });

        readyButton = StyleButton.success("READY (준비 완료)");
        readyButton.setEnabled(false); // Activates only when all 10 ships are deployed.
        readyButton.setBackground(new Color(203, 213, 225));
        readyButton.setForeground(BoardThemeHelper.TEXT_MUTED);
        readyButton.setFont(new Font("SansSerif", Font.BOLD, 13));
        readyButton.setFocusPainted(false);
        readyButton.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        readyButton.addActionListener(e -> {
            if (onReady != null) onReady.run();
        });

        controlsPanel.add(rotateButton);
        controlsPanel.add(autoPlaceButton);
        controlsPanel.add(resetButton);
        controlsPanel.add(readyButton);

        statusLabel = new JLabel("Select a ship and click on 'MY FLEET' grid to place it.", SwingConstants.CENTER);
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        statusLabel.setForeground(BoardThemeHelper.TEXT_NAVY);

        add(shipsPanel, BorderLayout.NORTH);
        add(controlsPanel, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        updateButtonStyles();
    }

    private void initCounts() {
    	shipCounts.put(ShipType.BATTLESHIP, 1);
        shipCounts.put(ShipType.CRUISER, 2);
        shipCounts.put(ShipType.DESTROYER, 3);
        shipCounts.put(ShipType.SUBMARINE, 4);
    }

    private void addShipButton(JPanel panel, ShipType type, String label) {
    	StyleButton btn = StyleButton.secondary(label + " [x" + shipCounts.get(type) + "]");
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
    	currentDirection = (currentDirection == Direction.HORIZONTAL)? Direction.VERTICAL : Direction.HORIZONTAL;
        rotateButton.setText("Direction: " + currentDirection.name());
    }

    public void decrementShipCount(ShipType type) {
        int current = shipCounts.getOrDefault(type, 0);
        if (current > 0) {
            shipCounts.put(type, current - 1);
            updateButtonLabels();

            // Automatically select the next available ship type
            if (shipCounts.get(type) == 0) {
                selectedShipType = null;
                for (Map.Entry<ShipType, Integer> entry : shipCounts.entrySet()) {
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
    	shipButtons.get(ShipType.BATTLESHIP).setText("Battleship (4) [x" + shipCounts.get(ShipType.BATTLESHIP) + "]");
        shipButtons.get(ShipType.CRUISER).setText("Cruiser (3) [x" + shipCounts.get(ShipType.CRUISER) + "]");
        shipButtons.get(ShipType.DESTROYER).setText("Destroyer (2) [x" + shipCounts.get(ShipType.DESTROYER) + "]");
        shipButtons.get(ShipType.SUBMARINE).setText("Submarine (1) [x" + shipCounts.get(ShipType.SUBMARINE) + "]");
    }

    private void updateButtonStyles() {
        for (Map.Entry<ShipType, StyleButton> entry : shipButtons.entrySet()) {
            ShipType type = entry.getKey();
            StyleButton btn = entry.getValue();
            int count = shipCounts.get(type);

            btn.setEnabled(count > 0);
            if (type == selectedShipType && count > 0) {
            	btn.setColors(BoardThemeHelper.ACCENT_BLUE, Color.WHITE);
            } else {
            	btn.setColors(new Color(241, 245, 249), BoardThemeHelper.TEXT_NAVY);
            }
        }
    }

    private void checkAllPlaced() {
        boolean allPlaced = shipCounts.values().stream().allMatch(count -> count == 0);
        readyButton.setEnabled(allPlaced);
        if (allPlaced) {
        	readyButton.setBackground(BoardThemeHelper.ACCENT_GREEN);
            readyButton.setForeground(Color.WHITE);
            setStatus("All 10 ships placed! Click READY to start.", new Color(39, 174, 96));
        }
    }

    public void resetPalette() {
        initCounts();
        selectedShipType = ShipType.BATTLESHIP;
        currentDirection = Direction.HORIZONTAL;
        rotateButton.setText("Direction: HORIZONTAL");
        readyButton.setEnabled(false);
        readyButton.setBackground(new Color(203, 213, 225));
        readyButton.setForeground(BoardThemeHelper.TEXT_MUTED);
        updateButtonLabels();
        updateButtonStyles();
        setStatus("Fleet reset. Select a ship to place.", BoardThemeHelper.TEXT_NAVY);
    }

    public void setStatus(String message, Color color) {
        statusLabel.setText(message);
        statusLabel.setForeground(color);
    }

    public ShipType getSelectedShipType() {
        return selectedShipType;
    }
    
    public Direction getCurrentDirection() {
    	return currentDirection;
    }
}