
package com.apts.gymbuddy.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "GymBuddy.db";
    private static final int DATABASE_VERSION = 1;

    public static final int STARTING_POINTS = 6000;
    public static final int SESSION_COST = 10;
    public static final int TOTAL_SESSIONS = 6;
    public static final int MINIMUM_MEMBERS = 3;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        // USER ACCOUNTS
        db.execSQL("CREATE TABLE users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "full_name TEXT NOT NULL," +
                "username TEXT NOT NULL UNIQUE," +
                "password TEXT NOT NULL," +
                "phone TEXT," +
                "age INTEGER," +
                "role TEXT NOT NULL," +
                "specialty TEXT," +
                "points INTEGER DEFAULT 0," +
                "active INTEGER DEFAULT 1)");

        // GYM CLASSES
        db.execSQL("CREATE TABLE classes (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "class_name TEXT NOT NULL," +
                "description TEXT," +
                "cost INTEGER NOT NULL," +
                "specialty TEXT NOT NULL," +
                "trainer_id INTEGER," +
                "status TEXT DEFAULT 'Not Started'," +
                "session_count INTEGER DEFAULT 0," +
                "active INTEGER DEFAULT 1," +
                "FOREIGN KEY(trainer_id) REFERENCES users(id))");

        // MEMBER ENROLLMENTS
        db.execSQL("CREATE TABLE enrollments (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "member_id INTEGER NOT NULL," +
                "class_id INTEGER NOT NULL," +
                "enrollment_date TEXT DEFAULT CURRENT_TIMESTAMP," +
                "active INTEGER DEFAULT 1," +
                "FOREIGN KEY(member_id) REFERENCES users(id)," +
                "FOREIGN KEY(class_id) REFERENCES classes(id))");

        // CLASS SESSIONS
        db.execSQL("CREATE TABLE class_sessions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "class_id INTEGER NOT NULL," +
                "session_number INTEGER NOT NULL," +
                "completed INTEGER DEFAULT 0," +
                "UNIQUE(class_id, session_number)," +
                "FOREIGN KEY(class_id) REFERENCES classes(id))");

        // ATTENDANCE
        db.execSQL("CREATE TABLE attendance (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "enrollment_id INTEGER NOT NULL," +
                "session_id INTEGER NOT NULL," +
                "status TEXT NOT NULL," +
                "attendance_date TEXT DEFAULT CURRENT_TIMESTAMP," +
                "UNIQUE(enrollment_id, session_id)," +
                "FOREIGN KEY(enrollment_id) REFERENCES enrollments(id)," +
                "FOREIGN KEY(session_id) REFERENCES class_sessions(id))");

        // CREDIT POINT TRANSACTIONS
        db.execSQL("CREATE TABLE transactions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "user_id INTEGER NOT NULL," +
                "amount INTEGER NOT NULL," +
                "transaction_type TEXT NOT NULL," +
                "description TEXT," +
                "transaction_date TEXT DEFAULT CURRENT_TIMESTAMP," +
                "FOREIGN KEY(user_id) REFERENCES users(id))");

        insertDefaultClasses(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db,
                          int oldVersion, int newVersion) {
        // Add database migration instructions when needed.
    }

    // ==========================================
    // DEFAULT GYM CLASSES
    // ==========================================

    private void insertDefaultClasses(SQLiteDatabase db) {

        insertClassRecord(db, "Hatha Yoga",
                "Hatha Yoga focuses on physical postures and breathing techniques to improve flexibility, balance, core strength and relaxation.",
                2900, "Hatha Yoga");

        insertClassRecord(db, "Boxing Fundamentals",
                "An introductory boxing course covering stance, footwork, punches, defensive movements and coordination.",
                4500, "Boxing Fundamentals");

        insertClassRecord(db, "Zumba Fitness",
                "A high-energy fitness program combining Latin and international music with dance and aerobic exercise.",
                2500, "Zumba Fitness");
    }

    private void insertClassRecord(SQLiteDatabase db,
                                   String name,
                                   String description,
                                   int cost,
                                   String specialty) {

        ContentValues values = new ContentValues();
        values.put("class_name", name);
        values.put("description", description);
        values.put("cost", cost);
        values.put("specialty", specialty);

        db.insert("classes", null, values);
    }

    // ==========================================
    // MEMBER REGISTRATION
    // ==========================================

    public boolean registerMember(String fullName,
                                  String username,
                                  String password,
                                  String phone,
                                  int age) {

        if (fullName.trim().isEmpty() ||
                username.trim().isEmpty() ||
                password.length() < 6 ||
                age < 18) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();

        try {

            ContentValues values = new ContentValues();
            values.put("full_name", fullName);
            values.put("username", username);
            values.put("password", password);
            values.put("phone", phone);
            values.put("age", age);
            values.put("role", "Member");
            values.put("points", STARTING_POINTS);

            long userId = db.insert("users", null, values);

            if (userId == -1) {
                return false;
            }

            addTransaction(db, (int) userId, STARTING_POINTS,
                    "INITIAL", "Starting credit points");

            db.setTransactionSuccessful();
            return true;

        } finally {
            db.endTransaction();
        }
    }

    // ==========================================
    // TRAINER MANAGEMENT
    // ==========================================

    public boolean addTrainer(String fullName,
                              String username,
                              String password,
                              String specialty) {

        if (fullName.trim().isEmpty() ||
                username.trim().isEmpty() ||
                password.length() < 6 ||
                specialty == null) {
            return false;
        }

        if (!specialty.equals("Hatha Yoga") &&
                !specialty.equals("Boxing Fundamentals") &&
                !specialty.equals("Zumba Fitness")) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();

        try {

            ContentValues values = new ContentValues();
            values.put("full_name", fullName);
            values.put("username", username);
            values.put("password", password);
            values.put("role", "Trainer");
            values.put("specialty", specialty);
            values.put("points", 0);

            long trainerId = db.insert("users", null, values);

            if (trainerId == -1) {
                return false;
            }

            // Automatically assign trainer to matching unassigned classes.
            ContentValues assignment = new ContentValues();
            assignment.put("trainer_id", (int) trainerId);

            db.update("classes", assignment,
                    "specialty=? AND trainer_id IS NULL AND active=1",
                    new String[]{specialty});

            db.setTransactionSuccessful();
            return true;

        } finally {
            db.endTransaction();
        }
    }

    public boolean deactivateTrainer(int trainerId) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("active", 0);

        return db.update("users", values,
                "id=? AND role='Trainer'",
                new String[]{String.valueOf(trainerId)}) > 0;
    }

    public Cursor getAllTrainers() {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT * FROM users WHERE role='Trainer' AND active=1",
                null);
    }

    // ==========================================
    // LOGIN
    // ==========================================

    // Admin credentials are checked separately:
    // Username: admin
    // Password: p@sword

    public Cursor login(String username, String password) {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT * FROM users " +
                        "WHERE username=? AND password=? AND active=1",
                new String[]{username, password});
    }

    // ==========================================
    // CLASS MANAGEMENT
    // ==========================================

    public boolean addGymClass(String name,
                               String description,
                               int cost,
                               String specialty) {

        SQLiteDatabase db = getWritableDatabase();

        if (cost <= 0 || name.trim().isEmpty()) {
            return false;
        }

        Cursor trainer = db.rawQuery(
                "SELECT id FROM users " +
                        "WHERE specialty=? AND role='Trainer' AND active=1 LIMIT 1",
                new String[]{specialty});

        int trainerId = -1;

        if (trainer.moveToFirst()) {
            trainerId = trainer.getInt(0);
        }

        trainer.close();

        ContentValues values = new ContentValues();
        values.put("class_name", name);
        values.put("description", description);
        values.put("cost", cost);
        values.put("specialty", specialty);

        if (trainerId != -1) {
            values.put("trainer_id", trainerId);
        }

        return db.insert("classes", null, values) != -1;
    }

    public boolean updateGymClass(int classId,
                                  String name,
                                  String description,
                                  int cost,
                                  String specialty) {

        if (name.trim().isEmpty() || cost <= 0) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("class_name", name);
        values.put("description", description);
        values.put("cost", cost);
        values.put("specialty", specialty);

        return db.update("classes", values,
                "id=? AND active=1",
                new String[]{String.valueOf(classId)}) > 0;
    }

    public boolean cancelGymClass(int classId) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("active", 0);

        return db.update("classes", values,
                "id=? AND active=1",
                new String[]{String.valueOf(classId)}) > 0;
    }

    public Cursor getAvailableClasses() {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT c.*, u.full_name AS trainer_name " +
                        "FROM classes c " +
                        "LEFT JOIN users u ON c.trainer_id=u.id " +
                        "AND u.active=1 " +
                        "WHERE c.active=1",
                null);
    }

    public Cursor getClassesByTrainer(int trainerId) {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT * FROM classes " +
                        "WHERE trainer_id=? AND active=1",
                new String[]{String.valueOf(trainerId)});
    }

    // ==========================================
    // MEMBER ENROLLMENT
    // ==========================================

    public String enrollMember(int memberId, int classId) {

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();

        try {

            Cursor member = db.rawQuery(
                    "SELECT points FROM users " +
                            "WHERE id=? AND role='Member' AND active=1",
                    new String[]{String.valueOf(memberId)});

            if (!member.moveToFirst()) {
                member.close();
                return "Member not found.";
            }

            int balance = member.getInt(0);
            member.close();

            Cursor gymClass = db.rawQuery(
                    "SELECT cost, status, trainer_id FROM classes " +
                            "WHERE id=? AND active=1",
                    new String[]{String.valueOf(classId)});

            if (!gymClass.moveToFirst()) {
                gymClass.close();
                return "Class not available.";
            }

            int cost = gymClass.getInt(0);
            String status = gymClass.getString(1);
            int trainerId = gymClass.getInt(2);
            gymClass.close();

            if ("Completed".equals(status)) {
                return "This class has already been completed.";
            }

            if (trainerId == 0) {
                return "No trainer assigned to this class.";
            }

            Cursor duplicate = db.rawQuery(
                    "SELECT id FROM enrollments " +
                            "WHERE member_id=? AND class_id=? AND active=1",
                    new String[]{
                            String.valueOf(memberId),
                            String.valueOf(classId)
                    });

            boolean alreadyEnrolled = duplicate.moveToFirst();
            duplicate.close();

            if (alreadyEnrolled) {
                return "You are already enrolled in this class.";
            }

            if (balance < cost) {
                return "Not enough credit points.";
            }

            ContentValues enrollment = new ContentValues();
            enrollment.put("member_id", memberId);
            enrollment.put("class_id", classId);

            long enrollmentId = db.insert(
                    "enrollments", null, enrollment);

            if (enrollmentId == -1) {
                return "Enrollment failed.";
            }

            ContentValues points = new ContentValues();
            points.put("points", balance - cost);

            db.update("users", points,
                    "id=?", new String[]{String.valueOf(memberId)});

            addTransaction(db, memberId, -cost,
                    "ENROLLMENT", "Class enrollment");

            Cursor count = db.rawQuery(
                    "SELECT COUNT(*) FROM enrollments " +
                            "WHERE class_id=? AND active=1",
                    new String[]{String.valueOf(classId)});

            count.moveToFirst();
            int enrolledMembers = count.getInt(0);
            count.close();

            if (enrolledMembers >= MINIMUM_MEMBERS) {

                ContentValues updateClass = new ContentValues();
                updateClass.put("status", "Started");

                db.update("classes", updateClass,
                        "id=?", new String[]{String.valueOf(classId)});
            }

            db.setTransactionSuccessful();
            return "Enrollment successful!";

        } finally {
            db.endTransaction();
        }
    }

    public Cursor getMemberEnrollments(int memberId) {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT e.id AS enrollment_id, " +
                        "c.class_name, c.cost, c.status, " +
                        "c.session_count, e.class_id " +
                        "FROM enrollments e " +
                        "JOIN classes c ON e.class_id=c.id " +
                        "WHERE e.member_id=? AND e.active=1",
                new String[]{String.valueOf(memberId)});
    }

    // ==========================================
    // CLASS SESSIONS
    // ==========================================

    public int startNextSession(int classId, int trainerId) {

        SQLiteDatabase db = getWritableDatabase();

        Cursor gymClass = db.rawQuery(
                "SELECT session_count, status, trainer_id " +
                        "FROM classes WHERE id=? AND active=1",
                new String[]{String.valueOf(classId)});

        if (!gymClass.moveToFirst()) {
            gymClass.close();
            return -1;
        }

        int sessionCount = gymClass.getInt(0);
        String status = gymClass.getString(1);
        int assignedTrainer = gymClass.getInt(2);
        gymClass.close();

        if (assignedTrainer != trainerId ||
                !"Started".equals(status) ||
                sessionCount >= TOTAL_SESSIONS) {
            return -1;
        }

        int nextSession = sessionCount + 1;

        Cursor count = db.rawQuery(
                "SELECT COUNT(*) FROM enrollments " +
                        "WHERE class_id=? AND active=1",
                new String[]{String.valueOf(classId)});

        count.moveToFirst();
        int members = count.getInt(0);
        count.close();

        if (members < MINIMUM_MEMBERS) {
            return -1;
        }

        ContentValues values = new ContentValues();
        values.put("class_id", classId);
        values.put("session_number", nextSession);

        long result = db.insert("class_sessions", null, values);

        return result == -1 ? -1 : (int) result;
    }

    // ==========================================
    // ATTENDANCE MANAGEMENT
    // ==========================================

    public boolean markAttendance(int enrollmentId,
                                  int sessionId,
                                  int trainerId,
                                  String status) {

        if (!"Present".equals(status) &&
                !"Absent".equals(status)) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();

        try {

            Cursor check = db.rawQuery(
                    "SELECT e.member_id, c.trainer_id, " +
                            "s.completed, e.active, c.id " +
                            "FROM enrollments e " +
                            "JOIN classes c ON e.class_id=c.id " +
                            "JOIN class_sessions s ON s.class_id=c.id " +
                            "WHERE e.id=? AND s.id=?",
                    new String[]{
                            String.valueOf(enrollmentId),
                            String.valueOf(sessionId)
                    });

            if (!check.moveToFirst()) {
                check.close();
                return false;
            }

            int memberId = check.getInt(0);
            int assignedTrainer = check.getInt(1);
            int completed = check.getInt(2);
            int active = check.getInt(3);

            check.close();

            if (assignedTrainer != trainerId ||
                    completed == 1 || active == 0) {
                return false;
            }

            ContentValues attendance = new ContentValues();
            attendance.put("enrollment_id", enrollmentId);
            attendance.put("session_id", sessionId);
            attendance.put("status", status);

            if (db.insert("attendance", null, attendance) == -1) {
                return false;
            }

            if ("Present".equals(status)) {

                updatePoints(db, memberId, -SESSION_COST);
                updatePoints(db, trainerId, SESSION_COST);

                addTransaction(db, memberId, -SESSION_COST,
                        "SESSION", "Session attendance deduction");

                addTransaction(db, trainerId, SESSION_COST,
                        "EARNING", "Trainer session earnings");
            }

            db.setTransactionSuccessful();
            return true;

        } finally {
            db.endTransaction();
        }
    }

    // ==========================================
    // COMPLETE CLASS SESSION
    // ==========================================

    public boolean completeSession(int classId,
                                   int sessionId,
                                   int trainerId) {

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();

        try {

            Cursor check = db.rawQuery(
                    "SELECT trainer_id, session_count, status " +
                            "FROM classes WHERE id=? AND active=1",
                    new String[]{String.valueOf(classId)});

            if (!check.moveToFirst()) {
                check.close();
                return false;
            }

            int assignedTrainer = check.getInt(0);
            int sessionCount = check.getInt(1);
            String status = check.getString(2);
            check.close();

            if (assignedTrainer != trainerId ||
                    !"Started".equals(status) ||
                    sessionCount >= TOTAL_SESSIONS) {
                return false;
            }

            Cursor session = db.rawQuery(
                    "SELECT completed FROM class_sessions " +
                            "WHERE id=? AND class_id=?",
                    new String[]{
                            String.valueOf(sessionId),
                            String.valueOf(classId)
                    });

            if (!session.moveToFirst() || session.getInt(0) == 1) {
                session.close();
                return false;
            }

            session.close();

            // All enrolled members must have attendance recorded.
            Cursor missing = db.rawQuery(
                    "SELECT COUNT(*) FROM enrollments e " +
                            "WHERE e.class_id=? AND e.active=1 " +
                            "AND NOT EXISTS (" +
                            "SELECT 1 FROM attendance a " +
                            "WHERE a.enrollment_id=e.id " +
                            "AND a.session_id=?)",
                    new String[]{
                            String.valueOf(classId),
                            String.valueOf(sessionId)
                    });

            missing.moveToFirst();
            int unmarked = missing.getInt(0);
            missing.close();

            if (unmarked > 0) {
                return false;
            }

            ContentValues sessionValues = new ContentValues();
            sessionValues.put("completed", 1);

            db.update("class_sessions", sessionValues,
                    "id=?", new String[]{String.valueOf(sessionId)});

            int newCount = sessionCount + 1;

            ContentValues classValues = new ContentValues();
            classValues.put("session_count", newCount);

            if (newCount == TOTAL_SESSIONS) {

                classValues.put("status", "Completed");

                ContentValues enrollmentValues = new ContentValues();
                enrollmentValues.put("active", 0);

                db.update("enrollments", enrollmentValues,
                        "class_id=? AND active=1",
                        new String[]{String.valueOf(classId)});
            }

            db.update("classes", classValues,
                    "id=?", new String[]{String.valueOf(classId)});

            db.setTransactionSuccessful();
            return true;

        } finally {
            db.endTransaction();
        }
    }

    // ==========================================
    // CREDIT POINTS
    // ==========================================

    private void updatePoints(SQLiteDatabase db,
                              int userId,
                              int amount) {

        db.execSQL(
                "UPDATE users SET points=points+? WHERE id=?",
                new Object[]{amount, userId});
    }

    private void addTransaction(SQLiteDatabase db,
                                int userId,
                                int amount,
                                String type,
                                String description) {

        ContentValues values = new ContentValues();
        values.put("user_id", userId);
        values.put("amount", amount);
        values.put("transaction_type", type);
        values.put("description", description);

        db.insert("transactions", null, values);
    }

    public int getPoints(int userId) {

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT points FROM users WHERE id=?",
                new String[]{String.valueOf(userId)});

        int points = 0;

        if (cursor.moveToFirst()) {
            points = cursor.getInt(0);
        }

        cursor.close();
        return points;
    }

    public Cursor getTransactions(int userId) {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT * FROM transactions " +
                        "WHERE user_id=? ORDER BY id DESC",
                new String[]{String.valueOf(userId)});
    }

    // ==========================================
    // ATTENDANCE HISTORY
    // ==========================================

    public Cursor getAttendanceHistory(int memberId) {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT c.class_name, s.session_number, " +
                        "a.status, a.attendance_date " +
                        "FROM attendance a " +
                        "JOIN enrollments e ON a.enrollment_id=e.id " +
                        "JOIN classes c ON e.class_id=c.id " +
                        "JOIN class_sessions s ON a.session_id=s.id " +
                        "WHERE e.member_id=? " +
                        "ORDER BY a.id DESC",
                new String[]{String.valueOf(memberId)});
    }

    // ==========================================
    // ADMIN DASHBOARD STATISTICS
    // ==========================================

    public int getTotalMembers() {

        return getCount(
                "SELECT COUNT(*) FROM users " +
                        "WHERE role='Member' AND active=1");
    }

    public int getTotalTrainers() {

        return getCount(
                "SELECT COUNT(*) FROM users " +
                        "WHERE role='Trainer' AND active=1");
    }

    public int getClassEnrollmentCount(int classId) {

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM enrollments " +
                        "WHERE class_id=? AND active=1",
                new String[]{String.valueOf(classId)});

        int count = 0;

        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }

        cursor.close();
        return count;
    }

    private int getCount(String query) {

        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(query, null);

        int count = 0;

        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }

        cursor.close();
        return count;
    }
}