package gui.team;

import gui.StatusPill;

import javax.swing.*;
import javax.swing.table.TableCellRenderer;
import java.awt.*;

/** Active / Inactive in the team table, drawn with the shared StatusPill (green / red). */
public class TeamStatusRenderer implements TableCellRenderer {
    private final TableCellRenderer pill = StatusPill.renderer(new Color(0xCE, 0xCD, 0xC8));

    @Override public Component getTableCellRendererComponent(JTable table, Object value,
                                                             boolean selected, boolean focus, int row, int column) {
        return pill.getTableCellRendererComponent(table, value, selected, focus, row, column);
    }
}