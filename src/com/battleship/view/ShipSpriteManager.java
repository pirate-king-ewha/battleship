package com.battleship.view;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;

public class ShipSpriteManager {
	private static final Map<Integer, BufferedImage> baseSprites = new HashMap<>();
    private static final Map<String, ImageIcon> tileCache = new HashMap<>();
    private static boolean initialized = false;
    
    private static void init() {
    	if (initialized) return;
        initialized = true;
        for (int len = 1; len <= 4; len++) {
            try {
                URL url = ShipSpriteManager.class.getResource("/com/battleship/view/images/ship_" + len + ".png");
                if (url != null) {
                    BufferedImage raw = ImageIO.read(url);
                    baseSprites.put(len, makeWhiteTransparent(raw));
                }
            } catch (Exception e) {
                System.err.println("Could not load ship_" + len + ".png: " + e.getMessage());
            }
        }
    }
    
    
    //Deletes white background of a ship
    private static BufferedImage makeWhiteTransparent(BufferedImage src) {
    	int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage dst = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        
        for (int y = 0; y < h; y++) {
        	for (int x = 0; x < w; x++) {
        		int argb = src.getRGB(x, y);
                int a = (argb >> 24) & 0xFF;
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;
                
                //making fully transparent if it is white
                if (r > 242 && g > 242 && b > 242) {
                    dst.setRGB(x, y, 0x00FFFFFF);
                } else if (r > 220 && g > 220 && b > 220) {
                	//softening borders
                	int brightness = (r + g + b) / 3;
                    int newAlpha = Math.max(0, Math.min(a, (245 - brightness) * 10));
                    dst.setRGB(x, y, (newAlpha << 24) | (r << 16) | (g << 8) | b);
                } else {
                	dst.setRGB(x, y, argb);
                }
        	}
        }
        return dst;
    }
    
    
    // shipLength - ship's length 
    // deckIndex - deck index from the front of the ship
    // vertical - true if ship is placed vertically
    // cellW - width of cell
    // cellH - height of cell
    public static ImageIcon getDeckIcon(int shipLength, int deckIndex, boolean vertical, int cellW, int cellH) {
    	init();
    	BufferedImage sprite = baseSprites.get(shipLength);
    	if (sprite == null || cellW <= 0 || cellH <= 0) {
            return null;
        }
    	
    	String key = shipLength + "_" + deckIndex + "_" + vertical + "_" + cellW + "x" + cellH;
        if (tileCache.containsKey(key)) {
            return tileCache.get(key);
        }
        
        
        //If the ship is vertical, rotate the sprite 90 degrees clockwise
        BufferedImage oriented = vertical ? rotate90Clockwise(sprite) : sprite;

        int totalW = vertical ? cellW : cellW * shipLength;
        int totalH = vertical ? cellH * shipLength : cellH;
        
        
        //scale the entire ship to the total size of its cells
        BufferedImage scaledShip = new BufferedImage(totalW, totalH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = scaledShip.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.drawImage(oriented.getScaledInstance(totalW, totalH, Image.SCALE_SMOOTH), 0, 0, null);
        g2.dispose();
        
        
        //cut out the required square tile for the current deck
        int cropX = vertical ? 0 : deckIndex * cellW;
        int cropY = vertical ? deckIndex * cellH : 0;
        
        
        //1 pixel border protection
        int safeW = Math.min(cellW, totalW - cropX);
        int safeH = Math.min(cellH, totalH - cropY);
        
        
        BufferedImage tile = scaledShip.getSubimage(cropX, cropY, safeW, safeH);
        ImageIcon icon = new ImageIcon(tile);
        tileCache.put(key, icon);
        return icon;
    }
    
    private static BufferedImage rotate90Clockwise(BufferedImage src) {
    	int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage rotated = new BufferedImage(h, w, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = rotated.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        AffineTransform at = new AffineTransform();
        at.translate(h, 0);
        at.rotate(Math.PI / 2);
        g2.drawImage(src, at, null);
        g2.dispose();
        return rotated;
    }
    
    
    //Returns the deck icon with the status visual effect:
    //state == 1: whole ship
    //state == 3: hit
    //state == 4: sunk
    public static ImageIcon getCombatDeckIcon(int shipLength, int deckIndex, boolean vertical, int cellW, int cellH, int state) {
    	ImageIcon baseIcon = getDeckIcon(shipLength, deckIndex, vertical, cellW, cellH);
        if (baseIcon == null || state == 1) {
            return baseIcon;
        }
        
        String key = "combat_" + shipLength + "_" + deckIndex + "_" + vertical + "_" + cellW + "x" + cellH + "_st" + state;
        if (tileCache.containsKey(key)) {
            return tileCache.get(key);
        }
        
        Image img = baseIcon.getImage();
        int w = img.getWidth(null);
        int h = img.getHeight(null);
        
        BufferedImage result = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = result.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.drawImage(img, 0, 0, null);
        
        if (state == 4) {
        	//For ship sunk, tint only the opaque pixels of the hull itself in dark red
        	for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int argb = result.getRGB(x, y);
                    int alpha = (argb >> 24) & 0xFF;
                    if (alpha > 20) {
                        int r = Math.min(255, ((argb >> 16) & 0xFF) / 2 + 120);
                        int g = ((argb >> 8) & 0xFF) / 3;
                        int b = (argb & 0xFF) / 3;
                        result.setRGB(x, y, (alpha << 24) | (r << 16) | (g << 8) | b);
                    }
                }
            }
        }
        
        if (state == 3 || state == 4) {
        	//a hit marker circle in the center of the deck instead of a "X" or "#"
        	int cx = w / 2;
            int cy = h / 2;
            int radius = Math.max(5, Math.min(w, h) / 5);
            
            g2.setColor(new java.awt.Color(220, 38, 38, 220));
            g2.fillOval(cx - radius, cy - radius, radius * 2, radius * 2);

            g2.setColor(new java.awt.Color(255, 255, 255, 230));
            g2.setStroke(new java.awt.BasicStroke(1.8f));
            g2.drawOval(cx - radius, cy - radius, radius * 2, radius * 2);
        }
        
        g2.dispose();
        ImageIcon finalIcon = new ImageIcon(result);
        tileCache.put(key, finalIcon);
        return finalIcon;
    }
}
