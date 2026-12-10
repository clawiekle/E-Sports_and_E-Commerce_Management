package gui.team;

import database.TeamManagementDAO;
import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/** Supplies team records and column values to the Team Management JTable. */
public class TeamTableModel extends AbstractTableModel {
    private final String[] columns = {"Team ID", "Team Name", "Game", "# of Players", "Status", "Actions"};
    private List<TeamManagementDAO.TeamData> rows = new ArrayList<>();

    @Override public int getRowCount() { return rows.size(); }
    @Override public int getColumnCount() { return columns.length; }
    @Override public String getColumnName(int column) { return columns[column]; }

    @Override public Object getValueAt(int row, int column) {
        TeamManagementDAO.TeamData team = rows.get(row);
        switch (column) {
            case 0: return "TEAM-" + String.format("%04d", team.id);
            case 1: return team.name;
            case 2: return team.gameName;
            case 3: return team.playerCount;
            case 4: return team.status;
            default: return "actions";
        }
    }

    public TeamManagementDAO.TeamData getTeamAt(int row) { return rows.get(row); }
    public void setRows(List<TeamManagementDAO.TeamData> teams) {
        rows = teams == null ? new ArrayList<>() : new ArrayList<>(teams);
        fireTableDataChanged();
    }
}
