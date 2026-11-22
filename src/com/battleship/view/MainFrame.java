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
import javax.swing.table.DefaultTableColumnModel;
import javax.swing.table.DefaultTableModel;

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
    
    //new
    private String playerNickname = "Captain";
    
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
    
    // UI Panels and labels
    private JPanel southContainer;
    private ShipPalettePanel palettePanel;
    private JPanel battleHudPanel;
    private JLabel topStatusLabel;
    private JLabel myFleetTitleLabel;
    private JLabel hudShipsLabel;
    private JLabel hudAccuracyLabel;
    
    // Battle statistics for game over and DB preview
    private int totalShots = 0;
    private int hitShots = 0;
    private int myRemainingShips = 10;
    private int enemyRemainingShips = 10;
    private long battleStartTimeMs = 0L;
    
    // Colors of states
    private final Color COLOR_SEA = new Color(235, 245, 251);
    private final Color COLOR_SHIP = new Color(44, 62, 80);
    private final Color COLOR_HIT = new Color(231, 76, 60);
    private final Color COLOR_MISS = new Color(174, 182, 191);
    private final Color COLOR_SUNK = new Color(120, 40, 31);
    
    public MainFrame() {
    	promptPlayerNickname();
    	
        setTitle("해적왕 - Battleship (" + playerNickname + ")");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1050, 740);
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
        myFleetTitleLabel = new JLabel("MY FLEET (" + playerNickname + ")", SwingConstants.CENTER);
        myFleetTitleLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        leftPanel.add(myFleetTitleLabel, BorderLayout.NORTH);
        JPanel leftGrid = new JPanel(new GridLayout(10, 10, 2, 2));
        createPlayerGrid(leftGrid);
        leftPanel.add(leftGrid, BorderLayout.CENTER);

        // Opponent grid
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JLabel enemyTitleLabel = new JLabel("ENEMY OCEAN", SwingConstants.CENTER);
        enemyTitleLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        rightPanel.add(enemyTitleLabel, BorderLayout.NORTH);
        JPanel rightGrid = new JPanel(new GridLayout(10, 10, 2, 2));
        createEnemyGrid(rightGrid);
        rightPanel.add(rightGrid, BorderLayout.CENTER);

        boardsPanel.add(leftPanel);
        boardsPanel.add(rightPanel);
        
        // South container swaps between placement palette and battle hud
        southContainer = new JPanel(new CardLayout());
        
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
                        
                        battleStartTimeMs = System.currentTimeMillis();
                        updateBattleHud();
                        switchSouthPanel("BATTLE");

                        topStatusLabel.setText("BATTLE STARTED! Your Turn - Attack ENEMY OCEAN!");
                        topStatusLabel.setForeground(new Color(39, 174, 96));
                    } else {
                        palettePanel.setStatus("Error: Not all ships are placed!", Color.RED);
                    }
                }
        );
        
        battleHudPanel = createBattleHudPanel();
        
        southContainer.add(palettePanel, "PLACING");
        southContainer.add(battleHudPanel, "BATTLE");
        southContainer.setPreferredSize(new Dimension(1050, 125));
        
        add(boardsPanel, BorderLayout.CENTER);
        add(southContainer, BorderLayout.SOUTH);

        refreshPlayerBoard();
        setLocationRelativeTo(null);
        setVisible(true);
    }
    
    private void promptPlayerNickname() {
    	String input = JOptionPane.showInputDialog(null, "Enter your Captain Nickname (for Match History):", "해적왕 - Player Setup", JOptionPane.QUESTION_MESSAGE);
    	if (input != null && !input.trim().isEmpty()) {
    		playerNickname = input.trim();
    	}
    }
    
    private JPanel createBattleHudPanel() {
    	JPanel hud = new JPanel(new BorderLayout(10, 10));
    	hud.setBorder(BorderFactory.createTitledBorder("Battle Status & Controls (전투 현황)"));
    	
    	JPanel statsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 30, 8));
        hudShipsLabel = new JLabel("My Ships: 10  |  Enemy Ships: 10");
        hudShipsLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        
        hudAccuracyLabel = new JLabel("Hit Accuracy: 0.0% (0/0)");
        hudAccuracyLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        
        statsPanel.add(hudShipsLabel);
        statsPanel.add(hudAccuracyLabel);
        
        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));
        
        JButton historyBtn = new JButton("Match History (전적 조회)");
        historyBtn.addActionListener(e -> showMatchHistoryDialog());
        
        JButton surrenderBtn = new JButton("Surrender (항복)");
        surrenderBtn.setBackground(new Color(192, 57, 43));
        surrenderBtn.setForeground(Color.WHITE);
        surrenderBtn.addActionListener(e -> handleSurrender());
        
        actionsPanel.add(historyBtn);
        actionsPanel.add(surrenderBtn);
        
        hud.add(statsPanel, BorderLayout.CENTER);
        hud.add(actionsPanel, BorderLayout.SOUTH);
        return hud;
    }
    
    private void switchSouthPanel(String cardName) {
        CardLayout cl = (CardLayout) southContainer.getLayout();
        cl.show(southContainer, cardName);
    }
    
    private void initGameSession() {
    	gameManager = new GameManager(10);
        localPlayer = gameManager.registerPlayer();
        opponentPlayer = gameManager.registerPlayer();
        placedShips.clear();
        
        totalShots = 0;
        hitShots = 0;
        myRemainingShips = 10;
        enemyRemainingShips = 10;
        battleStartTimeMs = 0L;
        
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 10; c++) {
                cellShipId[r][c] = null;
                if (playerBoard[r][c] != null) {
                	playerBoard[r][c].setBackground(COLOR_SEA);
                    playerBoard[r][c].setText("");
                }
                if (enemyBoard[r][c] != null) {
                    enemyBoard[r][c].setBackground(COLOR_SEA);
                    enemyBoard[r][c].setText("");
                    enemyBoard[r][c].setEnabled(true);
                }
            }
        }
    }
    
    private void resetForRematch() {
        initGameSession();
        palettePanel.resetPalette();
        switchSouthPanel("PLACING");
        topStatusLabel.setText("Phase: Ship Placement - Arrange your 10 ships!");
        topStatusLabel.setForeground(Color.BLACK);
        refreshPlayerBoard();
    }
    
    private void createPlayerGrid(JPanel panel) {
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 10; c++) {
            	JButton btn = new JButton();
                btn.setBackground(COLOR_SEA);
                btn.setFocusPainted(false);
                btn.setFont(new Font("SansSerif", Font.BOLD, 12));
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
                btn.setFont(new Font("SansSerif", Font.BOLD, 12));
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
        
        totalShots++;
        
        if (status == AttackStatus.HIT || status == AttackStatus.SUNK) {
        	hitShots++;
        	if (status == AttackStatus.SUNK) {
                enemyRemainingShips = Math.max(0, enemyRemainingShips - 1);
                markSunkShipAndSurroundingWater(enemyBoard, row, col);
                topStatusLabel.setText("SUNK enemy ship! Shoot again!");
            } else {
                enemyBoard[row][col].setBackground(COLOR_HIT);
                enemyBoard[row][col].setText("X");
                enemyBoard[row][col].setForeground(Color.WHITE);
                topStatusLabel.setText("HIT! Shoot again!");
            }
        	
        	updateBattleHud();
        	
        	if (gameManager.isGameOver()) {
                topStatusLabel.setText("VICTORY! " + playerNickname + " sunk all enemy ships!");
                showGameOverDialog(true, "All enemy ships sunk!");
            }
        } else if (status == AttackStatus.MISS) {
            enemyBoard[row][col].setBackground(COLOR_MISS);
            enemyBoard[row][col].setText("•");
            enemyBoard[row][col].setForeground(Color.DARK_GRAY);
            updateBattleHud();
            topStatusLabel.setText("MISS! Enemy's turn...");
            simulateOpponentTurn();
        }
    }
    
    //Highlights the sunk ship cluster in dark crimson and visually marks safe adjacent water cells based on the 8-direction no-adjacency rule
    private void markSunkShipAndSurroundingWater(JButton[][] board, int hitRow, int hitCol) {
    	boolean[][] visited = new boolean[10][10];
        java.util.Queue<int[]> queue = new java.util.LinkedList<>();
        queue.add(new int[]{hitRow, hitCol});
        visited[hitRow][hitCol] = true;
        
        board[hitRow][hitCol].setBackground(COLOR_SUNK);
        board[hitRow][hitCol].setText("#");
        board[hitRow][hitCol].setForeground(Color.WHITE);
        
        while (!queue.isEmpty()) {
        	int[] curr = queue.poll();
            int r = curr[0], c = curr[1];
            
            for (int dr = -1; dr <= 1; dr++) {
            	for (int dc = -1; dc <= 1; dc++) {
            		int nr = r + dr;
                    int nc = c + dc;
                    if (nr < 0 || nr >= 10 || nc < 0 || nc >= 10) continue;
                    
                    Color bg = board[nr][nc].getBackground();
                    if (!visited[nr][nc] && (bg.equals(COLOR_HIT) || bg.equals(COLOR_SUNK))) {
                        visited[nr][nc] = true;
                        board[nr][nc].setBackground(COLOR_SUNK);
                        board[nr][nc].setText("#");
                        board[nr][nc].setForeground(Color.WHITE);
                        queue.add(new int[]{nr, nc});
                    } else if (bg.equals(COLOR_SEA)) {
                        // Safe water around sunk ship
                        board[nr][nc].setBackground(new Color(214, 234, 248));
                        board[nr][nc].setText("·");
                        board[nr][nc].setForeground(Color.GRAY);
                    }
            	}
            }
        }
    }
    
    private void updateBattleHud() {
        double accuracy = (totalShots == 0) ? 0.0 : (hitShots * 100.0 / totalShots);
        hudShipsLabel.setText(String.format("My Ships: %d  |  Enemy Ships: %d", myRemainingShips, enemyRemainingShips));
        hudAccuracyLabel.setText(String.format("Hit Accuracy: %.1f%% (%d/%d)", accuracy, hitShots, totalShots));
    }
    
    private void handleSurrender() {
        if (gameManager.getGameState() != GameState.PLAYING) return;
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to surrender?",
                "Confirm Surrender",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm == JOptionPane.YES_OPTION) {
            topStatusLabel.setText("SURRENDERED! Match ended.");
            topStatusLabel.setForeground(Color.RED);
            showGameOverDialog(false, "You surrendered the match.");
        }
    }
    
    private void showGameOverDialog(boolean isVictory, String reason) {
    	long durationSec = (battleStartTimeMs == 0L) ? 0 : (System.currentTimeMillis() - battleStartTimeMs) / 1000;
        double accuracy = (totalShots == 0) ? 0.0 : (hitShots * 100.0 / totalShots);

        String title = isVictory ? "VICTORY! (승리)" : "DEFEAT (패배)";
        String summary = String.format(
                "<html><body style='width: 280px; font-family: SansSerif;'>" +
                        "<h2>%s</h2>" +
                        "<p><b>Player:</b> %s</p>" +
                        "<p><b>Reason:</b> %s</p>" +
                        "<hr>" +
                        "<p><b>Hit Accuracy:</b> %.1f%% (%d / %d shots)</p>" +
                        "<p><b>Duration:</b> %d seconds</p>" +
                        "</body></html>",
                isVictory ? "Congratulations, Captain!" : "Better luck next time!",
                playerNickname,
                reason,
                accuracy, hitShots, totalShots,
                durationSec
        );
        
        Object[] options = {"Play Again (재도전)", "Match History (전적 조회)", "Close"};
        int choice = JOptionPane.showOptionDialog(
                this,
                new JLabel(summary),
                title,
                JOptionPane.YES_NO_CANCEL_OPTION,
                isVictory ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE,
                null,
                options,
                options[0]
        );
        
        if (choice == 0) {
            resetForRematch();
        } else if (choice == 1) {
            showMatchHistoryDialog();
        }
    }
    
    //Match History table dialog ready to connect with GameResultDAO.findRecent(limit) via SwingWorker
    private void showMatchHistoryDialog() {
    	String[] columns = {"Winner", "Loser", "Duration (s)", "Total Turns", "Finished At"};
        Object[][] sampleData = {
                {playerNickname, "Bot_Opponent", 142, 28, "2026-11-22 14:30:00"},
                {"player1", "player2", 180, 12, "2026-11-19 10:00:00"}
        };
        
        JTable table = new JTable(new DefaultTableModel(sampleData, columns));
        table.setEnabled(false);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setPreferredSize(new Dimension(520, 200));

        JOptionPane.showMessageDialog(
                this,
                scrollPane,
                "Recent Match History (최근 경기 기록 - DB Preview)",
                JOptionPane.PLAIN_MESSAGE
        );
    }
    
    //Temporary bot turn so we can play a full match locally before Socket integration
    private void simulateOpponentTurn() {
    	Random rand = new Random();
    	while (!gameManager.isGameOver() && opponentPlayer.getId().equals(gameManager.getCurrentTurnPlayerId())) {
    		int r = rand.nextInt(10);
            int c = rand.nextInt(10);
            AttackResult res = gameManager.attack(opponentPlayer.getId(), new Coordinate(r, c));
            if (res.getStatus() == AttackStatus.HIT || res.getStatus() == AttackStatus.SUNK) {
            	if (res.getStatus() == AttackStatus.SUNK) {
                    myRemainingShips = Math.max(0, myRemainingShips - 1);
                    markSunkShipAndSurroundingWater(playerBoard, r, c);
                } else {
                    playerBoard[r][c].setBackground(COLOR_HIT);
                    playerBoard[r][c].setText("X");
                    playerBoard[r][c].setForeground(Color.WHITE);
                }
            	updateBattleHud();
            	
            	if (gameManager.isGameOver()) {
                    topStatusLabel.setText("DEFEAT! Enemy sunk your fleet.");
                    topStatusLabel.setForeground(Color.RED);
                    showGameOverDialog(false, "Enemy sunk all your ships.");
                    return;
                }
            } else if (res.getStatus() == AttackStatus.MISS) {
                playerBoard[r][c].setBackground(COLOR_MISS);
                playerBoard[r][c].setText("•");
                playerBoard[r][c].setForeground(Color.DARK_GRAY);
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
