import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class MemoryGame {

    // Core game state variables
    private int rows = 4;
    private int cols = 4;
    private int score = 0;
    private int movesLeft = 20;
    private boolean gameOver = false;
    private boolean isCheckingPair = false;
    private boolean bonusUsedThisGame = false;

    // -1 means no tile is currently selected
    private int firstRow = -1;
    private int firstCol = -1;
    private int secondRow = -1;
    private int secondCol = -1;

    // 2D arrays representing the board and tile states
    private String[][] symbols;
    private boolean[][] revealed;
    private boolean[][] matched;
    private JButton[][] tileButtons;

    // Swing UI components
    private JFrame frame;
    private JPanel boardPanel;
    private JLabel scoreLabel;
    private JLabel movesLabel;
    private JLabel statusLabel;
    private JComboBox<String> difficultyBox;
    private JTextField bonusInputField;
    private JButton restartButton;

    public MemoryGame() {
        initGUI();
        applyDifficulty((String) difficultyBox.getSelectedItem());
    }

    private void initGUI() {
        frame = new JFrame("Grid Memory Match");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout(10, 10));
        frame.setSize(680, 620);
        frame.setLocationRelativeTo(null);

        // Top control & status panel
        JPanel topPanel = new JPanel(new BorderLayout(8, 8));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));

        JPanel statsPanel = new JPanel(new GridLayout(1, 3, 8, 0));
        scoreLabel = new JLabel("Score: 0", JLabel.CENTER);
        movesLabel = new JLabel("Moves Left: 20", JLabel.CENTER);
        statusLabel = new JLabel("Select a tile", JLabel.CENTER);

        Font infoFont = new Font("SansSerif", Font.BOLD, 13);
        scoreLabel.setFont(infoFont);
        movesLabel.setFont(infoFont);
        statusLabel.setFont(infoFont);

        statsPanel.add(scoreLabel);
        statsPanel.add(movesLabel);
        statsPanel.add(statusLabel);

        JPanel controlsPanel = new JPanel();
        controlsPanel.add(new JLabel("Difficulty:"));

        String[] difficulties = {"Easy (3x4)", "Medium (4x4)", "Hard (4x6)"};
        difficultyBox = new JComboBox<>(difficulties);
        difficultyBox.setSelectedIndex(1); // Default to Medium (4x4)
        difficultyBox.addActionListener(e -> {
            String selected = (String) difficultyBox.getSelectedItem();
            if (selected != null) {
                applyDifficulty(selected);
            }
        });
        controlsPanel.add(difficultyBox);

        controlsPanel.add(new JLabel("Bonus Moves:"));
        bonusInputField = new JTextField(4);
        controlsPanel.add(bonusInputField);

        JButton addBonusButton = new JButton("Apply");
        addBonusButton.addActionListener(e -> applyBonusMoves());
        controlsPanel.add(addBonusButton);

        restartButton = new JButton("Restart");
        restartButton.addActionListener(e -> {
            String selected = (String) difficultyBox.getSelectedItem();
            applyDifficulty(selected != null ? selected : "Medium (4x4)");
        });
        controlsPanel.add(restartButton);

        topPanel.add(statsPanel, BorderLayout.NORTH);
        topPanel.add(controlsPanel, BorderLayout.SOUTH);

        // Center grid panel for tile buttons
        boardPanel = new JPanel();
        boardPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        frame.add(topPanel, BorderLayout.NORTH);
        frame.add(boardPanel, BorderLayout.CENTER);
        frame.setVisible(true);
    }

    // Uses switch to configure grid dimensions and starting moves per difficulty
    private void applyDifficulty(String difficulty) {
        switch (difficulty) {
            case "Easy (3x4)":
                rows = 3;
                cols = 4;
                movesLeft = 18;
                break;
            case "Hard (4x6)":
                rows = 4;
                cols = 6;
                movesLeft = 34;
                break;
            case "Medium (4x4)":
            default:
                rows = 4;
                cols = 4;
                movesLeft = 22;
                break;
        }

        rebuildGridButtons();
        setupBoard();
    }

    // Builds or recreates the 2D array of JButtons using nested loops
    private void rebuildGridButtons() {
        boardPanel.removeAll();
        boardPanel.setLayout(new GridLayout(rows, cols, 8, 8));
        tileButtons = new JButton[rows][cols];

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                final int row = r;
                final int col = c;
                JButton btn = new JButton("?");
                btn.setFont(new Font("SansSerif", Font.BOLD, 18));
                btn.setFocusPainted(false);
                btn.addActionListener(e -> handleTileClick(row, col));
                tileButtons[r][c] = btn;
                boardPanel.add(btn);
            }
        }

        boardPanel.revalidate();
        boardPanel.repaint();
    }

    // Initializes paired symbols, shuffles them, and resets board states
    public void setupBoard() {
        score = 0;
        gameOver = false;
        isCheckingPair = false;
        bonusUsedThisGame = false;
        clearSelections();

        if (bonusInputField != null) {
            bonusInputField.setText("");
        }

        symbols = new String[rows][cols];
        revealed = new boolean[rows][cols];
        matched = new boolean[rows][cols];

        int totalTiles = rows * cols;
        int pairCount = totalTiles / 2;

        String[] symbolBank = {
                "A", "B", "C", "D", "E", "F",
                "G", "H", "J", "K", "L", "M"
        };

        List<String> pool = new ArrayList<>();
        for (int i = 0; i < pairCount; i++) {
            pool.add(symbolBank[i]);
            pool.add(symbolBank[i]);
        }

        Collections.shuffle(pool);

        int index = 0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                symbols[r][c] = pool.get(index);
                index++;
                revealed[r][c] = false;
                matched[r][c] = false;
            }
        }

        refreshBoardUI();
        updateLabels("Pick your first tile.");
    }

    // Validates blank, non-numeric, or out-of-range text from JTextField
    private void applyBonusMoves() {
        if (gameOver) {
            JOptionPane.showMessageDialog(frame, "Game is already over. Click Restart first.");
            return;
        }

        if (bonusUsedThisGame) {
            JOptionPane.showMessageDialog(frame, "Bonus moves can only be applied once per round.");
            return;
        }

        String rawText = bonusInputField.getText().trim();
        if (rawText.isEmpty()) {
            JOptionPane.showMessageDialog(
                    frame,
                    "Please enter a number (1 to 10) instead of leaving the field blank.",
                    "Blank Input",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        try {
            int bonus = Integer.parseInt(rawText);
            if (bonus <= 0 || bonus > 10) {
                JOptionPane.showMessageDialog(
                        frame,
                        "Enter a whole number between 1 and 10.",
                        "Invalid Range",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            movesLeft += bonus;
            bonusUsedThisGame = true;
            bonusInputField.setText("");
            updateLabels("Added +" + bonus + " bonus moves!");
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(
                    frame,
                    "Invalid input: '" + rawText + "' is not a valid whole number.",
                    "Non-Numeric Input",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // Handles tile clicks with input/state guards and if / else if / else logic
    private void handleTileClick(int r, int c) {
        if (gameOver || isCheckingPair) {
            return;
        }

        if (r < 0 || r >= rows || c < 0 || c >= cols) {
            JOptionPane.showMessageDialog(frame, "Invalid tile position selected.");
            return;
        }

        if (matched[r][c] || revealed[r][c]) {
            updateLabels("That tile is already open or matched.");
            return;
        }

        revealed[r][c] = true;
        refreshBoardUI();

        if (firstRow == -1 && firstCol == -1) {
            firstRow = r;
            firstCol = c;
            updateLabels("Pick a second tile to match " + symbols[r][c] + ".");
        } else if (secondRow == -1 && secondCol == -1) {
            secondRow = r;
            secondCol = c;
            movesLeft--;
            evaluateTurn();
        }
    }

    // Compares the two selected tiles and checks win/lose conditions
    private void evaluateTurn() {
        String firstSymbol = symbols[firstRow][firstCol];
        String secondSymbol = symbols[secondRow][secondCol];

        if (firstSymbol.equals(secondSymbol)) {
            matched[firstRow][firstCol] = true;
            matched[secondRow][secondCol] = true;
            score += 100;
            clearSelections();
            refreshBoardUI();

            if (allTilesMatched()) {
                gameOver = true;
                score += movesLeft * 10;
                updateLabels("You Win! Final Score: " + score);
                JOptionPane.showMessageDialog(
                        frame,
                        "Congratulations! You matched all pairs.\nFinal Score: " + score,
                        "Victory",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } else if (movesLeft <= 0) {
                gameOver = true;
                updateLabels("Out of moves! Game Over.");
                JOptionPane.showMessageDialog(
                        frame,
                        "You matched the last pair, but had 0 moves left.\nFinal Score: " + score,
                        "Game Over",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } else {
                updateLabels("Match found! +100 points.");
            }
        } else {
            score = Math.max(0, score - 15);
            isCheckingPair = true;
            updateLabels("Not a match. Flipping back...");

            // Non-blocking Swing Timer so the GUI never freezes
            Timer flipBackTimer = new Timer(700, e -> {
                revealed[firstRow][firstCol] = false;
                revealed[secondRow][secondCol] = false;
                clearSelections();
                isCheckingPair = false;
                refreshBoardUI();

                if (movesLeft <= 0) {
                    gameOver = true;
                    updateLabels("Game Over! Out of moves.");
                    JOptionPane.showMessageDialog(
                            frame,
                            "Out of moves! Final Score: " + score,
                            "Game Over",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                } else {
                    updateLabels("Try again! Pick your first tile.");
                }
            });
            flipBackTimer.setRepeats(false);
            flipBackTimer.start();
        }
    }

    private void clearSelections() {
        firstRow = -1;
        firstCol = -1;
        secondRow = -1;
        secondCol = -1;
    }

    // Loops through the 2D matched array to check if every tile is paired
    private boolean allTilesMatched() {
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (!matched[r][c]) {
                    return false;
                }
            }
        }
        return true;
    }

    // Updates button text and colors to reflect board state
    private void refreshBoardUI() {
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                JButton btn = tileButtons[r][c];
                if (matched[r][c]) {
                    btn.setText(symbols[r][c]);
                    btn.setEnabled(false);
                    btn.setBackground(new Color(180, 235, 195));
                } else if (revealed[r][c]) {
                    btn.setText(symbols[r][c]);
                    btn.setEnabled(true);
                    btn.setBackground(new Color(255, 243, 176));
                } else {
                    btn.setText("?");
                    btn.setEnabled(true);
                    btn.setBackground(new Color(230, 235, 245));
                }
            }
        }
    }

    private void updateLabels(String status) {
        scoreLabel.setText("Score: " + score);
        movesLabel.setText("Moves Left: " + movesLeft);
        statusLabel.setText(status);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(MemoryGame::new);
    }
}