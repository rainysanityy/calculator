package io.github.rainysanityy.rechner.engine;

/** Kontrollierter Fehler des Rechenkerns. Enthält bewusst keine Eingabedaten. */
public final class CalcException extends Exception {

    public enum Kind { SYNTAX, DIV_BY_ZERO, DOMAIN, OVERFLOW, TOO_LONG }

    private final Kind kind;

    public CalcException(Kind kind) {
        super(kind.name(), null, false, false); // kein Stacktrace, keine Suppression
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
