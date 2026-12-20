package io.github.rainysanityy.rechner.engine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.util.Random;
import org.junit.Test;

public class CalcEngineTest {

    private static String calc(String expr) {
        try {
            return CalcEngine.format(CalcEngine.evaluate(expr));
        } catch (CalcException e) {
            return "!" + e.kind();
        }
    }

    @Test
    public void basics() {
        assertEquals("3", calc("1+2"));
        assertEquals("0.3", calc("0.1+0.2"));
        assertEquals("14", calc("2+3×4"));
        assertEquals("20", calc("(2+3)×4"));
        assertEquals("2.5", calc("10÷4"));
        assertEquals("0.333333333333", calc("1÷3"));
        assertEquals("-6", calc("2×−3"));
        assertEquals("3", calc("1,5+1,5"));
    }

    @Test
    public void powersRootsPercent() {
        assertEquals("-4", calc("−2^2"));
        assertEquals("512", calc("2^3^2"));
        assertEquals("0.5", calc("2^−1"));
        assertEquals("3", calc("√9"));
        assertEquals("1.41421356237", calc("√2"));
        assertEquals("1E50", calc("√1E100"));
        assertEquals("20", calc("200×10%"));
    }

    @Test
    public void implicitMultiplicationAndOpenParens() {
        assertEquals("14", calc("2(3+4)"));
        assertEquals("6", calc("2√9"));
        assertEquals("6", calc("(2)3"));
        assertEquals("9", calc("((1+2)×3"));
    }

    @Test
    public void errors() {
        assertEquals("!DIV_BY_ZERO", calc("1÷0"));
        assertEquals("!DOMAIN", calc("√−4"));
        assertEquals("!SYNTAX", calc(""));
        assertEquals("!SYNTAX", calc("1+"));
        assertEquals("!SYNTAX", calc("1..2"));
        assertEquals("!SYNTAX", calc("abc"));
        assertEquals("!OVERFLOW", calc("9^9^9"));
        assertEquals("!TOO_LONG", calc("(".repeat(200) + "1"));
        assertEquals("!TOO_LONG", calc("1".repeat(300)));
    }

    @Test
    public void formatting() {
        assertEquals("1E12", calc("999999999999+1"));
        assertEquals("123456789000", calc("123456789×1000"));
        assertEquals("0.0000001", calc("1÷1E7"));
        assertEquals("1E-9", calc("1÷1E9"));
    }

    @Test
    public void scientific() throws CalcException {
        assertEquals("0.5", calc("sin(30)"));
        assertEquals("0", calc("sin(180)"));
        assertEquals("1", calc("tan(45)"));
        assertEquals("!DOMAIN", calc("tan(90)"));
        assertEquals("0", CalcEngine.format(CalcEngine.evaluate("sin(π)", false)));
        assertEquals("1", calc("ln(e)"));
        assertEquals("3", calc("log(1000)"));
        assertEquals("!DOMAIN", calc("ln(0)"));
        assertEquals("6.28318530718", calc("2π"));
        assertEquals("120", calc("5!"));
        assertEquals("!DOMAIN", calc("2.5!"));
        assertEquals("!OVERFLOW", calc("9!!"));
        assertEquals("0.25", calc("sin(30)^2"));
        assertEquals("!SYNTAX", calc("foo"));
    }

    @Test
    public void displayFormat() {
        assertEquals("1.234.567,891", DisplayFormat.localize("1234567.891", ',', '.', true));
        assertEquals("1234567,891", DisplayFormat.localize("1234567.891", ',', '.', false));
        assertEquals("1E1000", DisplayFormat.localize("1E1000", ',', '.', true));
        assertEquals("1.000+2.000×3", DisplayFormat.localize("1000+2000×3", ',', '.', true));
    }

    /** Beliebige Eingaben dürfen nie etwas anderes als eine CalcException auslösen. */
    @Test
    public void fuzzNeverCrashes() {
        String[] tokens = {"0", "1", "2", "3", "4", "5", "6", "7", "8", "9", ".", "+", "−", "×", "÷", "^",
                "(", ")", "%", "√", "E", "sin(", "cos(", "tan(", "ln(", "log(", "π", "e", "!", "l"};
        Random random = new Random(42);
        for (int i = 0; i < 100_000; i++) {
            StringBuilder sb = new StringBuilder();
            int n = random.nextInt(40);
            for (int j = 0; j < n; j++) sb.append(tokens[random.nextInt(tokens.length)]);
            try {
                DisplayFormat.localize(sb.toString(), ',', '.', true);
                CalcEngine.format(CalcEngine.evaluate(sb.toString(), i % 2 == 0));
            } catch (CalcException expected) {
                // ok
            } catch (Throwable t) {
                fail("Absturz bei Eingabe: " + sb + " -> " + t);
            }
        }
    }
}
