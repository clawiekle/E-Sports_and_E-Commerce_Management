package protocol;

import database.ActivityDAO;
import database.GameDAO;
import database.TournamentDAO;
import dsa.SinglyLinkedList;
import model.Team;
import model.Tournament;

import java.sql.SQLException;
import java.time.LocalDateTime;

public class TournamentService {

    private final TournamentDAO tournamentDAO = new TournamentDAO();
    private final GameDAO gameDAO = new GameDAO();
    private final ActivityDAO activityDAO = new ActivityDAO();

    /** Starts every tournament whose scheduled date/time has arrived. Safe to call often. */
    public void syncStatuses() throws SQLException {
        tournamentDAO.startDueTournaments(LocalDateTime.now());
    }

    public SinglyLinkedList getAll(String search) throws SQLException {
        syncStatuses();
        return tournamentDAO.getAll(search == null ? "" : search.trim());
    }

    public Tournament getById(int id) throws SQLException {
        syncStatuses();
        return tournamentDAO.getById(id);
    }

    public SinglyLinkedList getGames() throws SQLException {
        return gameDAO.getAll();
    }

    // ------------------------------------------------------------------- CRUD

    public String create(Tournament t) throws SQLException {
        t.setTournamentName(clean(t.getTournamentName()));
        String error = validate(t);
        if (error != null) return error;
        tournamentDAO.add(t);
        activityDAO.log("Tournament \"" + t.getTournamentName() + "\" was created");
        return null;
    }

    public String update(Tournament t) throws SQLException {
        syncStatuses();
        Tournament current = tournamentDAO.getById(t.getTournamentID());
        if (current == null) return "This tournament no longer exists.";
        if (current.hasBegun()) return "This tournament has already begun and can no longer be edited.";

        t.setTournamentName(clean(t.getTournamentName()));
        String error = validate(t);
        if (error != null) return error;
        if (current.getGameID() != t.getGameID() && current.getRegisteredTeams() > 0) {
            return "Remove the registered teams before changing the game.";
        }
        if (t.getMaxTeams() < current.getRegisteredTeams()) {
            return "Maximum teams cannot be lower than the " + current.getRegisteredTeams()
                    + " team(s) already registered.";
        }
        tournamentDAO.update(t);
        activityDAO.log("Tournament \"" + t.getTournamentName() + "\" was updated");
        return null;
    }

    public String delete(Tournament t) throws SQLException {
        syncStatuses();
        Tournament current = tournamentDAO.getById(t.getTournamentID());
        if (current == null) return null; // already gone
        if (current.getStatus() == Tournament.Status.ONGOING) {
            return "This tournament is ongoing and cannot be deleted until it is completed.";
        }
        tournamentDAO.delete(t.getTournamentID());
        activityDAO.log("Tournament \"" + t.getTournamentName() + "\" was deleted");
        return null;
    }

    /** Starts an upcoming tournament immediately instead of waiting for its schedule. */
    public String startNow(Tournament t) throws SQLException {
        syncStatuses();
        Tournament current = tournamentDAO.getById(t.getTournamentID());
        if (current == null) return "This tournament no longer exists.";
        if (current.getStatus() != Tournament.Status.UPCOMING) return "Only an upcoming tournament can be started.";
        if (current.getRegisteredTeams() < 2) return "Add at least 2 teams before starting the tournament.";
        tournamentDAO.startNow(current.getTournamentID(), LocalDateTime.now().withNano(0));
        activityDAO.log("Tournament \"" + current.getTournamentName() + "\" was started");
        return null;
    }

    private String validate(Tournament t) throws SQLException {
        String name = t.getTournamentName();
        if (name.isEmpty()) return "Tournament name is required.";
        if (name.length() > 50) return "Tournament name must be 50 characters or less.";
        if (t.getGameID() <= 0) return "Please select a game.";
        if (!contains(Tournament.TEAM_OPTIONS, t.getMaxTeams())) return "Maximum teams must be 4, 8 or 16.";
        if (!contains(Tournament.BEST_OF_OPTIONS, t.getBestOf())) return "Match format must be Best of 1, 3 or 5.";
        if (t.getStartDateTime() == null) return "Tournament date is required.";
        if (!t.getStartDateTime().isAfter(LocalDateTime.now().plusHours(Tournament.MATCH_LEAD_HOURS)))
            return "The tournament must start at least " + Tournament.MATCH_LEAD_HOURS
                    + " hours from now so teams can register before matches are created.";
        if (t.getEndDate().isBefore(t.getStartDateTime().toLocalDate())) return "The end date cannot be before the start date.";
        if (tournamentDAO.nameExists(name, t.getTournamentID())) return "A tournament with that name already exists.";
        return null;
    }

    // ------------------------------------------------------------------ teams

    public SinglyLinkedList getTeams(Tournament t) throws SQLException {
        return tournamentDAO.getTeams(t.getTournamentID());
    }

    public SinglyLinkedList getAvailableTeams(Tournament t) throws SQLException {
        return tournamentDAO.getAvailableTeams(t.getTournamentID(), t.getGameID());
    }

    public String addTeam(Tournament t, Team team) throws SQLException {
        syncStatuses();
        Tournament current = tournamentDAO.getById(t.getTournamentID());
        if (current == null) return "This tournament no longer exists.";
        if (current.hasBegun()) return "The tournament has already begun; teams can no longer be changed.";
        if (team.getGameID() != current.getGameID()) return "That team plays a different game.";
        if (current.getRegisteredTeams() >= current.getMaxTeams()) return "The tournament is already full.";
        SinglyLinkedList registeredTeams = tournamentDAO.getTeams(current.getTournamentID());
        for (int i = 0; i < registeredTeams.size(); i++) {
            Team registered = (Team) registeredTeams.get(i);
            if (registered.getTeamID() == team.getTeamID()) return "That team is already registered.";
        }
        tournamentDAO.addTeam(current.getTournamentID(), team.getTeamID());
        activityDAO.log("Team \"" + team.getTeamName() + "\" joined \"" + current.getTournamentName() + "\"");
        return null;
    }

    public String removeTeam(Tournament t, Team team) throws SQLException {
        syncStatuses();
        Tournament current = tournamentDAO.getById(t.getTournamentID());
        if (current == null) return "This tournament no longer exists.";
        if (current.hasBegun()) return "The tournament has already begun; teams can no longer be changed.";
        tournamentDAO.removeTeam(current.getTournamentID(), team.getTeamID());
        activityDAO.log("Team \"" + team.getTeamName() + "\" left \"" + current.getTournamentName() + "\"");
        return null;
    }

    private static String clean(String s) { return s == null ? "" : s.trim(); }

    private static boolean contains(int[] options, int value) {
        for (int o : options) if (o == value) return true;
        return false;
    }
}