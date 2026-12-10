package gui.tournament;

import gui.team.TeamActionsRenderer;

import javax.swing.*;
import javax.swing.table.TableCellRenderer;
import java.awt.*;

/**
 * Edit / delete buttons in the Actions column of the tournament list. It draws exactly what
 * Team Management draws (gui.team.TeamActionsRenderer), so both tables have the same buttons.
 */
public class ActionCellRenderer implements TableCellRenderer {

    private final TeamActionsRenderer buttons = new TeamActionsRenderer();

    @Override
    public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                   boolean focus, int row, int col) {
        return buttons.getTableCellRendererComponent(t, v, sel, focus, row, col);
    }
}