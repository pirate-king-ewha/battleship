package com.battleship.view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;
import java.util.Random;

import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.Timer;

import battleShip_DTOs.DiceResult;

public class DiceRollOverlay extends JComponent {
	private final String myName;
    private final String enemyName;
    private final int myFinalValue;
    private final int enemyFinalValue;
    private final boolean isMyTurnFirst;
    private final Runnable onFinished;
    
    private int myDisplayValue = 1;
    private int enemyDisplayValue = 1;
    
    private double myAngle = 0.0;
    private double enemyAngle = 0.0;
    private double myBounceY = 0.0;
    private double enemyBounceY = 0.0;
    private double cardScale = 0.85;
    
    private boolean settled = false;
    private int tick = 0;
    private final Random random = new Random();
    private Timer animTimer;
    
    public static void show(JFrame parentFrame, String myName, String enemyName, String localPlayerId, DiceResult dice, Runnable onFinished) {
    	int myRoll;
    	int enemyRoll;
    	boolean iGoFirst;
    	
    	if (dice != null) {
    		boolean iAmPlayer1 = localPlayerId != null && localPlayerId.equals(dice.getPlayer1Id());
    		myRoll = iAmPlayer1 ? dice.getPlayer1Roll() : dice.getPlayer2Roll();
            enemyRoll = iAmPlayer1 ? dice.getPlayer2Roll() : dice.getPlayer1Roll();
            iGoFirst = localPlayerId != null && localPlayerId.equals(dice.getFirstPlayerId());
    	} else {
    		myRoll = 6;
    		enemyRoll = 1;
    		iGoFirst = true;
    	}
    	
    	DiceRollOverlay overlay = new DiceRollOverlay(myName, enemyName, myRoll, enemyRoll, iGoFirst, onFinished);
    	
    	Component oldGlass = parentFrame.getGlassPane();
        parentFrame.setGlassPane(overlay);
        overlay.setVisible(true);
        overlay.startAnimation(parentFrame, oldGlass);
    }
    
    private DiceRollOverlay(String myName, String enemyName,int myFinalValue, int enemyFinalValue, boolean isMyTurnFirst, Runnable onFinished) {
    	this.myName = myName;
        this.enemyName = enemyName;
        this.myFinalValue = Math.max(1, Math.min(6, myFinalValue));
        this.enemyFinalValue = Math.max(1, Math.min(6, enemyFinalValue));
        this.isMyTurnFirst = isMyTurnFirst;
        this.onFinished = onFinished;
        setOpaque(false);
    }
    
    private void startAnimation(JFrame parentFrame, Component oldGlass) {
    	//16 ms (~60 FPS). 65 ticks (~1.05 sec) is throw, then ~1.1 sec result display
    	final int rollTicks = 65;
        final int totalTicks = 135;
        
        animTimer = new Timer(16, e -> {
        	tick++;
        	
        	//Smooth card appearance in the first 12
        	if (tick <= 12) {
        		double t = tick / 12.0;
        		cardScale = 0.85 + 0.15 * (1.0 - Math.pow(1.0 - t, 3));
        	} else {
        		cardScale = 1.0;
        	}
        	
        	if (tick < rollTicks) {
        		double progress = (double) tick / rollTicks;
        		double damping = 1.0 - progress;
        		
        		//Fading bounces
        		myBounceY = -Math.abs(Math.sin(progress * Math.PI * 3.0)) * 42.0 * damping;
                enemyBounceY = -Math.abs(Math.sin(progress * Math.PI * 3.0 + 0.4)) * 42.0 * damping;
                
                //Fading rocking of cubes
                myAngle = Math.sin(progress * Math.PI * 6.0) * 0.45 * damping;
                enemyAngle = -Math.sin(progress * Math.PI * 6.0 + 0.3) * 0.45 * damping;
                
                //The closer to the stop, the less often the numbers on the edges change
                int changeInterval = progress < 0.5 ? 3 : (progress < 0.8 ? 6 : 10);
                if (tick % changeInterval == 0) {
                    myDisplayValue = random.nextInt(6) + 1;
                    enemyDisplayValue = random.nextInt(6) + 1;
                }
        	} else if (!settled) {
        		settled = true;
                myDisplayValue = myFinalValue;
                enemyDisplayValue = enemyFinalValue;
                myBounceY = 0.0;
                enemyBounceY = 0.0;
                myAngle = 0.0;
                enemyAngle = 0.0;
        	}
        	
        	repaint();
        	
        	if (tick >= totalTicks) {
        		animTimer.stop();
                setVisible(false);
                if (oldGlass != null) {
                    parentFrame.setGlassPane(oldGlass);
                }
                if (onFinished != null) {
                    onFinished.run();
                }
        	}
        });
        animTimer.start();
    }
    
    @Override
    protected void paintComponent(Graphics g) {
    	Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        
        int w = getWidth();
        int h = getHeight();
        
        //Darkening the game background
        g2.setColor(new Color(15, 23, 42, 115));
        g2.fillRect(0, 0, w, h);

        int cardW = 460;
        int cardH = 290;
        int cx = w / 2;
        int cy = h / 2;
        
        AffineTransform oldTx = g2.getTransform();
        g2.translate(cx, cy);
        g2.scale(cardScale, cardScale);
        g2.translate(-cardW / 2.0, -cardH / 2.0);
        
        
        //card shadow
        g2.setColor(new Color(15, 23, 42, 55));
        g2.fill(new RoundRectangle2D.Double(6, 10, cardW, cardH, 28, 28));
        
        
        //white card
        g2.setColor(new Color(255, 255, 255, 248));
        g2.fill(new RoundRectangle2D.Double(0, 0, cardW, cardH, 28, 28));
        
        g2.setColor(new Color(147, 197, 253));
        g2.setStroke(new BasicStroke(2.5f));
        g2.draw(new RoundRectangle2D.Double(1, 1, cardW - 2, cardH - 2, 28, 28));
        
        
        //title
        g2.setFont(new Font("SansSerif", Font.BOLD, 19));
        g2.setColor(BoardThemeHelper.TEXT_NAVY);
        drawCenteredString(g2, settled ? "DICE RESULT" : "ROLLING FOR FIRST TURN...", cardW / 2, 38);
        
        
        //VS
        g2.setFont(new Font("SansSerif", Font.BOLD, 16));
        g2.setColor(BoardThemeHelper.TEXT_MUTED);
        drawCenteredString(g2, "VS", cardW / 2, 145);
        
        
        //left dice
        int leftDieX = 125;
        int dieBaseY = 135;
        drawDie(g2, leftDieX, (int) (dieBaseY + myBounceY), 76, myDisplayValue, myAngle, settled && isMyTurnFirst, settled && !isMyTurnFirst);
        
        
        //right dice
        int rightDieX = cardW - 125;
        drawDie(g2, rightDieX, (int) (dieBaseY + enemyBounceY), 76, enemyDisplayValue, enemyAngle, settled && !isMyTurnFirst, settled && isMyTurnFirst);
        
        
        //Names under dices
        g2.setFont(new Font("SansSerif", Font.BOLD, 14));
        g2.setColor(BoardThemeHelper.TEXT_NAVY);
        drawCenteredString(g2, truncate(myName, 16), leftDieX, 205);
        drawCenteredString(g2, truncate(enemyName, 16), rightDieX, 205);
        
        
        //final status
        if (settled) {
            String bannerText = isMyTurnFirst ? "YOU WON THE ROLL - YOUR TURN!" : "ENEMY WON THE ROLL - ENEMY FIRST!";
            Color bannerColor = isMyTurnFirst ? new Color(22, 163, 74) : new Color(217, 119, 6);
            g2.setFont(new Font("SansSerif", Font.BOLD, 15));
            g2.setColor(bannerColor);
            drawCenteredString(g2, bannerText, cardW / 2, 255);
        } else {
        	g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
            g2.setColor(BoardThemeHelper.TEXT_MUTED);
            drawCenteredString(g2, "Deciding who fires the first shot...", cardW / 2, 255);
        }
        
        g2.setTransform(oldTx);
        g2.dispose();
    }
    
    
    private void drawDie(Graphics2D g2, int centerX, int centerY, int size, int value, double angle, boolean isWinner, boolean isLoser) {
    	//Shadow on the "table" under the bouncing cube
    	int shadowW = (int) (size * 0.85);
        g2.setColor(new Color(148, 163, 184, 70));
        g2.fillOval(centerX - shadowW / 2, 135 + size / 2 - 4, shadowW, 12);

        AffineTransform saved = g2.getTransform();
        g2.translate(centerX, centerY);
        g2.rotate(angle);
        
        int half = size / 2;
        
        
        //3d under the die
        g2.setColor(new Color(203, 213, 225));
        g2.fill(new RoundRectangle2D.Double(-half, -half + 5, size, size, 18, 18));
        
        
        //The front face of the cube
        g2.setColor(isWinner ? new Color(240, 253, 244) : Color.WHITE);
        g2.fill(new RoundRectangle2D.Double(-half, -half, size, size, 18, 18));
        
        
        //Cube border
        if (isWinner) {
            g2.setColor(BoardThemeHelper.ACCENT_GREEN);
            g2.setStroke(new BasicStroke(3.2f));
        } else if (isLoser) {
            g2.setColor(new Color(203, 213, 225));
            g2.setStroke(new BasicStroke(2.0f));
        } else {
            g2.setColor(new Color(30, 58, 95));
            g2.setStroke(new BasicStroke(2.2f));
        }
        g2.draw(new RoundRectangle2D.Double(-half, -half, size, size, 18, 18));
        
        
        //pips
        int pipR = 7;
        int offset = size / 4;
        Color pipColor = isWinner ? new Color(22, 163, 74) : new Color(30, 58, 95);
        if (value == 1 || value == 4) {
            pipColor = isWinner ? new Color(22, 163, 74) : BoardThemeHelper.ACCENT_RED;
        }
        g2.setColor(pipColor);
        
        
        boolean topLeft = value >= 2;
        boolean bottomRight = value >= 2;
        boolean topRight = value >= 4;
        boolean bottomLeft = value >= 4;
        boolean midLeft = value == 6;
        boolean midRight = value == 6;
        boolean center = (value % 2 == 1);
        
        
        if (topLeft) {
        	drawPip(g2, -offset, -offset, pipR);
        }
        if (topRight) {
        	drawPip(g2, offset, -offset, pipR);
        }
        if (midLeft) {
        	drawPip(g2, -offset, 0, pipR);
        }
        if (center) {
        	drawPip(g2, 0, 0, pipR);
        }
        if (midRight) {
        	drawPip(g2, offset, 0, pipR);
        }
        if (bottomLeft) {
        	drawPip(g2, -offset, offset, pipR);
        }
        if (bottomRight) {
        	drawPip(g2, offset, offset, pipR);
        }
        
        g2.setTransform(saved);
    }
    
    
    private void drawPip(Graphics2D g2, int x, int y, int r) {
        g2.fillOval(x - r, y - r, r * 2, r * 2);
    }
    
    
    private void drawCenteredString(Graphics2D g2, String text, int x, int y) {
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, x - fm.stringWidth(text) / 2, y);
    }
    
    
    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
