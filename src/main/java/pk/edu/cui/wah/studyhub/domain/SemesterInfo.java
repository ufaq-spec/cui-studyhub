package pk.edu.cui.wah.studyhub.domain;

/** A student's semester and how we got it. rank: 0 = unknown, 1-8 = semester, 9 = graduate. */
public class SemesterInfo {
    public String status;   // CALCULATED, OVERRIDDEN, GRADUATED or UNVERIFIED
    public int rank;

    public SemesterInfo(String status, int rank) {
        this.status = status;
        this.rank = rank;
    }

    public boolean isVerified() { return !status.equals("UNVERIFIED"); }

    /** Semester whose courses we show first (graduates -> 8, unknown -> 1). */
    public int courseSemester() {
        if (rank <= 0) return 1;
        return rank > 8 ? 8 : rank;
    }

    public String label() {
        String name = rank == 9 ? "Graduate" : "Semester " + rank;
        if (status.equals("UNVERIFIED")) return "Semester unverified";
        if (status.equals("OVERRIDDEN")) return name + " (set by teacher)";
        return name;
    }
}
