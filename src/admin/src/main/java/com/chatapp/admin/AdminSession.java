package com.chatapp.admin;

import com.chatapp.admin.db.Db;
import com.chatapp.admin.model.AdminUser;
import com.chatapp.common.config.AppConfig;

/** The signed-in admin and the database pool of this AdminApp run. */
public final class AdminSession {

    private static Db db;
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
