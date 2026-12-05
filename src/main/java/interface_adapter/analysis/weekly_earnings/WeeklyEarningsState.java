package interface_adapter.analysis.weekly_earnings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** What the weekly earnings screen shows: the week, its days, total, change, and a status or error message. */
public final class WeeklyEarningsState {
    private String weekLabel = "";
    private List<WeeklyEarningsRow> rows = Collections.emptyList();
    private String total = "";
    private String change = "";
    private String message = "";
    private boolean error;

    public String getWeekLabel() { return weekLabel; }
    public List<WeeklyEarningsRow> getRows() { return rows; }
    public String getTotal() { return total; }
    public String getChange() { return change; }
    public String getMessage() { return message; }
    public boolean isError() { return error; }

    /** Replaces the whole report, keeping a read-only copy of the rows. */
    public void setReport(String newWeekLabel, List<WeeklyEarningsRow> newRows, String newTotal, String newChange) {
        weekLabel = newWeekLabel;
        rows = Collections.unmodifiableList(new ArrayList<>(newRows));
        total = newTotal;
        change = newChange;
    }

    /** Shows an informational message. */
    public void succeed(String newMessage) {
        message = newMessage == null ? "" : newMessage;
        error = false;
    }

    /** Shows an error message. The report is left as it was. */
    public void fail(String newMessage) {
        message = newMessage == null ? "" : newMessage;
        error = true;
    }
}
