package com.battleship.view;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.util.function.BiConsumer;

public class HomePanel extends JPanel {
	private BufferedImage backgroundImage;
	private final JRadioButton pveModeRadio;
	private final JRadioButton pvpModeRadio;
	private final JLabel signedInLabel;
	
	private final JTextField idField;
	private final JPasswordField passwordField;
	private final JButton signupBtn;
	private final JButton loginBtn;
	private final StyleButton startBtn;
	private final StyleButton historyBtn;
	
	private AuthHandler onSignupHandler;
	private AuthHandler onLoginHandler;
	private Runnable onStartGameHandler;
	private Runnable onShowHistoryHandler;
	
	public interface AuthHandler {
		void onAuth(String id, char[] password, JLabel statusLabel);
	}
	
	public HomePanel() {
		this(null, null, null, null);
	}
	
	public HomePanel(AuthHandler onSignup, AuthHandler onLogin, Runnable onStartGame, Runnable onShowHistory) {
		this.onSignupHandler = onSignup;
		this.onLoginHandler = onLogin;
		this.onStartGameHandler = onStartGame;
		this.onShowHistoryHandler = onShowHistory;
		
		loadBackground();
		
		setLayout(new GridBagLayout());
		setBackground(BoardThemeHelper.BG_OCEAN_LIGHT);
		
		//menu card over a background
		JPanel card = new JPanel() {
			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				
				//soft white background for the card
				g2.setColor(new Color(255, 255, 255, 232));
				g2.fillRoundRect(0, 0, getWidth(), getHeight(), 26, 26);
				
				//frame
				g2.setColor(new Color(147, 197, 253));
				g2.setStroke(new BasicStroke(2f));
				g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 26, 26);
				g2.dispose();
			}
		};
		card.setOpaque(false);
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
		card.setBorder(BorderFactory.createEmptyBorder(28, 42, 32, 42));
		
		
		//title
		JLabel titleLabel = new JLabel("эХ┤ьаБьЩХ - BATTLESHIP");
		titleLabel.setFont(new Font("SansSerif", Font.BOLD, 30));
		titleLabel.setForeground(BoardThemeHelper.TEXT_NAVY);
		titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
		
		JLabel subtitleLabel = new JLabel("тЪУ 10├Ч10 Naval Strategy Game тЪУ");
		subtitleLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
		subtitleLabel.setForeground(new Color(71, 118, 168));
		subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
		
		
		//auth part
		JPanel authPanel = new JPanel(new GridBagLayout());
		authPanel.setOpaque(false);
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.insets = new Insets(5, 6, 5, 6);
		gbc.fill = GridBagConstraints.HORIZONTAL;
		
		idField = createStyledTextField(15);
		passwordField = createStyledPasswordField(15);
		
		signupBtn = createSmallAuthButton("회원가입", new Color(241, 245, 249), BoardThemeHelper.TEXT_NAVY);
		loginBtn = createSmallAuthButton("로그인", BoardThemeHelper.ACCENT_BLUE, Color.WHITE);
		
		Dimension authBtnSize = new Dimension(92, 32);
		signupBtn.setPreferredSize(authBtnSize);
		loginBtn.setPreferredSize(authBtnSize);
		
		signedInLabel = new JLabel("로그인 필요", SwingConstants.CENTER);
		signedInLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
		signedInLabel.setForeground(new Color(100, 116, 139));
		
		gbc.gridx = 0;
		gbc.gridy = 0;
		authPanel.add(createFieldLabel("ID"), gbc);
		
		gbc.gridx = 1;
		gbc.gridy = 0;
		authPanel.add(idField, gbc);
		
		gbc.gridx = 2;
		gbc.gridy = 0;
		authPanel.add(signupBtn, gbc);
		
		gbc.gridx = 0;
		gbc.gridy = 1;
		authPanel.add(createFieldLabel("Password"), gbc);
		
		gbc.gridx = 1;
		gbc.gridy = 1;
		authPanel.add(passwordField, gbc);
		
		gbc.gridx = 2;
		gbc.gridy = 1;
		authPanel.add(loginBtn, gbc);
		
		gbc.gridx = 0;
		gbc.gridy = 2;
		gbc.gridwidth = 3;
		gbc.insets = new Insets(8, 6, 2, 6);
		authPanel.add(signedInLabel, gbc);
		
		signupBtn.addActionListener(e -> {
			if (onSignupHandler != null) {
				String id = idField.getText();
				char[] pw = passwordField.getPassword();
				passwordField.setText("");
				onSignupHandler.onAuth(id, pw, signedInLabel);
			}
		});
		
		loginBtn.addActionListener(e -> {
			if (onLoginHandler != null) {
				String id = idField.getText();
				char[] pw = passwordField.getPassword();
				passwordField.setText("");
				onLoginHandler.onAuth(id, pw, signedInLabel);
			}
		});
		
		
		//game mode choose part
		JPanel modePanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 22, 8));
		modePanel.setOpaque(true);
		modePanel.setBackground(new Color(240, 248, 255, 210));
		modePanel.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createLineBorder(new Color(186, 218, 240), 1, true),
				BorderFactory.createEmptyBorder(6, 16, 6, 16)));
		
		JLabel modeTitle = new JLabel("Game Mode:");
		modeTitle.setFont(new Font("SansSerif", Font.BOLD, 13));
		modeTitle.setForeground(BoardThemeHelper.TEXT_NAVY);
		
		pveModeRadio = new JRadioButton("Human vs. Computer", true);
		pvpModeRadio = new JRadioButton("Human vs. Human", false);
		styleRadio(pveModeRadio);
		styleRadio(pvpModeRadio);
		
		ButtonGroup modeGroup = new ButtonGroup();
		modeGroup.add(pveModeRadio);
		modeGroup.add(pvpModeRadio);
		
		modePanel.add(modeTitle);
		modePanel.add(pveModeRadio);
		modePanel.add(pvpModeRadio);
		
		
		//main action buttons
		JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 4));
		btnPanel.setOpaque(false);
		
		startBtn = StyleButton.success("Start Game");
		BoardThemeHelper.styleActionButton(startBtn, BoardThemeHelper.ACCENT_GREEN, Color.WHITE);
		startBtn.setPreferredSize(new Dimension(210, 46));
		startBtn.addActionListener(e -> {
			if (onStartGameHandler != null) onStartGameHandler.run();
		});
		
		historyBtn = StyleButton.success("Match History");
		BoardThemeHelper.styleActionButton(historyBtn, BoardThemeHelper.ACCENT_BLUE, Color.WHITE);
		historyBtn.setPreferredSize(new Dimension(200, 46));
		historyBtn.addActionListener(e -> {
			if (onShowHistoryHandler != null) onShowHistoryHandler.run();
		});
		
		btnPanel.add(startBtn);
		btnPanel.add(historyBtn);
		
		
		//card construction
		card.add(titleLabel);
		card.add(Box.createVerticalStrut(6));
		
		card.add(subtitleLabel);
		card.add(Box.createVerticalStrut(20));
		
		card.add(authPanel);
		card.add(Box.createVerticalStrut(14));
		
		card.add(modePanel);
		card.add(Box.createVerticalStrut(22));
		
		card.add(btnPanel);
		
		add(card);
	}
	
	public boolean isBotModeSelected() {
		return pveModeRadio.isSelected();
	}
	
	public String getEnteredId() { return idField.getText().trim(); }
	public String getEnteredPassword() { return new String(passwordField.getPassword()); }
	public void setStatusText(String text, Color color) {
		signedInLabel.setText(text);
		signedInLabel.setForeground(color);
	}
	public JButton getLoginButton() { return loginBtn; }
	public JButton getRegisterButton() { return signupBtn; }
	public JButton getStartButton() { return startBtn; }
	public JButton getHistoryButton() { return historyBtn; }
	
	private void loadBackground() {
		try {
			URL imgUrl = getClass().getResource("/com/battleship/view/images/home_bg.png");
			if (imgUrl != null) {
				backgroundImage = ImageIO.read(imgUrl);
			}
		} catch (IOException ignored) {
			backgroundImage = null;
		}
	}
	
	@Override
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		if (backgroundImage != null) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			
			g2.drawImage(backgroundImage, 0, 0, getWidth(), getHeight(), this);
			g2.dispose();
		}
	}
	
	private JLabel createFieldLabel(String text) {
		JLabel label = new JLabel(text);
		label.setFont(new Font("SansSerif", Font.BOLD, 13));
		label.setForeground(BoardThemeHelper.TEXT_NAVY);
		return label;
	}
	
	private JTextField createStyledTextField(int cols) {
		JTextField tf = new JTextField(cols);
		tf.setFont(new Font("SansSerif", Font.PLAIN, 13));
		tf.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createLineBorder(new Color(186, 218, 240), 1, true),
				BorderFactory.createEmptyBorder(5, 8, 5, 8)));
		return tf;
	}
	
	private JPasswordField createStyledPasswordField(int cols) {
		JPasswordField pf = new JPasswordField(cols);
		pf.setFont(new Font("SansSerif", Font.PLAIN, 13));
		pf.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createLineBorder(new Color(186, 218, 240), 1, true),
				BorderFactory.createEmptyBorder(5, 8, 5, 8)));
		return pf;
	}
	
	private JButton createSmallAuthButton(String text, Color bg, Color fg) {
		JButton btn = new JButton(text);
		btn.setFont(new Font("SansSerif", Font.BOLD, 12));
		btn.setBackground(bg);
		btn.setForeground(fg);
		btn.setFocusPainted(false);
		btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		btn.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createLineBorder(new Color(186, 218, 240), 1, true),
				BorderFactory.createEmptyBorder(6, 14, 6, 14)));
		return btn;
	}
	
	private void styleRadio(JRadioButton radio) {
		radio.setOpaque(false);
		radio.setFont(new Font("SansSerif", Font.BOLD, 13));
		radio.setForeground(BoardThemeHelper.TEXT_NAVY);
		radio.setFocusPainted(false);
		radio.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
	}
}
