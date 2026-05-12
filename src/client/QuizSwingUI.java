package client;

import common.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import javax.swing.Timer;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

public class QuizSwingUI extends JFrame {

    // ── Palette ──────────────────────────────────────────────────────────────
    private static final Color C_BG       = new Color(0x0F1117);
    private static final Color C_SURFACE  = new Color(0x1A1D2E);
    private static final Color C_CARD     = new Color(0x252840);
    private static final Color C_ACCENT   = new Color(0x6C63FF);
    private static final Color C_GREEN    = new Color(0x4ADE80);
    private static final Color C_RED      = new Color(0xF87171);
    private static final Color C_YELLOW   = new Color(0xFBBF24);
    private static final Color C_TEXT     = new Color(0xE2E8F0);
    private static final Color C_MUTED    = new Color(0x94A3B8);
    private static final Font  F_TITLE    = new Font("Segoe UI", Font.BOLD, 18);
    private static final Font  F_BODY     = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font  F_MONO     = new Font("Consolas",  Font.BOLD, 28);
    private static final Font  F_SMALL    = new Font("Segoe UI", Font.PLAIN, 12);

    // ── Composants ───────────────────────────────────────────────────────────
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel     mainPanel  = new JPanel(cardLayout);
    private JLabel  questionLabel, timerLabel, roundLabel, categoryLabel;
    private JPanel  choicesPanel;
    private JProgressBar timerBar;
    private JTextArea    chatArea, eventArea;
    private JTextField   chatInput;
    private JTable       scoreTable;
    private DefaultTableModel scoreModel;
    private Timer swingTimer;
    private int secondsLeft;
    private Consumer<Integer>  answerHandler;
    private Consumer<String>   chatHandler;
    private String myUsername;

    // ── Construction ─────────────────────────────────────────────────────────
    public QuizSwingUI() {
        super("Quiz RMI Distribué — v2.0");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(900, 680);
        setMinimumSize(new Dimension(800, 600));
        applyDarkTheme();
        buildUI();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private void applyDarkTheme() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
        getContentPane().setBackground(C_BG);
    }

    private void buildUI() {
        mainPanel.setBackground(C_BG);
        mainPanel.add(buildMenuPanel(),    "MENU");
        mainPanel.add(buildLobbyPanel(),   "LOBBY");
        mainPanel.add(buildGamePanel(),    "GAME");
        mainPanel.add(buildResultPanel(),  "RESULT");
        add(mainPanel);
        showPanel("MENU");
    }

    // ── Panel Menu principal ─────────────────────────────────────────────────
    private JPanel buildMenuPanel() {
        JPanel p = darkPanel(new BorderLayout(0, 20));
        p.setBorder(new EmptyBorder(60, 80, 60, 80));

        JLabel title = new JLabel("QUIZ RMI", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 48));
        title.setForeground(C_ACCENT);
        JLabel sub = new JLabel("Système multijoueur distribué", SwingConstants.CENTER);
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        sub.setForeground(C_MUTED);

        JPanel topBox = darkPanel(new GridLayout(2, 1, 0, 8));
        topBox.add(title); topBox.add(sub);

        JPanel center = darkPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.insets = new Insets(6, 0, 6, 0);
        gc.gridx = 0; gc.weightx = 1;

        JButton btnCreate = accentButton("Créer une salle");
        JButton btnJoin   = accentButton("Rejoindre une salle");
        JButton btnBoard  = ghostButton("Classement global");
        JButton btnQuit   = ghostButton("Quitter");

        gc.gridy = 0; center.add(btnCreate, gc);
        gc.gridy = 1; center.add(btnJoin,   gc);
        gc.gridy = 2; center.add(btnBoard,  gc);
        gc.gridy = 3; center.add(btnQuit,   gc);

        btnCreate.setActionCommand("CREATE");
        btnJoin.setActionCommand("JOIN");
        btnBoard.setActionCommand("LEADERBOARD");
        btnQuit.addActionListener(e -> System.exit(0));

        p.add(topBox, BorderLayout.NORTH);
        p.add(center, BorderLayout.CENTER);
        return p;
    }

    // ── Panel Lobby ──────────────────────────────────────────────────────────
    private JPanel buildLobbyPanel() {
        JPanel p = darkPanel(new BorderLayout(0, 12));
        p.setBorder(new EmptyBorder(20, 24, 20, 24));

        JLabel title = label("Salle d'attente", F_TITLE, C_TEXT);
        JTextArea info = new JTextArea("En attente de joueurs...\n");
        info.setEditable(false);
        info.setBackground(C_CARD);
        info.setForeground(C_TEXT);
        info.setFont(F_BODY);
        info.setName("lobbyInfo");

        JButton btnStart = accentButton("Démarrer la partie");
        btnStart.setActionCommand("START");

        p.add(title, BorderLayout.NORTH);
        p.add(new JScrollPane(info), BorderLayout.CENTER);
        p.add(btnStart, BorderLayout.SOUTH);
        return p;
    }

    // ── Panel Jeu principal ──────────────────────────────────────────────────
    private JPanel buildGamePanel() {
        JPanel p = darkPanel(new BorderLayout(12, 12));
        p.setBorder(new EmptyBorder(16, 16, 16, 16));

        // --- Entête ---
        JPanel header = darkPanel(new BorderLayout());
        questionLabel = label("Préparez-vous...", F_TITLE, C_TEXT);
        questionLabel.setBorder(new EmptyBorder(0, 0, 8, 0));

        JPanel meta = darkPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        roundLabel    = label("Round 0/0", F_SMALL, C_MUTED);
        categoryLabel = label("", F_SMALL, C_ACCENT);
        meta.add(roundLabel); meta.add(categoryLabel);

        timerBar = new JProgressBar(0, 100);
        timerBar.setValue(100);
        timerBar.setForeground(C_ACCENT);
        timerBar.setBackground(C_CARD);
        timerBar.setBorderPainted(false);
        timerBar.setPreferredSize(new Dimension(0, 6));

        header.add(questionLabel,  BorderLayout.CENTER);
        header.add(meta,           BorderLayout.NORTH);
        header.add(timerBar,       BorderLayout.SOUTH);

        timerLabel = label("20", F_MONO, C_ACCENT);
        timerLabel.setPreferredSize(new Dimension(72, 60));
        timerLabel.setHorizontalAlignment(SwingConstants.CENTER);
        header.add(timerLabel, BorderLayout.EAST);

        // --- Choix ---
        choicesPanel = darkPanel(new GridLayout(2, 2, 10, 10));
        choicesPanel.setBorder(new EmptyBorder(12, 0, 12, 0));

        // --- Partie droite : scores + chat ---
        JPanel right = darkPanel(new BorderLayout(0, 8));
        right.setPreferredSize(new Dimension(260, 0));

        // Score table
        scoreModel = new DefaultTableModel(
            new Object[]{"#", "Joueur", "Score", "Préc."}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        scoreTable = new JTable(scoreModel);
        styleTable(scoreTable);
        JScrollPane scoreScroll = new JScrollPane(scoreTable);
        scoreScroll.setBackground(C_CARD);
        scoreScroll.setBorder(cardBorder());
        right.add(scoreScroll, BorderLayout.CENTER);

        // Chat
        JPanel chatPanel = darkPanel(new BorderLayout(0, 4));
        chatPanel.setPreferredSize(new Dimension(0, 160));
        chatArea = new JTextArea(5, 20);
        chatArea.setEditable(false);
        chatArea.setBackground(C_SURFACE);
        chatArea.setForeground(C_TEXT);
        chatArea.setFont(F_SMALL);
        chatArea.setLineWrap(true);
        JScrollPane chatScroll = new JScrollPane(chatArea);
        chatScroll.setBorder(cardBorder());
        chatInput = new JTextField();
        styleInput(chatInput);
        chatInput.setToolTipText("Tapez un message et appuyez sur Entrée");
        chatInput.addActionListener(e -> {
            String msg = chatInput.getText().trim();
            if (!msg.isBlank() && chatHandler != null) {
                chatHandler.accept(msg);
                chatInput.setText("");
            }
        });
        chatPanel.add(label("Chat", F_SMALL, C_MUTED), BorderLayout.NORTH);
        chatPanel.add(chatScroll,  BorderLayout.CENTER);
        chatPanel.add(chatInput,   BorderLayout.SOUTH);
        right.add(chatPanel, BorderLayout.SOUTH);

        // --- Events ---
        eventArea = new JTextArea(3, 0);
        eventArea.setEditable(false);
        eventArea.setBackground(C_SURFACE);
        eventArea.setForeground(C_MUTED);
        eventArea.setFont(F_SMALL);
        JScrollPane evScroll = new JScrollPane(eventArea);
        evScroll.setPreferredSize(new Dimension(0, 70));
        evScroll.setBorder(cardBorder());

        JPanel center = darkPanel(new BorderLayout(0, 8));
        center.add(header,      BorderLayout.NORTH);
        center.add(choicesPanel, BorderLayout.CENTER);
        center.add(evScroll,    BorderLayout.SOUTH);

        p.add(center, BorderLayout.CENTER);
        p.add(right,  BorderLayout.EAST);
        return p;
    }

    // ── Panel Résultats ───────────────────────────────────────────────────────
    private JPanel buildResultPanel() {
        JPanel p = darkPanel(new BorderLayout(0, 20));
        p.setBorder(new EmptyBorder(40, 60, 40, 60));
        p.setName("resultPanel");
        JButton btnMenu = accentButton("Retour au menu");
        btnMenu.addActionListener(e -> showPanel("MENU"));
        p.add(btnMenu, BorderLayout.SOUTH);
        return p;
    }

    // ── API publique appelée depuis les callbacks ──────────────────────────────
    public void displayQuestion(Question q, int timeout) {
        SwingUtilities.invokeLater(() -> {
            questionLabel.setText("<html><body style='width:100%'>" + q.getText() + "</body></html>");
            categoryLabel.setText(q.getCategory() + " · " + q.getDifficulty()
                + " · " + q.getPoints() + " pts");
            choicesPanel.removeAll();
            String[] letters = {"A", "B", "C", "D"};
            List<String> choices = q.getChoices();
            for (int i = 0; i < choices.size(); i++) {
                int idx = i;
                JButton btn = choiceButton(letters[i] + "   " + choices.get(i));
                btn.addActionListener(e -> {
                    disableChoices(idx); // Highlight la sélection
                    if (answerHandler != null) answerHandler.accept(idx);
                });
                choicesPanel.add(btn);
            }
            choicesPanel.revalidate(); choicesPanel.repaint();
            startTimer(timeout);
            showPanel("GAME");
        });
    }

    public void displayScoreBoard(ScoreBoard sb) {
        SwingUtilities.invokeLater(() -> {
            roundLabel.setText("Round " + sb.getCurrentRound() + "/" + sb.getTotalRounds());
            scoreModel.setRowCount(0);
            String[] medals = {"🥇", "🥈", "🥉"};
            List<PlayerScore> r = sb.getRankings();
            for (int i = 0; i < r.size(); i++) {
                PlayerScore ps = r.get(i);
                String medal = i < 3 ? medals[i] : String.valueOf(i + 1);
                scoreModel.addRow(new Object[]{
                    medal, ps.getUsername(), ps.getScore(),
                    String.format("%.0f%%", ps.getAccuracy())
                });
            }
        });
    }

    public void displayEvent(GameEvent ev) {
        SwingUtilities.invokeLater(() -> {
            String icon = switch (ev.getType()) {
                case CORRECT_ANSWER -> "✓";
                case WRONG_ANSWER   -> "✗";
                case PLAYER_JOINED  -> "→";
                case PLAYER_LEFT    -> "←";
                case TIME_UP        -> "⏱";
                case GAME_STARTED   -> "▶";
                case PLAYER_EJECTED -> "✖";
                default             -> "·";
            };
            Color c = switch (ev.getType()) {
                case CORRECT_ANSWER -> C_GREEN;
                case WRONG_ANSWER   -> C_RED;
                case TIME_UP        -> C_YELLOW;
                default             -> C_MUTED;
            };
            appendColored(eventArea, icon + " " + ev.getMessage() + "\n", c);
        });
    }

    public void displayChat(String from, String message) {
        SwingUtilities.invokeLater(() ->
            appendColored(chatArea, from + ": " + message + "\n", C_TEXT));
    }

    public void displayGameOver(ScoreBoard final_) {
        SwingUtilities.invokeLater(() -> {
            JPanel rp = (JPanel) getMainComponent("resultPanel");
            if (rp == null) { showPanel("MENU"); return; }
            rp.removeAll();
            rp.setBorder(new EmptyBorder(40, 60, 40, 60));

            JLabel trophy = label("Partie terminée !", new Font("Segoe UI", Font.BOLD, 32), C_ACCENT);
            trophy.setHorizontalAlignment(SwingConstants.CENTER);
            rp.add(trophy, BorderLayout.NORTH);

            DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Rang", "Joueur", "Score", "Précision", "Temps moy."}, 0);
            JTable table = new JTable(model);
            styleTable(table);
            String[] medals = {"🥇", "🥈", "🥉"};
            List<PlayerScore> r = final_.getRankings();
            for (int i = 0; i < r.size(); i++) {
                PlayerScore ps = r.get(i);
                String m = i < 3 ? medals[i] : (i + 1) + ".";
                model.addRow(new Object[]{
                    m, ps.getUsername(), ps.getScore(),
                    String.format("%.1f%%", ps.getAccuracy()),
                    ps.getAvgResponseMs() + " ms"
                });
            }
            JScrollPane sp = new JScrollPane(table);
            sp.setBackground(C_CARD); sp.setBorder(cardBorder());
            rp.add(sp, BorderLayout.CENTER);

            // Stats du joueur courant
            r.stream().filter(p -> p.getUsername().equals(myUsername)).findFirst()
             .ifPresent(me -> {
                 JLabel stats = label(
                     "Vos stats : " + me.getScore() + " pts · " +
                     String.format("%.1f%%", me.getAccuracy()) + " · " +
                     me.getAvgResponseMs() + " ms/question",
                     F_SMALL, C_MUTED);
                 stats.setHorizontalAlignment(SwingConstants.CENTER);
                 rp.add(stats, BorderLayout.SOUTH);
             });

            JButton btnMenu = accentButton("Retour au menu");
            btnMenu.addActionListener(e -> showPanel("MENU"));
            rp.add(btnMenu, BorderLayout.SOUTH);
            rp.revalidate(); rp.repaint();
            showPanel("RESULT");
        });
    }

    public void setMyUsername(String name) { this.myUsername = name; }
    public void setAnswerHandler(Consumer<Integer> h) { this.answerHandler = h; }
    public void setChatHandler(Consumer<String> h)    { this.chatHandler = h; }

    public void addMenuListener(ActionListener l) {
        findButtons(mainPanel, l);
    }

    public void showPanel(String name) {
        SwingUtilities.invokeLater(() -> cardLayout.show(mainPanel, name));
    }

    public void appendToLobby(String text) {
        SwingUtilities.invokeLater(() -> {
            JTextArea ta = findTextArea(mainPanel, "lobbyInfo");
            if (ta != null) ta.append(text + "\n");
        });
    }

    // ── Timer animé ──────────────────────────────────────────────────────────
    private void startTimer(int seconds) {
        if (swingTimer != null) swingTimer.stop();
        secondsLeft = seconds;
        timerLabel.setForeground(C_ACCENT);
        timerBar.setForeground(C_ACCENT);
        swingTimer = new Timer(1000, e -> {
            secondsLeft--;
            timerLabel.setText(String.valueOf(secondsLeft));
            int pct = (int)((double) secondsLeft / seconds * 100);
            timerBar.setValue(pct);
            if (secondsLeft <= 5) {
                timerLabel.setForeground(C_RED);
                timerBar.setForeground(C_RED);
            }
            if (secondsLeft <= 0) { swingTimer.stop(); disableChoices(-1); }
        });
        swingTimer.start();
    }

    private void disableChoices(int selected) {
        Component[] btns = choicesPanel.getComponents();
        for (int i = 0; i < btns.length; i++) {
            btns[i].setEnabled(false);
            if (i == selected)
                ((JButton) btns[i]).setBackground(C_ACCENT);
        }
    }

    // ── Helpers UI ────────────────────────────────────────────────────────────
    private JPanel darkPanel(LayoutManager lm) {
        JPanel p = new JPanel(lm);
        p.setBackground(C_BG);
        return p;
    }

    private JLabel label(String txt, Font f, Color c) {
        JLabel l = new JLabel(txt);
        l.setFont(f); l.setForeground(c);
        return l;
    }

    private JButton accentButton(String txt) {
        JButton b = new JButton(txt);
        b.setFont(new Font("Segoe UI", Font.BOLD, 15));
        b.setBackground(C_ACCENT); b.setForeground(Color.WHITE);
        b.setFocusPainted(false); b.setBorderPainted(false);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(0, 46));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e){ b.setBackground(C_ACCENT.brighter()); }
            public void mouseExited(MouseEvent e) { b.setBackground(C_ACCENT); }
        });
        return b;
    }

    private JButton ghostButton(String txt) {
        JButton b = new JButton(txt);
        b.setFont(F_BODY); b.setForeground(C_MUTED);
        b.setBackground(C_SURFACE); b.setFocusPainted(false);
        b.setBorder(new LineBorder(new Color(0x334155), 1, true));
        b.setOpaque(true); b.setPreferredSize(new Dimension(0, 40));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private JButton choiceButton(String txt) {
        JButton b = new JButton("<html><body style='text-align:left'>" + txt + "</body></html>");
        b.setFont(F_BODY); b.setForeground(C_TEXT);
        b.setBackground(C_CARD); b.setFocusPainted(false);
        b.setBorder(new CompoundBorder(
            new LineBorder(new Color(0x334155), 1, true),
            new EmptyBorder(10, 16, 10, 16)));
        b.setOpaque(true); b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e){ b.setBackground(new Color(0x2D3154)); }
            public void mouseExited(MouseEvent e) { if (b.isEnabled()) b.setBackground(C_CARD); }
        });
        return b;
    }

    private void styleTable(JTable t) {
        t.setBackground(C_CARD); t.setForeground(C_TEXT);
        t.setFont(F_SMALL); t.setRowHeight(28);
        t.setShowGrid(false); t.setIntercellSpacing(new Dimension(0, 2));
        t.getTableHeader().setBackground(C_SURFACE);
        t.getTableHeader().setForeground(C_MUTED);
        t.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        t.setSelectionBackground(C_ACCENT);
    }

    private void styleInput(JTextField tf) {
        tf.setBackground(C_SURFACE); tf.setForeground(C_TEXT);
        tf.setCaretColor(C_TEXT); tf.setFont(F_SMALL);
        tf.setBorder(new CompoundBorder(
            new LineBorder(new Color(0x334155), 1, true),
            new EmptyBorder(4, 8, 4, 8)));
    }

    private Border cardBorder() {
        return new LineBorder(new Color(0x334155), 1, true);
    }

    private void appendColored(JTextArea area, String text, Color c) {
        area.append(text);
        area.setCaretPosition(area.getDocument().getLength());
    }

    private void findButtons(Container c, ActionListener l) {
        for (Component comp : c.getComponents()) {
            if (comp instanceof JButton b && b.getActionCommand() != null)
                b.addActionListener(l);
            if (comp instanceof Container ct) findButtons(ct, l);
        }
    }

    private JTextArea findTextArea(Container c, String name) {
        for (Component comp : c.getComponents()) {
            if (comp instanceof JTextArea ta && name.equals(ta.getName())) return ta;
            if (comp instanceof Container ct) {
                JTextArea found = findTextArea(ct, name);
                if (found != null) return found;
            }
        }
        return null;
    }

    private Component getMainComponent(String name) {
        for (Component c : mainPanel.getComponents())
            if (name.equals(c.getName())) return c;
        return null;
    }
}