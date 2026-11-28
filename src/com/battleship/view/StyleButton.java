package com.battleship.view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.SwingUtilities;

//Functions: 
//1. Rounded corners and smooth fill without gray frames and stripes Windows Look&Feel
//2. Smooth mouse response
//3. Ready-made factory methods


//Custom rounded button with smooth hover, press, and disabled states.
public class StyleButton extends JButton {
	private Color baseBg;
    private Color hoverBg;
    private Color pressedBg;
    private Color baseFg;
    private Color borderColor;
    private int radius = 10;
    
    private boolean isHovered = false;
    private boolean isPressed = false;
    
    public StyleButton(String text, Color bgColor, Color fgColor) {
        this(text, bgColor, fgColor, null, 10);
    }
    
    public StyleButton(String text, Color bgColor, Color fgColor, Color borderColor, int radius) {
    	super(text);
        this.radius = radius;
        this.borderColor = borderColor;
        
        setColors(bgColor, fgColor);
        
        setFont(new Font("SansSerif", Font.BOLD, 13));
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        
        addMouseListener(new MouseAdapter() {
        	@Override
            public void mouseEntered(MouseEvent e) {
                if (isEnabled()) {
                    isHovered = true;
                    repaint();
                }
            }
        	
        	@Override
            public void mouseExited(MouseEvent e) {
                isHovered = false;
                isPressed = false;
                repaint();
            }
        	
        	@Override
            public void mousePressed(MouseEvent e) {
                if (isEnabled() && SwingUtilities.isLeftMouseButton(e)) {
                    isPressed = true;
                    repaint();
                }
            }
        	
        	@Override
            public void mouseReleased(MouseEvent e) {
                isPressed = false;
                repaint();
            }
        });
    }
    
    
    //updates button colors
    public void setColors(Color bgColor, Color fgColor) {
        this.baseBg = bgColor;
        this.baseFg = fgColor;
        this.hoverBg = shiftBrightness(bgColor, -18);
        this.pressedBg = shiftBrightness(bgColor, -34);
        setForeground(fgColor);
        repaint();
    }
    
    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
        repaint();
    }
    
    @Override
    protected void paintComponent(Graphics g) {
    	Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        
        Color fill;
        if (!isEnabled()) {
            fill = new Color(226, 232, 240); //Muted slate when disabled
            setForeground(new Color(148, 163, 184));
        } else {
            setForeground(baseFg);
            if (isPressed) {
                fill = pressedBg;
            } else if (isHovered) {
                fill = hoverBg;
            } else {
                fill = baseBg;
            }
        }
        
        //fill background
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, w - 1, h - 1, radius, radius);
        
        //subtle border
        if (borderColor != null && isEnabled()) {
            g2.setColor(borderColor);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, radius, radius);
        } else if (!isEnabled()) {
            g2.setColor(new Color(203, 213, 225));
            g2.setStroke(new BasicStroke(1.0f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, radius, radius);
        }
        
        g2.dispose();
        super.paintComponent(g);
    }
    
    private static Color shiftBrightness(Color c, int delta) {
        int r = Math.max(0, Math.min(255, c.getRed() + delta));
        int g = Math.max(0, Math.min(255, c.getGreen() + delta));
        int b = Math.max(0, Math.min(255, c.getBlue() + delta));
        return new Color(r, g, b);
    }
    
    
    //Factory Presets
    public static StyleButton primary(String text) {
        return new StyleButton(text, new Color(37, 99, 235), Color.WHITE);
    }
    
    public static StyleButton success(String text) {
        return new StyleButton(text, new Color(22, 163, 74), Color.WHITE);
    }
    
    public static StyleButton danger(String text) {
        return new StyleButton(text, new Color(220, 38, 38), Color.WHITE);
    }
    
    public static StyleButton softDanger(String text) {
        return new StyleButton(text, new Color(254, 226, 226), new Color(185, 28, 28), new Color(252, 165, 165), 10);
    }
    
    public static StyleButton secondary(String text) {
        return new StyleButton(text, new Color(241, 245, 249), new Color(15, 23, 42), new Color(203, 213, 225), 10);
    }
}
