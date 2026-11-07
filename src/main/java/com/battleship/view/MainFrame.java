package com.battleship.view;
import javax.swing.*;
import java.awt.*;

public class MainFrame extends JFrame {
	private JButton[][] playerBoard = new JButton[10][10];
    private JButton[][] enemyBoard = new JButton[10][10];
    
    public MainFrame() {
        setTitle("해적왕 - Battleship");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 550);
        setLayout(new GridLayout(1, 2, 20, 0));

        // Player grid
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        leftPanel.add(new JLabel("MY FLEET", SwingConstants.CENTER), BorderLayout.NORTH);
        JPanel leftGrid = new JPanel(new GridLayout(10, 10, 2, 2));
        createGrid(leftGrid, playerBoard, true);
        leftPanel.add(leftGrid, BorderLayout.CENTER);

        // Opponent grid
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        rightPanel.add(new JLabel("ENEMY OCEAN", SwingConstants.CENTER), BorderLayout.NORTH);
        JPanel rightGrid = new JPanel(new GridLayout(10, 10, 2, 2));
        createGrid(rightGrid, enemyBoard, false);
        rightPanel.add(rightGrid, BorderLayout.CENTER);

        add(leftPanel);
        add(rightPanel);

        setLocationRelativeTo(null);
        setVisible(true);
    }
    
    private void createGrid(JPanel panel, JButton[][] buttons, boolean isPlayer) {
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 10; c++) {
                buttons[r][c] = new JButton();
                buttons[r][c].setBackground(Color.WHITE);
                int row = r, col = c;
                buttons[r][c].addActionListener(e -> {
                    System.out.println((isPlayer ? "Player" : "Enemy") + " grid clicked: [" + row + ", " + col + "]");
                });
                panel.add(buttons[r][c]);
            }
        }
    }
    
	public static void main(String[] args) {
		// TODO Auto-generated method stub
		SwingUtilities.invokeLater(MainFrame::new);
	}

}
