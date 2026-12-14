import service.ResultService;

import java.math.BigDecimal;

/** Database-free executable checks for result mark bounds and DECIMAL(5,2) precision. */
public final class ResultsValidationTest {

    private ResultsValidationTest() { }

    public static void main(String[] args) {
        accepts("0", true, "0.00");
        accepts("30", true, "30.00");
        accepts("0.01", true, "0.01");
        accepts("70", false, "70.00");
        accepts("69.95", false, "69.95");
        rejects(null, true);
        rejects("-0.01", true);
        rejects("30.01", true);
        rejects("-1", false);
        rejects("70.01", false);
        rejects("1.001", true);
        System.out.println("Result mark validation checks passed.");
    }

    private static void accepts(String value, boolean coursework, String expected) {
        BigDecimal actual = ResultService.validateMark(value == null ? null : new BigDecimal(value), coursework);
        if (!new BigDecimal(expected).equals(actual)) {
            throw new AssertionError("Expected " + expected + " but got " + actual);
        }
    }

    private static void rejects(String value, boolean coursework) {
        try {
            ResultService.validateMark(value == null ? null : new BigDecimal(value), coursework);
            throw new AssertionError("Expected rejection for " + value);
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }
}
