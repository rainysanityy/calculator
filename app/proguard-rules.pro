# Die App loggt nichts. Falls doch einmal ein Log-Aufruf hineinrutscht, wird er im Release entfernt.
-assumenosideeffects class android.util.Log {
    public static *** v(...);
    public static *** d(...);
    public static *** i(...);
    public static *** w(...);
    public static *** e(...);
}
