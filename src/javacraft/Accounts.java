package javacraft;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Local + Relay account authentication, salted SHA-256 credentials, optional email registration,
 * friend codes (JC-XXXX-XXXX), friend requests, and non-blocking Relay online presence.
 */
public final class Accounts {
    public static final class Account {
        public String username;
        public String email = "";
        public String salt = "";
        public String passwordHash = "";
        public String friendCode = "";
        public final List<String> friends = new ArrayList<>();
        public final List<String> incomingRequests = new ArrayList<>();
        public final List<String> outgoingRequests = new ArrayList<>();
        public long createdAt;
    }

    public static final class FriendStatus {
        public final String username;
        public final boolean online;
        public final String roomCode;
        public final String worldName;

        public FriendStatus(String username, boolean online, String roomCode, String worldName) {
            this.username = username;
            this.online = online;
            this.roomCode = roomCode != null ? roomCode : "";
            this.worldName = worldName != null ? worldName : "";
        }
    }

    private static File dbDir = new File("accounts");
    private static final Map<String, Account> byName = new LinkedHashMap<>();
    private static final ConcurrentHashMap<String, FriendStatus> relayPresence = new ConcurrentHashMap<>();
    private static final SecureRandom RNG = new SecureRandom();
    private static Account currentAccount;
    public static volatile String relayNotice = "";
    private static volatile long lastPollMs = 0L;
    private static volatile boolean pollBusy = false;

    public static synchronized void init() {
        loadDb();
        File sess = new File(dbDir, "session.properties");
        if (sess.exists()) {
            Properties p = new Properties();
            try (Reader r = new InputStreamReader(new FileInputStream(sess), StandardCharsets.UTF_8)) {
                p.load(r);
                String u = p.getProperty("lastUser", "").trim();
                if (!u.isEmpty()) {
                    Account a = byName.get(u.toLowerCase(Locale.ROOT));
                    if (a != null) {
                        currentAccount = a;
                        Settings.playerName = a.username;
                    }
                }
            } catch (IOException ignored) {}
        }
    }

    /** Used by --autotest to test Accounts cleanly in an isolated folder. */
    static synchronized void resetForTestDir(File dir) {
        dbDir = dir != null ? dir : new File("accounts");
        byName.clear();
        relayPresence.clear();
        currentAccount = null;
        relayNotice = "";
        loadDb();
    }

    public static synchronized Account current() {
        return currentAccount;
    }

    public static synchronized String currentUsername() {
        return currentAccount != null ? currentAccount.username : null;
    }

    public static synchronized String currentSafeDir() {
        if (currentAccount == null) return "";
        String clean = currentAccount.username.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
        return clean.isEmpty() ? "player" : clean;
    }

    public static synchronized void logout() {
        currentAccount = null;
        relayPresence.clear();
        saveSession();
    }

    public static synchronized String register(String username, String password, String email) {
        String u = username != null ? username.trim() : "";
        String pw = password != null ? password : "";
        String em = email != null ? email.trim() : "";

        if (u.length() < 3 || u.length() > 16) {
            return "Логин должен быть от 3 до 16 символов.";
        }
        if (!u.matches("[A-Za-z0-9_.-]+")) {
            return "Логин: только латиница, цифры и _ . -";
        }
        if (pw.length() < 4 || pw.length() > 64) {
            return "Пароль должен быть от 4 до 64 символов.";
        }
        if (!em.isEmpty() && !em.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            return "Некорректный формат Email.";
        }
        String key = u.toLowerCase(Locale.ROOT);
        if (byName.containsKey(key)) {
            return "Аккаунт с таким логином уже существует.";
        }
        if (!em.isEmpty()) {
            for (Account a : byName.values()) {
                if (!a.email.isEmpty() && a.email.equalsIgnoreCase(em)) {
                    return "Этот Email уже привязан к аккаунту.";
                }
            }
        }

        Account a = new Account();
        a.username = u;
        a.email = em;
        a.salt = randomHex(16);
        a.passwordHash = hashPassword(a.salt, pw);
        a.friendCode = generateUniqueCode();
        a.createdAt = System.currentTimeMillis();
        byName.put(key, a);
        currentAccount = a;
        Settings.playerName = a.username;
        Settings.save();
        saveDb();
        saveSession();

        final Account regAcc = a;
        runAsync(() -> {
            String resp = rpc("REGISTER|" + regAcc.username + "|" + regAcc.passwordHash + "|" + regAcc.email + "|" + regAcc.friendCode);
            if (resp != null && resp.startsWith("ERR|")) {
                relayNotice = "Relay: " + resp.substring(4);
            } else if (resp != null && resp.startsWith("OK")) {
                relayNotice = "Аккаунт синхронизирован с Relay.";
            }
        });
        return null;
    }

    public static synchronized String login(String loginOrEmail, String password) {
        String id = loginOrEmail != null ? loginOrEmail.trim() : "";
        String pw = password != null ? password : "";
        if (id.isEmpty() || pw.isEmpty()) return "Введите логин/Email и пароль.";

        Account found = byName.get(id.toLowerCase(Locale.ROOT));
        if (found == null && id.contains("@")) {
            for (Account a : byName.values()) {
                if (!a.email.isEmpty() && a.email.equalsIgnoreCase(id)) {
                    found = a;
                    break;
                }
            }
        }
        if (found == null) return "Аккаунт не найден.";
        if (!hashPassword(found.salt, pw).equals(found.passwordHash)) {
            return "Неверный пароль.";
        }

        currentAccount = found;
        Settings.playerName = found.username;
        Settings.save();
        saveSession();

        final Account logAcc = found;
        runAsync(() -> {
            String resp = rpc("LOGIN|" + logAcc.username + "|" + logAcc.passwordHash);
            if (resp != null && resp.startsWith("ERR|Не найден")) {
                rpc("REGISTER|" + logAcc.username + "|" + logAcc.passwordHash + "|" + logAcc.email + "|" + logAcc.friendCode);
            }
        });
        return null;
    }

    public static synchronized String sendFriendRequest(String targetOrCode) {
        if (currentAccount == null) return "Сначала войдите в аккаунт.";
        String raw = targetOrCode != null ? targetOrCode.trim() : "";
        if (raw.isEmpty()) return "Введите логин или код друга.";
        if (raw.indexOf('|') >= 0 || raw.indexOf(',') >= 0 || raw.indexOf('\n') >= 0 || raw.indexOf('\r') >= 0 || raw.contains(" ")) {
            return "Недопустимые символы в логине/коде.";
        }

        Account target = findLocalByNameOrCode(raw);
        String targetName = target != null ? target.username : raw;
        if (targetName.equalsIgnoreCase(currentAccount.username)
                || raw.equalsIgnoreCase(currentAccount.friendCode)) {
            return "Нельзя добавить себя в друзья.";
        }
        if (containsIgnoreCase(currentAccount.friends, targetName)) {
            return targetName + " уже в списке друзей.";
        }

        if (target != null) {
            if (containsIgnoreCase(currentAccount.incomingRequests, target.username)) {
                acceptFriend(target.username);
                return null;
            }
            if (!containsIgnoreCase(currentAccount.outgoingRequests, target.username)) {
                currentAccount.outgoingRequests.add(target.username);
            }
            if (!containsIgnoreCase(target.incomingRequests, currentAccount.username)) {
                target.incomingRequests.add(currentAccount.username);
            }
        } else {
            if (!raw.toUpperCase(Locale.ROOT).startsWith("JC-")) {
                if (!containsIgnoreCase(currentAccount.outgoingRequests, raw)) {
                    currentAccount.outgoingRequests.add(raw);
                }
            }
        }
        saveDb();

        final String me = currentAccount.username;
        final String passHash = currentAccount.passwordHash;
        runAsync(() -> {
            String resp = rpc("ADD_FRIEND|" + me + "|" + raw + "|" + passHash);
            if (resp != null && resp.startsWith("OK|")) {
                String resolved = resp.substring(3).trim();
                if (!resolved.isEmpty()) {
                    synchronized (Accounts.class) {
                        if (currentAccount != null && currentAccount.username.equals(me)
                                && !containsIgnoreCase(currentAccount.friends, resolved)
                                && !containsIgnoreCase(currentAccount.outgoingRequests, resolved)) {
                            currentAccount.outgoingRequests.removeIf(s -> s.equalsIgnoreCase(raw));
                            currentAccount.outgoingRequests.add(resolved);
                            saveDb();
                        }
                    }
                    relayNotice = "Заявка другу " + resolved + " отправлена.";
                }
            } else if (resp != null && resp.startsWith("ERR|")) {
                relayNotice = resp.substring(4);
            }
        });
        return null;
    }

    public static synchronized String acceptFriend(String fromUser) {
        if (currentAccount == null || fromUser == null || fromUser.trim().isEmpty()) return "Ошибка заявки.";
        String other = fromUser.trim();
        currentAccount.incomingRequests.removeIf(s -> s.equalsIgnoreCase(other));
        currentAccount.outgoingRequests.removeIf(s -> s.equalsIgnoreCase(other));
        if (!containsIgnoreCase(currentAccount.friends, other)) currentAccount.friends.add(other);

        Account oa = byName.get(other.toLowerCase(Locale.ROOT));
        if (oa != null) {
            oa.outgoingRequests.removeIf(s -> s.equalsIgnoreCase(currentAccount.username));
            oa.incomingRequests.removeIf(s -> s.equalsIgnoreCase(currentAccount.username));
            if (!containsIgnoreCase(oa.friends, currentAccount.username)) oa.friends.add(currentAccount.username);
        }
        saveDb();
        final String me = currentAccount.username;
        final String passHash = currentAccount.passwordHash;
        runAsync(() -> rpc("ACCEPT_FRIEND|" + me + "|" + other + "|" + passHash));
        return null;
    }

    public static synchronized void declineFriend(String fromUser) {
        if (currentAccount == null || fromUser == null) return;
        String other = fromUser.trim();
        currentAccount.incomingRequests.removeIf(s -> s.equalsIgnoreCase(other));
        Account oa = byName.get(other.toLowerCase(Locale.ROOT));
        if (oa != null) oa.outgoingRequests.removeIf(s -> s.equalsIgnoreCase(currentAccount.username));
        saveDb();
        final String me = currentAccount.username;
        final String passHash = currentAccount.passwordHash;
        runAsync(() -> rpc("DECLINE_FRIEND|" + me + "|" + other + "|" + passHash));
    }

    public static synchronized void removeFriend(String other) {
        if (currentAccount == null || other == null) return;
        String clean = other.trim();
        currentAccount.friends.removeIf(s -> s.equalsIgnoreCase(clean));
        Account oa = byName.get(clean.toLowerCase(Locale.ROOT));
        if (oa != null) oa.friends.removeIf(s -> s.equalsIgnoreCase(currentAccount.username));
        saveDb();
        final String me = currentAccount.username;
        final String passHash = currentAccount.passwordHash;
        runAsync(() -> rpc("REMOVE_FRIEND|" + me + "|" + clean + "|" + passHash));
    }

    public static synchronized List<FriendStatus> getFriendStatuses() {
        List<FriendStatus> out = new ArrayList<>();
        if (currentAccount == null) return out;
        for (String f : currentAccount.friends) {
            FriendStatus st = relayPresence.get(f.toLowerCase(Locale.ROOT));
            if (st != null) out.add(st);
            else out.add(new FriendStatus(f, false, "", ""));
        }
        return out;
    }

    public static synchronized List<String> getIncomingRequests() {
        return currentAccount != null ? new ArrayList<>(currentAccount.incomingRequests) : Collections.emptyList();
    }

    public static void refreshRelayPresenceAsync(String activeRoomCode, String activeWorldName) {
        Account cur = current();
        if (cur == null) return;
        long now = System.currentTimeMillis();
        if (pollBusy || now - lastPollMs < 3500L) return;
        lastPollMs = now;
        pollBusy = true;
        final String me = cur.username;
        final String passHash = cur.passwordHash;
        final String rc = activeRoomCode != null ? activeRoomCode : "";
        final String wn = activeWorldName != null ? activeWorldName.replace('|', ' ') : "";
        runAsync(() -> {
            try {
                rpc("HEARTBEAT|" + me + "|" + rc + "|" + wn + "|" + passHash);
                String resp = rpc("LIST_FRIENDS|" + me + "|" + passHash);
                if (resp != null && resp.startsWith("OK|")) {
                    String[] parts = resp.split("\\|", -1);
                    if (parts.length >= 2) {
                        String flist = parts[1];
                        if (!flist.isEmpty()) {
                            for (String item : flist.split(";")) {
                                String[] cols = item.split(":", -1);
                                if (cols.length >= 4) {
                                    String fn = cols[0];
                                    boolean on = "1".equals(cols[1]);
                                    String frc = cols[2];
                                    String fwn = cols[3];
                                    relayPresence.put(fn.toLowerCase(Locale.ROOT), new FriendStatus(fn, on, frc, fwn));
                                    synchronized (Accounts.class) {
                                        if (currentAccount != null && currentAccount.username.equals(me)
                                                && !containsIgnoreCase(currentAccount.friends, fn)) {
                                            currentAccount.outgoingRequests.removeIf(s -> s.equalsIgnoreCase(fn));
                                            currentAccount.friends.add(fn);
                                            saveDb();
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (parts.length >= 3 && !parts[2].isEmpty()) {
                        synchronized (Accounts.class) {
                            if (currentAccount != null && currentAccount.username.equals(me)) {
                                boolean changed = false;
                                for (String inc : parts[2].split(",")) {
                                    if (!inc.isEmpty() && !containsIgnoreCase(currentAccount.incomingRequests, inc)
                                            && !containsIgnoreCase(currentAccount.friends, inc)) {
                                        currentAccount.incomingRequests.add(inc);
                                        changed = true;
                                    }
                                }
                                if (changed) saveDb();
                            }
                        }
                    }
                }
            } finally {
                pollBusy = false;
            }
        });
    }

    static String rpc(String cmd) {
        String[] hp = parseHostPort(Settings.relayServer, 25566);
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(hp[0], Integer.parseInt(hp[1])), 1200);
            s.setSoTimeout(1500);
            DataOutputStream out = new DataOutputStream(new BufferedOutputStream(s.getOutputStream()));
            out.writeByte('C');
            out.writeUTF(cmd);
            out.flush();
            DataInputStream in = new DataInputStream(new BufferedInputStream(s.getInputStream()));
            return in.readUTF();
        } catch (IOException e) {
            return null;
        }
    }

    public static String[] parseHostPort(String raw, int defaultPort) {
        String s = raw != null ? raw.trim() : "";
        if (s.isEmpty()) return new String[]{"127.0.0.1", String.valueOf(defaultPort)};
        int colon = s.lastIndexOf(':');
        if (colon > 0 && colon < s.length() - 1) {
            String h = s.substring(0, colon).trim();
            String ps = s.substring(colon + 1).trim();
            try {
                int p = Math.max(1, Math.min(65535, Integer.parseInt(ps)));
                return new String[]{h, String.valueOf(p)};
            } catch (NumberFormatException ignored) {}
        }
        return new String[]{s, String.valueOf(defaultPort)};
    }

    private static void runAsync(Runnable r) {
        Thread t = new Thread(r, "JavaCraft-Accounts");
        t.setDaemon(true);
        t.start();
    }

    private static Account findLocalByNameOrCode(String raw) {
        Account byU = byName.get(raw.toLowerCase(Locale.ROOT));
        if (byU != null) return byU;
        for (Account a : byName.values()) {
            if (a.friendCode.equalsIgnoreCase(raw)) return a;
        }
        return null;
    }

    private static boolean containsIgnoreCase(List<String> list, String v) {
        for (String s : list) if (s.equalsIgnoreCase(v)) return true;
        return false;
    }

    private static String generateUniqueCode() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        for (int tries = 0; tries < 20; tries++) {
            StringBuilder sb = new StringBuilder("JC-");
            for (int i = 0; i < 8; i++) {
                if (i == 4) sb.append('-');
                sb.append(chars.charAt(RNG.nextInt(chars.length())));
            }
            String code = sb.toString();
            if (findLocalByNameOrCode(code) == null) return code;
        }
        return "JC-" + randomHex(4).toUpperCase(Locale.ROOT) + "-" + randomHex(4).toUpperCase(Locale.ROOT);
    }

    private static String randomHex(int n) {
        byte[] b = new byte[(n + 1) / 2];
        RNG.nextBytes(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format(Locale.ROOT, "%02x", x));
        return sb.substring(0, n);
    }

    public static String hashPassword(String salt, String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] h = md.digest((salt + ":" + password).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte x : h) sb.append(String.format(Locale.ROOT, "%02x", x));
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString((salt + ":" + password).hashCode());
        }
    }

    private static void loadDb() {
        byName.clear();
        File f = new File(dbDir, "accounts.dat");
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] c = line.split("\\|", -1);
                if (c.length < 8) continue;
                Account a = new Account();
                a.username = c[0];
                a.email = c[1];
                a.salt = c[2];
                a.passwordHash = c[3];
                a.friendCode = c[4];
                if (!c[5].isEmpty()) a.friends.addAll(Arrays.asList(c[5].split(",")));
                if (!c[6].isEmpty()) a.incomingRequests.addAll(Arrays.asList(c[6].split(",")));
                if (!c[7].isEmpty()) a.outgoingRequests.addAll(Arrays.asList(c[7].split(",")));
                try { if (c.length > 8) a.createdAt = Long.parseLong(c[8]); } catch (Exception ignored) {}
                byName.put(a.username.toLowerCase(Locale.ROOT), a);
            }
        } catch (IOException ignored) {}
    }

    private static String cleanList(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (String s : list) {
            if (s == null) continue;
            String c = cleanField(s).replace(",", "");
            if (c.isEmpty()) continue;
            if (sb.length() > 0) sb.append(',');
            sb.append(c);
        }
        return sb.toString();
    }

    private static void saveDb() {
        dbDir.mkdirs();
        File f = new File(dbDir, "accounts.dat");
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8))) {
            for (Account a : byName.values()) {
                pw.println(cleanField(a.username) + "|" + cleanField(a.email) + "|" + a.salt + "|"
                        + a.passwordHash + "|" + a.friendCode + "|"
                        + cleanList(a.friends) + "|"
                        + cleanList(a.incomingRequests) + "|"
                        + cleanList(a.outgoingRequests) + "|"
                        + a.createdAt);
            }
        } catch (IOException ignored) {}
    }

    private static void saveSession() {
        dbDir.mkdirs();
        File sess = new File(dbDir, "session.properties");
        Properties p = new Properties();
        p.setProperty("lastUser", currentAccount != null ? currentAccount.username : "");
        try (Writer w = new OutputStreamWriter(new FileOutputStream(sess), StandardCharsets.UTF_8)) {
            p.store(w, "JavaCraft account session");
        } catch (IOException ignored) {}
    }

    private static String cleanField(String s) {
        return s == null ? "" : s.replace('|', '_').replace('\n', ' ').replace('\r', ' ');
    }
}
