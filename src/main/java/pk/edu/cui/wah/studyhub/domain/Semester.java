package pk.edu.cui.wah.studyhub.domain;

import pk.edu.cui.wah.studyhub.util.Check;

import java.time.LocalDate;

/**
 * Works out a student's semester from the registration number, e.g. SP26-BCS-014 = Spring 2026.
 * It is only a guess (it cannot know about a freeze or a repeated term), so a teacher can override it.
 */
public class Semester {
    public static LocalDate testDate = null;          // set only by tests
    static final int SPRING_MONTH = 2, FALL_MONTH = 8;

    public static boolean isValidReg(String reg) { return termOf(reg) > 0; }

    /** "sp26-bcs-014" -> "SP26" */
    public static String batch(String reg) { return reg.trim().toUpperCase().substring(0, 4); }

    /** Term number (Spring 2026 = 4052, Fall 2026 = 4053), or -1 if this is not a registration number. */
    static int termOf(String reg) {
        if (reg == null) return -1;
        String[] p = reg.trim().toUpperCase().split("-");
        if (p.length != 3 || p[0].length() != 4 || p[1].length() < 2 || !Check.isDigits(p[2])) return -1;
        String season = p[0].substring(0, 2);
        String yy = p[0].substring(2);
        if (!Check.isDigits(yy) || !(season.equals("FA") || season.equals("SP"))) return -1;
        int year = 2000 + Integer.parseInt(yy);
        return season.equals("FA") ? year * 2 + 1 : year * 2;
    }

    static int currentTerm() {
        LocalDate d = testDate != null ? testDate : LocalDate.now();
        int year = d.getYear(), month = d.getMonthValue();
        if (month >= FALL_MONTH) return year * 2 + 1;
        if (month >= SPRING_MONTH) return year * 2;
        return (year - 1) * 2 + 1;                     // January still belongs to last Fall
    }

    public static LocalDate today() { return testDate != null ? testDate : LocalDate.now(); }

    public static SemesterInfo describe(String reg, Integer override) {
        if (override != null) return new SemesterInfo("OVERRIDDEN", override);
        int term = termOf(reg);
        if (term < 0 || term > currentTerm()) return new SemesterInfo("UNVERIFIED", 0);   // typo or future batch
        int n = currentTerm() - term + 1;
        if (n > 8) return new SemesterInfo("GRADUATED", 9);
        return new SemesterInfo("CALCULATED", n);
    }
}
