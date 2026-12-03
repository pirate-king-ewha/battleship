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

//전투 시작 전 선공을 결정하기 위해 프레임 위에 두 개의 3D 주사위 굴림 애니메이션을 띄우는 반투명 오버레이 컴포넌트
//Полупрозрачный оверлей поверх окна игры, анимирующий бросок двух 3D-кубиков для определения первого хода перед началом боя
public class DiceRollOverlay extends JComponent {
	private final String myName;
    private final String enemyName;
    private final int myFinalValue;
    private final int enemyFinalValue;
    private final boolean isMyTurnFirst;
    private final Runnable onFinished;
    
    private int myDisplayValue = 1;
    private int enemyDisplayValue = 1;
    
    //주사위 회전 각도, 수직 바운스 높이, 카드 등장 스케일 애니메이션 변수
    //Переменные анимации: угол наклона кубиков, высота подскока по Y и масштаб появления карточки
    private double myAngle = 0.0;
    private double enemyAngle = 0.0;
    private double myBounceY = 0.0;
    private double enemyBounceY = 0.0;
    private double cardScale = 0.85;
    
    private boolean settled = false;
    private int tick = 0;
    private final Random random = new Random();
    private Timer animTimer;
    
    //백엔드 DiceResult를 분석해 플레이어별 눈금과 선공을 매핑하고, JFrame의 GlassPane에 오버레이를 띄우는 정적 진입점
    //Статический метод запуска: сопоставляет броски из DiceResult с игроками, ставит оверлей на GlassPane окна и запускает анимацию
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
    		//DiceResult가 null인 예외 상황을 위한 기본값 설정 |Значения по умолчанию на случай, если DiceResult равен null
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
    
    //오버레이 필드를 초기화하고 주사위 값이 1~6 범위를 벗어나지 않도록 보정하는 생성자
    //Приватный конструктор, инициализирующий поля и ограничивающий значения кубиков диапазоном 1–6
    private DiceRollOverlay(String myName, String enemyName,int myFinalValue, int enemyFinalValue, boolean isMyTurnFirst, Runnable onFinished) {
    	this.myName = myName;
        this.enemyName = enemyName;
        this.myFinalValue = Math.max(1, Math.min(6, myFinalValue));
        this.enemyFinalValue = Math.max(1, Math.min(6, enemyFinalValue));
        this.isMyTurnFirst = isMyTurnFirst;
        this.onFinished = onFinished;
        setOpaque(false);
    }
    
    //16ms(~60 FPS) 간격의 Swing Timer로 카드 확대, 주사위 바운스/회전, 최종 결과 고정 및 종료 후 복구를 제어
    //Запускает таймер (16 мс, ~60 FPS), управляющий появлением карточки, физикой подскока/вращения кубиков и закрытием оверлея
    private void startAnimation(JFrame parentFrame, Component oldGlass) {
    	//65틱(~1.05초) 동안 주사위가 구르고, 이후 135틱(~2.16초)까지 최종 결과를 보여준 뒤 종료
        // 65 тиков (~1.05 сек) длится бросок, затем до 135-го тика (~1.1 сек) показывается результат
    	final int rollTicks = 65;
        final int totalTicks = 135;
        
        animTimer = new Timer(16, e -> {
        	tick++;
        	
        	// 처음 12프레임 동안 Ease-Out 곡선으로 카드가 0.85배에서 1.0배로 부드럽게 확대 등장
            // В первые 12 кадров карточка плавно увеличивается с 0.85 до 1.0 по кривой замедления (ease-out)
        	if (tick <= 12) {
        		double t = tick / 12.0;
        		cardScale = 0.85 + 0.15 * (1.0 - Math.pow(1.0 - t, 3));
        	} else {
        		cardScale = 1.0;
        	}
        	
        	if (tick < rollTicks) {
        		double progress = (double) tick / rollTicks;
        		double damping = 1.0 - progress;
        		
        		// 사인파와 감쇠 계수를 이용해 점점 낮아지는 3번의 탄성 바운스 높이 계산
                // Вычисляем затухающую высоту 3 подскоков кубиков с помощью синусоиды и демпфирования
        		myBounceY = -Math.abs(Math.sin(progress * Math.PI * 3.0)) * 42.0 * damping;
                enemyBounceY = -Math.abs(Math.sin(progress * Math.PI * 3.0 + 0.4)) * 42.0 * damping;
                
                //Fading rocking of cubes
                myAngle = Math.sin(progress * Math.PI * 6.0) * 0.45 * damping;
                enemyAngle = -Math.sin(progress * Math.PI * 6.0 + 0.3) * 0.45 * damping;
                
                //멈춤에 가까워질수록 주사위 눈금이 바뀌는 주기를 늘려 자연스럽게 감속
                //По мере замедления увеличиваем интервал смены цифр на гранях (3 -> 6 -> 10 тиков)
                int changeInterval = progress < 0.5 ? 3 : (progress < 0.8 ? 6 : 10);
                if (tick % changeInterval == 0) {
                    myDisplayValue = random.nextInt(6) + 1;
                    enemyDisplayValue = random.nextInt(6) + 1;
                }
        	} else if (!settled) {
        		// 굴림이 끝나는 순간 백엔드에서 받은 실제 최종 값으로 고정하고 각도와 높이를 0으로 정렬
                //В момент остановки фиксируем реальные числа из DiceResult и выравниваем угол и высоту в 0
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
        
        
        // 카드 아래쪽 입체 그림자 그리기 | Рисуем мягкую тень под карточкой
        g2.setColor(new Color(15, 23, 42, 55));
        g2.fill(new RoundRectangle2D.Double(6, 10, cardW, cardH, 28, 28));
        
        
        //  둥근 모서리의 흰색 카드 배경 및 하늘색 테두리 그리기  Рисуем белую карточку со скруглёнными углами и голубой рамкой
        g2.setColor(new Color(255, 255, 255, 248));
        g2.fill(new RoundRectangle2D.Double(0, 0, cardW, cardH, 28, 28));
        
        g2.setColor(new Color(147, 197, 253));
        g2.setStroke(new BasicStroke(2.5f));
        g2.draw(new RoundRectangle2D.Double(1, 1, cardW - 2, cardH - 2, 28, 28));
        
        
        // 상단 상태 제목 ("ROLLING..." -> 정지 후 "DICE RESULT") |Верхний заголовок карточки («ROLLING...» -> после остановки «DICE RESULT»)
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
        
        
        // 각 주사위 아래에 플레이어 닉네임 표시 (16자 초과 시 말줄임표 처리)
        // Выводим имена игроков под кубиками (обрезаем до 16 символов с многоточием)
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
    
    
    // 개별 3D 입체 주사위(바닥 그림자, 하단 두께 베벨, 앞면, 승패 테두리, 1~6 눈금 점)를 그리는 메서드
    // Метод отрисовки одного 3D-кубика (тень на столе, нижняя фаска, лицевая грань, рамка победителя и точки 1–6)
    private void drawDie(Graphics2D g2, int centerX, int centerY, int size, int value, double angle, boolean isWinner, boolean isLoser) {
    	//Shadow on the "table" under the bouncing cube
    	int shadowW = (int) (size * 0.85);
        g2.setColor(new Color(148, 163, 184, 70));
        g2.fillOval(centerX - shadowW / 2, 135 + size / 2 - 4, shadowW, 12);

        // 주사위 중심 좌표로 이동 후 현재 기울기(angle)만큼 회전 적용
        // Переносим начало координат в центр кубика и поворачиваем его на угол angle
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
        
        
        // 승패 상태에 따른 테두리 색상 및 굵기 설정 (승자: 굵은 초록색, 패자: 연회색, 진행 중: 네이비)
        // Настраиваем цвет и толщину рамки кубика (победитель — зелёный, проигравший — светло-серый, в полёте — тёмно-синий)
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
        
        
        // 주사위 눈금(점) 색상 결정 (1과 4는 전통적인 빨간색 강조, 승자는 초록색)
        // Выбираем цвет точек (pips): для 1 и 4 — красный акцент, для победителя — зелёный
        int pipR = 7;
        int offset = size / 4;
        Color pipColor = isWinner ? new Color(22, 163, 74) : new Color(30, 58, 95);
        if (value == 1 || value == 4) {
            pipColor = isWinner ? new Color(22, 163, 74) : BoardThemeHelper.ACCENT_RED;
        }
        g2.setColor(pipColor);
        
        
        // 주사위 숫자(1~6)에 따라 7개 위치 중 어떤 점을 표시할지 불리언 조건으로 계산
        //Вычисляем по значению грани (1–6), какие из 7 позиций точек должны быть закрашены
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
    
    
    //중심 좌표 (x, y)에 반지름 r인 주사위 눈금 원 하나를 그리는 헬퍼 | Вспомогательный метод для рисования одной точки радиусом r с центром в (x, y)
    private void drawPip(Graphics2D g2, int x, int y, int r) {
        g2.fillOval(x - r, y - r, r * 2, r * 2);
    }
    
    
    // X 좌표를 기준으로 문자열의 가로 폭 절반만큼 왼쪽으로 이동해 수평 중앙 정렬로 출력
    // Рисует строку с горизонтальным выравниванием по центру относительно координаты x
    private void drawCenteredString(Graphics2D g2, String text, int x, int y) {
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, x - fm.stringWidth(text) / 2, y);
    }
    
    
    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
