package use_case.analysis.rank_item;

/** Output boundary for the rank items use case. */
public interface RankItemOutputBoundary {
    /** Shows the ranking. */
    void prepareSuccessView(RankItemOutputData outputData);

    /** Shows why the ranking could not be made. */
    void prepareFailView(String errorMessage);
}
