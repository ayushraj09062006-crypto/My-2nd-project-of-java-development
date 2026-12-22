import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.Random;

public class TicTacToe extends JFrame {

    // --- Color Palette (Midnight Indigo + Soft Neon Accents) ---
    private static final Color BG_TOP       = new Color(11, 16, 32);
    private static final Color BG_BOTTOM    = new Color(26, 22, 54);
    private static final Color SURFACE      = new Color(24, 32, 56, 235);
    private static final Color CELL_BG      = new Color(28, 37, 64);
    private static final Color CELL_HOVER   = new Color(38, 50, 84);
    private static final Color CELL_WIN     = new Color(18, 66, 62);
    private static final Color BORDER_SOFT  = new Color(71, 88, 130, 95);
    private static final Color BORDER_GLOW  = new Color(120, 145, 205, 130);

    private static final Color TEXT_PRIMARY = new Color(241, 245, 249);
    private static final Color TEXT_MUTED   = new Color(148, 163, 184);

    private static final Color ACCENT_X     = new Color(56, 189, 248);  // Sky Cyan
    private static final Color ACCENT_X_DIM = new Color(56, 189, 248, 70);
    private static final Color ACCENT_O     = new Color(251, 113, 133); // Coral Rose
    private static final Color ACCENT_O_DIM = new Color(251, 113, 133, 70);
    private static final Color ACCENT_WIN   = new Color(52, 211, 153);  // Emerald
    private static final Color ACCENT_DRAW  = new Color(251, 191, 36);  // Warm Amber

    private static final Color BTN_PRIMARY      = new Color(79, 124, 255);
    private static final Color BTN_PRIMARY_ALT  = new Color(118, 92, 255);
    private static final Color BTN_SECONDARY    = new Color(38, 48, 78);
    private static final Color BTN_SECONDARY_HV = new Color(50, 63, 100);

    private static final String FONT_FAMILY = resolveFont();

    private static final int[][] WIN_LINES = {
        {0, 1, 2}, {3, 4, 5}, {6, 7, 8},
        {0, 3, 6}, {1, 4, 7}, {2, 5, 8},
        {0, 4, 8}, {2, 4, 6}
    };

    // --- Game State ---
    private final char[] board = new char[9];
    private char currentPlayer = 'X';
    private boolean gameOver = false;
    private boolean computerMode = false;
    private boolean smartDifficulty = true;
    private boolean computerThinking = false;
    private int[] winningLine = null;
    private int xWins = 0, oWins = 0, draws = 0;

    private final Random random = new Random();
    private Timer aiTimer;

    // --- UI Components ---
    private BoardPanel boardPanel;
    private StatusBadge statusBadge;
    private ScoreCard xCard, drawCard, oCard;
    private SegmentedToggle modeToggle;
    private SegmentedToggle difficultyToggle;
    private JLabel difficultyLabel;
    private JPanel difficultyRow;

    public TicTacToe() {
        setTitle("Tic Tac Toe");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        GradientPanel root = new GradientPanel();
        root.setLayout(new BorderLayout(0, 8));
        root.setBorder(new EmptyBorder(10, 28, 12, 28));

        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(buildCenter(), BorderLayout.CENTER);
        root.add(buildFooter(), BorderLayout.SOUTH);

        setContentPane(root);
        bindShortcuts();
        refreshStateVisuals();
        pack();
        centerAboveTaskbar();
        setVisible(true);
    }

    /**
     * Centers the window within the usable screen bounds (excluding the taskbar).
     */
    private void centerAboveTaskbar() {
        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int x = usable.x + (usable.width - getWidth()) / 2;
        int y = usable.y + Math.max(0, (usable.height - getHeight()) / 2);
        setLocation(x, y);
    }

    private static String resolveFont() {
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        String[] available = ge.getAvailableFontFamilyNames();
        String[] preferred = {"Segoe UI", "Inter", "SF Pro Display", "Helvetica Neue", "SansSerif"};
        for (String want : preferred) {
            for (String name : available) {
                if (name.equalsIgnoreCase(want)) return name;
            }
        }
        return Font.SANS_SERIF;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("TIC TAC TOE") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                FontMetrics fm = g2.getFontMetrics(getFont());
                int textW = fm.stringWidth(getText());
                int x = (getWidth() - textW) / 2;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();

                GradientPaint gp = new GradientPaint(
                    x, y - fm.getAscent(), ACCENT_X,
                    x + textW, y, ACCENT_O
                );
                g2.setFont(getFont());
                g2.setPaint(gp);
                g2.drawString(getText(), x, y);
                g2.dispose();
            }
        };
        title.setFont(new Font(FONT_FAMILY, Font.BOLD, 32));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setPreferredSize(new Dimension(540, 34));
        title.setMaximumSize(new Dimension(540, 34));

        JLabel subtitle = new JLabel("CLASSIC STRATEGY  \u2022  MODERN EDITION");
        subtitle.setFont(new Font(FONT_FAMILY, Font.BOLD, 10));
        subtitle.setForeground(TEXT_MUTED);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        header.add(title);
        header.add(Box.createVerticalStrut(1));
        header.add(subtitle);
        return header;
    }

    private JPanel buildCenter() {
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        // 1. Options Card (single widescreen row to keep window compact vertically)
        RoundedCard optionsCard = new RoundedCard(SURFACE, BORDER_SOFT, 16);
        optionsCard.setLayout(new FlowLayout(FlowLayout.CENTER, 16, 8));
        optionsCard.setMaximumSize(new Dimension(540, 50));
        optionsCard.setPreferredSize(new Dimension(540, 50));

        modeToggle = new SegmentedToggle(new String[]{"Two Players", "vs Computer"}, 0, idx -> {
            computerMode = (idx == 1);
            difficultyToggle.setEnabled(computerMode);
            difficultyLabel.setForeground(computerMode ? TEXT_MUTED : new Color(148, 163, 184, 110));
            oCard.setTitle(computerMode ? "CPU (O)" : "PLAYER O");
            resetBoard();
        });
        modeToggle.setPreferredSize(new Dimension(236, 32));
        modeToggle.setMinimumSize(new Dimension(220, 32));

        difficultyToggle = new SegmentedToggle(new String[]{"Easy", "Smart"}, 1, idx -> {
            smartDifficulty = (idx == 1);
            if (computerMode) resetBoard();
        });
        difficultyToggle.setEnabled(false);
        difficultyToggle.setPreferredSize(new Dimension(156, 32));
        difficultyToggle.setMinimumSize(new Dimension(140, 32));

        difficultyRow = labeledRow("LEVEL", difficultyToggle);
        difficultyLabel = (JLabel) difficultyRow.getComponent(0);
        difficultyLabel.setForeground(new Color(148, 163, 184, 110));

        optionsCard.add(labeledRow("MODE", modeToggle));
        optionsCard.add(difficultyRow);

        // 2. Scoreboard (3 sleek cards)
        JPanel scoreRow = new JPanel(new GridLayout(1, 3, 14, 0));
        scoreRow.setOpaque(false);
        scoreRow.setMaximumSize(new Dimension(540, 58));
        scoreRow.setPreferredSize(new Dimension(540, 58));

        xCard = new ScoreCard("PLAYER X", ACCENT_X);
        drawCard = new ScoreCard("DRAWS", ACCENT_DRAW);
        oCard = new ScoreCard("PLAYER O", ACCENT_O);

        scoreRow.add(xCard);
        scoreRow.add(drawCard);
        scoreRow.add(oCard);

        // 3. Status Badge
        statusBadge = new StatusBadge();
        statusBadge.setAlignmentX(Component.CENTER_ALIGNMENT);
        statusBadge.setMaximumSize(new Dimension(280, 32));
        statusBadge.setPreferredSize(new Dimension(280, 32));

        // 4. Game Board (centered inside a matching elevated tray)
        boardPanel = new BoardPanel();
        RoundedCard boardTray = new RoundedCard(new Color(18, 25, 44, 185), BORDER_SOFT, 22);
        boardTray.setLayout(new BorderLayout());
        boardTray.setBorder(new EmptyBorder(10, 10, 10, 10));
        boardTray.setPreferredSize(new Dimension(540, 360));
        boardTray.setMaximumSize(new Dimension(540, 360));
        boardTray.add(boardPanel, BorderLayout.CENTER);

        center.add(optionsCard);
        center.add(Box.createVerticalStrut(8));
        center.add(scoreRow);
        center.add(Box.createVerticalStrut(8));
        center.add(statusBadge);
        center.add(Box.createVerticalStrut(8));
        center.add(boardTray);

        return center;
    }

    private JPanel labeledRow(String label, JComponent control) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);

        JLabel text = new JLabel(label);
        text.setFont(new Font(FONT_FAMILY, Font.BOLD, 10));
        text.setForeground(TEXT_MUTED);

        row.add(text, BorderLayout.WEST);
        row.add(control, BorderLayout.CENTER);
        return row;
    }

    private JPanel buildFooter() {
        JPanel controls = new JPanel(new GridLayout(1, 2, 14, 0));
        controls.setOpaque(false);
        controls.setPreferredSize(new Dimension(540, 42));
        controls.setMaximumSize(new Dimension(540, 42));

        ModernButton newGameBtn = new ModernButton("New Game", true);
        ModernButton resetScoreBtn = new ModernButton("Reset Score", false);

        newGameBtn.addActionListener(e -> resetBoard());
        resetScoreBtn.addActionListener(e -> {
            xWins = 0;
            oWins = 0;
            draws = 0;
            updateScores();
            resetBoard();
        });

        controls.add(newGameBtn);
        controls.add(resetScoreBtn);
        return controls;
    }

    private void bindShortcuts() {
        InputMap im = getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getRootPane().getActionMap();
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_R, 0), "newGame");
        am.put("newGame", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                resetBoard();
            }
        });
    }

    // --- Gameplay Logic ---
    private void handleCellClick(int index) {
        if (gameOver || computerThinking || board[index] != '\0') return;

        makeMove(index, currentPlayer);
        if (gameOver) return;

        if (computerMode) {
            currentPlayer = 'O';
            computerThinking = true;
            refreshStateVisuals();

            aiTimer = new Timer(340, e -> {
                ((Timer) e.getSource()).stop();
                computerThinking = false;
                if (gameOver) return;

                int move = smartDifficulty ? smartMove() : easyMove();
                if (move != -1) {
                    makeMove(move, 'O');
                }
                if (!gameOver) {
                    currentPlayer = 'X';
                }
                refreshStateVisuals();
            });
            aiTimer.setRepeats(false);
            aiTimer.start();
        } else {
            currentPlayer = (currentPlayer == 'X') ? 'O' : 'X';
            refreshStateVisuals();
        }
    }

    private void makeMove(int index, char player) {
        board[index] = player;
        boardPanel.triggerMarkAnimation(index);

        int[] line = findWinningLine(player);
        if (line != null) {
            gameOver = true;
            winningLine = line;
            if (player == 'X') xWins++;
            else oWins++;
            updateScores();
            boardPanel.triggerWinAnimation();
            refreshStateVisuals();
            return;
        }

        if (isDraw()) {
            gameOver = true;
            draws++;
            updateScores();
            refreshStateVisuals();
        }
    }

    private int[] findWinningLine(char player) {
        for (int[] line : WIN_LINES) {
            if (board[line[0]] == player &&
                board[line[1]] == player &&
                board[line[2]] == player) {
                return line;
            }
        }
        return null;
    }

    private boolean isDraw() {
        for (char c : board) {
            if (c == '\0') return false;
        }
        return true;
    }

    private int easyMove() {
        int[] empty = new int[9];
        int count = 0;
        for (int i = 0; i < 9; i++) {
            if (board[i] == '\0') empty[count++] = i;
        }
        return (count == 0) ? -1 : empty[random.nextInt(count)];
    }

    private int smartMove() {
        // 1. Win if possible
        for (int i = 0; i < 9; i++) {
            if (board[i] == '\0') {
                board[i] = 'O';
                boolean win = findWinningLine('O') != null;
                board[i] = '\0';
                if (win) return i;
            }
        }
        // 2. Block X
        for (int i = 0; i < 9; i++) {
            if (board[i] == '\0') {
                board[i] = 'X';
                boolean win = findWinningLine('X') != null;
                board[i] = '\0';
                if (win) return i;
            }
        }
        // 3. Center
        if (board[4] == '\0') return 4;

        // 4. Random open corner
        int[] corners = {0, 2, 6, 8};
        int[] openCorners = new int[4];
        int count = 0;
        for (int c : corners) {
            if (board[c] == '\0') openCorners[count++] = c;
        }
        if (count > 0) return openCorners[random.nextInt(count)];

        // 5. Fallback
        return easyMove();
    }

    private void updateScores() {
        xCard.setValue(xWins);
        drawCard.setValue(draws);
        oCard.setValue(oWins);
    }

    private void refreshStateVisuals() {
        if (gameOver) {
            if (winningLine != null) {
                char winner = board[winningLine[0]];
                String label = (computerMode && winner == 'O')
                    ? "Computer Wins!"
                    : "Player " + winner + " Wins!";
                statusBadge.setState(label, ACCENT_WIN);
            } else {
                statusBadge.setState("It's a Draw!", ACCENT_DRAW);
            }
            xCard.setActive(false);
            oCard.setActive(false);
            drawCard.setActive(winningLine == null);
        } else if (computerThinking) {
            statusBadge.setState("Computer thinking...", ACCENT_O);
            xCard.setActive(false);
            oCard.setActive(true);
            drawCard.setActive(false);
        } else {
            String turnText = (computerMode && currentPlayer == 'X')
                ? "Your Turn (X)"
                : "Player " + currentPlayer + "'s Turn";
            statusBadge.setState(turnText, currentPlayer == 'X' ? ACCENT_X : ACCENT_O);
            xCard.setActive(currentPlayer == 'X');
            oCard.setActive(currentPlayer == 'O');
            drawCard.setActive(false);
        }
        boardPanel.repaint();
    }

    private void resetBoard() {
        if (aiTimer != null && aiTimer.isRunning()) aiTimer.stop();
        computerThinking = false;
        for (int i = 0; i < 9; i++) board[i] = '\0';
        winningLine = null;
        gameOver = false;
        currentPlayer = 'X';
        boardPanel.resetAnimations();
        refreshStateVisuals();
    }

    // =========================================================================
    // Custom Aesthetic Swing Components
    // =========================================================================

    private static class GradientPanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            int w = getWidth(), h = getHeight();

            g2.setPaint(new GradientPaint(0, 0, BG_TOP, w, h, BG_BOTTOM));
            g2.fillRect(0, 0, w, h);

            // Soft ambient glow orbs in opposite corners
            paintOrb(g2, -40, -30, 260, new Color(56, 189, 248, 30));
            paintOrb(g2, w - 180, h - 180, 280, new Color(251, 113, 133, 28));
            g2.dispose();
        }

        private void paintOrb(Graphics2D g2, int x, int y, int size, Color color) {
            Point2D center = new Point2D.Float(x + size / 2f, y + size / 2f);
            float[] dist = {0f, 1f};
            Color[] colors = {color, new Color(color.getRed(), color.getGreen(), color.getBlue(), 0)};
            g2.setPaint(new RadialGradientPaint(center, size / 2f, dist, colors));
            g2.fillOval(x, y, size, size);
        }
    }

    private static class RoundedCard extends JPanel {
        private final Color fill;
        private final Color stroke;
        private final int radius;

        RoundedCard(Color fill, Color stroke, int radius) {
            this.fill = fill;
            this.stroke = stroke;
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, w - 1, h - 1, radius, radius);
            g2.setColor(stroke);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class ScoreCard extends JPanel {
        private String title;
        private int value = 0;
        private boolean active = false;
        private final Color accent;

        ScoreCard(String title, Color accent) {
            this.title = title;
            this.accent = accent;
            setOpaque(false);
        }

        void setTitle(String title) {
            this.title = title;
            repaint();
        }

        void setValue(int value) {
            this.value = value;
            repaint();
        }

        void setActive(boolean active) {
            this.active = active;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth(), h = getHeight();
            int arc = 16;

            g2.setColor(active ? new Color(34, 46, 78) : SURFACE);
            g2.fillRoundRect(1, 1, w - 3, h - 3, arc, arc);

            // Border highlight when active
            g2.setColor(active ? new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 190) : BORDER_SOFT);
            g2.setStroke(new BasicStroke(active ? 1.8f : 1f));
            g2.drawRoundRect(1, 1, w - 3, h - 3, arc, arc);

            // Top thin accent bar
            g2.setColor(active ? accent : new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 110));
            g2.fillRoundRect(w / 2 - 18, 6, 36, 3, 3, 3);

            // Label
            g2.setFont(new Font(FONT_FAMILY, Font.BOLD, 10));
            g2.setColor(active ? TEXT_PRIMARY : TEXT_MUTED);
            FontMetrics lfm = g2.getFontMetrics();
            g2.drawString(title, (w - lfm.stringWidth(title)) / 2, 23);

            // Number
            String num = String.valueOf(value);
            g2.setFont(new Font(FONT_FAMILY, Font.BOLD, 24));
            g2.setColor(TEXT_PRIMARY);
            FontMetrics nfm = g2.getFontMetrics();
            g2.drawString(num, (w - nfm.stringWidth(num)) / 2, 49);

            g2.dispose();
        }
    }

    private static class StatusBadge extends JPanel {
        private String text = "";
        private Color dotColor = ACCENT_X;

        StatusBadge() {
            setOpaque(false);
        }

        void setState(String text, Color dotColor) {
            this.text = text;
            this.dotColor = dotColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth(), h = getHeight();
            g2.setColor(new Color(dotColor.getRed(), dotColor.getGreen(), dotColor.getBlue(), 28));
            g2.fillRoundRect(0, 0, w - 1, h - 1, h, h);

            g2.setColor(new Color(dotColor.getRed(), dotColor.getGreen(), dotColor.getBlue(), 110));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, h, h);

            g2.setFont(new Font(FONT_FAMILY, Font.BOLD, 14));
            FontMetrics fm = g2.getFontMetrics();
            int dotSize = 8;
            int gap = 9;
            int totalW = dotSize + gap + fm.stringWidth(text);
            int startX = (w - totalW) / 2;

            // Glowing dot
            g2.setColor(new Color(dotColor.getRed(), dotColor.getGreen(), dotColor.getBlue(), 90));
            g2.fillOval(startX - 3, (h - dotSize) / 2 - 3, dotSize + 6, dotSize + 6);
            g2.setColor(dotColor);
            g2.fillOval(startX, (h - dotSize) / 2, dotSize, dotSize);

            g2.setColor(TEXT_PRIMARY);
            g2.drawString(text, startX + dotSize + gap, (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    private interface IndexListener {
        void onSelect(int index);
    }

    private static class SegmentedToggle extends JPanel {
        private final String[] labels;
        private int selected;
        private int hover = -1;

        SegmentedToggle(String[] labels, int initial, IndexListener listener) {
            this.labels = labels;
            this.selected = initial;
            setOpaque(false);
            setPreferredSize(new Dimension(280, 34));
            setMinimumSize(new Dimension(220, 34));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (!isEnabled()) return;
                    int idx = segmentAt(e.getX());
                    if (idx != -1 && idx != selected) {
                        selected = idx;
                        repaint();
                        listener.onSelect(idx);
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = -1;
                    repaint();
                }
            });

            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    if (!isEnabled()) {
                        if (hover != -1) {
                            hover = -1;
                            repaint();
                        }
                        return;
                    }
                    int idx = segmentAt(e.getX());
                    if (idx != hover) {
                        hover = idx;
                        repaint();
                    }
                }
            });
        }

        @Override
        public void setEnabled(boolean enabled) {
            super.setEnabled(enabled);
            setCursor(enabled ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            if (!enabled) hover = -1;
            repaint();
        }

        private int segmentAt(int x) {
            int segW = getWidth() / labels.length;
            if (segW <= 0) return -1;
            int idx = x / segW;
            return Math.max(0, Math.min(labels.length - 1, idx));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth(), h = getHeight();
            int pad = 3;

            g2.setColor(BG_TOP);
            g2.fillRoundRect(0, 0, w, h, h, h);
            g2.setColor(BORDER_SOFT);
            g2.drawRoundRect(0, 0, w - 1, h - 1, h, h);

            int innerW = w - pad * 2;
            int segW = innerW / labels.length;

            // Active pill
            int px = pad + selected * segW;
            int pw = (selected == labels.length - 1) ? innerW - selected * segW : segW;
            if (isEnabled()) {
                GradientPaint gp = new GradientPaint(px, 0, BTN_PRIMARY, px + pw, h, BTN_PRIMARY_ALT);
                g2.setPaint(gp);
            } else {
                g2.setColor(new Color(45, 56, 86, 130));
            }
            g2.fillRoundRect(px, pad, pw, h - pad * 2, h - pad * 2, h - pad * 2);

            g2.setFont(new Font(FONT_FAMILY, Font.BOLD, 12));
            FontMetrics fm = g2.getFontMetrics();

            for (int i = 0; i < labels.length; i++) {
                int sx = pad + i * segW;
                int sw = (i == labels.length - 1) ? innerW - i * segW : segW;
                if (!isEnabled()) {
                    g2.setColor(new Color(148, 163, 184, 110));
                } else if (i == selected) {
                    g2.setColor(Color.WHITE);
                } else if (i == hover) {
                    g2.setColor(TEXT_PRIMARY);
                } else {
                    g2.setColor(TEXT_MUTED);
                }
                int tx = sx + (sw - fm.stringWidth(labels[i])) / 2;
                int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(labels[i], tx, ty);
            }
            g2.dispose();
        }
    }

    private static class ModernButton extends JButton {
        private final boolean primary;
        private boolean hovered = false;
        private boolean pressed = false;

        ModernButton(String text, boolean primary) {
            super(text);
            this.primary = primary;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(new Font(FONT_FAMILY, Font.BOLD, 14));
            setForeground(Color.WHITE);

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; pressed = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { pressed = true; repaint(); }
                @Override public void mouseReleased(MouseEvent e) { pressed = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth(), h = getHeight();
            int yOffset = pressed ? 1 : 0;
            int arc = 14;

            if (primary) {
                Color c1 = hovered ? new Color(96, 140, 255) : BTN_PRIMARY;
                Color c2 = hovered ? new Color(138, 112, 255) : BTN_PRIMARY_ALT;
                g2.setPaint(new GradientPaint(0, 0, c1, w, h, c2));
                g2.fillRoundRect(0, yOffset, w - 1, h - 2, arc, arc);
            } else {
                g2.setColor(hovered ? BTN_SECONDARY_HV : BTN_SECONDARY);
                g2.fillRoundRect(0, yOffset, w - 1, h - 2, arc, arc);
                g2.setColor(BORDER_GLOW);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, yOffset, w - 1, h - 2, arc, arc);
            }

            g2.setFont(getFont());
            g2.setColor(primary ? Color.WHITE : TEXT_PRIMARY);
            FontMetrics fm = g2.getFontMetrics();
            int tx = (w - fm.stringWidth(getText())) / 2;
            int ty = (h - fm.getHeight()) / 2 + fm.getAscent() + yOffset;
            g2.drawString(getText(), tx, ty);
            g2.dispose();
        }
    }

    private class BoardPanel extends JPanel {
        private static final int GAP = 12;
        private int hoverIndex = -1;
        private final float[] markScale = new float[9];
        private float winLineProgress = 0f;
        private final Timer animTimer;

        BoardPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(520, 340));
            setMaximumSize(new Dimension(520, 340));
            setMinimumSize(new Dimension(300, 300));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            animTimer = new Timer(16, e -> {
                boolean active = false;
                for (int i = 0; i < 9; i++) {
                    if (board[i] != '\0' && markScale[i] < 1f) {
                        markScale[i] = Math.min(1f, markScale[i] + 0.14f);
                        active = true;
                    }
                }
                if (winningLine != null && winLineProgress < 1f) {
                    winLineProgress = Math.min(1f, winLineProgress + 0.08f);
                    active = true;
                }
                repaint();
                if (!active) ((Timer) e.getSource()).stop();
            });

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    int idx = cellAt(e.getX(), e.getY());
                    if (idx != -1) handleCellClick(idx);
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hoverIndex = -1;
                    repaint();
                }
            });

            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    int idx = cellAt(e.getX(), e.getY());
                    if (idx != hoverIndex) {
                        hoverIndex = idx;
                        repaint();
                    }
                }
            });
        }

        void triggerMarkAnimation(int index) {
            markScale[index] = 0.05f;
            if (!animTimer.isRunning()) animTimer.start();
        }

        void triggerWinAnimation() {
            winLineProgress = 0f;
            if (!animTimer.isRunning()) animTimer.start();
        }

        void resetAnimations() {
            animTimer.stop();
            for (int i = 0; i < 9; i++) markScale[i] = 0f;
            winLineProgress = 0f;
            repaint();
        }

        private int cellSize() {
            int side = Math.min(getWidth(), getHeight());
            return (side - GAP * 2) / 3;
        }

        private Point boardOrigin(int cellSize) {
            int total = cellSize * 3 + GAP * 2;
            return new Point((getWidth() - total) / 2, (getHeight() - total) / 2);
        }

        private Rectangle cellBounds(int index, int cellSize, Point origin) {
            int row = index / 3;
            int col = index % 3;
            int x = origin.x + col * (cellSize + GAP);
            int y = origin.y + row * (cellSize + GAP);
            return new Rectangle(x, y, cellSize, cellSize);
        }

        private int cellAt(int mx, int my) {
            int cs = cellSize();
            Point origin = boardOrigin(cs);
            for (int i = 0; i < 9; i++) {
                if (cellBounds(i, cs, origin).contains(mx, my)) return i;
            }
            return -1;
        }

        private boolean isWinningCell(int index) {
            if (winningLine == null) return false;
            for (int idx : winningLine) {
                if (idx == index) return true;
            }
            return false;
        }

        private float easeOutBack(float t) {
            float c1 = 1.70158f;
            float c3 = c1 + 1f;
            return 1f + c3 * (float) Math.pow(t - 1f, 3) + c1 * (float) Math.pow(t - 1f, 2);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            int cs = cellSize();
            Point origin = boardOrigin(cs);
            int arc = 22;

            for (int i = 0; i < 9; i++) {
                Rectangle r = cellBounds(i, cs, origin);
                boolean isWin = isWinningCell(i);
                boolean isHovered = (i == hoverIndex && board[i] == '\0' && !gameOver && !computerThinking);

                // Card fill
                if (isWin) {
                    g2.setColor(CELL_WIN);
                } else if (isHovered) {
                    g2.setColor(CELL_HOVER);
                } else {
                    g2.setColor(CELL_BG);
                }
                g2.fillRoundRect(r.x, r.y, r.width, r.height, arc, arc);

                // Border
                if (isWin) {
                    g2.setColor(ACCENT_WIN);
                    g2.setStroke(new BasicStroke(2.2f));
                } else if (isHovered) {
                    Color c = (currentPlayer == 'X') ? ACCENT_X : ACCENT_O;
                    g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 150));
                    g2.setStroke(new BasicStroke(1.6f));
                } else {
                    g2.setColor(BORDER_SOFT);
                    g2.setStroke(new BasicStroke(1f));
                }
                g2.drawRoundRect(r.x, r.y, r.width, r.height, arc, arc);

                // Subtle ghost preview mark on hover
                if (isHovered) {
                    drawMark(g2, r, currentPlayer, 0.85f, true);
                }

                // Placed mark with pop-in scale animation
                if (board[i] != '\0') {
                    float scale = easeOutBack(markScale[i] == 0f ? 1f : markScale[i]);
                    drawMark(g2, r, board[i], scale, false);
                }
            }

            // Animated glowing winning strike-through line
            if (winningLine != null && winLineProgress > 0f) {
                Rectangle startRect = cellBounds(winningLine[0], cs, origin);
                Rectangle endRect = cellBounds(winningLine[2], cs, origin);

                float x1 = (float) startRect.getCenterX();
                float y1 = (float) startRect.getCenterY();
                float x2 = x1 + (float) (endRect.getCenterX() - x1) * winLineProgress;
                float y2 = y1 + (float) (endRect.getCenterY() - y1) * winLineProgress;

                // Soft outer glow
                g2.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(new Color(52, 211, 153, 95));
                g2.draw(new Line2D.Float(x1, y1, x2, y2));

                // Crisp mint-white inner core
                g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(new Color(236, 253, 245, 235));
                g2.draw(new Line2D.Float(x1, y1, x2, y2));
            }

            g2.dispose();
        }

        private void drawMark(Graphics2D g2, Rectangle r, char mark, float scale, boolean ghost) {
            float cx = (float) r.getCenterX();
            float cy = (float) r.getCenterY();
            float half = r.width * 0.25f * scale;
            float strokeW = Math.max(4f, r.width * 0.095f);

            if (mark == 'X') {
                if (!ghost) {
                    g2.setColor(ACCENT_X_DIM);
                    g2.setStroke(new BasicStroke(strokeW + 8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(new Line2D.Float(cx - half, cy - half, cx + half, cy + half));
                    g2.draw(new Line2D.Float(cx + half, cy - half, cx - half, cy + half));
                }
                g2.setColor(ghost ? new Color(56, 189, 248, 55) : ACCENT_X);
                g2.setStroke(new BasicStroke(strokeW, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new Line2D.Float(cx - half, cy - half, cx + half, cy + half));
                g2.draw(new Line2D.Float(cx + half, cy - half, cx - half, cy + half));
            } else {
                float d = half * 2f;
                if (!ghost) {
                    g2.setColor(ACCENT_O_DIM);
                    g2.setStroke(new BasicStroke(strokeW + 8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(new Ellipse2D.Float(cx - half, cy - half, d, d));
                }
                g2.setColor(ghost ? new Color(251, 113, 133, 55) : ACCENT_O);
                g2.setStroke(new BasicStroke(strokeW, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new Ellipse2D.Float(cx - half, cy - half, d, d));
            }
        }
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(TicTacToe::new);
    }
}
