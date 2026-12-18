package com.chatapp.admin;

import com.chatapp.admin.db.Db;
import com.chatapp.admin.model.AdminUser;
import com.chatapp.admin.net.KickClient;
import com.chatapp.common.config.AppConfig;

/** The signed-in admin, the database pool and the ChatServer client of this AdminApp run. */
public final class AdminSession {

    private static Db db;
    private static KickClient kickClient;
    private static AdminUser admin;

    private AdminSession() {
    }

    /** The pool, opened from {@code config.properties} on first use. */
    public static synchronized Db db() {
        if (db == null) {
            db = Db.fromConfig(AppConfig.load());
        }
        return db;
    }

    /** Tests use their own pool (a throw-away schema). */
    public static synchronized void useDb(Db testDb) {
        db = testDb;
    }

    /** ADMIN_KICK to ChatServer, from {@code config.properties} on first use. */
    public static synchronized KickClient kickClient() {
        if (kickClient == null) {
            kickClient = KickClient.fromConfig(AppConfig.load());
        }
        return kickClient;
    }

    /** Tests point it at a fake server, or at a closed port. */
    public static synchronized void useKickClient(KickClient testClient) {
        kickClient = testClient;
    }

    public static AdminUser admin() {
        return admin;
    }

    public static boolean signedIn() {
        return admin != null;
    }

    public static void signIn(AdminUser user) {
        admin = user;
    }

    public static void signOut() {
        admin = null;
    }

    /** Closes the pool when the app exits. */
    public static synchronized void close() {
        if (db != null) {
            db.close();
            db = null;
        }
        admin = null;
    }
}
