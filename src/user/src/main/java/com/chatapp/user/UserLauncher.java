package com.chatapp.user;

/**
 * Main class of the shaded user.jar. A jar whose main class extends {@code Application} stops with
 * "JavaFX runtime components are missing" when JavaFX is on the class path, so this plain class starts it.
 */
public final class UserLauncher {

    private UserLauncher() {
    }

    public static void main(String[] args) {
        UserApp.main(args);
    }
}
