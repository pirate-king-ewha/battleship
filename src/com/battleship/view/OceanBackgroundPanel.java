package com.battleship.view;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;

public class OceanBackgroundPanel extends JPanel {
	private static BufferedImage cachedBackground;
	private final int whiteOverlayAlpha;
	
	public OceanBackgroundPanel(LayoutManager layout) {
		this(layout, 0);
	}
	
	public OceanBackgroundPanel(LayoutManager layout, int whiteOverlayAlpha) {
		super(layout);
		this.whiteOverlayAlpha = Math.max(0, Math.min(255, whiteOverlayAlpha));
		setBackground(BoardThemeHelper.BG_OCEAN_LIGHT);
		loadBackgroundNeeded();
	}
	
	private static void loadBackgroundNeeded() {
		if (cachedBackground != null) return;
		try {
			URL imgUrl = OceanBackgroundPanel.class.getResource("/com/battleship/view/images/home_bg.png");
			if (imgUrl != null) {
				cachedBackground = ImageIO.read(imgUrl);
			}
		} catch (IOException ignored) {
			cachedBackground = null;
		}
	}
	
	@Override
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		if (cachedBackground != null) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g2.drawImage(cachedBackground, 0,  0, getWidth(), getHeight(), this);
			
			if (whiteOverlayAlpha > 0) {
				g2.setColor(new Color(255, 255, 255,whiteOverlayAlpha));
				g2.fillRect(0, 0, getWidth(), getHeight());
			}
			g2.dispose();
		}
	}
}
