package com.battleship.view;
import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class MainFrame extends JFrame {
	private JButton[][] playerBoard = new JButton[10][10];
    private JButton[][] enemyBoard = new JButton[10][10];
    
    //Local matrix for tracking occupied cells when placing (0 = empty, 1 = ship)
    private int[][] playerShips = new int[10][10];
    private ShipPalettePanel palettePanel;
    private boolean isPlacementPhase = true;
    
    // Colors of states
    private final Color COLOR_SEA = new Color(235, 245, 251);
    private final Color COLOR_SHIP = new Color(44, 62, 80);
    private final Color COLOR_PREVIEW_OK = new Color(130, 224, 170);
    private final Color COLOR_PREVIEW_ERR = new Color(241, 148, 138);
    
    public MainFrame() {
        setTitle("해적왕 - Battleship");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1050, 680);
        setLayout(new BorderLayout(10, 10));
        
        //Central panel with two playing fields
        JPanel boardsPanel = new JPanel(new GridLayout(1, 2, 20, 0));

        // Player grid
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        leftPanel.add(new JLabel("MY FLEET", SwingConstants.CENTER), BorderLayout.NORTH);
        JPanel leftGrid = new JPanel(new GridLayout(10, 10, 2, 2));
        createGrid(leftGrid, playerBoard, true);
        leftPanel.add(leftGrid, BorderLayout.CENTER);

        // Opponent grid
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        rightPanel.add(new JLabel("ENEMY OCEAN", SwingConstants.CENTER), BorderLayout.NORTH);
        JPanel rightGrid = new JPanel(new GridLayout(10, 10, 2, 2));
        createGrid(rightGrid, enemyBoard, false);
        rightPanel.add(rightGrid, BorderLayout.CENTER);

        boardsPanel.add(leftPanel);
        boardsPanel.add(rightPanel);
        
        // Add bottom panel
        palettePanel = new ShipPalettePanel(
                () -> { // Reset
                    playerShips = new int[10][10];
                    isPlacementPhase = true;
                    refreshBoard();
                },
                () -> { // READY
                    isPlacementPhase = false;
                    palettePanel.setVisible(false);
                    JOptionPane.showMessageDialog(this, "Fleet is ready! Attack ENEMY OCEAN!");
                }
        );
        
        add(boardsPanel, BorderLayout.CENTER);
        add(palettePanel, BorderLayout.SOUTH);

        setLocationRelativeTo(null);
        setVisible(true);
    }
    
    private void createGrid(JPanel panel, JButton[][] buttons, boolean isPlayer) {
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 10; c++) {
                buttons[r][c] = new JButton();
                buttons[r][c].setBackground(Color.WHITE);
                int row = r, col = c;
                buttons[r][c].addActionListener(e -> {
                    if (isPlayer && isPlacementPhase) {
                    	tryPlaceShip(row, col); //Place the ship on our field
                    } else if (!isPlayer && !isPlacementPhase) {
                    	System.out.println("Attack Enemy at: [" + row + ", " + col + "]");
                    } else {
                    	System.out.println((isPlayer ? "Player" : "Enemy") + " grid clicked: [" + row + ", " + col + "]");
                    }
                });
                panel.add(buttons[r][c]);
            }
        }
    }
    
    private void tryPlaceShip(int row, int col) {
    	String type = palettePanel.getSelectedShipType();
        int size = palettePanel.getSelectedShipSize();
        boolean horiz = palettePanel.isHorizontal();
        if (type == null || size == 0) return;
        
        //Checking boundaries, overlaps, and 8-way neighbors
        for (int i = 0; i < size; i++) {
        	int r = horiz ? row : row + i;
            int c = horiz ? col + i : col;
            
            if (r < 0 || r >= 10 || c < 0 || c >= 10) {
            	palettePanel.setStatus("Error: OUT_OF_BOUNDS", Color.RED);
                return;
            }
            for (int dr = -1; dr <= 1; dr++) {
            	for (int dc = -1; dc <= 1; dc++) {
                    int nr = r + dr, nc = c + dc;
                    if (nr >= 0 && nr < 10 && nc >= 0 && nc < 10 && playerShips[nr][nc] == 1) {
                        palettePanel.setStatus("Error: OVERLAPPING or ADJACENT_SHIP", Color.RED);
                        return;
                    }
                }
            }
        }
        
        for (int i = 0; i < size; i++) {
            int r = horiz ? row : row + i;
            int c = horiz ? col + i : col;
            playerShips[r][c] = 1;
        }
        palettePanel.decrementShipCount(type);
        refreshBoard();
    }
    
    private void refreshBoard() {
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 10; c++) {
                playerBoard[r][c].setBackground(playerShips[r][c] == 1 ? new Color(44, 62, 80) : Color.WHITE);
            }
        }
    }
    
	public static void main(String[] args) {
		// TODO Auto-generated method stub
		SwingUtilities.invokeLater(MainFrame::new);
	}

}
