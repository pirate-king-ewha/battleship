package com.battleship.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.Border;

import battleShip_Enums.Direction;
import battleShip_Enums.ShipType;

// Helper class for styling the game 
//A-J / 1-10 coordinate frames, unified ships and developed buttons 

public class BoardThemeHelper {
	
	// Color palette
	public static final Color BG_OCEAN_LIGHT   = new Color(235, 245, 251);
    public static final Color BG_CARD_WHITE    = new Color(255, 255, 255);
    public static final Color BG_FOG_OF_WAR    = new Color(218, 228, 238);

    public static final Color CELL_SEA         = new Color(224, 242, 254);
    public static final Color CELL_SEA_HOVER   = new Color(186, 230, 253);
    public static final Color CELL_SHIP        = new Color(30, 58, 95);
    public static final Color CELL_SHIP_BORDER = new Color(15, 35, 65);
    public static final Color CELL_HIT         = new Color(239, 68, 68);
    public static final Color CELL_MISS        = new Color(148, 163, 184);
    public static final Color CELL_SUNK        = new Color(127, 29, 29);
    public static final Color CELL_REVEALED    = new Color(203, 230, 250);

    public static final Color ACCENT_GREEN     = new Color(34, 197, 94);
    public static final Color ACCENT_BLUE      = new Color(37, 99, 235);
    public static final Color ACCENT_RED       = new Color(220, 38, 38);
    public static final Color TEXT_NAVY        = new Color(15, 23, 42);
    public static final Color TEXT_MUTED       = new Color(100, 116, 139);
    
    //Colors for hover highlighting when placing ships
    public static final Color PREVIEW_VALID    = new Color(167, 243, 208);
    public static final Color PREVIEW_INVALID  = new Color(254, 202, 202);
    
    
    //10x10 grid panel with A-J(top) columns and 1-10 row numbers(left)
    public static JPanel wrapWithCoordinates(JPanel gridPanel) {
    	JPanel wrapper = new JPanel(new BorderLayout(4, 4));
        wrapper.setOpaque(false);
        
        //top: A-J
        JPanel topCoords = new JPanel(new GridLayout(1, 11, 2, 0));
        topCoords.setOpaque(false);
        topCoords.add(createCoordLabel("")); // Empty corner
        for (char col = 'A'; col <= 'J'; col++) {
            topCoords.add(createCoordLabel(String.valueOf(col)));
        }
        
        //left: 1-10
        JPanel leftCoords = new JPanel(new GridLayout(10, 1, 0, 2));
        leftCoords.setOpaque(false);
        leftCoords.setPreferredSize(new Dimension(24, 0));
        for (int row = 1; row <= 10; row++) {
            leftCoords.add(createCoordLabel(String.valueOf(row)));
        }
        
        wrapper.add(topCoords, BorderLayout.NORTH);
        wrapper.add(leftCoords, BorderLayout.WEST);
        wrapper.add(gridPanel, BorderLayout.CENTER);
        return wrapper;
    }
    
    private static JLabel createCoordLabel(String text) {
    	JLabel lbl = new JLabel(text, SwingConstants.CENTER);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        lbl.setForeground(TEXT_MUTED);
        return lbl;
    }
    
    //adjacent cells belonging to the same ship look like one vessel instead of separate squares
    public static void renderConnectedShips(JButton[][] board, String[][] cellShipId) {
    	for (int r=0; r<10; r++) {
    		for (int c=0; c<10; c++) {
    			JButton btn = board[r][c];
    			String id = cellShipId[r][c];
    			
    			if (id==null) {
    				btn.setIcon(null);
    				btn.setBackground(CELL_SEA);
                    btn.setBorder(BorderFactory.createLineBorder(new Color(186, 218, 240), 1));	
    			} else {
    				//determine the start of the ship, its length and orientation using the cellShipId matrix
    				boolean vertical = (r > 0 && id.equals(cellShipId[r - 1][c]))
                            || (r < 9 && id.equals(cellShipId[r + 1][c]));
    				int startR = r;
                    int startC = c;
                    if (vertical) {
                        while (startR > 0 && id.equals(cellShipId[startR - 1][c])) startR--;
                    } else {
                        while (startC > 0 && id.equals(cellShipId[r][startC - 1])) startC--;
                    }
                    
                    int length = 1;
                    if (vertical) {
                        while (startR + length < 10 && id.equals(cellShipId[startR + length][c])) length++;
                    } else {
                        while (startC + length < 10 && id.equals(cellShipId[r][startC + length])) length++;
                    }
                    
                    int deckIndex = vertical ? (r - startR) : (c - startC);
                    int cellW = btn.getWidth() > 0 ? btn.getWidth() : 42;
                    int cellH = btn.getHeight() > 0 ? btn.getHeight() : 42;
                    
                    javax.swing.ImageIcon deckIcon = ShipSpriteManager.getDeckIcon(Math.min(4, length), deckIndex, vertical, cellW, cellH);
                    
                    if (deckIcon != null) {
                        //The cell background remains, a transparent PNG sprite of the ship is placed on top
                        btn.setBackground(CELL_SEA);
                        btn.setIcon(deckIcon);
                        btn.setHorizontalAlignment(SwingConstants.CENTER);
                        btn.setVerticalAlignment(SwingConstants.CENTER);
                        
                        //Removing internal grid lines between decks of a single ship
                        int top    = (r > 0 && id.equals(cellShipId[r - 1][c])) ? 0 : 1;
                        int bottom = (r < 9 && id.equals(cellShipId[r + 1][c])) ? 0 : 1;
                        int left   = (c > 0 && id.equals(cellShipId[r][c - 1])) ? 0 : 1;
                        int right  = (c < 9 && id.equals(cellShipId[r][c + 1])) ? 0 : 1;
                        btn.setBorder(BorderFactory.createMatteBorder(top, left, bottom, right, new Color(186, 218, 240)));
                    } else {
                    	//if PNG doesn't find
                    	btn.setIcon(null);
                    	btn.setBackground(CELL_SHIP);
                    	int top    = (r > 0 && id.equals(cellShipId[r - 1][c])) ? 0 : 2;
                    	int bottom = (r < 9 && id.equals(cellShipId[r + 1][c])) ? 0 : 2;
                    	int left   = (c > 0 && id.equals(cellShipId[r][c - 1])) ? 0 : 2;
                    	int right  = (c < 9 && id.equals(cellShipId[r][c + 1])) ? 0 : 2;
                    	
                    	Border hullOuter = BorderFactory.createMatteBorder(top, left, bottom, right, CELL_SHIP_BORDER);
                    	Border hullInner = BorderFactory.createEmptyBorder(1, 1, 1, 1);
                    	btn.setBorder(BorderFactory.createCompoundBorder(hullOuter, hullInner));
                    }
    			}
    		}
    	}
    }
    
    //JButton styling
    public static void styleActionButton(JButton btn, Color bgColor, Color fgColor) {
    	btn.setBackground(bgColor);
        btn.setForeground(fgColor);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(bgColor.darker(), 1, true),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }
    
    //Drawing BoardView states
    //decorates one cell of the board according to the state code from BoardView, 
    //so as not to duplicate switch-case and colors in MainFrame.java

    public static void applyBoardCellState(JButton btn, int state, boolean isPlayerBoard) {
    	btn.setHorizontalTextPosition(SwingConstants.CENTER);
        btn.setVerticalTextPosition(SwingConstants.CENTER);
    	switch (state) {
    	case 0: //unknown state
    		btn.setIcon(null);
    		btn.setBackground(CELL_SEA);
            btn.setText("");
            if (!isPlayerBoard) btn.setEnabled(true);
            break;
    	case 1:
    		if (!isPlayerBoard) {
                btn.setIcon(null);
                btn.setBackground(CELL_SEA);
            } else if (btn.getIcon() == null) {
                btn.setBackground(CELL_SHIP);
            }
            btn.setText("");
            break;
        case 2: 
        	btn.setIcon(null);
            btn.setBackground(CELL_MISS);
            btn.setText("•");
            btn.setForeground(Color.DARK_GRAY);
            if (!isPlayerBoard) btn.setEnabled(false);
            break;
        case 3: 
            btn.setBackground(CELL_HIT);
            btn.setText("X");
            btn.setForeground(Color.WHITE);
            if (!isPlayerBoard) btn.setEnabled(false);
            break;
        case 4: 
            btn.setBackground(CELL_SUNK);
            btn.setText("#");
            btn.setForeground(Color.WHITE);
            if (!isPlayerBoard) btn.setEnabled(false);
            break;
        case 5:
        	btn.setIcon(null);
            btn.setBackground(CELL_REVEALED);
            btn.setText(".");
            btn.setForeground(TEXT_MUTED);
            if (!isPlayerBoard) btn.setEnabled(false);
            break;
    	}
    }
    
    
    //Live hover preview when placing ships
    //When you hover over the playerBoard, highlights the cells of the selected ship in green
    //or red (if the ship goes beyond the edge or touches another ship)
    public static void attachPlacementHover(JButton[][] playerBoard, String[][] cellShipId,BooleanSupplier isPlacingPhase, Supplier<ShipType> selectedShipSupplier, Supplier<Direction> directionSupplier) {
    	for (int r = 0; r < 10; r++) {
    		for (int c = 0; c < 10; c++) {
    			final int row = r;
                final int col = c;
                playerBoard[r][c].addMouseListener(new MouseAdapter() {
                	@Override
                	public void mouseEntered(MouseEvent e) {
                		if (!isPlacingPhase.getAsBoolean()) return;
                        ShipType type = selectedShipSupplier.get();
                        Direction dir = directionSupplier.get();
                        if (type == null || dir == null) return;
                        
                        renderConnectedShips(playerBoard, cellShipId);
                        boolean valid = canPlacePreview(cellShipId, row, col, type.getSize(), dir);
                        Color highlight = valid ? PREVIEW_VALID : PREVIEW_INVALID;
                        
                        for (int i = 0; i < type.getSize(); i++) {
                            int nr = (dir == Direction.HORIZONTAL) ? row : row + i;
                            int nc = (dir == Direction.HORIZONTAL) ? col + i : col;
                            if (nr >= 0 && nr < 10 && nc >= 0 && nc < 10 && cellShipId[nr][nc] == null) {
                                playerBoard[nr][nc].setBackground(highlight);
                            }
                        }
                	}
                	
                	@Override
                	public void mouseExited(MouseEvent e) {
                		if (!isPlacingPhase.getAsBoolean()) return;
                        renderConnectedShips(playerBoard, cellShipId);
                	}
                });
    		}
    	}
    }
    
    //checking the arrangement rules
    private static boolean canPlacePreview(String[][] cellShipId, int startRow, int startCol, int size, Direction dir) {
    	for (int i = 0; i < size; i++) {
    		int r = (dir == Direction.HORIZONTAL) ? startRow : startRow + i;
            int c = (dir == Direction.HORIZONTAL) ? startCol + i : startCol;
            if (r < 0 || r >= 10 || c < 0 || c >= 10) return false;
            
            for (int dr = -1; dr <= 1; dr++) {
                for (int dc = -1; dc <= 1; dc++) {
                    int nr = r + dr;
                    int nc = c + dc;
                    if (nr >= 0 && nr < 10 && nc >= 0 && nc < 10 && cellShipId[nr][nc] != null) {
                        return false;
                    }
                }
            }
    	}
    	return true;
    }
    
    
    //Styling Home Screen Cards and Panels
    //gives the center card on the home screen, padding, and a clean white background
    public static void styleHomeCard(JPanel card) {
    	card.setBackground(BG_CARD_WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(147, 197, 253), 2, true),
                BorderFactory.createEmptyBorder(32, 48, 32, 48)
        ));
    }
    
    
    //renders the entire board in one pass, so that sunken enemy ships are collected into a single sprite
    public static void renderBoardStates(JButton[][] board, int[][] boardStates, String[][] cellShipId, boolean isPlayerBoard) {
    	for (int r = 0; r<10; r++) {
    		for (int c = 0; c < 10; c++) {
    			JButton btn = board[r][c];
                int state = boardStates[r][c];
                btn.setText("");
                
                //Drawing a whole/damaged/sunk ship on the player's field
                if (isPlayerBoard && cellShipId != null && cellShipId[r][c] != null) {
                	String id = cellShipId[r][c];
                    boolean vertical = (r > 0 && id.equals(cellShipId[r - 1][c]))
                                    || (r < 9 && id.equals(cellShipId[r + 1][c]));
                    int startR = r, startC = c;
                    if (vertical) {
                        while (startR > 0 && id.equals(cellShipId[startR - 1][c])) startR--;
                    } else {
                        while (startC > 0 && id.equals(cellShipId[r][startC - 1])) startC--;
                    }
                    int length = 1;
                    if (vertical) {
                        while (startR + length < 10 && id.equals(cellShipId[startR + length][c])) length++;
                    } else {
                        while (startC + length < 10 && id.equals(cellShipId[r][startC + length])) length++;
                    }
                    
                    int deckIndex = vertical ? (r - startR) : (c - startC);
                    int cellW = btn.getWidth() > 0 ? btn.getWidth() : 42;
                    int cellH = btn.getHeight() > 0 ? btn.getHeight() : 42;
                    int spriteState = (state == 3 || state == 4) ? state : 1;
                    
                    btn.setBackground(CELL_SEA);
                    btn.setIcon(ShipSpriteManager.getCombatDeckIcon(Math.min(4, length), deckIndex, vertical, cellW, cellH, spriteState));
                    
                    int top    = (r > 0 && id.equals(cellShipId[r - 1][c])) ? 0 : 1;
                    int bottom = (r < 9 && id.equals(cellShipId[r + 1][c])) ? 0 : 1;
                    int left   = (c > 0 && id.equals(cellShipId[r][c - 1])) ? 0 : 1;
                    int right  = (c < 9 && id.equals(cellShipId[r][c + 1])) ? 0 : 1;
                    btn.setBorder(BorderFactory.createMatteBorder(top, left, bottom, right, new Color(186, 218, 240)));
                    continue;
                }
                
                
                //sunk ship of an enemy
                if (!isPlayerBoard && state == 4) {
                	boolean vertical = (r > 0 && boardStates[r - 1][c] == 4) || (r < 9 && boardStates[r + 1][c] == 4);
                	int startR = r, startC = c;
                    if (vertical) {
                        while (startR > 0 && boardStates[startR - 1][c] == 4) startR--;
                    } else {
                        while (startC > 0 && boardStates[r][startC - 1] == 4) startC--;
                    }
                    int length = 1;
                    if (vertical) {
                        while (startR + length < 10 && boardStates[startR + length][c] == 4) length++;
                    } else {
                        while (startC + length < 10 && boardStates[r][startC + length] == 4) length++;
                    }
                    
                    int deckIndex = vertical ? (r - startR) : (c - startC);
                    int cellW = btn.getWidth() > 0 ? btn.getWidth() : 42;
                    int cellH = btn.getHeight() > 0 ? btn.getHeight() : 42;

                    btn.setBackground(CELL_SEA);
                    btn.setIcon(ShipSpriteManager.getCombatDeckIcon(Math.min(4, length), deckIndex, vertical, cellW, cellH, 4));
                    btn.setEnabled(false);
                    
                    int top    = (r > 0 && boardStates[r - 1][c] == 4) ? 0 : 1;
                    int bottom = (r < 9 && boardStates[r + 1][c] == 4) ? 0 : 1;
                    int left   = (c > 0 && boardStates[r][c - 1] == 4) ? 0 : 1;
                    int right  = (c < 9 && boardStates[r][c + 1] == 4) ? 0 : 1;
                    btn.setBorder(BorderFactory.createMatteBorder(top, left, bottom, right, new Color(186, 218, 240)));
                    continue;
                }
                
                
                //water, miss, hit on an unsunk enemy ship
                btn.setIcon(null);
                btn.setBorder(BorderFactory.createLineBorder(new Color(186, 218, 240), 1));
                applyBoardCellState(btn, state, isPlayerBoard);
    		}
    	}
    }
}

