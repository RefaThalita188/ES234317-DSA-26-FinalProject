package maze;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.util.List;
import javax.sound.sampled.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public final class MazeApp extends JPanel {
    static final Maze DEMO = new Maze(
            "S..#...",
            ".#.#.#.",
            "...#.#.",
            ".#...#E",
            "......."
    );

    enum CharacterChoice {
        SHINCHAN("Shinchan", new Color(224, 58, 46), new Color(255, 214, 10)),
        SHIRO("Shiro", Color.WHITE, new Color(46, 158, 224)),
        KAZAMA("Kazama", new Color(66, 153, 225), new Color(45, 55, 72)),
        NENE("Nene", new Color(246, 135, 179), new Color(224, 58, 46)),
        MASAO("Masao", new Color(236, 201, 75), new Color(72, 187, 120));

        final String displayName;
        final Color primaryColor;
        final Color secondaryColor;

        CharacterChoice(String displayName, Color primaryColor, Color secondaryColor) {
            this.displayName = displayName;
            this.primaryColor = primaryColor;
            this.secondaryColor = secondaryColor;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    private static final Color SKY_BLUE = new Color(115, 200, 248);
    private static final Color OCEAN_BLUE = new Color(46, 158, 224);
    private static final Color GRASS_LIGHT = new Color(138, 206, 94);
    private static final Color GRASS_DARK = new Color(102, 174, 66);
    private static final Color SAND_PATH = new Color(249, 224, 158);
    private static final Color SAND_BORDER = new Color(210, 172, 96);
    private static final Color BADGE_RED = new Color(224, 58, 46);
    private static final Color SHINCHAN_YELLOW = new Color(255, 214, 10);
    private static final Color SHINCHAN_BLUE = new Color(28, 102, 194);

    private final GameState game;
    private final MazeCanvas canvas;
    private final JLabel message = new JLabel();
    private final JLabel mainTitle = new JLabel();
    private final JComboBox<CharacterChoice> characterPicker = new JComboBox<>(CharacterChoice.values());
    private final int optimalOpeningMoves;

    private CharacterChoice selectedCharacter = CharacterChoice.SHINCHAN;
    private Cell hint;
    private Clip bgmClip;
    private Clip activeSfxClip;
    private boolean isMuted = false;

    public MazeApp(GameState game) {
        super(new BorderLayout(10, 10));
        this.game = game;
        setBackground(SKY_BLUE);
        setBorder(new EmptyBorder(14, 16, 14, 16));

        List<Cell> initialRoute = game.route();
        this.optimalOpeningMoves = initialRoute.isEmpty() ? -1 : initialRoute.size() - 1;

        add(createHeaderPanel(), BorderLayout.NORTH);

        this.canvas = new MazeCanvas();
        add(canvas, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout(8, 8));
        bottomPanel.setOpaque(false);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 4));
        bar.setOpaque(false);
        direction(bar, "▲ Up", "UP", -1, 0, Color.WHITE);
        direction(bar, "▼ Down", "DOWN", 1, 0, Color.WHITE);
        direction(bar, "◄ Left", "LEFT", 0, -1, Color.WHITE);
        direction(bar, "► Right", "RIGHT", 0, 1, Color.WHITE);

        JButton ask = createStyledButton("💡 Hint", new Color(255, 224, 102), Color.BLACK);
        ask.addActionListener(e -> showHint());
        bar.add(ask);

        JButton reset = createStyledButton("↻ Restart", BADGE_RED, Color.WHITE);
        reset.addActionListener(e -> {
            game.reset();
            hint = null;
            stopActiveSfx();
            if (!isMuted && bgmClip != null && !bgmClip.isRunning()) {
                bgmClip.setFramePosition(0);
                bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
                bgmClip.start();
            }
            draw("Bantu " + selectedCharacter.displayName + " menuju titik piknik!");
        });
        bar.add(reset);

        characterPicker.setFont(new Font("SansSerif", Font.BOLD, 12));
        characterPicker.setBackground(Color.WHITE);
        characterPicker.setFocusable(false);
        characterPicker.setToolTipText("Pilih karakter pemain");
        characterPicker.addActionListener(e -> {
            CharacterChoice chosen = (CharacterChoice) characterPicker.getSelectedItem();
            if (chosen != null) {
                switchCharacter(chosen);
            }
        });
        bar.add(characterPicker);

        JButton muteBtn = createStyledButton("🔊 Mute", new Color(226, 232, 240), Color.BLACK);
        muteBtn.addActionListener(e -> {
            if (isMuted) {
                isMuted = false;
                muteBtn.setText("🔊 Mute");
                if (!game.won() && bgmClip != null) {
                    bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
                    bgmClip.start();
                }
            } else {
                isMuted = true;
                muteBtn.setText("🔇 Unmute");
                if (bgmClip != null) bgmClip.stop();
                stopActiveSfx();
            }
        });
        bar.add(muteBtn);

        JPanel statusCard = new JPanel(new BorderLayout());
        statusCard.setBackground(new Color(255, 252, 238));
        statusCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(SAND_BORDER, 2, true),
                new EmptyBorder(8, 14, 8, 14)
        ));
        message.setFont(new Font("SansSerif", Font.BOLD, 13));
        message.setForeground(new Color(45, 55, 72));
        statusCard.add(message, BorderLayout.CENTER);

        bottomPanel.add(bar, BorderLayout.NORTH);
        bottomPanel.add(statusCard, BorderLayout.SOUTH);
        add(bottomPanel, BorderLayout.SOUTH);

        draw("Bantu Shinchan menuju titik piknik! Klik karakter di kiri untuk ganti pemain.");
        playBacksound("assets/bgm.wav");
    }

    private void switchCharacter(CharacterChoice next) {
        if (this.selectedCharacter == next) return;
        this.selectedCharacter = next;
        characterPicker.setSelectedItem(next);
        mainTitle.setText("Help " + next.displayName + " reach the picnic spot!");
        draw("Karakter diganti ke " + next.displayName + "! Ayo lanjut ke titik piknik.");
    }

    private void playBacksound(String filePath) {
        try {
            File audioFile = new File(filePath);
            if (!audioFile.exists()) {
                System.out.println("File backsound tidak ditemukan: " + filePath);
                return;
            }
            AudioInputStream audioStream = AudioSystem.getAudioInputStream(audioFile);
            bgmClip = AudioSystem.getClip();
            bgmClip.open(audioStream);
            bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
            bgmClip.start();
        } catch (Exception e) {
            System.out.println("Gagal memutar backsound: " + e.getMessage());
        }
    }

    private void stopActiveSfx() {
        if (activeSfxClip != null) {
            activeSfxClip.stop();
            activeSfxClip.close();
            activeSfxClip = null;
        }
    }

    private void playSoundEffect(String filePath) {
        if (isMuted) return;
        try {
            File sfxFile = new File(filePath);
            if (!sfxFile.exists()) {
                System.out.println("File efek suara tidak ditemukan: " + filePath);
                return;
            }
            stopActiveSfx();
            AudioInputStream stream = AudioSystem.getAudioInputStream(sfxFile);
            Clip sfx = AudioSystem.getClip();
            sfx.open(stream);
            activeSfxClip = sfx;
            sfx.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    sfx.close();
                    if (activeSfxClip == sfx) {
                        activeSfxClip = null;
                    }
                }
            });
            sfx.start();
        } catch (Exception e) {
            System.out.println("Gagal memutar efek suara (" + filePath + "): " + e.getMessage());
        }
    }

    private JPanel createHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout(12, 4)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 210));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 22, 22);
                g2.setColor(new Color(70, 165, 225));
                g2.setStroke(new BasicStroke(2.5f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 22, 22);
                g2.dispose();
            }
        };
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(10, 16, 10, 16));

        JLabel logo = new JLabel("Shinchan") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Font f = new Font("SansSerif", Font.BOLD | Font.ITALIC, 30);
                g2.setFont(f);
                FontMetrics fm = g2.getFontMetrics();
                int x = 4;
                int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;

                g2.setColor(SHINCHAN_BLUE);
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dy = -2; dy <= 2; dy++) {
                        g2.drawString(getText(), x + dx, y + dy);
                    }
                }
                g2.setColor(SHINCHAN_YELLOW);
                g2.drawString(getText(), x, y);
                g2.dispose();
            }
        };
        logo.setPreferredSize(new Dimension(160, 42));

        JPanel titleBox = new JPanel(new GridLayout(2, 1));
        titleBox.setOpaque(false);
        mainTitle.setText("Help Shinchan reach the picnic spot!");
        mainTitle.setFont(new Font("SansSerif", Font.BOLD, 16));
        mainTitle.setForeground(new Color(20, 75, 150));

        JLabel subTitle = new JLabel("Click any friend on the left sidebar or use the selector below to switch character!");
        subTitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subTitle.setForeground(new Color(55, 85, 115));

        titleBox.add(mainTitle);
        titleBox.add(subTitle);

        header.add(logo, BorderLayout.WEST);
        header.add(titleBox, BorderLayout.CENTER);
        return header;
    }

    private void direction(JPanel bar, String label, String key, int dr, int dc, Color bg) {
        Action action = new AbstractAction(label) {
            public void actionPerformed(ActionEvent event) {
                if (game.won()) {
                    draw("Yeay! " + selectedCharacter.displayName + " sudah piknik di pantai. Klik Restart untuk main lagi.");
                    return;
                }
                boolean moved = game.move(dr, dc);
                if (moved) hint = null;

                if (game.won()) {
                    if (bgmClip != null && bgmClip.isRunning()) {
                        bgmClip.stop();
                    }
                    playSoundEffect("assets/menang.wav");
                    String summary = (optimalOpeningMoves > 0)
                            ? String.format(" (Rute terpendek: %d langkah)", optimalOpeningMoves)
                            : "";
                    draw("🎉 Yeay! " + selectedCharacter.displayName + " sampai piknik dalam " + game.moves() + " langkah!" + summary);
                } else if (moved) {
                    draw(selectedCharacter.displayName + " terus jalan menyusuri pasir pantai...");
                } else {
                    playSoundEffect("assets/snangis.wav");
                    draw("Ups! Ada semak/batas pantai, " + selectedCharacter.displayName + " tidak bisa lewat situ.");
                }
            }
        };
        JButton btn = createStyledButton(label, bg, new Color(30, 41, 59));
        btn.setAction(action);
        bar.add(btn);
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
        getActionMap().put(key, action);
    }

    private JButton createStyledButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(180, 150, 90), 1, true),
                new EmptyBorder(6, 10, 6, 10)
        ));
        return btn;
    }

    private void showHint() {
        if (game.won()) {
            draw(selectedCharacter.displayName + " sudah sampai di tikar piknik!");
            return;
        }
        try {
            List<Cell> route = game.route();
            hint = route.size() > 1 ? route.get(1) : null;
            if (hint == null) {
                draw("Jalan ke tempat piknik terblokir!");
            } else {
                String dirText = describeDirection(game.player(), hint);
                draw("💡 Hint: Geser ke " + dirText + " menuju petak " + hint + "!");
            }
        } catch (UnsupportedOperationException unfinished) {
            draw(unfinished.getMessage());
        }
    }

    private String describeDirection(Cell from, Cell to) {
        int dr = to.row() - from.row();
        int dc = to.col() - from.col();
        if (dr == -1) return "ATAS (Up)";
        if (dr == 1) return "BAWAH (Down)";
        if (dc == -1) return "KIRI (Left)";
        if (dc == 1) return "KANAN (Right)";
        return "petak berikutnya";
    }

    private void draw(String feedback) {
        message.setText("👣 Moves: " + game.moves() + "   |   " + feedback);
        canvas.repaint();
    }

    private final class MazeCanvas extends JPanel {
        private final Rectangle[] sidebarSlots = new Rectangle[CharacterChoice.values().length];

        MazeCanvas() {
            setPreferredSize(new Dimension(640, 420));
            setOpaque(false);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    CharacterChoice[] all = CharacterChoice.values();
                    for (int i = 0; i < sidebarSlots.length; i++) {
                        if (sidebarSlots[i] != null && sidebarSlots[i].contains(e.getPoint())) {
                            switchCharacter(all[i]);
                            return;
                        }
                    }
                }
            });

            addMouseMotionListener(new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    boolean overSlot = false;
                    for (Rectangle rect : sidebarSlots) {
                        if (rect != null && rect.contains(e.getPoint())) {
                            overSlot = true;
                            break;
                        }
                    }
                    setCursor(overSlot
                            ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                            : Cursor.getDefaultCursor());
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            drawBeachBackdrop(g2, w, h);

            int sidebarW = 92;
            drawFriendsSidebar(g2, 8, 12, sidebarW - 12, h - 24);

            Maze maze = game.maze();
            int rows = maze.height();
            int cols = maze.width();

            int boardAreaX = sidebarW + 8;
            int boardAreaY = 12;
            int boardAreaW = w - boardAreaX - 12;
            int boardAreaH = h - 24;

            int cellSize = Math.min(boardAreaW / cols, boardAreaH / rows);
            int mazeW = cellSize * cols;
            int mazeH = cellSize * rows;
            int startX = boardAreaX + (boardAreaW - mazeW) / 2;
            int startY = boardAreaY + (boardAreaH - mazeH) / 2;

            g2.setColor(GRASS_DARK);
            g2.fillRoundRect(startX - 8, startY - 8, mazeW + 16, mazeH + 16, 26, 26);
            g2.setColor(GRASS_LIGHT);
            g2.fillRoundRect(startX - 4, startY - 4, mazeW + 8, mazeH + 8, 22, 22);

            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    Cell cell = new Cell(r, c);
                    int x = startX + c * cellSize;
                    int y = startY + r * cellSize;

                    if (maze.open(cell)) {
                        drawConnectedSandTile(g2, maze, cell, x, y, cellSize);
                    } else {
                        drawGrassBushTile(g2, r, c, x, y, cellSize);
                    }
                }
            }

            Cell exit = maze.exit();
            int exX = startX + exit.col() * cellSize;
            int exY = startY + exit.row() * cellSize;
            drawPicnicSpot(g2, exX, exY, cellSize);

            if (hint != null && !game.won()) {
                int hx = startX + hint.col() * cellSize;
                int hy = startY + hint.row() * cellSize;
                drawHintMarker(g2, hx, hy, cellSize);
            }

            Cell player = game.player();
            int px = startX + player.col() * cellSize;
            int py = startY + player.row() * cellSize;
            drawCharacterAvatar(g2, selectedCharacter, px, py, cellSize);

            if (player.equals(maze.start()) && game.moves() == 0) {
                drawBadge(g2, "Start Here", px + cellSize / 2, py - 6);
            }

            g2.dispose();
        }

        private void drawBeachBackdrop(Graphics2D g2, int w, int h) {
            g2.setColor(new Color(152, 218, 106));
            g2.fillRoundRect(0, 0, w, h, 24, 24);

            g2.setColor(OCEAN_BLUE);
            g2.fillRoundRect(w - 150, 0, 150, h, 24, 24);

            g2.setColor(new Color(252, 232, 174));
            g2.fillRect(w - 175, 0, 35, h);

            g2.setColor(new Color(255, 255, 255, 170));
            g2.setStroke(new BasicStroke(3f));
            g2.drawLine(w - 142, 16, w - 142, h - 16);
        }

        private void drawFriendsSidebar(Graphics2D g2, int x, int y, int w, int h) {
            g2.setColor(new Color(255, 255, 255, 145));
            g2.fillRoundRect(x, y, w, h, 20, 20);

            CharacterChoice[] all = CharacterChoice.values();
            int stepY = h / all.length;

            for (int i = 0; i < all.length; i++) {
                CharacterChoice ch = all[i];
                int slotY = y + i * stepY + 4;
                int slotH = stepY - 8;
                Rectangle slotRect = new Rectangle(x + 4, slotY, w - 8, slotH);
                sidebarSlots[i] = slotRect;

                boolean isActive = (ch == selectedCharacter);
                if (isActive) {
                    g2.setColor(new Color(255, 236, 153));
                    g2.fillRoundRect(slotRect.x, slotRect.y, slotRect.width, slotRect.height, 14, 14);
                    g2.setColor(BADGE_RED);
                    g2.setStroke(new BasicStroke(2f));
                    g2.drawRoundRect(slotRect.x, slotRect.y, slotRect.width, slotRect.height, 14, 14);
                }

                int avatarSize = Math.min(44, slotH - 14);
                int ax = x + (w - avatarSize) / 2;
                int ay = slotY + 2;
                drawCharacterAvatar(g2, ch, ax, ay, avatarSize);

                g2.setFont(new Font("SansSerif", Font.BOLD, 10));
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(isActive ? BADGE_RED : new Color(30, 60, 40));
                g2.drawString(ch.displayName, x + (w - fm.stringWidth(ch.displayName)) / 2, slotY + slotH - 3);
            }
        }

        private void drawConnectedSandTile(Graphics2D g2, Maze maze, Cell cell, int x, int y, int size) {
            int pad = Math.max(4, size / 10);
            g2.setColor(SAND_BORDER);
            g2.fillRoundRect(x + pad - 2, y + pad - 2, size - 2 * pad + 4, size - 2 * pad + 4, 16, 16);

            g2.setColor(SAND_PATH);
            g2.fillRoundRect(x + pad, y + pad, size - 2 * pad, size - 2 * pad, 14, 14);

            if (maze.open(cell.offset(-1, 0))) {
                g2.setColor(SAND_BORDER);
                g2.fillRect(x + pad - 2, y, size - 2 * pad + 4, pad + 4);
                g2.setColor(SAND_PATH);
                g2.fillRect(x + pad, y, size - 2 * pad, pad + 4);
            }
            if (maze.open(cell.offset(1, 0))) {
                g2.setColor(SAND_BORDER);
                g2.fillRect(x + pad - 2, y + size - pad - 4, size - 2 * pad + 4, pad + 4);
                g2.setColor(SAND_PATH);
                g2.fillRect(x + pad, y + size - pad - 4, size - 2 * pad, pad + 4);
            }
            if (maze.open(cell.offset(0, -1))) {
                g2.setColor(SAND_BORDER);
                g2.fillRect(x, y + pad - 2, pad + 4, size - 2 * pad + 4);
                g2.setColor(SAND_PATH);
                g2.fillRect(x, y + pad, pad + 4, size - 2 * pad);
            }
            if (maze.open(cell.offset(0, 1))) {
                g2.setColor(SAND_BORDER);
                g2.fillRect(x + size - pad - 4, y + pad - 2, pad + 4, size - 2 * pad + 4);
                g2.setColor(SAND_PATH);
                g2.fillRect(x + size - pad - 4, y + pad, pad + 4, size - 2 * pad);
            }
        }

        private void drawGrassBushTile(Graphics2D g2, int r, int c, int x, int y, int size) {
            int pad = 3;
            g2.setColor(GRASS_DARK);
            g2.fillRoundRect(x + pad, y + pad, size - 2 * pad, size - 2 * pad, 16, 16);
            g2.setColor(new Color(118, 192, 78));
            g2.fillRoundRect(x + pad + 2, y + pad + 2, size - 2 * pad - 4, size - 2 * pad - 6, 14, 14);

            if ((r + c) % 2 == 0) {
                int fx = x + size / 2;
                int fy = y + size / 2;
                g2.setColor(Color.WHITE);
                g2.fillOval(fx - 5, fy - 2, 10, 4);
                g2.fillOval(fx - 2, fy - 5, 4, 10);
                g2.setColor(SHINCHAN_YELLOW);
                g2.fillOval(fx - 2, fy - 2, 4, 4);
            }
        }

        private void drawPicnicSpot(Graphics2D g2, int x, int y, int size) {
            int pad = Math.max(8, size / 6);
            int bw = size - 2 * pad;
            int bh = size - 2 * pad;

            g2.setColor(Color.WHITE);
            g2.fillRoundRect(x + pad, y + pad, bw, bh, 8, 8);
            g2.setColor(BADGE_RED);
            int halfW = bw / 2;
            int halfH = bh / 2;
            g2.fillRect(x + pad, y + pad, halfW, halfH);
            g2.fillRect(x + pad + halfW, y + pad + halfH, bw - halfW, bh - halfH);

            g2.setColor(new Color(140, 30, 25));
            g2.drawRoundRect(x + pad, y + pad, bw, bh, 8, 8);

            g2.setColor(new Color(180, 115, 50));
            g2.fillRoundRect(x + size / 2 - 8, y + size / 2 - 6, 16, 12, 4, 4);

            drawBadge(g2, "Picnic Spot!", x + size / 2, y - 4);
        }

        private void drawHintMarker(Graphics2D g2, int x, int y, int size) {
            int cx = x + size / 2;
            int cy = y + size / 2;
            int r = Math.max(10, size / 4);

            g2.setColor(new Color(255, 215, 0, 140));
            g2.fillOval(cx - r - 4, cy - r - 4, (r + 4) * 2, (r + 4) * 2);

            g2.setColor(new Color(255, 165, 0));
            g2.fillOval(cx - r, cy - r, r * 2, r * 2);

            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 14));
            g2.drawString("★", cx - 6, cy + 5);
        }

        private void drawCharacterAvatar(Graphics2D g2, CharacterChoice ch, int x, int y, int size) {
            int cx = x + size / 2;
            int cy = y + size / 2;
            int scale = Math.max(22, (int) (size * 0.68));

            if (ch == CharacterChoice.SHIRO) {
                // Badan & kepala bulat putih berbulu untuk Shiro
                int bodyW = (int) (scale * 0.68);
                int bodyH = (int) (scale * 0.45);
                g2.setColor(Color.WHITE);
                g2.fillOval(cx - bodyW / 2, cy, bodyW, bodyH);
                g2.setColor(Color.DARK_GRAY);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawOval(cx - bodyW / 2, cy, bodyW, bodyH);

                // Kalung biru
                g2.setColor(OCEAN_BLUE);
                g2.fillRect(cx - bodyW / 4, cy + 1, bodyW / 2, 4);

                int headR = (int) (scale * 0.66);
                // Telinga putih jatuh
                g2.setColor(Color.WHITE);
                g2.fillOval(cx - headR / 2 - 4, cy - headR + 6, 8, 14);
                g2.fillOval(cx + headR / 2 - 4, cy - headR + 6, 8, 14);
                g2.setColor(Color.DARK_GRAY);
                g2.drawOval(cx - headR / 2 - 4, cy - headR + 6, 8, 14);
                g2.drawOval(cx + headR / 2 - 4, cy - headR + 6, 8, 14);

                // Kepala bulat
                g2.setColor(Color.WHITE);
                g2.fillOval(cx - headR / 2, cy - headR + 3, headR, headR);
                g2.setColor(Color.DARK_GRAY);
                g2.drawOval(cx - headR / 2, cy - headR + 3, headR, headR);

                // Mata & hidung
                g2.fillOval(cx - 5, cy - headR / 2 + 2, 3, 3);
                g2.fillOval(cx + 2, cy - headR / 2 + 2, 3, 3);
                g2.fillOval(cx - 2, cy - headR / 2 + 6, 4, 3);
                return;
            }

            // Celana / rok bawah
            g2.setColor(ch.secondaryColor);
            g2.fillRoundRect(cx - scale / 3, cy + scale / 8, (scale * 2) / 3, scale / 4, 6, 6);

            // Baju atasan
            g2.setColor(ch.primaryColor);
            g2.fillRoundRect(cx - scale / 3, cy - scale / 10, (scale * 2) / 3, scale / 3, 8, 8);

            // Kepala
            int headW = (int) (scale * 0.72);
            int headH = (int) (scale * 0.56);
            g2.setColor(new Color(255, 216, 182));
            g2.fillOval(cx - headW / 2, cy - headH + 2, headW, headH);
            g2.setColor(Color.BLACK);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawOval(cx - headW / 2, cy - headH + 2, headW, headH);

            // Gaya rambut per karakter
            if (ch == CharacterChoice.SHINCHAN) {
                g2.setColor(Color.BLACK);
                g2.fillArc(cx - headW / 2, cy - headH + 1, headW, headH / 2, 0, 180);
                g2.setStroke(new BasicStroke(2.5f));
                g2.drawLine(cx - 7, cy - headH / 2 - 1, cx - 2, cy - headH / 2 - 3);
                g2.drawLine(cx + 2, cy - headH / 2 - 3, cx + 7, cy - headH / 2 - 1);
            } else if (ch == CharacterChoice.KAZAMA) {
                g2.setColor(new Color(25, 45, 95));
                g2.fillArc(cx - headW / 2, cy - headH, headW, headH / 2 + 2, 0, 180);
            } else if (ch == CharacterChoice.NENE) {
                g2.setColor(new Color(95, 55, 35));
                g2.fillOval(cx - headW / 2 - 4, cy - headH + 2, 8, 10);
                g2.fillOval(cx + headW / 2 - 4, cy - headH + 2, 8, 10);
                g2.fillArc(cx - headW / 2, cy - headH + 1, headW, headH / 2, 0, 180);
            } else if (ch == CharacterChoice.MASAO) {
                // Kepala plontos bulat khas Masao
                g2.setColor(new Color(120, 130, 120));
                g2.drawArc(cx - headW / 2 + 2, cy - headH + 3, headW - 4, headH / 3, 15, 150);
            }

            // Mata
            g2.setColor(Color.BLACK);
            g2.fillOval(cx - 6, cy - headH / 2 + 1, 4, 4);
            g2.fillOval(cx + 2, cy - headH / 2 + 1, 4, 4);
        }

        private void drawBadge(Graphics2D g2, String text, int centerX, int bottomY) {
            g2.setFont(new Font("SansSerif", Font.BOLD, 10));
            FontMetrics fm = g2.getFontMetrics();
            int padX = 7;
            int bw = fm.stringWidth(text) + padX * 2;
            int bh = 18;
            int bx = centerX - bw / 2;
            int by = Math.max(2, bottomY - bh);

            g2.setColor(BADGE_RED);
            g2.fill(new RoundRectangle2D.Double(bx, by, bw, bh, 10, 10));
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(new RoundRectangle2D.Double(bx, by, bw, bh, 10, 10));
            g2.drawString(text, bx + padX, by + 13);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Shinchan Beach Picnic Maze | ES234317");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.add(new MazeApp(new GameState(DEMO, new BfsFinder())));
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}