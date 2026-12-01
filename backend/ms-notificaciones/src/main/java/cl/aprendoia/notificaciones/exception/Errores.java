package cl.aprendoia.notificaciones.exception;

public final class Errores {
    private Errores() {}

    public static class NoEncontrado extends RuntimeException {
        public NoEncontrado(String m) { super(m); }
    }
    public static class Prohibido extends RuntimeException {
        public Prohibido(String m) { super(m); }
    }
    public static class NoDisponible extends RuntimeException {
        public NoDisponible(String m) { super(m); }
    }
}
