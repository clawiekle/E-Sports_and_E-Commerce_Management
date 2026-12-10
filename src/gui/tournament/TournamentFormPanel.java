package gui.tournament;

import dsa.SinglyLinkedList;
import gui.Theme;
import model.Game;
import model.Tournament;
import service.TournamentService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.function.Consumer;

public class TournamentFormPanel extends JPanel {

    // ---- colors taken from the design
    // same colours and fonts as the Add / Edit Team form, so both forms look alike
    private static final Color CARD_LEFT  = new Color(0xE2, 0xE1, 0xDD);
    private static final Color CARD_RIGHT = CARD_LEFT;
    private static final Color FIELD_BG   = new Color(0xF7, 0xF5, 0xF0);
    private static final Color FIELD_LINE = new Color(0xC9, 0xC4, 0xBC);
    private static final Font LABEL_FONT = new Font("Arial", Font.BOLD, 13);
    private static final Font INPUT_FONT = new Font("Arial", Font.PLAIN, 14);
    private static final Color HINT       = new Color(90, 90, 90);

    /** Earliest pickable date: tomorrow. Use LocalDate.now() to also allow today. */
    private static LocalDate minDate() { return LocalDate.now().plusDays(1); }

    private final TournamentService service;
    private final Tournament existing;
    private final Runnable onDone;

    private final PlaceholderField nameField = new PlaceholderField("Enter tournament name");
    private final JComboBox<Game> gameBox = new JComboBox<>();
    private final JRadioButton[] teamButtons = new JRadioButton[Tournament.TEAM_OPTIONS.length];
    private final JRadioButton[] formatButtons = new JRadioButton[Tournament.BEST_OF_OPTIONS.length];
    private final DatePickerField dateField = new DatePickerField();
    private final JSpinner hourSpinner = new JSpinner(new SpinnerNumberModel(12, 1, 12, 1));
    private final JSpinner minuteSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 59, 1));
    private final JToggleButton amBtn = new AmPmButton("AM");
    private final JToggleButton pmBtn = new AmPmButton("PM");
    private final PlaceholderArea descArea = new PlaceholderArea("Enter tournament description...");
    private final JLabel errorLabel = new JLabel(" ");

    public TournamentFormPanel(TournamentService service, Tournament existing, Runnable onDone, Runnable onCancel) {
        this.service = service;
        this.existing = existing;
        this.onDone = onDone;
        boolean edit = existing != null;

        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(25, 25, 25, 25));

        JLabel heading = new JLabel(edit ? "EDIT TOURNAMENT" : "CREATE TOURNAMENT");
        heading.setFont(Theme.TITLE);
        heading.setForeground(Color.BLACK);
        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        titleRow.add(heading, BorderLayout.WEST);
        titleRow.add(new gui.team.TeamAdminBadge(), BorderLayout.EAST);
        add(titleRow, BorderLayout.NORTH);

        // ---- two-column gray card
        // two separate rounded cards with a heading each, exactly like the Team form
        JPanel card = new JPanel(new GridLayout(1, 2, 18, 0));
        card.setOpaque(false);
        card.add(roundedCard(buildLeft()));
        card.add(roundedCard(buildRight()));

        // the card is only as tall as its fields (ending a short space under Description),
        // with the buttons right under it; the page scrolls on a short window
        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setOpaque(false);
        center.add(card, BorderLayout.NORTH);
        errorLabel.setForeground(new Color(170, 30, 30));
        errorLabel.setFont(Theme.BOLD);
        errorLabel.setBorder(new EmptyBorder(8, 4, 0, 0));

        // ---- Cancel / Create Tournament (same pair as the Team form: grey Cancel, maroon action)
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        buttons.setOpaque(false);
        JButton cancel = new Theme.Btn("Cancel", new Color(0xE2, 0xE1, 0xDD), Color.BLACK);
        JButton submit = new Theme.Btn(edit ? "Save Changes" : "Create Tournament", Theme.MAROON, Color.WHITE);
        cancel.addActionListener(e -> onCancel.run());
        submit.addActionListener(e -> submit());
        buttons.add(cancel);
        buttons.add(submit);
        center.add(buttons, BorderLayout.CENTER);

        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(center, BorderLayout.NORTH);
        JScrollPane page = new JScrollPane(holder);
        page.setBorder(null);
        page.setOpaque(false);
        page.getViewport().setOpaque(false);
        page.getVerticalScrollBar().setUnitIncrement(16);
        page.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        add(page, BorderLayout.CENTER);

        loadGames();
        fill();
    }

    // ------------------------------------------------------------ left column

    private JPanel buildLeft() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        addSectionHeading(p, "TOURNAMENT DETAILS");

        // Tournament Name
        p.add(left(label("Tournament Name", true)));
        p.add(Box.createVerticalStrut(6));
        styleField(nameField);
        p.add(capHeight(nameField));
        p.add(Box.createVerticalStrut(16));

        // Select Game
        p.add(left(label("Select Game", true)));
        p.add(Box.createVerticalStrut(6));
        gameBox.setFont(INPUT_FONT);
        gameBox.setBackground(FIELD_BG);
        gameBox.setForeground(Color.BLACK);
        gameBox.setBorder(BorderFactory.createLineBorder(FIELD_LINE, 1, true));
        gameBox.setPreferredSize(new Dimension(200, 40));
        gameBox.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {   // flat, same as the Team form
            @Override protected JButton createArrowButton() {
                JButton b = new JButton() {
                    @Override protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(new Color(0x55, 0x55, 0x55));
                        int cx = getWidth() / 2, cy = getHeight() / 2;
                        g2.fillPolygon(new int[]{cx - 5, cx + 5, cx}, new int[]{cy - 2, cy - 2, cy + 4}, 3);
                        g2.dispose();
                    }
                };
                b.setBorder(BorderFactory.createEmptyBorder());
                b.setContentAreaFilled(false);
                b.setFocusPainted(false);
                return b;
            }
            @Override public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                g.setColor(FIELD_BG);
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }
        });
        gameBox.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value,
                                                                    int index, boolean isSelected, boolean hasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, hasFocus);
                setForeground(isSelected ? Color.WHITE : Color.BLACK);
                setBackground(isSelected ? Theme.MAROON : Color.WHITE);
                setBorder(new EmptyBorder(0, 8, 0, 8));
                if (index == -1) { setBackground(FIELD_BG); setForeground(Color.BLACK); }
                return this;
            }
        });
        gameBox.setMaximumRowCount(8);
        gameBox.setLightWeightPopupEnabled(false);   // own window: the form's painted cards can't cover the list
        p.add(capHeight(gameBox));
        p.add(Box.createVerticalStrut(16));

        // Maximum Teams
        p.add(left(label("Maximum Teams", true)));
        p.add(Box.createVerticalStrut(6));
        JPanel teams = new JPanel(new FlowLayout(FlowLayout.LEFT, 24, 0));
        teams.setOpaque(false);
        ButtonGroup teamGroup = new ButtonGroup();
        for (int i = 0; i < teamButtons.length; i++) {
            teamButtons[i] = radio(String.valueOf(Tournament.TEAM_OPTIONS[i]), teamGroup);
            teams.add(teamButtons[i]);
        }
        p.add(capHeight(teams));
        p.add(Box.createVerticalStrut(16));

        // Match Format
        p.add(left(label("Match Format", true)));
        p.add(Box.createVerticalStrut(6));
        JPanel formats = new JPanel(new GridLayout(0, 1, 0, 6));
        formats.setOpaque(false);
        formats.setBorder(new EmptyBorder(0, 8, 0, 0));
        ButtonGroup formatGroup = new ButtonGroup();
        for (int i = 0; i < formatButtons.length; i++) {
            formatButtons[i] = radio("Best of " + Tournament.BEST_OF_OPTIONS[i], formatGroup);
            formats.add(formatButtons[i]);
        }
        p.add(capHeight(formats));

        p.add(Box.createVerticalGlue());   // pushes everything to the top
        return p;
    }

    // ----------------------------------------------------------- right column

    private JPanel buildRight() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        addSectionHeading(p, "SCHEDULE");

        // Time
        p.add(left(label("Time", true)));
        p.add(Box.createVerticalStrut(6));
        p.add(capHeight(buildTimeRow()));
        p.add(Box.createVerticalStrut(16));

        // Tournament Date
        p.add(left(label("Tournament Dates (start - end)", true)));
        p.add(Box.createVerticalStrut(6));
        p.add(capHeight(dateField));
        p.add(Box.createVerticalStrut(16));

        // Description
        p.add(left(optionalLabel("Description")));
        p.add(Box.createVerticalStrut(6));
        descArea.setFont(INPUT_FONT);
        descArea.setBackground(FIELD_BG);
        descArea.setForeground(Color.BLACK);
        descArea.setCaretColor(Color.BLACK);
        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        descArea.setBorder(new EmptyBorder(8, 10, 8, 10));
        JScrollPane sp = new JScrollPane(descArea);
        sp.setBorder(BorderFactory.createLineBorder(FIELD_LINE, 1, true));
        sp.setPreferredSize(new Dimension(200, 120));
        p.add(capHeight(sp));
        p.add(Box.createVerticalStrut(8));

        p.add(Box.createVerticalGlue());
        return p;
    }

    /** Bold maroon section title with a thin line under it (same as the Team form). */
    private static void addSectionHeading(JPanel parent, String text) {
        JLabel t = new JLabel(text);
        t.setFont(new Font("Arial", Font.BOLD, 16));
        t.setForeground(Theme.MAROON);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel line = new JPanel();
        line.setBackground(FIELD_LINE);
        line.setAlignmentX(Component.LEFT_ALIGNMENT);
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        line.setPreferredSize(new Dimension(10, 1));
        parent.add(t);
        parent.add(Box.createVerticalStrut(8));
        parent.add(line);
        parent.add(Box.createVerticalStrut(16));
    }

    /** Rounded grey card with padding around one column (same as the Team form). */
    private static JComponent roundedCard(JPanel column) {
        Theme.Card c = new Theme.Card(CARD_LEFT, 14);
        c.setLayout(new BorderLayout());
        c.setBorder(new EmptyBorder(22, 28, 22, 28));
        c.add(column, BorderLayout.CENTER);
        return c;
    }

    /** BoxLayout needs every child aligned the same way, or labels and fields drift sideways. */
    private static JComponent left(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    /** Full width, but never taller than its preferred height (stops BoxLayout from stretching it). */
    private static JComponent capHeight(JComponent c) {
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        return left(c);
    }

    private JPanel buildTimeRow() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        row.setOpaque(false);

        styleTimeSpinner(hourSpinner);
        styleTimeSpinner(minuteSpinner);
        JLabel colon = new JLabel(":");
        colon.setFont(Theme.BOLD);
        colon.setForeground(Color.BLACK);

        ButtonGroup ampm = new ButtonGroup();
        for (JToggleButton b : new JToggleButton[]{amBtn, pmBtn}) {
            ampm.add(b);
        }
        amBtn.setSelected(true);

        row.add(hourSpinner);
        row.add(colon);
        row.add(minuteSpinner);
        row.add(amBtn);
        row.add(pmBtn);
        return row;
    }

    private static void styleTimeSpinner(JSpinner s) {
        s.setEditor(new JSpinner.NumberEditor(s, "00"));
        s.setFont(INPUT_FONT);
        s.setBorder(BorderFactory.createLineBorder(FIELD_LINE, 1, true));
        s.setPreferredSize(new Dimension(64, 40));
        JFormattedTextField tf = ((JSpinner.DefaultEditor) s.getEditor()).getTextField();
        tf.setHorizontalAlignment(JTextField.CENTER);
        tf.setBackground(FIELD_BG);
        tf.setForeground(Color.BLACK);
    }

    // -------------------------------------------------------------------- data

    private void loadGames() {
        gameBox.addItem(new Game(0, "Select Game"));
        try {
            SinglyLinkedList games = service.getGames();
            for (int i = 0; i < games.size(); i++)
                gameBox.addItem((Game) games.get(i));   // cast Object back to Game
        } catch (SQLException ex) {
            showError("Could not load games: " + ex.getMessage());
        }
    }

    private void fill() {
        if (existing == null) return;   // create mode: everything starts empty, as in the design

        nameField.setText(existing.getTournamentName());
        for (int i = 0; i < gameBox.getItemCount(); i++)
            if (gameBox.getItemAt(i).getId() == existing.getGameID()) gameBox.setSelectedIndex(i);
        for (int i = 0; i < teamButtons.length; i++)
            if (Tournament.TEAM_OPTIONS[i] == existing.getMaxTeams()) teamButtons[i].setSelected(true);
        for (int i = 0; i < formatButtons.length; i++)
            if (Tournament.BEST_OF_OPTIONS[i] == existing.getBestOf()) formatButtons[i].setSelected(true);

        LocalDateTime start = existing.getStartDateTime();
        if (start != null) {
            dateField.setRange(start.toLocalDate(), existing.getEndDate());
            int h = start.getHour();
            hourSpinner.setValue(h % 12 == 0 ? 12 : h % 12);
            minuteSpinner.setValue(start.getMinute());
            (h >= 12 ? pmBtn : amBtn).setSelected(true);
        }
        descArea.setText(existing.getDescription());   // needs Tournament.getDescription()
    }

    private void submit() {
        errorLabel.setText(" ");

        if (nameField.getText().trim().isEmpty()) {
            showError("Please enter a tournament name.");
            return;
        }
        Game game = (Game) gameBox.getSelectedItem();
        if (game == null || game.getId() == 0) {
            showError("Please select a game.");
            return;
        }
        int maxTeams = selected(teamButtons, Tournament.TEAM_OPTIONS);
        if (maxTeams == 0) { showError("Please select the maximum number of teams."); return; }
        int bestOf = selected(formatButtons, Tournament.BEST_OF_OPTIONS);
        if (bestOf == 0)   { showError("Please select a match format."); return; }
        if (dateField.getDate() == null) {
            showError("Please pick the tournament dates.");
            return;
        }
        if (dateField.getDate().isBefore(minDate()) && existing == null) {
            showError("Tournament date must be after today.");
            return;
        }

        Tournament t = new Tournament();
        if (existing != null) t.setTournamentID(existing.getTournamentID());
        t.setTournamentName(nameField.getText().trim());
        t.setGameID(game.getId());
        t.setMaxTeams(maxTeams);
        t.setBestOf(bestOf);
        t.setStartDateTime(readDateTime());
        t.setEndDate(dateField.getEndDate());
        t.setDescription(descArea.getText().trim());   // needs Tournament.setDescription(String)

        try {
            String error = (existing == null) ? service.create(t) : service.update(t);
            if (error != null) {
                showError(error);
                return;
            }
            onDone.run();
        } catch (SQLException ex) {
            showError("Database error: " + ex.getMessage());
        }
    }

    // ----------------------------------------------------------------- helpers

    private javax.swing.Timer noticeTimer;
    private JComponent notice;

    /** Shows the message in a box in the middle of the form so it cannot be missed; it fades after 3 s or on click. */
    private void showError(String message) {
        JRootPane root = SwingUtilities.getRootPane(this);
        if (root == null) {   // not on screen yet
            JOptionPane.showMessageDialog(this, message, "Notice", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JLayeredPane layer = root.getLayeredPane();
        hideNotice();

        JLabel text = new JLabel("<html><div style='text-align:center;width:300px;'>" + message + "</div></html>",
                SwingConstants.CENTER);
        text.setFont(new Font("Segoe UI", Font.BOLD, 15));
        text.setForeground(Theme.MAROON);

        JLabel icon = new JLabel("!", SwingConstants.CENTER) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.MAROON);
                g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        icon.setFont(new Font("Segoe UI", Font.BOLD, 18));
        icon.setForeground(Color.WHITE);
        icon.setPreferredSize(new Dimension(32, 32));
        JPanel iconRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        iconRow.setOpaque(false);
        iconRow.add(icon);

        JPanel box = new JPanel(new BorderLayout(0, 10)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0, 0, 0, 40));                       // soft shadow
                g2.fillRoundRect(3, 4, getWidth() - 4, getHeight() - 4, 18, 18);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth() - 4, getHeight() - 5, 18, 18);
                g2.setColor(Theme.MAROON);
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(1, 1, getWidth() - 6, getHeight() - 7, 18, 18);
                g2.dispose();
            }
        };
        box.setOpaque(false);
        box.setBorder(new EmptyBorder(18, 28, 22, 32));
        box.add(iconRow, BorderLayout.NORTH);
        box.add(text, BorderLayout.CENTER);

        box.setSize(box.getPreferredSize());   // the fixed-width text wraps, so nothing is cut

        // centre on the part of the form the user can actually see (the form sits in a scroll pane,
        // so its own centre can be far below the window); fall back to the window centre
        Rectangle vis = getVisibleRect();
        Point center = vis.isEmpty()
                ? new Point(layer.getWidth() / 2, layer.getHeight() / 2)
                : SwingUtilities.convertPoint(this, vis.x + vis.width / 2, vis.y + vis.height / 2, layer);
        int x = Math.max(8, Math.min(center.x - box.getWidth() / 2, layer.getWidth() - box.getWidth() - 8));
        int y = Math.max(8, Math.min(center.y - box.getHeight() / 2, layer.getHeight() - box.getHeight() - 8));
        box.setLocation(x, y);
        box.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        box.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { hideNotice(); }
        });

        notice = box;
        layer.add(box, JLayeredPane.POPUP_LAYER);
        layer.revalidate();
        layer.repaint();
        Toolkit.getDefaultToolkit().beep();

        noticeTimer = new javax.swing.Timer(3000, e -> hideNotice());
        noticeTimer.setRepeats(false);
        noticeTimer.start();
    }

    private void hideNotice() {
        if (noticeTimer != null) noticeTimer.stop();
        if (notice != null && notice.getParent() != null) {
            Container parent = notice.getParent();
            parent.remove(notice);
            parent.repaint();
        }
        notice = null;
    }

    private LocalDateTime readDateTime() {
        int h = (Integer) hourSpinner.getValue() % 12;      // 12 -> 0
        if (pmBtn.isSelected()) h += 12;
        int m = (Integer) minuteSpinner.getValue();
        return LocalDateTime.of(dateField.getDate(), LocalTime.of(h, m));
    }

    private static int selected(JRadioButton[] buttons, int[] values) {
        for (int i = 0; i < buttons.length; i++) if (buttons[i].isSelected()) return values[i];
        return 0;
    }

    private static JLabel label(String text, boolean required) {
        String html = "<html>" + text + (required
                ? " <font color='#C80000'>*</font>" : "") + "</html>";
        JLabel l = new JLabel(html);
        l.setFont(LABEL_FONT);
        l.setForeground(Color.BLACK);
        return l;
    }

    private static JLabel optionalLabel(String text) {
        JLabel l = new JLabel("<html>" + text + " <font color='#5A5A5A'>(optional)</font></html>");
        l.setFont(LABEL_FONT);
        l.setForeground(Color.BLACK);
        return l;
    }

    private static JRadioButton radio(String text, ButtonGroup group) {
        JRadioButton r = new JRadioButton(text);
        r.setOpaque(false);
        r.setFont(INPUT_FONT);
        r.setForeground(Color.BLACK);
        r.setFocusPainted(false);
        group.add(r);
        return r;
    }

    private static void styleField(JTextField f) {
        f.setFont(INPUT_FONT);
        f.setBackground(FIELD_BG);
        f.setForeground(Color.BLACK);
        f.setCaretColor(Color.BLACK);
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FIELD_LINE, 1, true), new EmptyBorder(0, 12, 0, 12)));
        f.setPreferredSize(new Dimension(200, 40));
    }

    // =========================================================== inner classes

    /** AM / PM choice: the selected one uses the same maroon and white text as the Create Tournament button. */
    private static class AmPmButton extends JToggleButton {
        AmPmButton(String text) {
            super(text);
            setFont(Theme.BOLD);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(48, 40));
            addChangeListener(e -> repaint());
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Color fill = isSelected() ? Theme.MAROON
                    : getModel().isRollover() ? new Color(0xE8, 0xE4, 0xDC) : FIELD_BG;
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            if (!isSelected()) {
                g2.setColor(FIELD_LINE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            }
            g2.setColor(isSelected() ? Color.WHITE : Color.BLACK);
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                    (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    /** Rounded background panel. */
    private static class RoundedPanel extends JPanel {
        private final Color bg;
        private final int arc;
        RoundedPanel(Color bg, int arc) { this.bg = bg; this.arc = arc; setOpaque(false); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
        @Override public void paint(Graphics g) {
            // clip children (the two column panels) to the rounded shape
            Graphics2D g2 = (Graphics2D) g.create();
            g2.clip(new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), arc, arc));
            super.paint(g2);
            g2.dispose();
        }
    }

    /** Text field that shows gray hint text while empty. */
    private static class PlaceholderField extends JTextField {
        private final String hint;
        PlaceholderField(String hint) { this.hint = hint; }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty()) paintHint(g, this, hint, getInsets());
        }
    }

    /** Text area that shows gray hint text while empty. */
    private static class PlaceholderArea extends JTextArea {
        private final String hint;
        PlaceholderArea(String hint) { this.hint = hint; }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty()) paintHint(g, this, hint, getInsets());
        }
    }

    private static void paintHint(Graphics g, JComponent comp, String hint, Insets in) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(HINT);
        g2.setFont(comp.getFont());
        FontMetrics fm = g2.getFontMetrics();
        int y = comp instanceof JTextArea
                ? in.top + fm.getAscent()
                : (comp.getHeight() - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(hint, in.left, y);
        g2.dispose();
    }

    /** "Pick the dates" field: click it to open the calendar and choose the first and last day. */
    private static class DatePickerField extends JPanel {
        private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("MMM d, yyyy");
        private final PlaceholderField display = new PlaceholderField("Pick start and end dates");
        private LocalDate start, end;

        DatePickerField() {
            setLayout(new BorderLayout());
            setBackground(FIELD_BG);
            setBorder(BorderFactory.createLineBorder(FIELD_LINE, 1, true));
            setPreferredSize(new Dimension(200, 40));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            display.setEditable(false);
            display.setFont(INPUT_FONT);
            display.setForeground(Color.BLACK);
            display.setBackground(FIELD_BG);
            display.setBorder(new EmptyBorder(0, 12, 0, 12));
            display.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            JLabel icon = new JLabel(new CalendarIcon());
            icon.setBorder(new EmptyBorder(0, 0, 0, 12));

            add(display, BorderLayout.CENTER);
            add(icon, BorderLayout.EAST);

            MouseAdapter open = new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { showPopup(); }
            };
            display.addMouseListener(open);
            icon.addMouseListener(open);
            addMouseListener(open);
        }

        /** First day (null when nothing is picked). */
        LocalDate getDate() { return start; }

        /** Last day (same as the first day for a one-day tournament). */
        LocalDate getEndDate() { return end == null ? start : end; }

        void setRange(LocalDate s, LocalDate e) {
            start = s;
            end = (e == null || s == null || e.isBefore(s)) ? s : e;
            if (start == null) display.setText("");
            else if (end.equals(start)) display.setText(start.format(FMT));
            else display.setText(start.format(FMT) + "  -  " + end.format(FMT));
        }

        private void showPopup() {
            JPopupMenu popup = new JPopupMenu();
            popup.setOpaque(false);
            popup.setBorder(BorderFactory.createEmptyBorder());
            popup.add(new CalendarPanel(start, end, minDate(),
                    (s, e) -> setRange(s, e),
                    () -> popup.setVisible(false)));
            popup.show(this, 0, getHeight() + 2);
        }
    }

    /** Month calendar styled like the design. Days before {@code min} are disabled. */
    private static class CalendarPanel extends JPanel {
        private static final Color FADED = new Color(200, 200, 200);

        private final LocalDate min;
        private final java.util.function.BiConsumer<LocalDate, LocalDate> onPick;
        private final Runnable onClose;
        private LocalDate pendingStart, pendingEnd;   // range clicked but not yet confirmed with Done
        private final JLabel rangeHint = new JLabel(" ");
        private YearMonth shown;

        private final JPanel grid = new JPanel(new GridLayout(0, 7, 0, 4));
        private final JLabel title = new JLabel("", SwingConstants.CENTER);
        private final NavButton prev = new NavButton("<");
        private final NavButton next = new NavButton(">");

        CalendarPanel(LocalDate selected, LocalDate selectedEnd, LocalDate min,
                      java.util.function.BiConsumer<LocalDate, LocalDate> onPick, Runnable onClose) {
            this.min = min;
            this.onPick = onPick;
            this.onClose = onClose;
            this.pendingStart = selected;
            this.pendingEnd = selectedEnd;
            this.shown = YearMonth.from(selected != null && !selected.isBefore(min) ? selected : min);

            setOpaque(false);
            setLayout(new BorderLayout(0, 8));
            setBorder(new EmptyBorder(16, 20, 12, 20));
            setPreferredSize(new Dimension(380, 360));

            // header: [<]  October 2026  [>]
            title.setFont(new Font("Segoe UI", Font.PLAIN, 15));
            title.setForeground(Color.BLACK);
            JPanel header = new JPanel(new BorderLayout());
            header.setOpaque(false);
            header.setBorder(BorderFactory.createCompoundBorder(
                    new MatteBorder(0, 0, 1, 0, new Color(235, 235, 235)),
                    new EmptyBorder(0, 0, 10, 0)));
            header.add(prev, BorderLayout.WEST);
            header.add(title, BorderLayout.CENTER);
            header.add(next, BorderLayout.EAST);
            add(header, BorderLayout.NORTH);

            grid.setOpaque(false);
            add(grid, BorderLayout.CENTER);

            // footer: [Done]
            JButton done = new Theme.Btn("Done", Theme.MAROON, Color.WHITE);
            done.addActionListener(e -> {
                if (pendingStart != null) onPick.accept(pendingStart, pendingEnd == null ? pendingStart : pendingEnd);
                onClose.run();
            });
            rangeHint.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            rangeHint.setForeground(new Color(110, 110, 110));
            JPanel footer = new JPanel(new BorderLayout());
            footer.setOpaque(false);
            footer.add(rangeHint, BorderLayout.CENTER);
            footer.add(done, BorderLayout.EAST);
            add(footer, BorderLayout.SOUTH);

            prev.addActionListener(e -> { shown = shown.minusMonths(1); rebuild(); });
            next.addActionListener(e -> { shown = shown.plusMonths(1); rebuild(); });
            rebuild();
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.setColor(new Color(225, 225, 225));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.dispose();
        }

        /** 1st click = first day, 2nd click = last day, a 3rd click starts a new range. */
        private void pick(LocalDate day) {
            if (pendingStart == null || pendingEnd != null) {
                pendingStart = day;
                pendingEnd = null;
            } else if (day.isBefore(pendingStart)) {
                pendingStart = day;
            } else {
                pendingEnd = day;
            }
        }

        private void updateHint() {
            DateTimeFormatter f = DateTimeFormatter.ofPattern("MMM d");
            if (pendingStart == null) rangeHint.setText("Click the first day of the tournament");
            else if (pendingEnd == null) rangeHint.setText("Start: " + pendingStart.format(f) + "  -  now click the last day");
            else {
                long days = java.time.temporal.ChronoUnit.DAYS.between(pendingStart, pendingEnd) + 1;
                rangeHint.setText(pendingStart.format(f) + " - " + pendingEnd.format(f)
                        + "  (" + days + (days == 1 ? " day)" : " days)"));
            }
        }

        private void rebuild() {
            title.setText(shown.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + shown.getYear());
            prev.setEnabled(shown.isAfter(YearMonth.from(min)));   // cannot browse into past months

            grid.removeAll();
            for (String n : new String[]{"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"}) {
                JLabel l = new JLabel(n, SwingConstants.CENTER);
                l.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                l.setForeground(new Color(130, 130, 130));
                l.setBorder(new EmptyBorder(6, 0, 6, 0));
                grid.add(l);
            }

            // faded days from the previous month (Sunday = first column)
            int offset = shown.atDay(1).getDayOfWeek().getValue() % 7;
            int prevLen = shown.minusMonths(1).lengthOfMonth();
            for (int i = 0; i < offset; i++) {
                JLabel l = new JLabel(String.valueOf(prevLen - offset + 1 + i), SwingConstants.CENTER);
                l.setFont(Theme.BASE);
                l.setForeground(FADED);
                grid.add(l);
            }

            LocalDate today = LocalDate.now();
            for (int d = 1; d <= shown.lengthOfMonth(); d++) {
                LocalDate day = shown.atDay(d);
                boolean allowed = !day.isBefore(min);                 // only dates after today
                boolean picked = day.equals(pendingStart) || day.equals(pendingEnd);
                boolean inRange = pendingStart != null && pendingEnd != null
                        && day.isAfter(pendingStart) && day.isBefore(pendingEnd);
                DayButton b = new DayButton(d, allowed, picked, inRange, day.equals(today));
                if (allowed) b.addActionListener(e -> { pick(day); rebuild(); });
                grid.add(b);
            }
            updateHint();
            grid.revalidate();
            grid.repaint();
        }

        /** Small rounded gray arrow button. */
        private static class NavButton extends JButton {
            NavButton(String text) {
                super(text);
                setFont(new Font("Segoe UI", Font.BOLD, 14));
                setForeground(Color.BLACK);
                setFocusPainted(false);
                setBorderPainted(false);
                setContentAreaFilled(false);
                setPreferredSize(new Dimension(32, 32));
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            }
            @Override public void setEnabled(boolean b) {
                super.setEnabled(b);
                setForeground(b ? Color.BLACK : FADED);
            }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isEnabled() ? new Color(238, 238, 238) : new Color(246, 246, 246));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        }

        /** One day cell: past days are visible but gray and not clickable; the picked day is filled maroon. */
        private static class DayButton extends JButton {
            private static final Color PAST = new Color(140, 140, 140);
            private static final Color RANGE = new Color(0xEE, 0xD5, 0xDA);   // light maroon between the two days
            private final boolean allowed, picked, inRange, today;

            DayButton(int day, boolean allowed, boolean picked, boolean inRange, boolean today) {
                super(String.valueOf(day));
                this.allowed = allowed;
                this.picked = picked;
                this.inRange = inRange;
                this.today = today;
                setFont(Theme.BASE);
                setFocusPainted(false);
                setBorderPainted(false);
                setContentAreaFilled(false);
                setEnabled(allowed);                               // disabled = cannot be clicked
                setCursor(allowed ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            }

            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int size = Math.min(getWidth(), getHeight()) - 4;
                int x = (getWidth() - size) / 2, y = (getHeight() - size) / 2;
                if (picked) {
                    g2.setColor(Theme.MAROON);
                    g2.fillRoundRect(x, y, size, size, 12, 12);
                } else if (inRange) {
                    g2.setColor(RANGE);
                    g2.fillRoundRect(x, y, size, size, 12, 12);
                } else if (today) {                                // thin ring so today is easy to spot
                    g2.setColor(PAST);
                    g2.drawRoundRect(x, y, size, size, 12, 12);
                }

                g2.setColor(picked ? Color.WHITE : allowed ? Color.BLACK : PAST);
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(),
                        (getWidth() - fm.stringWidth(getText())) / 2,
                        (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        }
    }

    /** Small calendar icon drawn in code (no image file needed). */
    private static class CalendarIcon implements Icon {
        public int getIconWidth() { return 22; }
        public int getIconHeight() { return 22; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.BLACK);
            g2.setStroke(new BasicStroke(1.6f));
            g2.drawRoundRect(x + 2, y + 4, 17, 15, 4, 4);
            g2.drawLine(x + 2, y + 9, x + 19, y + 9);
            g2.drawLine(x + 6, y + 2, x + 6, y + 5);
            g2.drawLine(x + 15, y + 2, x + 15, y + 5);
            g2.fillRect(x + 6, y + 12, 3, 2);
            g2.fillRect(x + 12, y + 12, 3, 2);
            g2.fillRect(x + 6, y + 15, 3, 2);
            g2.fillRect(x + 12, y + 15, 3, 2);
            g2.dispose();
        }
    }
}