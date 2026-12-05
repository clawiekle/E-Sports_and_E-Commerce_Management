package gui.team;

/** Display model for a game in the Team form's game dropdown. */
public class GameChoice {
    public final int id;
    public final String name;

    public GameChoice(int id, String name) {
        this.id = id;
        this.name = name;
    }

    @Override public String toString() { return name; }
}
