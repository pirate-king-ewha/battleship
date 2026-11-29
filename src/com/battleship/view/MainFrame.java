package com.battleship.view;

import battleShip_DTOs.DiceResult;
import battleShip_Enums.GameMode;
import battleShip.Coordinate;
import battleShip.GameManager;
import battleShip.Player;
import battleShip_DB.UserDao;
import battleShip_DB.GameResultDao;
import battleShip_DTOs.GameResult;
import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import battleShip_DTOs.AttackResult;
import battleShip_DTOs.PlacementResult;
import battleShip_Enums.AttackStatus;
import battleShip_Enums.Direction;
import battleShip_Enums.GameState;
import battleShip_Enums.ShipType;
import battleShip_DTOs.BoardView;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableColumnModel;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public class MainFrame extends JFrame {
	//switch between home screen and game screen
	private JPanel rootContainer;
    private CardLayout rootCardLayout;
    
    //home screen
    private String accountId;
    private final UserDao users = new UserDao();
    private final GameResultDao results = new GameResultDao();
    private JRadioButton pvpModeRadio;
    private JRadioButton pveModeRadio;
    private boolean isBotMode = true;
	
    //boards
	private JButton[][] playerBoard = new JButton[10][10];
    private JButton[][] enemyBoard = new JButton[10][10];
    private JPanel leftBoardWrapper;
    private JPanel rightBoardWrapper;
    
    //Game Manager from Anna's logic
    private GameManager gameManager;
    private Player localPlayer;
    private Player opponentPlayer;
    private String playerNickname = "Captain";
    
    //support click-to-rotate and drag-and-drop via gameManager.moveShip()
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
    
    //UI Panels and labels
    private JPanel southContainer;
    private ShipPalettePanel palettePanel;
    private JPanel battleHudPanel;
    private JLabel topStatusLabel;
    private JLabel myFleetTitleLabel;
    private JLabel enemyOceanTitleLabel;
    private JLabel hudShipsLabel;
    private JLabel hudAccuracyLabel;
    
    //sticker reaction
    private JLabel myStickerBubble;
    private JLabel enemyStickerBubble;
    private JPopupMenu stickerPopupMenu;
    private Timer myStickerTimer;
    private Timer enemyStickerTimer;
    private JButton openStickerBtn;
    
    //Battle statistics for game over and DB preview
    private int totalShots = 0;
    private int hitShots = 0;
    private int myRemainingShips = 10;
    private int enemyRemainingShips = 10;
    private long battleStartTimeMs = 0L;
    private Timer botTurnTimer;
    
    // Colors of states
    private final Color COLOR_SEA = new Color(235, 245, 251);
    private final Color COLOR_SHIP = new Color(44, 62, 80);
    private final Color COLOR_HIT = new Color(231, 76, 60);
    private final Color COLOR_MISS = new Color(174, 182, 191);
    private final Color COLOR_SUNK = new Color(120, 40, 31);
    private final Color COLOR_REVEALED_WATER = new Color(214, 234, 248); // add
    
    private final Border ACTIVE_TURN_BORDER = BorderFactory.createCompoundBorder(
    		BorderFactory.createLineBorder(new Color (46, 204, 113), 3), 
    		BorderFactory.createEmptyBorder(7, 7, 7, 7));
    private final Border INACTIVE_TURN_BORDER = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(213, 219, 219), 1),
            BorderFactory.createEmptyBorder(9, 9, 9, 9));
    
    public MainFrame() {
        setTitle("해적왕 - Battleship (" + playerNickname + ")");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1060, 720);
        
        rootCardLayout = new CardLayout();
        rootContainer = new JPanel(rootCardLayout);
        
        JPanel homeScreen = createHomeScreenPanel();
        JPanel gameScreen = createGameScreenPanel();
        
        rootContainer.add(homeScreen, "HOME");
        rootContainer.add(gameScreen, "GAME");
        
        add(rootContainer);
        rootCardLayout.show(rootContainer, "HOME");
        
        setLocationRelativeTo(null);
        setVisible(true);
    }
    
    private JPanel createHomeScreenPanel() {
    	JPanel home = new JPanel(new GridBagLayout());
    	home.setBackground(BoardThemeHelper.BG_OCEAN_LIGHT); //update the bg
        
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        // calls designing BoardThemeHelper to style the cards
        BoardThemeHelper.styleHomeCard(card);
        
        JLabel titleLabel = new JLabel("해적왕 - BATTLESHIP");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 28));
        titleLabel.setForeground(new Color(44, 62, 80));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JLabel subtitleLabel = new JLabel("10×10 Strategy Game");
        subtitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        subtitleLabel.setForeground(Color.GRAY);
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JPanel nickPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        nickPanel.setBackground(Color.WHITE);
        JTextField idField = new JTextField(12);
        JPasswordField passwordField = new JPasswordField(12);
        JButton signup = new JButton("회원가입");
        JButton login = new JButton("로그인");
        JLabel signedIn = new JLabel("로그인 필요");
        nickPanel.add(new JLabel("ID"));
        nickPanel.add(idField);
        nickPanel.add(new JLabel("Password"));
        nickPanel.add(passwordField);
        nickPanel.add(signup);
        nickPanel.add(login);
        nickPanel.add(signedIn);
        signup.addActionListener(e -> {
            String id = idField.getText();
            char[] password = passwordField.getPassword();
            passwordField.setText("");
            if (databaseTask(() -> {
                try { users.register(id, password); return Boolean.TRUE; }
                finally { Arrays.fill(password, (char) 0); }
            }) != null) JOptionPane.showMessageDialog(this, "가입되었습니다. 로그인해 주세요.");
        });
        login.addActionListener(e -> {
            String id = idField.getText();
            char[] password = passwordField.getPassword();
            passwordField.setText("");
            accountId = databaseTask(() -> {
                try { return users.login(id, password); }
                finally { Arrays.fill(password, (char) 0); }
            });
            signedIn.setText(accountId == null ? "로그인 필요" : accountId + " 로그인 중");
        });

        JPanel modePanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));
        modePanel.setBackground(Color.WHITE);
        modePanel.setBorder(BorderFactory.createTitledBorder("Select Game Mode"));
        pveModeRadio = new JRadioButton("Human vs. Computer", true);
        pvpModeRadio = new JRadioButton("Human vs. Human", false);
        pveModeRadio.setBackground(Color.WHITE);
        pvpModeRadio.setBackground(Color.WHITE);
        
        ButtonGroup modeGroup = new ButtonGroup();
        modeGroup.add(pveModeRadio);
        modeGroup.add(pvpModeRadio);
        modePanel.add(pveModeRadio);
        modePanel.add(pvpModeRadio);
        
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        btnPanel.setBackground(Color.WHITE);
        
        StyleButton startBtn = StyleButton.success("Start Game");
        //btn styling
        BoardThemeHelper.styleActionButton(startBtn, BoardThemeHelper.ACCENT_GREEN, Color.WHITE); 
        startBtn.setPreferredSize(new Dimension(210, 44));
        startBtn.addActionListener(e -> startNewSessionFromHome());
        
        StyleButton historyBtn = StyleButton.primary("Match History");
        BoardThemeHelper.styleActionButton(historyBtn, BoardThemeHelper.ACCENT_BLUE, Color.WHITE);
        historyBtn.setPreferredSize(new Dimension(200, 44));
        historyBtn.addActionListener(e -> showMatchHistoryDialog());
        
        btnPanel.add(startBtn);
        btnPanel.add(historyBtn);
        
        card.add(titleLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(subtitleLabel);
        card.add(Box.createVerticalStrut(22));
        card.add(nickPanel);
        card.add(Box.createVerticalStrut(12));
        card.add(modePanel);
        card.add(Box.createVerticalStrut(20));
        card.add(btnPanel);
        
        home.add(card);
        return home;
    }
    
    private void startNewSessionFromHome() {
        if (!requireLogin()) return;
        playerNickname = accountId;
        isBotMode = pveModeRadio.isSelected();
        
        setTitle("해적왕 - Battleship (" + playerNickname + ")");
        myFleetTitleLabel.setText("MY FLEET (" + playerNickname + ")");
        enemyOceanTitleLabel.setText(isBotMode ? "ENEMY OCEAN (Computer AI)" : "ENEMY OCEAN (LAN Opponent)");
        
        if (!isBotMode) {
            JOptionPane.showMessageDialog(
                    this,
                    "test ship placement",
                    "Multiplayer Mode Info",
                    JOptionPane.INFORMATION_MESSAGE
            );
        }
        
        resetForRematch();
        rootCardLayout.show(rootContainer, "GAME");
    }
    
    
    private JPanel createGameScreenPanel() {    
    	JPanel gamePanel = new JPanel(new BorderLayout(12, 12));
    	gamePanel.setBackground(BoardThemeHelper.BG_OCEAN_LIGHT); //add: light blue background color
        
        topStatusLabel = new JLabel("Phase: Ship Placement - Arrange your 10 ships!", SwingConstants.CENTER);
        topStatusLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        topStatusLabel.setOpaque(true);
        topStatusLabel.setBackground(BoardThemeHelper.BG_CARD_WHITE);
        topStatusLabel.setForeground(BoardThemeHelper.TEXT_NAVY);
        topStatusLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, new Color(203, 213, 225)),
                BorderFactory.createEmptyBorder(10, 15, 10, 15)
        ));
        gamePanel.add(topStatusLabel, BorderLayout.NORTH);
        
        //Central panel with two playing fields
        JPanel boardsPanel = new JPanel(new GridLayout(1, 2, 20, 0));
        boardsPanel.setOpaque(false);
        boardsPanel.setBorder(BorderFactory.createEmptyBorder(4, 18, 4, 18));

        
        // Player grid with sticker button and speech bubble
        leftBoardWrapper = new JPanel(new BorderLayout(0, 6));
        leftBoardWrapper.setBackground(BoardThemeHelper.BG_CARD_WHITE);
        leftBoardWrapper.setBorder(INACTIVE_TURN_BORDER);
        
        JPanel leftHeader = new JPanel(new BorderLayout(8, 0));
        leftHeader.setOpaque(false);
        leftHeader.setPreferredSize(new Dimension(100, 34)); //same size with right title
        
        ImageIcon btnIcon = StickerHelper.loadSticker(StickerHelper.StickerType.LOSER, 28);
        openStickerBtn = (btnIcon != null) ? new JButton(btnIcon) : new JButton("Stickers");
        openStickerBtn.setVisible(false);
        openStickerBtn.setPreferredSize(new Dimension(44, 34));
        openStickerBtn.setToolTipText("Send Sticker");
        openStickerBtn.setFocusPainted(false);
        
        createStickerPopupMenu();
        openStickerBtn.addActionListener(e -> stickerPopupMenu.show(openStickerBtn, 0, openStickerBtn.getHeight()));
        
        myFleetTitleLabel = new JLabel("MY FLEET (" + playerNickname + ")", SwingConstants.CENTER);
        myFleetTitleLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        myFleetTitleLabel.setForeground(BoardThemeHelper.TEXT_NAVY);
        myStickerBubble = createStickerBubbleLabel();
        
        leftHeader.add(openStickerBtn, BorderLayout.WEST);
        leftHeader.add(myFleetTitleLabel, BorderLayout.CENTER);
        leftHeader.add(myStickerBubble, BorderLayout.EAST);
        leftBoardWrapper.add(leftHeader, BorderLayout.NORTH);
        
        JPanel leftGrid = new JPanel(new GridLayout(10, 10, 2, 2));
        leftGrid.setBackground(BoardThemeHelper.BG_CARD_WHITE);
        createPlayerGrid(leftGrid);
        //Enable green/red highlighting when hovering over an object
        BoardThemeHelper.attachPlacementHover(
                playerBoard,
                cellShipId,
                () -> gameManager != null && gameManager.getGameState() == GameState.PLACING,
                () -> palettePanel.getSelectedShipType(),
                () -> palettePanel.getCurrentDirection()
        );
        JPanel leftCoordWrap = BoardThemeHelper.wrapWithCoordinates(leftGrid);
        leftCoordWrap.setBackground(BoardThemeHelper.BG_CARD_WHITE);
        leftBoardWrapper.add(BoardThemeHelper.wrapWithCoordinates(leftGrid), BorderLayout.CENTER);
        

        // Opponent grid
        rightBoardWrapper = new JPanel(new BorderLayout(0, 6));
        rightBoardWrapper.setBackground(BoardThemeHelper.BG_CARD_WHITE);
        rightBoardWrapper.setBorder(INACTIVE_TURN_BORDER);
        
        JPanel rightHeader = new JPanel(new BorderLayout(8, 0));
        rightHeader.setOpaque(false);
        rightHeader.setPreferredSize(new Dimension(100, 34));
        
        
        enemyOceanTitleLabel = new JLabel("ENEMY OCEAN", SwingConstants.CENTER);
        enemyOceanTitleLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        enemyOceanTitleLabel.setForeground(BoardThemeHelper.TEXT_NAVY);
        enemyStickerBubble = createStickerBubbleLabel();
        
        rightHeader.add(enemyOceanTitleLabel, BorderLayout.CENTER);
        rightHeader.add(enemyStickerBubble, BorderLayout.EAST);
        rightBoardWrapper.add(rightHeader, BorderLayout.NORTH);
        
        JPanel rightGrid = new JPanel(new GridLayout(10, 10, 2, 2));
        rightGrid.setBackground(BoardThemeHelper.BG_CARD_WHITE);
        createEnemyGrid(rightGrid);
        JPanel rightCoordWrap = BoardThemeHelper.wrapWithCoordinates(rightGrid);
        rightCoordWrap.setBackground(BoardThemeHelper.BG_CARD_WHITE);
        rightBoardWrapper.add(BoardThemeHelper.wrapWithCoordinates(rightGrid), BorderLayout.CENTER);

        boardsPanel.add(leftBoardWrapper);
        boardsPanel.add(rightBoardWrapper);
        
        // South container swaps between placement palette and battle hud
        southContainer = new JPanel(new CardLayout());
        southContainer.setOpaque(false);
        southContainer.setBorder(BorderFactory.createEmptyBorder(0, 18, 12, 18));
        
        palettePanel = new ShipPalettePanel(
        		//add: auto place
        		() -> autoPlacePlayerFleet(), //Auto_place
                () -> { // Reset
                	initGameSession();
                    refreshPlayerBoard();
                },
                () -> { // Ready
                	boolean readyOk = gameManager.setPlayerReady(localPlayer.getId());
                    if (readyOk) {
                        // Setup opponent fleet automatically for local testing until Socket is connected
                        autoPlaceOpponentFleet();
                        gameManager.setPlayerReady(opponentPlayer.getId());
                        gameManager.startGame();
                        
                        battleStartTimeMs = System.currentTimeMillis();
                        updateBattleHud();
                        updateTurnBorders();
                        switchSouthPanel("BATTLE");
                        openStickerBtn.setVisible(true);
                        
                        //check who won the dice roll
                        DiceResult dice = gameManager.getDiceResult();
                        boolean isMyTurn = localPlayer.getId().equals(gameManager.getCurrentTurnPlayerId());
                        
                        String diceInfo = (dice != null)
                        		? String.format("[Dice: You %d vs Enemy %d] ", dice.getPlayer1Roll(), dice.getPlayer2Roll())
                        		: "";
                        
                        if (isMyTurn) {
                        	topStatusLabel.setText("BATTLE STARTED! You won the dice roll - Attack ENEMY OCEAN!");
                        	topStatusLabel.setForeground(new Color(39, 174, 96));
                        } else {
                        	topStatusLabel.setText("BATTLE STARTED! Opponent won the dice roll - Enemy's turn...");
                        	topStatusLabel.setForeground(new Color(211, 84, 0));
                        	if (isBotMode) {
                        		startBotTurnWithTimer();
                        	}
                        }
                    } else {
                        palettePanel.setStatus("Error: Not all ships are placed!", Color.RED);
                    }
                }
        );
        
        battleHudPanel = createBattleHudPanel();
        
        southContainer.add(palettePanel, "PLACING");
        southContainer.add(battleHudPanel, "BATTLE");
        southContainer.setPreferredSize(new Dimension(1060, 150));
        
        gamePanel.add(boardsPanel, BorderLayout.CENTER);
        gamePanel.add(southContainer, BorderLayout.SOUTH);

        initGameSession();
        refreshPlayerBoard();
        return gamePanel;
    }
    
    private JLabel createStickerBubbleLabel() {
    	JLabel bubble = new JLabel(" ");
    	bubble.setFont(new Font("SansSerif", Font.BOLD, 12));
        bubble.setOpaque(true);
        bubble.setBackground(new Color(255, 253, 231));
        bubble.setForeground(new Color(44, 62, 80));
        bubble.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(243, 156, 18), 2, true),
                BorderFactory.createEmptyBorder(2, 8, 2, 8)));
        bubble.setVisible(false);
        return bubble;
    }
    
    private void createStickerPopupMenu() {
    	stickerPopupMenu = new JPopupMenu();
    	JPanel grid = new JPanel(new GridLayout(2, 3, 8, 8));
        grid.setBackground(Color.WHITE);
        grid.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        
        for (StickerHelper.StickerType type : StickerHelper.StickerType.values()) {
        	ImageIcon icon = StickerHelper.loadSticker(type, 48);
        	JButton itemBtn = new JButton(type.caption, icon);
        	itemBtn.setVerticalTextPosition(SwingConstants.BOTTOM);
            itemBtn.setHorizontalTextPosition(SwingConstants.CENTER);
            itemBtn.setFont(new Font("SansSerif", Font.BOLD, 11));
            itemBtn.setBackground(new Color(250, 251, 252));
            itemBtn.setFocusPainted(false);
            
            itemBtn.addActionListener(e -> {
                stickerPopupMenu.setVisible(false);
                showStickerBubble(true, type);
            });
            grid.add(itemBtn);
        }
        stickerPopupMenu.add(grid);
    }
    
    private void showStickerBubble(boolean isLocalPlayer, StickerHelper.StickerType type) {
    	JLabel targetBubble = isLocalPlayer ? myStickerBubble : enemyStickerBubble;
        targetBubble.setIcon(StickerHelper.loadSticker(type, 36));
        targetBubble.setText(type.caption);
        targetBubble.setVisible(true);
        
        if (isLocalPlayer) {
            if (myStickerTimer != null && myStickerTimer.isRunning()) myStickerTimer.stop();
            myStickerTimer = new Timer(2600, e -> targetBubble.setVisible(false));
            myStickerTimer.setRepeats(false);
            myStickerTimer.start();
        } else {
            if (enemyStickerTimer != null && enemyStickerTimer.isRunning()) enemyStickerTimer.stop();
            enemyStickerTimer = new Timer(2600, e -> targetBubble.setVisible(false));
            enemyStickerTimer.setRepeats(false);
            enemyStickerTimer.start();
        }
    }
    
    private JPanel createBattleHudPanel() {
    	JPanel hud = new JPanel(new BorderLayout(8, 8));
    	hud.setBorder(BorderFactory.createTitledBorder("Battle Status & Controls"));
    	
    	JPanel statsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 30, 6));
        hudShipsLabel = new JLabel("My Ships: 10  |  Enemy Ships: 10");
        hudShipsLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        
        hudAccuracyLabel = new JLabel("Hit Accuracy: 0.0% (0/0)");
        hudAccuracyLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        
        statsPanel.add(hudShipsLabel);
        statsPanel.add(hudAccuracyLabel);
        
        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 4));
        
        JButton historyBtn = new JButton("Match History");
        BoardThemeHelper.styleActionButton(historyBtn, BoardThemeHelper.ACCENT_BLUE, Color.WHITE); //apply btn decorator
        historyBtn.addActionListener(e -> showMatchHistoryDialog());
        
        StyleButton surrenderBtn = StyleButton.danger("Surrender (항복)");
        BoardThemeHelper.styleActionButton(surrenderBtn, BoardThemeHelper.ACCENT_RED, Color.WHITE);
        surrenderBtn.addActionListener(e -> handleSurrender());
        
        actionsPanel.add(historyBtn);
        actionsPanel.add(surrenderBtn);
        
        hud.add(statsPanel, BorderLayout.CENTER);
        hud.add(actionsPanel, BorderLayout.SOUTH);
        return hud;
    }
    
    private void updateTurnBorders() {
    	if (gameManager == null || gameManager.getGameState() != GameState.PLAYING) {
            leftBoardWrapper.setBorder(INACTIVE_TURN_BORDER);
            rightBoardWrapper.setBorder(INACTIVE_TURN_BORDER);
            return;
        }
    	boolean isMyTurn = localPlayer.getId().equals(gameManager.getCurrentTurnPlayerId());
        if (isMyTurn) {
            rightBoardWrapper.setBorder(ACTIVE_TURN_BORDER);
            leftBoardWrapper.setBorder(INACTIVE_TURN_BORDER);
        } else {
        	rightBoardWrapper.setBorder(INACTIVE_TURN_BORDER);
            leftBoardWrapper.setBorder(ACTIVE_TURN_BORDER);
        }
    }
    
    private void switchSouthPanel(String cardName) {
        CardLayout cl = (CardLayout) southContainer.getLayout();
        cl.show(southContainer, cardName);
    }
    
    private void initGameSession() {
    	if (botTurnTimer != null && botTurnTimer.isRunning()) {
            botTurnTimer.stop();
        }
    	
    	gameManager = new GameManager(10, isBotMode ? GameMode.PVE : GameMode.PVP);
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
        if (leftBoardWrapper != null && rightBoardWrapper != null) {
            updateTurnBorders();
        }
    }
    
    private void resetForRematch() {
        initGameSession();
        palettePanel.resetPalette();
        switchSouthPanel("PLACING");
        if (openStickerBtn != null) {
            openStickerBtn.setVisible(false);
        }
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
                btn.setBackground(BoardThemeHelper.CELL_SEA);
                btn.setBorder(BorderFactory.createLineBorder(new Color(186, 218, 240), 1));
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
                ship.direction);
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
    	BoardThemeHelper.renderConnectedShips(playerBoard, cellShipId);
    }
    
    //new: synchronization of boards 
    private void syncBoardsFromBackend() {
    	if (gameManager == null || localPlayer == null) return;
    	
    	//Synchronizing the opponent's board (right field)
    	BoardView enemyView = gameManager.getOpponentBoardView(localPlayer.getId());
        syncBoardFromView(enemyBoard, enemyView, false);
        
        //Synchronizing the my fleet (left field) during the game
        battleShip_DTOs.BoardView ownView = gameManager.getOwnBoardView(localPlayer.getId());
        if (ownView != null) {
        	for (int r = 0; r < 10; r++) {
                for (int c = 0; c < 10; c++) {
                    int state = ownView.getCellState(r, c);
                    if (state == BoardView.MISS
                            || state == BoardView.HIT
                            || state == BoardView.SUNK
                            || state == BoardView.REVEALED_WATER) {
                        BoardThemeHelper.applyBoardCellState(playerBoard[r][c], state, true);
                    }
                }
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
                topStatusLabel.setText("SUNK enemy ship! Shoot again!");
            } else {
                topStatusLabel.setText("HIT! Shoot again!");
            }
        	syncBoardsFromBackend();
  
        	updateBattleHud();
        	updateTurnBorders();
        	
        	if (gameManager.isGameOver()) {
        		updateTurnBorders();
                topStatusLabel.setText("VICTORY! " + playerNickname + " sunk all enemy ships!");
                showGameOverDialog(true, "All enemy ships sunk!");
            }
        } else if (status == AttackStatus.MISS) {
        	syncBoardsFromBackend();
            updateBattleHud();
            updateTurnBorders();
            topStatusLabel.setText("MISS! Enemy's turn...");
            topStatusLabel.setForeground(new Color(211, 84, 0));
            startBotTurnWithTimer();
        }
    }
    
    //Synchronizes a GUI board with the authoritative BoardView from main logic
    private void syncBoardFromView(JButton[][] board, BoardView view, boolean isPlayerBoard) {
    	if (view == null) return;
    	for (int r = 0; r < 10; r++) {
    		for (int c = 0; c < 10; c++) {
    			int state = view.getCellState(r, c);
    			BoardThemeHelper.applyBoardCellState(board[r][c], state, isPlayerBoard);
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
        	if (botTurnTimer != null && botTurnTimer.isRunning()) {
                botTurnTimer.stop();
            }
        	
            topStatusLabel.setText("SURRENDERED! Match ended.");
            topStatusLabel.setForeground(Color.RED);
            gameManager.surrender(localPlayer.getId());
            showGameOverDialog(false, "You surrendered the match.");
        }
    }
    
    private void showGameOverDialog(boolean isVictory, String reason) {
        if (isBotMode) {
            GameResult result = gameManager.finishGame(isVictory ? localPlayer.getId() : opponentPlayer.getId());
            if (result != null) {
                while (databaseTask(() -> {
                    results.saveBotMatch(result, accountId, localPlayer.getId());
                    return Boolean.TRUE;
                }) == null) {
                    if (JOptionPane.showConfirmDialog(this, "전적 저장을 다시 시도할까요?", "저장 실패",
                            JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) break;
                }
            }
        }
    	long durationSec = (battleStartTimeMs == 0L) ? 0 : (System.currentTimeMillis() - battleStartTimeMs) / 1000;
        double accuracy = (totalShots == 0) ? 0.0 : (hitShots * 100.0 / totalShots);

        String title = isVictory ? "VICTORY!" : "DEFEAT";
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
        
        Object[] options = {"Play Again", "Match History", "Close"};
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
        //After closing match history, return to the main screen to avoid being left on a dead field
            rootCardLayout.show(rootContainer, "HOME");
        } else {
            rootCardLayout.show(rootContainer, "HOME");
        }
    }
    
    private boolean requireLogin() {
        if (accountId != null) return true;
        JOptionPane.showMessageDialog(this, "먼저 로그인해 주세요.");
        return false;
    }

    private <T> T databaseTask(Callable<T> task) {
        JDialog progress = new JDialog(this, "Database", true);
        progress.add(new JLabel("  처리 중입니다…  ", SwingConstants.CENTER));
        progress.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        progress.pack();
        progress.setLocationRelativeTo(this);
        SwingWorker<T, Void> worker = new SwingWorker<>() {
            protected T doInBackground() throws Exception { return task.call(); }
            protected void done() { progress.dispose(); }
        };
        worker.execute();
        progress.setVisible(true);
        try {
            return worker.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            JOptionPane.showMessageDialog(this, cause instanceof IllegalArgumentException
                    || cause instanceof IllegalStateException ? cause.getMessage() : "DB 연결 및 테이블 설정을 확인하세요.");
        }
        return null;
    }

    private void showMatchHistoryDialog() {
        if (!requireLogin()) return;
        var history = databaseTask(() -> results.findForAccount(accountId, 50));
        if (history == null) return;
        String[] columns = {"Winner", "Loser", "Duration (s)", "Total Turns", "Finished At"};
        DefaultTableModel model = new DefaultTableModel(columns, 0);
        for (GameResult game : history) {
            model.addRow(new Object[]{game.getWinnerId(), game.getLoserId(), game.getDurationSeconds(),
                    game.getTotalTurns(), game.getFinishedAt()});
        }
        JTable table = new JTable(model);
        table.setEnabled(false);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setPreferredSize(new Dimension(520, 200));

        JOptionPane.showMessageDialog(
                this,
                scrollPane,
                "Recent Match History",
                JOptionPane.PLAIN_MESSAGE
        );
    }
    
    //bot turn so we can play a full match locally before Socket integration
    private void startBotTurnWithTimer() {
    	botTurnTimer = new Timer(600, e-> {
    		if (gameManager.isGameOver() || !opponentPlayer.getId().equals(gameManager.getCurrentTurnPlayerId())) {
                ((Timer) e.getSource()).stop();
                updateTurnBorders();
                return;
            }
    		
    		//new
            AttackResult res = gameManager.performBotAttack();
            if (res == null || res.getStatus() == AttackStatus.INVALID || res.getCoordinate() == null) {
            	((Timer) e.getSource()).stop();
            	updateTurnBorders();
            	return;
            }
            
            int r = res.getCoordinate().getRow();
            int c = res.getCoordinate().getCol();
  
            if (res.getStatus() == AttackStatus.HIT || res.getStatus() == AttackStatus.SUNK) {
            	if (res.getStatus() == AttackStatus.SUNK) {
                    myRemainingShips = Math.max(0, myRemainingShips - 1);
                    topStatusLabel.setText("Enemy SUNK your ship! Enemy shoots again...");
                    
                    //bot sends the pointing-laughing sticker
                    showStickerBubble(false, StickerHelper.StickerType.LOSER);
                } else {
                    topStatusLabel.setText("Enemy HIT your ship! Enemy shoots again...");
                }
            	syncBoardsFromBackend();
            	updateBattleHud();
            	
            	if (gameManager.isGameOver()) {
            		((Timer) e.getSource()).stop();
            		updateTurnBorders();
                    topStatusLabel.setText("DEFEAT! Enemy sunk your fleet.");
                    topStatusLabel.setForeground(Color.RED);
                    showGameOverDialog(false, "Enemy sunk all your ships.");
                }
            } else if (res.getStatus() == AttackStatus.MISS) {
            	((Timer) e.getSource()).stop();
            	syncBoardsFromBackend();
                updateTurnBorders();
                topStatusLabel.setText("Enemy MISSED! Your Turn - Attack ENEMY OCEAN!");
                topStatusLabel.setForeground(new Color(39, 174, 96));
            }
    	});
    	botTurnTimer.setInitialDelay(600);
        botTurnTimer.start();
    }
    
    //auto placement of opponent field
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
    
    //auto placement of my field
    private void autoPlacePlayerFleet() {
    	initGameSession();
    	palettePanel.resetPalette();
    	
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
                PlacementResult res = gameManager.placeShip(localPlayer.getId(), type, new Coordinate(r, c), d);
                if (res.isSuccess()) {
                	placedShips.put(res.getShipId(), new PlacedShipInfo(res.getShipId(), type, r, c, d));
                	palettePanel.decrementShipCount(type);
                	placed = true;
                }
            }
        }
        rebuildCellMap();
        refreshPlayerBoard();
        palettePanel.setStatus("Fleet auto-placed! Click READY or drag ships to adjust.", BoardThemeHelper.TEXT_NAVY);
    }
	public static void main(String[] args) {
		// TODO Auto-generated method stub
		SwingUtilities.invokeLater(MainFrame::new);
	}
}
