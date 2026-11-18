package com.battleship.view;
import battleShip.Coordinate;
import battleShip.GameManager;
import battleShip.Player;
import battleShip_DTOs.AttackResult;
import battleShip_DTOs.PlacementResult;
import battleShip_Enums.AttackStatus;
import battleShip_Enums.Direction;
import battleShip_Enums.GameState;
import battleShip_Enums.ShipType;
import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public class MainFrame extends JFrame {
	private JButton[][] playerBoard = new JButton[10][10];
    private JButton[][] enemyBoard = new JButton[10][10];
    
    //Game Manager from Anna's logic
    private GameManager gameManager;
    private Player localPlayer;
    private Player opponentPlayer;
    
    //Tracks placed ships in UI to support click-to-rotate and drag-and-drop via gameManager.moveShip()
    private static class PlacedShipInfo {
    	String shipId;
    	ShipType type;
    	int startRow;
    	int startCol;
    	Direction direction;
    	
    	PlacedShipInfo(String shipId, ShipType type, int startRow, int startCol, Direction direction) {
            this.shipId = shipId;
            this.type = type;
            this.startRow = startRow;
            this.startCol = startCol;
            this.direction = direction;
        }
    }
    
    private final String[][] cellShipId = new String[10][10];
    private final Map<String, PlacedShipInfo> placedShips = new HashMap<>();
    private PlacedShipInfo draggedShip = null;
    
    private ShipPalettePanel palettePanel;
    private JLabel topStatusLabel;
    
    // Colors of states
    private final Color COLOR_SEA = new Color(235, 245, 251);
    private final Color COLOR_SHIP = new Color(44, 62, 80);
    private final Color COLOR_HIT = new Color(130, 224, 170);
    private final Color COLOR_MISS = new Color(241, 148, 138);
    
    public MainFrame() {
        setTitle("해적왕 - Battleship");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1050, 720);
        setLayout(new BorderLayout(10, 10));
        
        initGameSession();
        
        topStatusLabel = new JLabel("Phase: Ship Placement - Arrange your 10 ships!", SwingConstants.CENTER);
        topStatusLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        topStatusLabel.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        add(topStatusLabel, BorderLayout.NORTH);
        
        //Central panel with two playing fields
        JPanel boardsPanel = new JPanel(new GridLayout(1, 2, 20, 0));

        // Player grid
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        leftPanel.add(new JLabel("MY FLEET", SwingConstants.CENTER), BorderLayout.NORTH);
        JPanel leftGrid = new JPanel(new GridLayout(10, 10, 2, 2));
        createPlayerGrid(leftGrid);
        leftPanel.add(leftGrid, BorderLayout.CENTER);

        // Opponent grid
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        rightPanel.add(new JLabel("ENEMY OCEAN", SwingConstants.CENTER), BorderLayout.NORTH);
        JPanel rightGrid = new JPanel(new GridLayout(10, 10, 2, 2));
        createEnemyGrid(rightGrid);
        rightPanel.add(rightGrid, BorderLayout.CENTER);

        boardsPanel.add(leftPanel);
        boardsPanel.add(rightPanel);
        
        // Add bottom panel
        palettePanel = new ShipPalettePanel(
                () -> { // Reset
                	initGameSession();
                    refreshPlayerBoard();
                },
                () -> { // READY
                	boolean readyOk = gameManager.setPlayerReady(localPlayer.getId());
                    if (readyOk) {
                        // Setup opponent fleet automatically for local testing until Socket is connected
                        autoPlaceOpponentFleet();
                        gameManager.setPlayerReady(opponentPlayer.getId());
                        gameManager.startGame();

                        palettePanel.setVisible(false);
                        topStatusLabel.setText("BATTLE STARTED! Your Turn — Attack ENEMY OCEAN!");
                        topStatusLabel.setForeground(new Color(39, 174, 96));
                    } else {
                        palettePanel.setStatus("Error: Not all ships are placed!", Color.RED);
                    }
                }
        );
        
        add(boardsPanel, BorderLayout.CENTER);
        add(palettePanel, BorderLayout.SOUTH);

        refreshPlayerBoard();
        setLocationRelativeTo(null);
        setVisible(true);
    }
    
    private void initGameSession() {
    	gameManager = new GameManager(10);
        localPlayer = gameManager.registerPlayer();
        opponentPlayer = gameManager.registerPlayer();
        placedShips.clear();
        
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 10; c++) {
                cellShipId[r][c] = null;
                if (enemyBoard[r][c] != null) {
                    enemyBoard[r][c].setBackground(COLOR_SEA);
                    enemyBoard[r][c].setText("");
                }
            }
        }
    }
    
    private void createPlayerGrid(JPanel panel) {
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 10; c++) {
            	JButton btn = new JButton();
                btn.setBackground(COLOR_SEA);
                btn.setFocusPainted(false);
                playerBoard[r][c] = btn;
                
                int row = r, col = c;
                btn.addMouseListener(new MouseAdapter() {
                	@Override
                	public void mousePressed(MouseEvent e) {
                        if (gameManager.getGameState() != GameState.PLACING) return;
                        String existingShipId = cellShipId[row][col];
                        if (existingShipId != null) {
                            draggedShip = placedShips.get(existingShipId);
                        } else {
                            draggedShip = null;
                        }
                    }
                	
                	@Override
                	public void mouseReleased(MouseEvent e) {
                		if (gameManager.getGameState() != GameState.PLACING) return;
                		
                		// Determine which cell the mouse was released over
                		Point releasePoint = SwingUtilities.convertPoint(btn, e.getPoint(), panel);
                        Component targetComp = panel.getComponentAt(releasePoint);
                        int targetRow = row, targetCol = col;
                        if (targetComp instanceof JButton) {
                            for (int rr = 0; rr < 10; rr++) {
                                for (int cc = 0; cc < 10; cc++) {
                                    if (playerBoard[rr][cc] == targetComp) {
                                        targetRow = rr;
                                        targetCol = cc;
                                    }
                                }
                            }
                        }
                        
                        if (draggedShip != null) {
                            if (targetRow == row && targetCol == col) {
                                // Single click on existing ship -> Rotate in place!
                                rotateExistingShip(draggedShip);
                            } else {
                                // Dragged to another cell -> Move ship!
                                moveExistingShip(draggedShip, targetRow, targetCol);
                            }
                            draggedShip = null;
                        } else {
                            // Empty cell clicked -> Place new selected ship
                            tryPlaceNewShip(row, col);
                        }
                	}
                });
                
                panel.add(btn);
            }
        }
    }
    
    private void createEnemyGrid(JPanel panel) {
    	for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 10; c++) {
                JButton btn = new JButton();
                btn.setBackground(COLOR_SEA);
                btn.setFocusPainted(false);
                enemyBoard[r][c] = btn;

                int row = r, col = c;
                btn.addActionListener(e -> handleAttack(row, col));
                panel.add(btn);
            }
        }
    }
    
    private void tryPlaceNewShip(int row, int col) {
    	ShipType type = palettePanel.getSelectedShipType();
    	Direction dir = palettePanel.getCurrentDirection();
        if (type == null) return;
        
        PlacementResult res = gameManager.placeShip(localPlayer.getId(), type, new Coordinate(row, col), dir);
        if (res.isSuccess()) {
            PlacedShipInfo info = new PlacedShipInfo(res.getShipId(), type, row, col, dir);
            placedShips.put(res.getShipId(), info);
            rebuildCellMap();
            palettePanel.decrementShipCount(type);
            palettePanel.setStatus("Placed " + type.name() + ". Click ship to rotate, drag to move.", new Color(44, 62, 80));
            refreshPlayerBoard();
        } else {
            palettePanel.setStatus("Error: " + res.getErrorCode(), Color.RED);
        }
    }
    
    private void rotateExistingShip(PlacedShipInfo ship) {
    	Direction newDir = (ship.direction == Direction.HORIZONTAL) ? Direction.VERTICAL : Direction.HORIZONTAL;
        PlacementResult res = gameManager.moveShip(
                localPlayer.getId(),
                ship.shipId,
                new Coordinate(ship.startRow, ship.startCol),
                newDir
        );
        if (res.isSuccess()) {
            ship.direction = newDir;
            rebuildCellMap();
            refreshPlayerBoard();
            palettePanel.setStatus("Rotated " + ship.type.name() + " to " + newDir.name(), new Color(44, 62, 80));
        } else {
            palettePanel.setStatus("Cannot rotate: " + res.getErrorCode(), Color.RED);
        }
    }
    
    private void moveExistingShip(PlacedShipInfo ship, int newRow, int newCol) {
    	PlacementResult res = gameManager.moveShip(
                localPlayer.getId(),
                ship.shipId,
                new Coordinate(newRow, newCol),
                ship.direction
        );
    	if (res.isSuccess()) {
            ship.startRow = newRow;
            ship.startCol = newCol;
            rebuildCellMap();
            refreshPlayerBoard();
            palettePanel.setStatus("Moved " + ship.type.name(), new Color(44, 62, 80));
        } else {
            palettePanel.setStatus("Cannot move: " + res.getErrorCode(), Color.RED);
        }
    }
    
    private void rebuildCellMap() {
    	for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 10; c++) {
                cellShipId[r][c] = null;
            }
        }
    	for (PlacedShipInfo ship : placedShips.values()) {
            int size = ship.type.getSize();
            for (int i = 0; i < size; i++) {
                int r = (ship.direction == Direction.HORIZONTAL) ? ship.startRow : ship.startRow + i;
                int c = (ship.direction == Direction.HORIZONTAL) ? ship.startCol + i : ship.startCol;
                if (r >= 0 && r < 10 && c >= 0 && c < 10) {
                    cellShipId[r][c] = ship.shipId;
                }
            }
        }
    }
    
    private void refreshPlayerBoard() {
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 10; c++) {
                playerBoard[r][c].setBackground(cellShipId[r][c] != null ? COLOR_SHIP : COLOR_SEA);
            }
        }
    }
    
    private void handleAttack(int row, int col) {
    	if (gameManager.getGameState() != GameState.PLAYING) return;
        if (!localPlayer.getId().equals(gameManager.getCurrentTurnPlayerId())) {
            topStatusLabel.setText("Wait! It is opponent's turn.");
            return;
        }
        
        AttackResult result = gameManager.attack(localPlayer.getId(), new Coordinate(row, col));
        AttackStatus status = result.getStatus();

        if (status == AttackStatus.INVALID) {
            topStatusLabel.setText("Invalid attack: " + result.getErrorCode());
            return;
        }
        
        if (status == AttackStatus.HIT || status == AttackStatus.SUNK) {
        	enemyBoard[row][col].setBackground(COLOR_HIT);
            enemyBoard[row][col].setText("X");
            enemyBoard[row][col].setForeground(Color.WHITE);
            topStatusLabel.setText(status == AttackStatus.SUNK
                    ? "SUNK enemy ship! Shoot again!"
                    : "HIT! Shoot again!");

            if (gameManager.isGameOver()) {
                topStatusLabel.setText("VICTORY! You sunk all enemy ships!");
                JOptionPane.showMessageDialog(this, "Congratulations! You won the battle!");
            }
        } else if (status == AttackStatus.MISS) {
            enemyBoard[row][col].setBackground(COLOR_MISS);
            enemyBoard[row][col].setText("•");
            topStatusLabel.setText("MISS! Enemy's turn...");
            simulateOpponentTurn();
        }
    }
    
    //Temporary bot turn so we can play a full match locally before Socket integration
    private void simulateOpponentTurn() {
    	Random rand = new Random();
    	while (!gameManager.isGameOver() && opponentPlayer.getId().equals(gameManager.getCurrentTurnPlayerId())) {
    		int r = rand.nextInt(10);
            int c = rand.nextInt(10);
            AttackResult res = gameManager.attack(opponentPlayer.getId(), new Coordinate(r, c));
            if (res.getStatus() == AttackStatus.HIT || res.getStatus() == AttackStatus.SUNK) {
                playerBoard[r][c].setBackground(COLOR_HIT);
                playerBoard[r][c].setText("X");
                playerBoard[r][c].setForeground(Color.WHITE);
                if (gameManager.isGameOver()) {
                    topStatusLabel.setText("DEFEAT! Enemy sunk your fleet.");
                    JOptionPane.showMessageDialog(this, "Game Over! Enemy won.");
                    return;
                }
            } else if (res.getStatus() == AttackStatus.MISS) {
                playerBoard[r][c].setBackground(COLOR_MISS);
                playerBoard[r][c].setText("•");
                topStatusLabel.setText("Your Turn — Attack ENEMY OCEAN!");
            }
    	}
    }
    
    private void autoPlaceOpponentFleet() {
    	ShipType[] fleet = {
                ShipType.BATTLESHIP,
                ShipType.CRUISER, ShipType.CRUISER,
                ShipType.DESTROYER, ShipType.DESTROYER, ShipType.DESTROYER,
                ShipType.SUBMARINE, ShipType.SUBMARINE, ShipType.SUBMARINE, ShipType.SUBMARINE
        };
    	Random rand = new Random();
        for (ShipType type : fleet) {
            boolean placed = false;
            while (!placed) {
                int r = rand.nextInt(10);
                int c = rand.nextInt(10);
                Direction d = rand.nextBoolean() ? Direction.HORIZONTAL : Direction.VERTICAL;
                placed = gameManager.placeShip(opponentPlayer.getId(), type, new Coordinate(r, c), d).isSuccess();
            }
        }
    }
    
	public static void main(String[] args) {
		// TODO Auto-generated method stub
		SwingUtilities.invokeLater(MainFrame::new);
	}
}
