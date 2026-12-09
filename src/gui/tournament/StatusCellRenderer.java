package gui.tournament;

import gui.StatusPill;

import javax.swing.*;
import javax.swing.table.TableCellRenderer;
import java.awt.*;

/** Status column of the tournament list: the shared StatusPill (same look in every management). */
public class StatusCellRenderer implements TableCellRenderer {

    private final TableCellRenderer pill = StatusPill.renderer(TournamentPanel.SELECT_GRAY);

    /** Text colour of a status pill. */
    static Color colorFor(String status) { return StatusPill.colors(status)[1]; }

    /** Fill colour of a status pill. */
    static Color fillFor(String status) { return StatusPill.colors(status)[0]; }

    @Override
    public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int row, int col) {
        return pill.getTableCellRendererComponent(t, v, sel, focus, row, col);
    }
}