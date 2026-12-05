package interface_adapter.analysis.rank_item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** What the analysis screen shows: the ranked rows plus a status or error message. */
public final class RankItemState {
    private List<RankItemRow> rows = Collections.emptyList();
    private String message = "";
    private boolean error;

    public List<RankItemRow> getRows() { return rows; }
    public String getMessage() { return message; }
    public boolean isError() { return error; }

    /** Replaces the rows, keeping a read-only copy. */
    public void setRows(List<RankItemRow> newRows) {
        rows = Collections.unmodifiableList(new ArrayList<>(newRows));
    }

    /** Shows an informational message. */
    public void succeed(String newMessage) {
        message = newMessage == null ? "" : newMessage;
        error = false;
    }

    /** Shows an error message. The rows are left as they were. */
    public void fail(String newMessage) {
        message = newMessage == null ? "" : newMessage;
        error = true;
    }
}
