package io.github.raherinjaka.platformer.persistence;

/** Erreur d'accès à la base de données (fichier inaccessible, SQL refusé, base trop récente). */
public final class DatabaseException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }

    public DatabaseException(String message) {
        super(message);
    }
}
