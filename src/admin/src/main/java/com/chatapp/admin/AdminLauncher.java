package com.chatapp.admin;

/**
 * Main class of the shaded admin.jar. A jar whose main class extends {@code Application} stops with
 * "JavaFX runtime components are missing" when JavaFX is on the class path, so this plain class starts it.
 */
public final class AdminLauncher {

    private AdminLauncher() {
    }

    public static void main(String[] args) {
        AdminApp.main(args);
    }
}
