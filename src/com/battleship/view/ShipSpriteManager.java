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

//Класс для загрузки, поворота, нарезки спрайтов кораблей и наложения эффектов попадания/потопления
//함선 스프라이트 이미지를 로드, 회전, 분할 및 피격/침몰 효과를 적용하여 관리하는 클래스
public class ShipSpriteManager {
	//Хранилище исходных очищенных от фона изображений кораблей по длине (1–4)
	//길이별(1~4칸) 원본 투명 배경 함선 이미지 저장소
	private static final Map<Integer, BufferedImage> baseSprites = new HashMap<>();
	
	//크기 및 상태별로 잘라낸 칸(타일) 아이콘 캐시 
	//Кэш нарезанных и отмасштабированных иконок палуб по размеру и состоянию
    private static final Map<String, ImageIcon> tileCache = new HashMap<>();
    
    //이미지 초기화 완료 여부 플래그
    //Флаг, предотвращающий повторную загрузку файлов с диска
    private static boolean initialized = false;
    
    
    //1~4칸 함선 이미지를 리소스에서 한 번만 불러와 배경을 투명하게 처리하는 초기화 메서드
    //Метод инициализации: один раз загружает PNG кораблей (1–4) из ресурсов и удаляет белый фон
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
    
    
    // 함선 이미지의 흰색 배경을 투명(Alpha=0)하게 변환하고 테두리를 부드럽게 안티앨리어싱 처리
    // Удаляет белый фон вокруг корабля (делает прозрачным) и сглаживает края контура
    private static BufferedImage makeWhiteTransparent(BufferedImage src) {
    	int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage dst = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB); //поддержкa прозрачности (ARGB)
        
        for (int y = 0; y < h; y++) {
        	for (int x = 0; x < w; x++) {
        		int argb = src.getRGB(x, y);
                int a = (argb >> 24) & 0xFF;
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;
                
                //거의 순수 흰색인 픽셀은 완전히 투명하게 설정 | чисто белые пиксели делаем полностью прозрачными
                if (r > 242 && g > 242 && b > 242) {
                    dst.setRGB(x, y, 0x00FFFFFF);
                } else if (r > 220 && g > 220 && b > 220) {
                	//경계면의 밝은 픽셀은 밝기에 따라 반투명 처리하여 계단 현상 방지|Смягчаем границы контура полупрозрачностью, чтобы не было «лесенки»
                	int brightness = (r + g + b) / 3;
                    int newAlpha = Math.max(0, Math.min(a, (245 - brightness) * 10));
                    dst.setRGB(x, y, (newAlpha << 24) | (r << 16) | (g << 8) | b);
                } else {
                	//함선 본체 픽셀은 원본 색상 그대로 유지|Пиксели самого корабля оставляем без изменений
                	dst.setRGB(x, y, argb);
                }
        	}
        }
        return dst;
    }
    
    
    //특정 함선의 한 칸(deckIndex)에 해당하는 아이콘 반환 (shipLength: 길이, deckIndex: 앞부분부터 인덱스, vertical: 세로 여부, cellW/H: 셀 크기)
    //Возвращает иконку-тайл для конкретной палубы (shipLength: длина, deckIndex: индекс палубы, vertical: вертикально ли, cellW/H: размер клетки)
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
        
        
        // 세로 배치인 경우 스프라이트를 시계 방향으로 90도 회전|Если корабль стоит вертикально, поворачиваем спрайт на 90° по часовой стрелке
        BufferedImage oriented = vertical ? rotate90Clockwise(sprite) : sprite;
        
        int totalW = vertical ? cellW : cellW * shipLength;
        int totalH = vertical ? cellH * shipLength : cellH;
        
        
        // 고품질 보간법(Bicubic)으로 함선 전체 이미지를 셀 크기에 맞게 스케일링|Масштабируем весь корабль под размер его клеток с высоким качеством сглаживания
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
        
        
        //이미지 경계를 1픽셀이라도 벗어나지 않도록 안전 크기 보정|1 pixel border protection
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
        
        //가로와 세로 크기를 뒤바꾼 새 버퍼 생성|Создаём новый буфер, поменяв ширину и высоту местами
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
    
    
    //전투 상태(1: 정상, 3: 피격 HIT, 4: 침몰 SUNK)에 따른 시각 효과가 적용된 아이콘 반환
    //Возвращает иконку палубы с визуальным эффектом боевого состояния (1: целый, 3: попадание HIT, 4: потоплен SUNK)
    public static ImageIcon getCombatDeckIcon(int shipLength, int deckIndex, boolean vertical, int cellW, int cellH, int state) {
    	ImageIcon baseIcon = getDeckIcon(shipLength, deckIndex, vertical, cellW, cellH);
        if (baseIcon == null || state == 1) { //정상 상태(state == 1)면 그대로 반환|если корабль целый (state == 1), возвращаем как есть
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
        	//침몰(SUNK) 상태일 때 투명 배경을 제외한 함선 선체 픽셀만 어두운 붉은색으로 틴트 처리
            //Если корабль потоплен (SUNK), окрашиваем только непрозрачные пиксели самого корпуса в тёмно-красный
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
        	//텍스트('X', '#') 대신 칸 중앙에 흰색 테두리가 있는 붉은 원형 피격 마커 그리기
            //Вместо текста ('X', '#') рисуем в центре палубы аккуратный красный круг-маркер с белой обводкой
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
