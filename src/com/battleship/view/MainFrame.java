package com.battleship.view;

import battleShip_Network.GameClient;
import battleShip_DTOs.Message;
import battleShip_Enums.MessageType;
import battleShip_Network.NetworkListener;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import battleShip_DTOs.DiceResult;
import battleShip_Enums.GameMode;
import battleShip.Coordinate;
import battleShip.GameManager;
import battleShip.Player;
import battleShip_Network.AccountClient;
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
    private final String serverHost;
    private AccountClient accountClient;
    private HomePanel homePanel; //change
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
    
    // PVP 멀티플레이 네트워크 상태 관리 필드 |Поля состояния сетевой игры для PVP-режима
    private GameClient networkClient;
    private final ExecutorService networkExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "battleship-ui-net-sender");
        t.setDaemon(true);
        return t;
    });
    private String networkPlayerId;
    private String networkGameId;
    private String networkTurnPlayerId;
    private GameState networkGameState = GameState.WAITING;
    private boolean networkRegistered = false;
    private boolean networkReady = false;
    private boolean placementPending = false;
    private boolean attackPending = false;
    private boolean disconnectHandled = false;
    private String displayedGameOverId = null;
    private int networkSessionToken = 0;

    //서버 응답(PLACEMENT_RESULT) 대기 중 임시로 저장하는 배치/이동 요청 정보
    //Временное хранилище параметров расстановки/перемещения до получения ответа сервера
    private static class PendingPlacement {
        final boolean isMove;
        final String shipId;
        final ShipType type;
        final int row;
        final int col;
        final Direction direction;

        PendingPlacement(boolean isMove, String shipId, ShipType type, int row, int col, Direction direction) {
            this.isMove = isMove;
            this.shipId = shipId;
            this.type = type;
            this.row = row;
            this.col = col;
            this.direction = direction;
        }
    }
    private PendingPlacement pendingPlacement = null;
    
    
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
        this("127.0.0.1");
    }

    public MainFrame(String serverHost) {
        this.serverHost = serverHost;
        setTitle("해적왕 - Battleship (" + playerNickname + ")");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) {
                shutdownApplication();
            }
        });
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
    	homePanel = new HomePanel(
    			(id, password, statusLabel)-> {
    				if (databaseTask(() -> {
    					try {
    						accountConnection().register(id, password);
    						return Boolean.TRUE;
    					} finally {
    						Arrays.fill(password, (char) 0);
    					}
    				}) != null ) {
    					JOptionPane.showMessageDialog(this, "가입되었습니다. 로그인해 주세요.");
    				}
    			},
    			(id, password, statusLabel) -> {
    				accountId = databaseTask(() -> {
    					try {
                            return accountConnection().login(id, password);
                        } finally {
                            Arrays.fill(password, (char) 0);
                        }
    				});
    				if (accountId != null) {
    					statusLabel.setText("⚓ " + accountId + " 로그인 중");
                        statusLabel.setForeground(new Color(39, 174, 96));
    				} else {
    					statusLabel.setText("로그인 필요");
                        statusLabel.setForeground(new Color(100, 116, 139));
    				}
    			},
    			this::startNewSessionFromHome,
    			this::showMatchHistoryDialog
    	);
        return homePanel;
    }
    
    private void startNewSessionFromHome() {
        if (!requireLogin()) return;
        playerNickname = accountId;
        isBotMode = homePanel.isBotModeSelected();
        
        setTitle("해적왕 - Battleship (" + playerNickname + ")");
        myFleetTitleLabel.setText("MY FLEET (" + playerNickname + ")");
        enemyOceanTitleLabel.setText(isBotMode ? "ENEMY OCEAN (Computer AI)" : "ENEMY OCEAN (LAN Opponent)");
        
        if (isBotMode) {
        	closeNetworkSession(true);
            resetForRematch();
            rootCardLayout.show(rootContainer, "GAME");
            return;
        }
        
        // Reuse the account server host for PVP; GameServer uses port 5000.
        connectToPvpServer(serverHost, 5000);
    }
    
    private void connectToPvpServer(String host, int port) {
    	closeNetworkSession(true);
        resetNetworkGameView();
        rootCardLayout.show(rootContainer, "GAME");
        topStatusLabel.setText("Connecting to " + host + ":" + port + "...");
        topStatusLabel.setForeground(BoardThemeHelper.TEXT_NAVY);
        
        final int sessionToken = ++networkSessionToken;
        GameClient client = new GameClient(new NetworkListener() {
            @Override
            public void onMessageReceived(Message message) {
                SwingUtilities.invokeLater(() -> {
                    if (sessionToken != networkSessionToken) return;
                    handleNetworkMessage(message);
                });
            }

            @Override
            public void onDisconnected() {
                SwingUtilities.invokeLater(() -> {
                    if (sessionToken != networkSessionToken) return;
                    handleNetworkDisconnected();
                });
            }
        });
        networkClient = client;
        
        networkExecutor.execute(() -> {
            try {
                client.connect(host, port);
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    if (sessionToken != networkSessionToken) return;
                    JOptionPane.showMessageDialog(
                            MainFrame.this,
                            "서버 연결 실패: " + ex.getMessage(),
                            "Connection Error",
                            JOptionPane.ERROR_MESSAGE
                    );
                    closeNetworkSession(true);
                    rootCardLayout.show(rootContainer, "HOME");
                });
            }
        });
    }
    
    private boolean shuttingDown;
    private void shutdownApplication() {
        if (shuttingDown) return;
        shuttingDown = true;
        setEnabled(false);
        if (botTurnTimer != null) botTurnTimer.stop();
        closeNetworkSession(true);
        AccountClient oldAccount = accountClient;
        accountClient = null;
        accountId = null;
        // Queue behind existing PVP disconnect; do not block the Swing thread.
        networkExecutor.execute(() -> {
            try {
                if (oldAccount != null) oldAccount.close();
            } catch (java.io.IOException ex) {
                System.err.println(java.time.OffsetDateTime.now() + " [ACCOUNT client] CLOSE_FAILED " + ex);
            } finally {
                SwingUtilities.invokeLater(() -> { dispose(); System.exit(0); });
            }
        });
        networkExecutor.shutdown();
        Timer fallback = new Timer(7000, e -> {
            System.err.println(java.time.OffsetDateTime.now() + " [CLIENT] Shutdown timeout; exiting");
            System.exit(0);
        });
        fallback.setRepeats(false);
        fallback.start();
    }

    private void closeNetworkSession(boolean intentional) {
    	if (intentional) {
            disconnectHandled = true;
            networkSessionToken++;
        }
    	GameClient oldClient = networkClient;
        networkClient = null;
        networkRegistered = false;
        networkReady = false;
        placementPending = false;
        attackPending = false;
        pendingPlacement = null;
        networkPlayerId = null;
        networkGameId = null;
        networkTurnPlayerId = null;
        networkGameState = GameState.WAITING;
        
        if (oldClient != null) {
            networkExecutor.execute(() -> {
                try {
                    oldClient.disconnect();
                } catch (Exception ex) {
                    System.err.println(java.time.OffsetDateTime.now() + " [PVP client] DISCONNECT_FAILED " + ex);
                }
            });
        }
    }
    
    private void resetNetworkGameView() {
    	if (botTurnTimer != null && botTurnTimer.isRunning()) {
            botTurnTimer.stop();
        }
    	placedShips.clear();
        totalShots = 0;
        hitShots = 0;
        myRemainingShips = 10;
        enemyRemainingShips = 10;
        battleStartTimeMs = 0L;
        networkReady = false;
        placementPending = false;
        attackPending = false;
        pendingPlacement = null;
        networkTurnPlayerId = null;
        displayedGameOverId = null;
        
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 10; c++) {
                cellShipId[r][c] = null;
                if (playerBoard[r][c] != null) {
                    playerBoard[r][c].setIcon(null);
                    playerBoard[r][c].setBackground(COLOR_SEA);
                    playerBoard[r][c].setText("");
                }
                if (enemyBoard[r][c] != null) {
                    enemyBoard[r][c].setIcon(null);
                    enemyBoard[r][c].setDisabledIcon(null);
                    enemyBoard[r][c].setBackground(COLOR_SEA);
                    enemyBoard[r][c].setText("");
                    enemyBoard[r][c].setEnabled(true);
                }
            }
        }
        palettePanel.resetPalette();
        switchSouthPanel("PLACING");
        if (openStickerBtn != null) {
            openStickerBtn.setVisible(false);
        }
        updateTurnBorders();
        refreshPlayerBoard();
    }
    
    private JPanel createGameScreenPanel() {    
    	JPanel gamePanel = new OceanBackgroundPanel(new BorderLayout(12, 12), 0);
    	gamePanel.setBackground(BoardThemeHelper.BG_OCEAN_LIGHT); //add: light blue background color
        
        topStatusLabel = new JLabel("Phase: Ship Placement - Arrange your 10 ships!", SwingConstants.CENTER) {
        	@Override
        	protected void paintComponent(Graphics g) {
        		Graphics2D g2 = (Graphics2D) g.create();
        		g2.setColor(new Color(255, 255, 255, 255));
        		g2.fillRect(0, 0, getWidth(), getHeight());
        		g2.dispose();
        		super.paintComponent(g);
        	}
        };
        topStatusLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        topStatusLabel.setOpaque(false);
        topStatusLabel.setForeground(BoardThemeHelper.TEXT_NAVY);
        topStatusLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, new Color(186, 218, 240)),
                BorderFactory.createEmptyBorder(10, 15, 10, 15)
        ));
        gamePanel.add(topStatusLabel, BorderLayout.NORTH);
        
        //Central panel with two playing fields
        JPanel boardsPanel = new JPanel(new GridLayout(1, 2, 20, 0));
        boardsPanel.setOpaque(false);
        boardsPanel.setBorder(BorderFactory.createEmptyBorder(4, 18, 4, 18));

        
        // Player grid with sticker button and speech bubble
        leftBoardWrapper = createTranslucentCard();
        leftBoardWrapper.setBorder(INACTIVE_TURN_BORDER);
        
        JPanel leftHeader = new JPanel(new BorderLayout(8, 0));
        leftHeader.setOpaque(false);
        leftHeader.setPreferredSize(new Dimension(100, 48)); // room for sticker and border
        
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
        
        JPanel leftGrid = new JPanel(new GridLayout(10, 10, 0, 0));
        leftGrid.setOpaque(false);
        createPlayerGrid(leftGrid);
        //Enable green/red highlighting when hovering over an object
        BoardThemeHelper.attachPlacementHover(
                playerBoard,
                cellShipId,
                this::canPlaceShips,
                () -> palettePanel.getSelectedShipType(),
                () -> palettePanel.getCurrentDirection()
        );
        JPanel leftCoordWrap = BoardThemeHelper.wrapWithCoordinates(leftGrid);
        leftCoordWrap.setOpaque(false);
        leftBoardWrapper.add(leftCoordWrap, BorderLayout.CENTER);
        

        // Opponent grid
        rightBoardWrapper = createTranslucentCard();
        rightBoardWrapper.setBorder(INACTIVE_TURN_BORDER);
        
        JPanel rightHeader = new JPanel(new BorderLayout(8, 0));
        rightHeader.setOpaque(false);
        rightHeader.setPreferredSize(new Dimension(100, 48));
        
        
        enemyOceanTitleLabel = new JLabel("ENEMY OCEAN", SwingConstants.CENTER);
        enemyOceanTitleLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        enemyOceanTitleLabel.setForeground(BoardThemeHelper.TEXT_NAVY);
        enemyStickerBubble = createStickerBubbleLabel();
        
        rightHeader.add(enemyOceanTitleLabel, BorderLayout.CENTER);
        rightHeader.add(enemyStickerBubble, BorderLayout.EAST);
        rightBoardWrapper.add(rightHeader, BorderLayout.NORTH);
        
        JPanel rightGrid = new JPanel(new GridLayout(10, 10, 0, 0));
        rightGrid.setOpaque(false);
        createEnemyGrid(rightGrid);
        JPanel rightCoordWrap = BoardThemeHelper.wrapWithCoordinates(rightGrid);
        rightCoordWrap.setOpaque(false);
        rightBoardWrapper.add(rightCoordWrap, BorderLayout.CENTER);

        boardsPanel.add(leftBoardWrapper);
        boardsPanel.add(rightBoardWrapper);
        
        // South container swaps between placement palette and battle hud
        southContainer = new JPanel(new CardLayout());
        southContainer.setOpaque(false);
        southContainer.setBorder(BorderFactory.createEmptyBorder(0, 18, 12, 18));
        
        palettePanel = new ShipPalettePanel(
        		// Auto_place
                () -> {
                    if (!canPlaceShips()) return;
                    if (isBotMode) {
                        autoPlacePlayerFleet();
                    } else {
                        GameClient client = networkClient;
                        placementPending = true;
                        palettePanel.setStatus("Randomly placing fleet...", BoardThemeHelper.TEXT_NAVY);
                        sendNetworkRequest(client::randomPlaceFleet, "Random placement failed");
                    }
                }, 
                // Reset
                () -> {
                    if (isBotMode) {
                        initGameSession();
                        palettePanel.resetPalette();
                        refreshPlayerBoard();
                    } else {
                        palettePanel.setStatus("Reset is not available in PVP mode.", new Color(211, 84, 0));
                    }
                },
                () -> { // Ready
                	if (!isBotMode) {
                        if (!canPlaceShips()) return;
                        if (placedShips.size() < 10) {
                            palettePanel.setStatus("Error: Place all 10 ships before Ready!", Color.RED);
                            return;
                        }
                        sendNetworkRequest(() -> networkClient.setReady(), "Failed to send Ready");
                        return;
                    }
                	
                	boolean readyOk = gameManager.setPlayerReady(localPlayer.getId());
                    if (readyOk) {
                        // Setup opponent fleet automatically for local testing until Socket is connected
                        autoPlaceOpponentFleet();
                        gameManager.setPlayerReady(opponentPlayer.getId());
                        gameManager.startGame();
                        
                        
                        //dice roll
                        DiceResult dice = gameManager.getDiceResult();
                        boolean isMyTurn = localPlayer.getId().equals(gameManager.getCurrentTurnPlayerId());
                        String enemyName = isBotMode ? "Computer AI" : "LAN Opponent";
                        
                        topStatusLabel.setText("Rolling dice for first turn...");
                        topStatusLabel.setForeground(BoardThemeHelper.TEXT_NAVY);
                        
                        DiceRollOverlay.show(this, playerNickname, enemyName, localPlayer.getId(), dice, () -> {
                        	battleStartTimeMs = System.currentTimeMillis();
                        	updateBattleHud();
                        	updateTurnBorders();
                        	switchSouthPanel("BATTLE");
                        	openStickerBtn.setVisible(true);
                        	
                        	if (isMyTurn) {
                        		topStatusLabel.setText("BATTLE STARTED! You won the dice roll - Attack ENEMY OCEAN!");
                        		topStatusLabel.setForeground(new Color(39, 174, 96));
                        	} else {
                        		topStatusLabel.setText("BATTLE STARTED! Opponent won the dice roll - Enemy's turn...");
                        		topStatusLabel.setForeground(new Color(211, 84, 0));
                        		
                        		startBotTurnWithTimer();
                        		
                        	}
                        });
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
                if (isBotMode) {
                    showStickerBubble(true, type);
                } else {
                    GameClient client = networkClient;
                    if (client == null || !client.isConnected() || networkGameState != GameState.PLAYING) {
                        topStatusLabel.setText("Stickers are available during battle only.");
                        return;
                    }
                    int token = networkSessionToken;
                    networkExecutor.execute(() -> {
                        try {
                            client.sendEmoji(type.name());
                            System.out.println("Sticker sent: " + type.name());
                        } catch (java.io.IOException ex) {
                            SwingUtilities.invokeLater(() -> {
                                if (token != networkSessionToken) return;
                                topStatusLabel.setText("Sticker send failed: " + ex.getMessage());
                                topStatusLabel.setForeground(Color.RED);
                            });
                        }
                    });
                }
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
        targetBubble.getParent().revalidate();
        targetBubble.getParent().repaint();
        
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
    	hud.setOpaque(false);
    	hud.setBorder(BorderFactory.createEmptyBorder(6, 16, 8, 16));
    	
    	JPanel statsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 30, 6));
    	statsPanel.setOpaque(false);
    	
        hudShipsLabel = new JLabel("My Ships: 10  |  Enemy Ships: 10");
        hudShipsLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        hudShipsLabel.setForeground(BoardThemeHelper.TEXT_NAVY);
        
        hudAccuracyLabel = new JLabel("Hit Accuracy: 0.0% (0/0)");
        hudAccuracyLabel.setFont(new Font("SansSerif", Font.PLAIN, 15));
        hudAccuracyLabel.setForeground(BoardThemeHelper.TEXT_NAVY);
        
        statsPanel.add(hudShipsLabel);
        statsPanel.add(hudAccuracyLabel);
        
        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 4));
        actionsPanel.setOpaque(false);
        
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
    	if (isBotMode) {
    		if (gameManager == null || gameManager.getGameState() != GameState.PLAYING) {
                leftBoardWrapper.setBorder(INACTIVE_TURN_BORDER);
                rightBoardWrapper.setBorder(INACTIVE_TURN_BORDER);
                return;
            }
    		boolean isMyTurn = localPlayer != null && localPlayer.getId().equals(gameManager.getCurrentTurnPlayerId());
            if (isMyTurn) {
                rightBoardWrapper.setBorder(ACTIVE_TURN_BORDER);
                leftBoardWrapper.setBorder(INACTIVE_TURN_BORDER);
            } else {
                leftBoardWrapper.setBorder(ACTIVE_TURN_BORDER);
                rightBoardWrapper.setBorder(INACTIVE_TURN_BORDER);
            }
            return;
    	}
    	
    	if (networkGameState != GameState.PLAYING || networkPlayerId == null || networkTurnPlayerId == null) {
            leftBoardWrapper.setBorder(INACTIVE_TURN_BORDER);
            rightBoardWrapper.setBorder(INACTIVE_TURN_BORDER);
            return;
        }
    	boolean isMyTurn = networkPlayerId.equals(networkTurnPlayerId);
        if (isMyTurn) {
            rightBoardWrapper.setBorder(ACTIVE_TURN_BORDER);
            leftBoardWrapper.setBorder(INACTIVE_TURN_BORDER);
        } else {
            leftBoardWrapper.setBorder(ACTIVE_TURN_BORDER);
            rightBoardWrapper.setBorder(INACTIVE_TURN_BORDER);
        }
    }
    
    // 현재 상태에서 함선 배치/이동/회전이 가능한지 PVE/PVP 공통으로 검사
    //Единая проверка для PVE и PVP: разрешена ли сейчас расстановка, поворот или перемещение кораблей
    private boolean canPlaceShips() {
        if (isBotMode) {
            return gameManager != null && gameManager.getGameState() == GameState.PLACING;
        }
        return networkRegistered
                && networkClient != null
                && networkClient.isConnected()
                && networkGameState == GameState.PLACING
                && !networkReady
                && !placementPending;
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
                	playerBoard[r][c].setIcon(null);
                	playerBoard[r][c].setBackground(COLOR_SEA);
                    playerBoard[r][c].setText("");
                }
                if (enemyBoard[r][c] != null) {
                	enemyBoard[r][c].setIcon(null);
                	enemyBoard[r][c].setDisabledIcon(null);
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
                		if (!canPlaceShips()) return;
                        String existingShipId = cellShipId[row][col];
                        if (existingShipId != null) {
                            draggedShip = placedShips.get(existingShipId);
                        } else {
                            draggedShip = null;
                        }
                    }
                	
                	@Override
                	public void mouseReleased(MouseEvent e) {
                		if (!canPlaceShips()) return;
                		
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
    
    @FunctionalInterface
    private interface NetworkAction {
        void run() throws Exception;
    }
    
    private void sendNetworkRequest(NetworkAction action, String errorPrefix) {
        GameClient client = networkClient;
        int token = networkSessionToken;
        if (client == null || !client.isConnected()) {
            JOptionPane.showMessageDialog(this, "서버와 연결되어 있지 않습니다.", "Disconnected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        networkExecutor.execute(() -> {
            try {
                action.run();
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    if (token != networkSessionToken) return;
                    placementPending = false;
                    attackPending = false;
                    pendingPlacement = null;
                    palettePanel.setStatus(errorPrefix + ": " + ex.getMessage(), Color.RED);
                });
            }
        });
    }

    
    private void tryPlaceNewShip(int row, int col) {
    	if (!canPlaceShips()) return;
    	ShipType type = palettePanel.getSelectedShipType();
    	Direction dir = palettePanel.getCurrentDirection();
        if (type == null) return;
        
        if (!isBotMode) {
            pendingPlacement = new PendingPlacement(false, null, type, row, col, dir);
            placementPending = true;
            palettePanel.setStatus("Placing " + type.name() + "...", BoardThemeHelper.TEXT_NAVY);
            sendNetworkRequest(() -> networkClient.placeShip(type, row, col, dir), "Place failed");
            return;
        }
        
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
    	if (!canPlaceShips()) return;
    	Direction newDir = (ship.direction == Direction.HORIZONTAL) ? Direction.VERTICAL : Direction.HORIZONTAL;
    	
    	if (!isBotMode) {
            pendingPlacement = new PendingPlacement(true, ship.shipId, ship.type, ship.startRow, ship.startCol, newDir);
            placementPending = true;
            palettePanel.setStatus("Rotating " + ship.type.name() + "...", BoardThemeHelper.TEXT_NAVY);
            sendNetworkRequest(() -> networkClient.moveShip(ship.shipId, ship.startRow, ship.startCol, newDir), "Rotate failed");
            return;
        }
    	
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
    	if (!canPlaceShips()) return;
    	
    	if (!isBotMode) {
            pendingPlacement = new PendingPlacement(true, ship.shipId, ship.type, newRow, newCol, ship.direction);
            placementPending = true;
            palettePanel.setStatus("Moving " + ship.type.name() + "...", BoardThemeHelper.TEXT_NAVY);
            sendNetworkRequest(() -> networkClient.moveShip(ship.shipId, newRow, newCol, ship.direction), "Move failed");
            return;
        }
    	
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
        syncBoardFromView(playerBoard, ownView, true);
    }
    
    private void syncBoardFromView(JButton[][] board, BoardView view, boolean isPlayerBoard) {
    	if (view == null) return;

        int[][] states = new int[10][10];
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 10; c++) {
                states[r][c] = view.getCellState(r, c);
            }
        }
        
        String[][] shipIds = isPlayerBoard ? cellShipId : null;
        BoardThemeHelper.renderBoardStates(board, states, shipIds, isPlayerBoard);
    }
    
    
    private void handleAttack(int row, int col) {
    	if (!isBotMode) {
    		if (networkGameState != GameState.PLAYING || networkClient == null || !networkClient.isConnected()) return;
            if (networkPlayerId == null || !networkPlayerId.equals(networkTurnPlayerId)) {
                topStatusLabel.setText("Wait! It is opponent's turn.");
                return;
            }
            if (attackPending) return;

            attackPending = true;
            sendNetworkRequest(() -> networkClient.attack(row, col), "Attack failed");
            return;
    	}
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


    private void updateBattleHud() {
        double accuracy = (totalShots == 0) ? 0.0 : (hitShots * 100.0 / totalShots);
        hudShipsLabel.setText(String.format("My Ships: %d  |  Enemy Ships: %d", myRemainingShips, enemyRemainingShips));
        hudAccuracyLabel.setText(String.format("Hit Accuracy: %.1f%% (%d/%d)", accuracy, hitShots, totalShots));
    }
    
    private void handleSurrender() {
    	if (!isBotMode) {
    		if (networkGameState != GameState.PLAYING || networkClient == null || !networkClient.isConnected()) return;
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Are you sure you want to surrender?",
                    "Confirm Surrender",
                    JOptionPane.YES_NO_OPTION
            );
            if (confirm == JOptionPane.YES_OPTION) {
                sendNetworkRequest(() -> networkClient.surrender(), "Surrender failed");
            }
            return;
    	}
    	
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
        long localDuration = (battleStartTimeMs == 0L) ? 0L : (System.currentTimeMillis() - battleStartTimeMs) / 1000L;
        showGameOverDialog(isVictory, reason, localDuration);
    }
    
    private void showGameOverDialog(boolean isVictory, String reason, long durationSec) {
        if (isBotMode) {
        	GameResult result = gameManager.finishGame(isVictory ? localPlayer.getId() : opponentPlayer.getId());
            if (result != null) {
                while (databaseTask(() -> {
                    authenticatedAccountConnection().saveBotMatch(result, localPlayer.getId());
                    return Boolean.TRUE;
                }) == null) {
                    if (JOptionPane.showConfirmDialog(this, "전적 저장을 다시 시도할까요?", "저장 실패",
                            JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) break;
                }
            }
        }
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
        	if (isBotMode) {
                resetForRematch();
            } else {
                topStatusLabel.setText("Rematch requested! Waiting for opponent...");
                topStatusLabel.setForeground(BoardThemeHelper.TEXT_NAVY);
                sendNetworkRequest(() -> networkClient.requestRematch(), "Rematch request failed");
            }
        } else if (choice == 1) {
        	if (!isBotMode) {
                closeNetworkSession(true);
            }
            showMatchHistoryDialog();
            rootCardLayout.show(rootContainer, "HOME");
        } else {
        	if (!isBotMode) {
                closeNetworkSession(true);
            }
            rootCardLayout.show(rootContainer, "HOME");
        }
    }
    
    private boolean requireLogin() {
        if (accountId != null && accountClient != null && accountClient.isConnected()) return true;
        accountId = null;
        JOptionPane.showMessageDialog(this, "먼저 로그인해 주세요.");
        return false;
    }

    private AccountClient accountConnection() throws java.io.IOException {
        if (accountClient == null || !accountClient.isConnected()) {
            accountClient = new AccountClient(serverHost);
        }
        return accountClient;
    }

    private AccountClient authenticatedAccountConnection() throws java.io.IOException {
        AccountClient client = accountClient;
        if (client == null || !client.isConnected() || !accountId.equals(client.getAccountId())) {
            throw new IllegalArgumentException("계정 서버에 다시 로그인해 주세요.");
        }
        return client;
    }

    private <T> T databaseTask(Callable<T> task) {
        JDialog progress = new JDialog(this, "Account Server", true);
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
                    || cause instanceof IllegalStateException ? cause.getMessage() : "계정 서버 연결을 확인하고 필요하면 다시 로그인하세요.");
        }
        return null;
    }

    private void showMatchHistoryDialog() {
        if (!requireLogin()) return;
        var history = databaseTask(() -> authenticatedAccountConnection().getHistory());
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
		SwingUtilities.invokeLater(() -> {
            while (true) {
                String host = JOptionPane.showInputDialog(null,
                        "Enter server IP or hostname:", "127.0.0.1");
                if (host == null) return;
                host = host.trim();
                if (host.isEmpty() || host.chars().anyMatch(Character::isWhitespace)) {
                    JOptionPane.showMessageDialog(null, "Enter a valid server address.");
                    continue;
                }
                new MainFrame(host);
                return;
            }
        });
	}
	
	private JPanel createTranslucentCard() {
		JPanel panel = new JPanel(new BorderLayout(0, 6)) {
			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setColor(new Color(255, 255, 255, 135));
				g2.fillRoundRect(0, 0, getWidth(), getHeight(), 22, 22);
				g2.dispose();
				super.paintComponent(g);
			}
		};
		panel.setOpaque(false);
		return panel;
	}
	
	
	//PVP 네트워크 메시지 수신 및 연결 종료 처리 영역
    //Обработка входящих сетевых сообщений и разрыва соединения в PVP-режиме
	private void handleNetworkMessage(Message message) {
		if (message == null || message.getType() == null) return;
		
		try {
			switch (message.getType()) {
			case CONNECT_RESULT: {

			    boolean success =
			            Boolean.parseBoolean(message.get("success"));

			    if (success) {

			        disconnectHandled = false;

			        topStatusLabel.setText(
			                "Connected! Registering player...");

			        GameClient client = networkClient;
			        String registeredAccount = accountId;

			        sendNetworkRequest(
			                () -> client.registerPlayer(registeredAccount),
			                "Registration failed");

			    } else {

			        String msg = message.get("message");

			        JOptionPane.showMessageDialog(
			                this,
			                msg != null ? msg : "연결에 실패했습니다.",
			                "Connection Failed",
			                JOptionPane.ERROR_MESSAGE);

			        closeNetworkSession(true);

			        rootCardLayout.show(rootContainer, "HOME");
			    }

			    break;
			}
				
				case REGISTER_RESULT: {
					boolean success = Boolean.parseBoolean(message.get("success"));
                    if (success) {
                        networkPlayerId = message.get("playerId");
                        networkGameId = message.get("gameId");
                        networkRegistered = true;
                        topStatusLabel.setText("Registered as " + networkPlayerId + ". Waiting for opponent...");
                        palettePanel.setStatus("Waiting for opponent to join...", BoardThemeHelper.TEXT_NAVY);
                    } else {
                        String msg = message.get("message");
                        JOptionPane.showMessageDialog(this, msg != null ? msg : "플레이어 등록 실패", "Registration Failed", JOptionPane.ERROR_MESSAGE);
                        closeNetworkSession(true);
                        rootCardLayout.show(rootContainer, "HOME");
                    }
                    break;
				}
				
				case GAME_STATE: {
					String gameId = message.get("gameId");
                    if (networkGameId != null && gameId != null && !networkGameId.equals(gameId)) return;

                    String stateStr = message.get("gameState");
                    if (stateStr != null) {
                        try {
                            networkGameState = GameState.valueOf(stateStr);
                        } catch (IllegalArgumentException ignored) {
                        }
                    }
                    
                    String turnId = message.get("currentTurnPlayerId");
                    if (turnId != null) {
                        networkTurnPlayerId = turnId;
                    }
                    attackPending = false;
                    
                    if (networkGameState == GameState.WAITING) {
                        topStatusLabel.setText("Waiting for opponent to connect...");
                        palettePanel.setStatus("Waiting for opponent...", BoardThemeHelper.TEXT_NAVY);
                    } else if (networkGameState == GameState.PLACING) {
                        if (!networkReady) {
                            topStatusLabel.setText("Phase: Ship Placement - Arrange your 10 ships!");
                            palettePanel.setStatus("Place your 10 ships and click READY.", BoardThemeHelper.TEXT_NAVY);
                        } else {
                            topStatusLabel.setText("Ready! Waiting for opponent to finish placing ships...");
                        }
                    } else if (networkGameState == GameState.PLAYING) {
                        updateTurnBorders();
                    }
                    break;
				}
				
				case PLACEMENT_RESULT: {
					boolean success = Boolean.parseBoolean(message.get("success"));
                    PendingPlacement req = pendingPlacement;
                    pendingPlacement = null;
                    placementPending = false;
                    
                    if (!success || req == null) {
                        String err = message.get("errorCode");
                        palettePanel.setStatus("Placement failed: " + (err != null ? err : "INVALID"), Color.RED);
                        return;
                    }
                    
                    if (!req.isMove) {
                        String newShipId = message.get("shipId");
                        if (newShipId != null) {
                            placedShips.put(newShipId, new PlacedShipInfo(newShipId, req.type, req.row, req.col, req.direction));
                            palettePanel.decrementShipCount(req.type);
                            palettePanel.setStatus("Placed " + req.type.name() + ". Click ship to rotate, drag to move.", new Color(44, 62, 80));
                        }
                    } else {
                        PlacedShipInfo existing = placedShips.get(req.shipId);
                        if (existing != null) {
                            existing.startRow = req.row;
                            existing.startCol = req.col;
                            existing.direction = req.direction;
                            palettePanel.setStatus("Updated " + existing.type.name(), new Color(44, 62, 80));
                        }
                    }
                    
                    rebuildCellMap();
                    refreshPlayerBoard();
                    break;
				}
				
                case RANDOM_PLACE_RESULT: {
                    if (!placementPending || pendingPlacement != null) break;
                    if (!java.util.Objects.equals(networkGameId, message.get("gameId"))) break;
                    placementPending = false;
                    if (!Boolean.parseBoolean(message.get("success"))) {
                        palettePanel.setStatus("Random placement failed: " + message.get("message"), Color.RED);
                        break;
                    }
                    int count = Integer.parseInt(message.get("count"));
                    if (count != 10) throw new IllegalArgumentException("Invalid fleet size");
                    Map<String, PlacedShipInfo> newFleet = new HashMap<>();
                    for (int i = 0; i < count; i++) {
                        String key = "ship" + i + ".";
                        String id = message.get(key + "id");
                        ShipType type = ShipType.valueOf(message.get(key + "type"));
                        int row = Integer.parseInt(message.get(key + "row"));
                        int col = Integer.parseInt(message.get(key + "col"));
                        Direction direction = Direction.valueOf(message.get(key + "direction"));
                        newFleet.put(id, new PlacedShipInfo(id, type, row, col, direction));
                    }
                    if (newFleet.size() != 10) throw new IllegalArgumentException("Invalid ship IDs");
                    placedShips.clear();
                    placedShips.putAll(newFleet);
                    palettePanel.resetPalette();
                    for (PlacedShipInfo ship : placedShips.values()) {
                        palettePanel.decrementShipCount(ship.type);
                    }
                    rebuildCellMap();
                    refreshPlayerBoard();
                    palettePanel.setStatus("Fleet auto-placed! Click READY or drag ships to adjust.", BoardThemeHelper.TEXT_NAVY);
                    break;
                }

				case READY_RESULT: {
					boolean success = Boolean.parseBoolean(message.get("success"));
                    if (success) {
                        networkReady = true;
                        topStatusLabel.setText("Ready! Waiting for opponent...");
                        palettePanel.setStatus("Fleet locked! Waiting for opponent...", new Color(39, 174, 96));
                    } else {
                        String msg = message.get("message");
                        palettePanel.setStatus("Ready failed: " + (msg != null ? msg : "Not ready"), Color.RED);
                    }
                    break;
				}
				
				case DICE_RESULT: {
					String p1Id = message.get("player1Id");
                    String p2Id = message.get("player2Id");
                    int p1Roll = parseIntSafe(message.get("player1Roll"), 1);
                    int p2Roll = parseIntSafe(message.get("player2Roll"), 1);
                    String firstId = message.get("firstPlayerId");
                    
                    DiceResult dice = new DiceResult(p1Id, p2Id, p1Roll, p2Roll, firstId);
                    boolean iGoFirst = networkPlayerId != null && networkPlayerId.equals(firstId);

                    topStatusLabel.setText("Rolling dice for first turn...");
                    topStatusLabel.setForeground(BoardThemeHelper.TEXT_NAVY);
                    
                    DiceRollOverlay.show(
                    		this,
                            playerNickname,
                            "PVP Opponent",
                            networkPlayerId,
                            dice,
                            () -> {
                                if (networkGameState == GameState.PLAYING) {
                                    if (iGoFirst) {
                                        topStatusLabel.setText("BATTLE STARTED! You won the dice roll - Attack ENEMY OCEAN!");
                                        topStatusLabel.setForeground(new Color(39, 174, 96));
                                    } else {
                                        topStatusLabel.setText("BATTLE STARTED! Opponent won the dice roll - Enemy's turn...");
                                        topStatusLabel.setForeground(new Color(211, 84, 0));
                                    }
                                    updateTurnBorders();
                                }
                            }
                    );
                    break;
				}
				
				case GAME_START: {
					String gameId = message.get("gameId");
                    if (gameId != null) networkGameId = gameId;
                    networkGameState = GameState.PLAYING;
                    networkTurnPlayerId = message.get("currentTurnPlayerId");
                    battleStartTimeMs = System.currentTimeMillis();
                    attackPending = false;

                    updateBattleHud();
                    updateTurnBorders();
                    switchSouthPanel("BATTLE");
                    openStickerBtn.setVisible(true);
                    break;
				}
				
				case BOARD_UPDATE: {
					int size = parseIntSafe(message.get("boardSize"), 10);
                    String ownStr = message.get("ownBoard");
                    if (ownStr != null) {
                        BoardView own = decodeBoard(ownStr, size);
                        syncBoardFromView(playerBoard, own, true);
                    }
                    String enemyStr = message.get("opponentBoard");
                    if (enemyStr != null) {
                        BoardView enemy = decodeBoard(enemyStr, size);
                        syncBoardFromView(enemyBoard, enemy, false);
                    }
                    break;
				}
				
				case ATTACK_RESULT: {
					attackPending = false;
                    String statusStr = message.get("status");
                    if (statusStr == null) return;

                    AttackStatus status;
                    try {
                        status = AttackStatus.valueOf(statusStr);
                    } catch (IllegalArgumentException ex) {
                        return;
                    }
                    
                    if (status == AttackStatus.INVALID) {
                        String err = message.get("errorCode");
                        topStatusLabel.setText("Invalid attack: " + (err != null ? err : "INVALID"));
                        return;
                    }
                    
                    String attackerId = message.get("attackerId");
                    boolean myAttack = networkPlayerId != null && networkPlayerId.equals(attackerId);
                    
                    if (myAttack) {
                        totalShots++;
                        if (status == AttackStatus.HIT || status == AttackStatus.SUNK) {
                            hitShots++;
                            if (status == AttackStatus.SUNK) {
                                enemyRemainingShips = Math.max(0, enemyRemainingShips - 1);
                                topStatusLabel.setText("SUNK enemy ship! Shoot again!");
                            } else {
                                topStatusLabel.setText("HIT! Shoot again!");
                            }
                            topStatusLabel.setForeground(new Color(39, 174, 96));
                        } else if (status == AttackStatus.MISS) {
                            topStatusLabel.setText("MISS! Enemy's turn...");
                            topStatusLabel.setForeground(new Color(211, 84, 0));
                        }
                    } else {
                        if (status == AttackStatus.SUNK) {
                            myRemainingShips = Math.max(0, myRemainingShips - 1);
                            topStatusLabel.setText("Enemy SUNK your ship! Enemy shoots again...");
                            topStatusLabel.setForeground(Color.RED);
                        } else if (status == AttackStatus.HIT) {
                            topStatusLabel.setText("Enemy HIT your ship! Enemy shoots again...");
                            topStatusLabel.setForeground(new Color(211, 84, 0));
                        } else if (status == AttackStatus.MISS) {
                            topStatusLabel.setText("Enemy MISSED! Your Turn - Attack ENEMY OCEAN!");
                            topStatusLabel.setForeground(new Color(39, 174, 96));
                        }
                    }
                    updateBattleHud();
                    break;
				}
				
				case TURN_UPDATE: {
					String turnId = message.get("currentTurnPlayerId");
                    if (turnId != null) {
                        networkTurnPlayerId = turnId;
                        updateTurnBorders();
                        boolean isMyTurn = networkPlayerId != null && networkPlayerId.equals(networkTurnPlayerId);
                        if (isMyTurn) {
                            topStatusLabel.setText("Your Turn - Attack ENEMY OCEAN!");
                            topStatusLabel.setForeground(new Color(39, 174, 96));
                        } else {
                            topStatusLabel.setText("Opponent's Turn...");
                            topStatusLabel.setForeground(new Color(211, 84, 0));
                        }
                    }
                    break;
				}
				
				case SURRENDER_RESULT: {
					if (Boolean.parseBoolean(message.get("success"))) {
                        topStatusLabel.setText("SURRENDERED! Match ended.");
                        topStatusLabel.setForeground(Color.RED);
                    }
                    break;
				}
				
				case GAME_OVER: {
					String gameId = message.get("gameId");
                    if (gameId != null && gameId.equals(displayedGameOverId)) return;
                    displayedGameOverId = gameId;

                    networkGameState = GameState.FINISHED;
                    attackPending = false;
                    updateTurnBorders();

                    String winnerId = message.get("winnerId");
                    boolean isVictory = networkPlayerId != null && networkPlayerId.equals(winnerId);
                    long durationSec = parseLongSafe(message.get("durationSeconds"), 0L);

                    topStatusLabel.setText(isVictory ? "VICTORY! You won the battle!" : "DEFEAT! Match ended.");
                    topStatusLabel.setForeground(isVictory ? new Color(39, 174, 96) : Color.RED);
                    
                    showGameOverDialog(
                            isVictory,
                            isVictory ? "Opponent fleet defeated!" : "Your fleet was defeated!",
                            durationSec
                    );
                    break;
				}
				
				case REMATCH_RESULT: {
					boolean success = Boolean.parseBoolean(message.get("success"));
                    if (!success) {
                        String msg = message.get("message");
                        JOptionPane.showMessageDialog(this, msg != null ? msg : "재도전 요청 실패", "Rematch Failed", JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                    
                    boolean started = Boolean.parseBoolean(message.get("started"));
                    if (!started) {
                        String reqPlayer = message.get("playerId");
                        if (networkPlayerId != null && !networkPlayerId.equals(reqPlayer)) {
                            topStatusLabel.setText("Opponent wants a rematch! Click Play Again to accept.");
                        } else {
                            topStatusLabel.setText("Rematch requested! Waiting for opponent...");
                        }
                    } else {
                        String newGameId = message.get("gameId");
                        if (newGameId != null) networkGameId = newGameId;
                        resetNetworkGameView();
                        networkGameState = GameState.PLACING;
                        topStatusLabel.setText("Rematch started! Arrange your 10 ships!");
                        topStatusLabel.setForeground(BoardThemeHelper.TEXT_NAVY);
                    }
                    break;
				}
				
				case EMOJI: {
					String gameId = message.get("gameId");
                    if (networkGameState != GameState.PLAYING) return;
                    if (networkGameId != null && gameId != null && !networkGameId.equals(gameId)) return;

                    String emojiStr = message.get("emoji");
                    String senderId = message.get("playerId");
                    if (emojiStr == null || senderId == null) return;
                    
                    try {
                        StickerHelper.StickerType type = StickerHelper.StickerType.valueOf(emojiStr);
                        boolean isLocalPlayer = networkPlayerId != null && networkPlayerId.equals(senderId);
                        System.out.println("Sticker received: " + senderId + " / " + emojiStr);
                        showStickerBubble(isLocalPlayer, type);
                    } catch (IllegalArgumentException ignored) {
                    }
                    break;
				}
				
				case DISCONNECT: {
					String msg = message.get("message");
                    handleNetworkDisconnected(msg != null ? msg : "상대 플레이어의 연결이 종료되었습니다.");
                    break;
				}
				
				case ERROR: {
					String msg = message.get("message");
                    topStatusLabel.setText("Server Error: " + (msg != null ? msg : "Unknown error"));
                    topStatusLabel.setForeground(Color.RED);
                    break;
				}
				
				default:
                    break;
			}
		} catch (Exception ex) {
			System.err.println("Error handling server message: " + ex.getMessage());
		}
	}
	
	private void handleNetworkDisconnected() {
        handleNetworkDisconnected("서버와의 연결이 종료되었습니다.");
    }
	
	private void handleNetworkDisconnected(String reasonMessage) {
        if (disconnectHandled || isBotMode) return;
        disconnectHandled = true;
        closeNetworkSession(true);
        JOptionPane.showMessageDialog(this, reasonMessage, "Disconnected", JOptionPane.WARNING_MESSAGE);
        rootCardLayout.show(rootContainer, "HOME");
    }
	
	private BoardView decodeBoard(String encoded, int size) {
		if (size != 10 || encoded == null || encoded.length() != size * size) {
            throw new IllegalArgumentException("Invalid board data");
        }
        int[][] cells = new int[size][size];
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                int state = encoded.charAt(r * size + c) - '0';
                if (state < 0 || state > 5) {
                    throw new IllegalArgumentException("Invalid cell state");
                }
                cells[r][c] = state;
            }
        }
        return new BoardView(cells);
	}
	
	private int parseIntSafe(String val, int fallback) {
        if (val == null) return fallback;
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
	
	private long parseLongSafe(String val, long fallback) {
        if (val == null) return fallback;
        try {
            return Long.parseLong(val.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

}
