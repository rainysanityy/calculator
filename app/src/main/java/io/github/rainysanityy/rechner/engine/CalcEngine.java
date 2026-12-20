package io.github.rainysanityy.rechner.engine;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Rechenkern ohne Abhängigkeiten: eigener rekursiver Parser, exakte Dezimalarithmetik.
 *
 * Sicherheits-Eigenschaften:
 *  - kein eval, keine Script-Engine, keine Reflection
 *  - harte Grenzen für Eingabelänge, Schachtelungstiefe und Zahlengröße (kein DoS durch Eingaben)
 *  - Fehler werden nur als {@link CalcException} ohne Eingabedaten gemeldet
 *  - zustandslos: nichts wird gespeichert oder geloggt
 *
 * Grammatik:
 *   expr    := term (('+' | '-') term)*
 *   term    := unary (('×' | '÷') unary | implizite Multiplikation)*
 *   unary   := '-' unary | '√' unary | power
 *   power   := postfix ('^' unary)?
 *   postfix := primary ('%' | '!')*
 *   primary := zahl | '(' expr ')' | 'π' | 'e' | funktion primary
 *   funktion := sin | cos | tan | ln | log
 */
public final class CalcEngine {

    public static final int MAX_LENGTH = 256;
    private static final int MAX_DEPTH = 48;
    private static final int MAX_MAGNITUDE = 9999;      // |Zehnerexponent| eines Ergebnisses
    private static final int MAX_INT_EXPONENT = 999;
    private static final int MAX_FACTORIAL = 3000;    // exakte Potenzierung bis zu diesem Exponenten
    private static final int DISPLAY_DIGITS = 12;
    private static final MathContext MC = MathContext.DECIMAL128;
    private static final MathContext MC_SQRT = new MathContext(40, RoundingMode.HALF_EVEN);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal TWO = BigDecimal.valueOf(2);
    private static final BigDecimal FULL_CIRCLE = BigDecimal.valueOf(360);
    private static final BigDecimal PI = new BigDecimal("3.141592653589793238462643383279503");
    private static final BigDecimal EULER = new BigDecimal("2.718281828459045235360287471352662");
    private static final double LN10 = Math.log(10.0);
    private static final MathContext MC_DOUBLE = new MathContext(15, RoundingMode.HALF_EVEN);

    private final String s;
    private final boolean degrees;
    private int pos;
    private int depth;

    private CalcEngine(String s, boolean degrees) {
        this.s = s;
        this.degrees = degrees;
    }

    /** Wertet einen Ausdruck aus. Fehlende schließende Klammern am Ende werden toleriert. */
    public static BigDecimal evaluate(String expression) throws CalcException {
        return evaluate(expression, true);
    }

    /**
     * Wertet einen Ausdruck aus. Fehlende schließende Klammern am Ende werden toleriert.
     *
     * @param degrees true: Winkelfunktionen rechnen in Grad, false: im Bogenmaß
     */
    public static BigDecimal evaluate(String expression, boolean degrees) throws CalcException {
        if (expression == null) throw new CalcException(CalcException.Kind.SYNTAX);
        if (expression.length() > MAX_LENGTH) throw new CalcException(CalcException.Kind.TOO_LONG);
        CalcEngine p = new CalcEngine(normalize(expression), degrees);
        if (p.s.isEmpty()) throw new CalcException(CalcException.Kind.SYNTAX);
        BigDecimal v = p.expr();
        if (p.pos != p.s.length()) throw new CalcException(CalcException.Kind.SYNTAX);
        return v;
    }

    private static String normalize(String in) throws CalcException {
        StringBuilder sb = new StringBuilder(in.length());
        for (int i = 0; i < in.length(); i++) {
            char c = in.charAt(i);
            if (c >= 'a' && c <= 'z' && c != 'e') {
                if (in.startsWith("sin", i)) { sb.append('s'); i += 2; }
                else if (in.startsWith("cos", i)) { sb.append('c'); i += 2; }
                else if (in.startsWith("tan", i)) { sb.append('t'); i += 2; }
                else if (in.startsWith("log", i)) { sb.append('g'); i += 2; }
                else if (in.startsWith("ln", i)) { sb.append('l'); i += 1; }
                else throw new CalcException(CalcException.Kind.SYNTAX);
                continue;
            }
            switch (c) {
                case ' ': break;
                case '\u2212': sb.append('-'); break;          // −
                case '\u00D7': case '*': sb.append('*'); break; // ×
                case '\u00F7': case '/': sb.append('/'); break; // ÷
                case ',': sb.append('.'); break;
                case '\u221A': sb.append('r'); break;          // √
                case '\u03C0': sb.append('p'); break;          // π
                case 'e': case '!': sb.append(c); break;
                case '+': case '-': case '^': case '(': case ')': case '%': case '.': case 'E':
                    sb.append(c); break;
                default:
                    if (c >= '0' && c <= '9') sb.append(c);
                    else throw new CalcException(CalcException.Kind.SYNTAX);
            }
        }
        return sb.toString();
    }

    private char peek() {
        return pos < s.length() ? s.charAt(pos) : '\0';
    }

    private void enter() throws CalcException {
        if (++depth > MAX_DEPTH) throw new CalcException(CalcException.Kind.TOO_LONG);
    }

    private BigDecimal expr() throws CalcException {
        enter();
        BigDecimal v = term();
        while (true) {
            char c = peek();
            if (c == '+') { pos++; v = check(v.add(term(), MC)); }
            else if (c == '-') { pos++; v = check(v.subtract(term(), MC)); }
            else break;
        }
        depth--;
        return v;
    }

    private BigDecimal term() throws CalcException {
        BigDecimal v = unary();
        while (true) {
            char c = peek();
            if (c == '*') { pos++; v = check(v.multiply(unary(), MC)); }
            else if (c == '/') { pos++; v = divide(v, unary()); }
            else if (c == '(' || c == 'r' || c == 'p' || c == 'e' || isFunction(c)
                    || ((isDigit(c) || c == '.') && afterGroup())) {
                v = check(v.multiply(unary(), MC)); // implizite Multiplikation: 2(3), 2√9, (2)3
            } else break;
        }
        return v;
    }

    /** Eine Zahl darf nur direkt nach ')' oder '%' implizit multipliziert werden (nicht "1..2"). */
    private boolean afterGroup() {
        char prev = pos > 0 ? s.charAt(pos - 1) : '\0';
        return prev == ')' || prev == '%' || prev == '!' || prev == 'p' || prev == 'e';
    }

    private BigDecimal unary() throws CalcException {
        enter();
        BigDecimal v;
        char c = peek();
        if (c == '-') { pos++; v = unary().negate(); }
        else if (c == 'r') { pos++; v = sqrt(unary()); }
        else v = power();
        depth--;
        return v;
    }

    private BigDecimal power() throws CalcException {
        BigDecimal base = postfix();
        if (peek() == '^') {
            pos++;
            return pow(base, unary());
        }
        return base;
    }

    private BigDecimal postfix() throws CalcException {
        BigDecimal v = primary();
        while (true) {
            char c = peek();
            if (c == '%') { pos++; v = v.divide(HUNDRED, MC); }
            else if (c == '!') { pos++; v = factorial(v); }
            else break;
        }
        return v;
    }

    private BigDecimal primary() throws CalcException {
        char c = peek();
        if (c == '(') {
            pos++;
            BigDecimal v = expr();
            if (peek() == ')') pos++;
            else if (pos != s.length()) throw new CalcException(CalcException.Kind.SYNTAX);
            return v;
        }
        if (c == 'p') { pos++; return PI; }
        if (c == 'e') { pos++; return EULER; }
        if (isFunction(c)) {
            pos++;
            enter();
            BigDecimal arg = primary();
            depth--;
            return apply(c, arg);
        }
        return number();
    }

    private static boolean isFunction(char c) {
        return c == 's' || c == 'c' || c == 't' || c == 'l' || c == 'g';
    }

    private BigDecimal apply(char function, BigDecimal arg) throws CalcException {
        if (function == 'l' || function == 'g') {
            if (arg.signum() <= 0) throw new CalcException(CalcException.Kind.DOMAIN);
            // Mantisse und Zehnerexponent getrennt, damit auch sehr große Zahlen funktionieren
            int magnitude = arg.precision() - arg.scale() - 1;
            double mantissa = arg.scaleByPowerOfTen(-magnitude).doubleValue();
            double r = function == 'g'
                    ? Math.log10(mantissa) + magnitude
                    : Math.log(mantissa) + magnitude * LN10;
            return fromDouble(r);
        }
        double x = degrees
                ? Math.toRadians(arg.remainder(FULL_CIRCLE).doubleValue())
                : arg.doubleValue();
        if (Double.isNaN(x) || Double.isInfinite(x)) throw new CalcException(CalcException.Kind.DOMAIN);
        if (function == 's') return fromDouble(Math.sin(x));
        if (function == 'c') return fromDouble(Math.cos(x));
        if (Math.abs(Math.cos(x)) < 1e-12) throw new CalcException(CalcException.Kind.DOMAIN);
        return fromDouble(Math.tan(x));
    }

    private static BigDecimal fromDouble(double r) throws CalcException {
        if (Double.isNaN(r)) throw new CalcException(CalcException.Kind.DOMAIN);
        if (Double.isInfinite(r)) throw new CalcException(CalcException.Kind.OVERFLOW);
        if (Math.abs(r) < 1e-14) return BigDecimal.ZERO; // Rundungsrauschen, z. B. sin(180°)
        return new BigDecimal(r).round(MC_DOUBLE);
    }

    private static BigDecimal factorial(BigDecimal v) throws CalcException {
        BigDecimal stripped = v.stripTrailingZeros();
        if (stripped.signum() < 0 || stripped.scale() > 0) throw new CalcException(CalcException.Kind.DOMAIN);
        if (stripped.compareTo(BigDecimal.valueOf(MAX_FACTORIAL)) > 0) throw new CalcException(CalcException.Kind.OVERFLOW);
        int n = stripped.intValueExact();
        BigDecimal r = BigDecimal.ONE;
        for (int i = 2; i <= n; i++) r = r.multiply(BigDecimal.valueOf(i), MC);
        return check(r);
    }

    private BigDecimal number() throws CalcException {
        int start = pos;
        int digits = 0;
        while (isDigit(peek())) { pos++; digits++; }
        if (peek() == '.') {
            pos++;
            while (isDigit(peek())) { pos++; digits++; }
        }
        if (digits == 0) throw new CalcException(CalcException.Kind.SYNTAX);
        if (peek() == 'E') {
            int save = pos;
            pos++;
            if (peek() == '-' || peek() == '+') pos++;
            int expDigits = 0;
            while (isDigit(peek())) { pos++; expDigits++; }
            if (expDigits == 0 || expDigits > 4) { pos = save; throw new CalcException(CalcException.Kind.SYNTAX); }
        }
        try {
            return check(new BigDecimal(s.substring(start, pos), MC));
        } catch (NumberFormatException e) {
            throw new CalcException(CalcException.Kind.SYNTAX);
        }
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private static BigDecimal check(BigDecimal v) throws CalcException {
        if (v.signum() != 0) {
            long magnitude = (long) v.precision() - v.scale() - 1;
            if (magnitude > MAX_MAGNITUDE) throw new CalcException(CalcException.Kind.OVERFLOW);
            if (magnitude < -MAX_MAGNITUDE) return BigDecimal.ZERO;
        }
        return v;
    }

    private static BigDecimal divide(BigDecimal a, BigDecimal b) throws CalcException {
        if (b.signum() == 0) throw new CalcException(CalcException.Kind.DIV_BY_ZERO);
        return check(a.divide(b, MC));
    }

    private static BigDecimal pow(BigDecimal base, BigDecimal exp) throws CalcException {
        if (exp.signum() == 0) return BigDecimal.ONE;
        if (base.signum() == 0) {
            if (exp.signum() < 0) throw new CalcException(CalcException.Kind.DIV_BY_ZERO);
            return BigDecimal.ZERO;
        }
        BigDecimal stripped = exp.stripTrailingZeros();
        if (stripped.scale() <= 0 && stripped.abs().compareTo(BigDecimal.valueOf(MAX_INT_EXPONENT)) <= 0) {
            // Größenabschätzung vor der Rechnung, damit pow() nie riesige Zahlen erzeugt
            int n = stripped.intValueExact();
            double estimate = Math.abs(n) * Math.abs(Math.log10(base.abs().doubleValue() == 0 ? Double.MIN_VALUE : base.abs().doubleValue()));
            if (Double.isNaN(estimate) || estimate > MAX_MAGNITUDE) {
                if ((base.abs().compareTo(BigDecimal.ONE) > 0) == (n > 0)) throw new CalcException(CalcException.Kind.OVERFLOW);
                return BigDecimal.ZERO;
            }
            try {
                return check(base.pow(n, MC));
            } catch (ArithmeticException e) {
                throw new CalcException(CalcException.Kind.OVERFLOW);
            }
        }
        if (base.signum() < 0) throw new CalcException(CalcException.Kind.DOMAIN);
        double r = Math.pow(base.doubleValue(), exp.doubleValue());
        if (Double.isNaN(r)) throw new CalcException(CalcException.Kind.DOMAIN);
        if (Double.isInfinite(r)) throw new CalcException(CalcException.Kind.OVERFLOW);
        return new BigDecimal(r, MathContext.DECIMAL64).round(new MathContext(15));
    }

    private static BigDecimal sqrt(BigDecimal v) throws CalcException {
        if (v.signum() < 0) throw new CalcException(CalcException.Kind.DOMAIN);
        if (v.signum() == 0) return BigDecimal.ZERO;
        int magnitude = v.precision() - v.scale() - 1;
        BigDecimal x = BigDecimal.ONE.scaleByPowerOfTen(Math.floorDiv(magnitude, 2)).multiply(TWO);
        for (int i = 0; i < 64; i++) { // Newton-Verfahren, fest begrenzt
            BigDecimal next = x.add(v.divide(x, MC_SQRT), MC_SQRT).divide(TWO, MC_SQRT);
            if (next.compareTo(x) == 0) break;
            x = next;
        }
        return x.round(MC);
    }

    /**
     * Formatiert ein Ergebnis für Anzeige und Weiterrechnen: max. 12 signifikante Stellen,
     * Dezimalpunkt '.', Exponentialschreibweise (z. B. 1.5E15) nur bei sehr großen/kleinen Werten.
     */
    public static String format(BigDecimal value) {
        BigDecimal v = value.round(new MathContext(DISPLAY_DIGITS, RoundingMode.HALF_UP));
        if (v.signum() == 0) return "0";
        v = v.stripTrailingZeros();
        int magnitude = v.precision() - v.scale() - 1;
        if (magnitude >= -7 && magnitude < DISPLAY_DIGITS) {
            return v.toPlainString();
        }
        String digits = v.unscaledValue().abs().toString();
        StringBuilder sb = new StringBuilder();
        if (v.signum() < 0) sb.append('-');
        sb.append(digits.charAt(0));
        if (digits.length() > 1) sb.append('.').append(digits, 1, digits.length());
        sb.append('E').append(magnitude);
        return sb.toString();
    }
}
