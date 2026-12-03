package com.battleship.view;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;

//바다 배경 이미지(home_bg.png)를 패널 크기에 맞게 그리고, 필요 시 반투명 흰색 오버레이를 씌우는 커스텀 패널
//Кастомная панель, отрисовывающая морской фон (home_bg.png) на всю площадь и, при необходимости, накладывающая полупрозрачный белый слой
public class OceanBackgroundPanel extends JPanel {
	private static BufferedImage cachedBackground;
	private final int whiteOverlayAlpha;
	
	public OceanBackgroundPanel(LayoutManager layout) {
		this(layout, 0);
	}
	
	public OceanBackgroundPanel(LayoutManager layout, int whiteOverlayAlpha) {
		super(layout);
		this.whiteOverlayAlpha = Math.max(0, Math.min(255, whiteOverlayAlpha));
		
		//이미지 로드 실패 시 표시할 기본 연한 하늘색 배경 지정 | Устанавливаем базовый светло-голубой цвет на случай, если картинка не загрузится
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
			
			// 투명도가 0보다 크면 가독성을 높이기 위해 반투명 흰색 막을 전체 화면에 덮음
            // Если прозрачность больше 0, накладываем поверх фона полупрозрачный белый слой для лучшей читаемости интерфейса
			if (whiteOverlayAlpha > 0) {
				g2.setColor(new Color(255, 255, 255,whiteOverlayAlpha));
				g2.fillRect(0, 0, getWidth(), getHeight());
			}
			g2.dispose();
		}
	}
}
