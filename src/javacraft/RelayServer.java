package javacraft;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Standalone JavaCraft Relay & Accounts/Friends/Rooms server (default TCP port 25566).
 * Lets friends in different cities or countries play together via 6-character Room Codes,
 * persistent Relay accounts, and friend presence without direct port forwarding.
 */
public final class RelayServer {
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private static final class RelayAccount {
        String username, email = "", passHash = "", friendCode = "";
        final Set<String> friends = new LinkedHashSet<>();
        final Set<String> incoming = new LinkedHashSet<>();
    }

    private static final class Presence {
        String username;
        String roomCode = "";
        String worldName = "";
        long lastSeenMs;
    }

    private static final class Room {
        final String code;
        final String hostUser;
        final String worldName;
        final int gameMode;
        final Socket hostSock;
        final DataOutputStream hostOut;
        final AtomicInteger nextGuestId = new AtomicInteger(1);
        final ConcurrentHashMap<Integer, DataOutputStream> guests = new ConcurrentHashMap<>();
        final ConcurrentHashMap<Integer, Socket> guestSockets = new ConcurrentHashMap<>();

        Room(String code, String hostUser, String worldName, int gameMode, Socket hostSock, DataOutputStream hostOut) {
            this.code = code;
            this.hostUser = hostUser;
            this.worldName = worldName;
            this.gameMode = gameMode;
            this.hostSock = hostSock;
            this.hostOut = hostOut;
        }

        void closeAll() {
            try { hostSock.close(); } catch (IOException ignored) {}
            for (Socket gs : guestSockets.values()) {
                try { gs.close(); } catch (IOException ignored) {}
            }
            guests.clear();
            guestSockets.clear();
        }
    }

    private final File dataDir;
    private final Map<String, RelayAccount> accounts = new LinkedHashMap<>();
    private final ConcurrentHashMap<String, Presence> presence = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Room> rooms = new ConcurrentHashMap<>();
    private final SecureRandom rng = new SecureRandom();
    private final AtomicInteger activeConns = new AtomicInteger(0);
    private volatile boolean running;
    private volatile ServerSocket serverSocket;
    private static final int MAX_CONNS = 256;
    private static final int MAX_ROOMS = 128;
    private static final int MAX_FRAME_LEN = 2_000_000;
    private static final int TUNNEL_SO_TIMEOUT_MS = 120_000;
    private long lastPresencePruneMs = 0L;

    public RelayServer() {
        this(new File("relay_data"));
    }

    public RelayServer(File dataDir) {
        this.dataDir = dataDir;
        loadAccounts();
    }

    public int start(int port) throws IOException {
        serverSocket = new ServerSocket(port);
        running = true;
        int boundPort = serverSocket.getLocalPort();
        final ServerSocket ss = serverSocket;
        Thread acceptThread = new Thread(() -> {
            while (running && !ss.isClosed()) {
                try {
                    Socket s = ss.accept();
                    if (activeConns.incrementAndGet() > MAX_CONNS) {
                        activeConns.decrementAndGet();
                        try { s.close(); } catch (IOException ignored) {}
                        continue;
                    }
                    s.setTcpNoDelay(true);
                    Thread t = new Thread(() -> handleConnection(s), "Relay-Client");
                    t.setDaemon(true);
                    t.start();
                } catch (IOException e) {
                    if (running) System.err.println("Relay accept error: " + e.getMessage());
                }
            }
        }, "JavaCraft-RelayAccept");
        acceptThread.setDaemon(true);
        acceptThread.start();
        return boundPort;
    }

    public void stop() {
        running = false;
        try { if (serverSocket != null) serverSocket.close(); } catch (IOException ignored) {}
        for (Room r : rooms.values()) r.closeAll();
        rooms.clear();
    }

    private void handleConnection(Socket s) {
        try {
            s.setSoTimeout(30_000);
            DataInputStream in = new DataInputStream(new BufferedInputStream(s.getInputStream()));
            DataOutputStream out = new DataOutputStream(new BufferedOutputStream(s.getOutputStream()));
            int mode = in.read();
            if (mode == 'C') {
                handleControl(in, out);
                s.close();
            } else if (mode == 'H') {
                s.setSoTimeout(TUNNEL_SO_TIMEOUT_MS);
                handleHostTunnel(s, in, out);
            } else if (mode == 'J') {
                s.setSoTimeout(TUNNEL_SO_TIMEOUT_MS);
                handleGuestTunnel(s, in, out);
            } else {
                s.close();
            }
        } catch (IOException ignored) {
            try { s.close(); } catch (IOException ignored2) {}
        } finally {
            activeConns.decrementAndGet();
        }
    }

    private static String sanitizeField(String s) {
        if (s == null) return "";
        return s.replace('|', ' ').replace(',', ' ').replace('\r', ' ').replace('\n', ' ').trim();
    }

    private void handleControl(DataInputStream in, DataOutputStream out) throws IOException {
        String cmdLine = in.readUTF();
        String resp = processControl(cmdLine);
        out.writeUTF(resp);
        out.flush();
    }

    private synchronized String processControl(String line) {
        if (line == null || line.isEmpty()) return "ERR|Пустая команда";
        long now = System.currentTimeMillis();
        if (now - lastPresencePruneMs > 30_000L) {
            lastPresencePruneMs = now;
            long expire = now - 60_000L;
            presence.entrySet().removeIf(e -> e.getValue().lastSeenMs < expire);
        }
        String[] p = line.split("\\|", -1);
        String op = p[0];
        if ("PING".equals(op)) return "OK|JavaCraft-Relay";

        if ("REGISTER".equals(op) && p.length >= 5) {
            String u = sanitizeField(p[1]), ph = sanitizeField(p[2]), em = sanitizeField(p[3]), fc = sanitizeField(p[4]);
            if (u.length() < 3) return "ERR|Короткий логин";
            String k = u.toLowerCase(Locale.ROOT);
            RelayAccount existing = accounts.get(k);
            if (existing != null) {
                if (!existing.passHash.equals(ph)) return "ERR|Логин уже занят";
                return "OK|" + existing.friendCode;
            }
            RelayAccount ra = new RelayAccount();
            ra.username = u;
            ra.passHash = ph;
            ra.email = em;
            ra.friendCode = fc.isEmpty() ? allocCode() : fc;
            accounts.put(k, ra);
            saveAccounts();
            return "OK|" + ra.friendCode;
        }

        if ("LOGIN".equals(op) && p.length >= 3) {
            String id = p[1].trim(), ph = p[2];
            RelayAccount ra = accounts.get(id.toLowerCase(Locale.ROOT));
            if (ra == null && id.contains("@")) {
                for (RelayAccount x : accounts.values()) {
                    if (!x.email.isEmpty() && x.email.equalsIgnoreCase(id)) { ra = x; break; }
                }
            }
            if (ra == null) return "ERR|Не найден на сервере";
            if (!ra.passHash.equals(ph)) return "ERR|Неверный пароль";
            return "OK|" + ra.username + "|" + ra.email + "|" + ra.friendCode;
        }

        if ("ADD_FRIEND".equals(op) && p.length >= 4) {
            RelayAccount from = accounts.get(p[1].trim().toLowerCase(Locale.ROOT));
            if (from == null || !from.passHash.equals(p[3])) return "ERR|Ошибка авторизации";
            String q = p[2].trim();
            RelayAccount target = accounts.get(q.toLowerCase(Locale.ROOT));
            if (target == null) {
                for (RelayAccount x : accounts.values()) {
                    if (x.friendCode.equalsIgnoreCase(q)) { target = x; break; }
                }
            }
            if (target == null) return "ERR|Игрок не найден на Relay";
            if (from == target) return "ERR|Нельзя добавить себя";
            if (from.incoming.remove(target.username)) {
                from.friends.add(target.username);
                target.friends.add(from.username);
            } else if (!from.friends.contains(target.username)) {
                target.incoming.add(from.username);
            }
            saveAccounts();
            return "OK|" + target.username;
        }

        if ("ACCEPT_FRIEND".equals(op) && p.length >= 4) {
            RelayAccount u = accounts.get(p[1].trim().toLowerCase(Locale.ROOT));
            if (u == null || !u.passHash.equals(p[3])) return "ERR|Ошибка авторизации";
            RelayAccount f = accounts.get(p[2].trim().toLowerCase(Locale.ROOT));
            if (f != null && u.incoming.remove(f.username)) {
                f.incoming.remove(u.username);
                u.friends.add(f.username);
                f.friends.add(u.username);
                saveAccounts();
            }
            return "OK";
        }

        if ("DECLINE_FRIEND".equals(op) && p.length >= 4) {
            RelayAccount u = accounts.get(p[1].trim().toLowerCase(Locale.ROOT));
            if (u == null || !u.passHash.equals(p[3])) return "ERR|Ошибка авторизации";
            String other = p[2].trim();
            if (u.incoming.removeIf(s -> s.equalsIgnoreCase(other))) {
                saveAccounts();
            }
            return "OK";
        }

        if ("REMOVE_FRIEND".equals(op) && p.length >= 4) {
            RelayAccount u = accounts.get(p[1].trim().toLowerCase(Locale.ROOT));
            if (u == null || !u.passHash.equals(p[3])) return "ERR|Ошибка авторизации";
            RelayAccount f = accounts.get(p[2].trim().toLowerCase(Locale.ROOT));
            if (f != null) {
                u.friends.remove(f.username);
                f.friends.remove(u.username);
                saveAccounts();
            }
            return "OK";
        }

        if ("HEARTBEAT".equals(op) && p.length >= 5) {
            String u = p[1].trim();
            RelayAccount acc = accounts.get(u.toLowerCase(Locale.ROOT));
            if (acc == null || !acc.passHash.equals(p[4])) return "ERR|Ошибка авторизации";
            Presence pr = new Presence();
            pr.username = acc.username;
            pr.roomCode = p[2].trim();
            pr.worldName = p[3].trim();
            pr.lastSeenMs = now;
            presence.put(acc.username.toLowerCase(Locale.ROOT), pr);
            return "OK";
        }

        if ("LIST_FRIENDS".equals(op) && p.length >= 3) {
            RelayAccount u = accounts.get(p[1].trim().toLowerCase(Locale.ROOT));
            if (u == null || !u.passHash.equals(p[2])) return "ERR|Ошибка авторизации";
            long cutoff = now - 20_000L;
            StringBuilder fb = new StringBuilder();
            for (String fr : u.friends) {
                if (fb.length() > 0) fb.append(';');
                Presence pr = presence.get(fr.toLowerCase(Locale.ROOT));
                boolean on = pr != null && pr.lastSeenMs >= cutoff;
                String rc = on && rooms.containsKey(pr.roomCode) ? pr.roomCode : "";
                String wn = on ? pr.worldName.replace(':', ' ').replace(';', ' ') : "";
                fb.append(fr).append(':').append(on ? "1" : "0").append(':').append(rc).append(':').append(wn);
            }
            return "OK|" + fb + "|" + String.join(",", u.incoming);
        }

        return "ERR|Неизвестная команда";
    }

    private void handleHostTunnel(Socket s, DataInputStream in, DataOutputStream out) throws IOException {
        String user = in.readUTF();
        String worldName = in.readUTF();
        int gm = in.readByte() & 255;
        if (rooms.size() >= MAX_ROOMS) {
            synchronized (out) {
                out.writeByte(0);
                out.flush();
            }
            s.close();
            return;
        }
        String code = allocCode();
        Room room = new Room(code, user, worldName, gm, s, out);
        try {
            synchronized (out) {
                out.writeByte(1);
                out.writeUTF(code);
                out.flush();
            }
            rooms.put(code, room);
            while (running && !s.isClosed()) {
                int targetId = in.readInt();
                int len = in.readInt();
                if (len <= 0 || len > MAX_FRAME_LEN) break;
                byte[] payload = new byte[len];
                in.readFully(payload);
                if (targetId == 0) {
                    for (Map.Entry<Integer, DataOutputStream> e : room.guests.entrySet()) {
                        sendFramed(e.getValue(), payload);
                    }
                } else {
                    DataOutputStream go = room.guests.get(targetId);
                    if (go != null) sendFramed(go, payload);
                }
            }
        } catch (IOException ignored) {
        } finally {
            rooms.remove(code, room);
            room.closeAll();
        }
    }

    private void handleGuestTunnel(Socket s, DataInputStream in, DataOutputStream out) throws IOException {
        String code = in.readUTF().trim().toUpperCase(Locale.ROOT);
        in.readUTF(); // username
        Room room = rooms.get(code);
        if (room == null) {
            out.writeByte(0);
            out.writeUTF("Комната " + code + " не найдена.");
            out.flush();
            s.close();
            return;
        }
        int guestId = room.nextGuestId.getAndIncrement();
        synchronized (out) {
            out.writeByte(1);
            out.writeInt(guestId);
            out.flush();
        }
        room.guests.put(guestId, out);
        room.guestSockets.put(guestId, s);

        // Notify host that guestId connected (len = 0)
        try {
            synchronized (room.hostOut) {
                room.hostOut.writeInt(guestId);
                room.hostOut.writeInt(0);
                room.hostOut.flush();
            }
            while (running && !s.isClosed()) {
                int len = in.readInt();
                if (len <= 0 || len > MAX_FRAME_LEN) break;
                byte[] payload = new byte[len];
                in.readFully(payload);
                synchronized (room.hostOut) {
                    room.hostOut.writeInt(guestId);
                    room.hostOut.writeInt(len);
                    room.hostOut.write(payload);
                    room.hostOut.flush();
                }
            }
        } catch (IOException ignored) {
        } finally {
            room.guests.remove(guestId);
            room.guestSockets.remove(guestId);
            try { s.close(); } catch (IOException ignored2) {}
            try {
                synchronized (room.hostOut) {
                    room.hostOut.writeInt(guestId);
                    room.hostOut.writeInt(-1);
                    room.hostOut.flush();
                }
            } catch (IOException ignored2) {}
        }
    }

    private static void sendFramed(DataOutputStream go, byte[] payload) {
        try {
            synchronized (go) {
                go.writeInt(payload.length);
                go.write(payload);
                go.flush();
            }
        } catch (IOException ignored) {}
    }

    private String allocCode() {
        for (int tries = 0; tries < 50; tries++) {
            StringBuilder sb = new StringBuilder(6);
            for (int i = 0; i < 6; i++) sb.append(CODE_CHARS.charAt(rng.nextInt(CODE_CHARS.length())));
            String c = sb.toString();
            if (!rooms.containsKey(c)) return c;
        }
        return "JC" + (1000 + rng.nextInt(8999));
    }

    private void loadAccounts() {
        File f = new File(dataDir, "accounts.dat");
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] c = line.split("\\|", -1);
                if (c.length < 6) continue;
                RelayAccount ra = new RelayAccount();
                ra.username = c[0];
                ra.email = c[1];
                ra.passHash = c[2];
                ra.friendCode = c[3];
                if (!c[4].isEmpty()) ra.friends.addAll(Arrays.asList(c[4].split(",")));
                if (!c[5].isEmpty()) ra.incoming.addAll(Arrays.asList(c[5].split(",")));
                accounts.put(ra.username.toLowerCase(Locale.ROOT), ra);
            }
        } catch (IOException ignored) {}
    }

    private void saveAccounts() {
        dataDir.mkdirs();
        File f = new File(dataDir, "accounts.dat");
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8))) {
            for (RelayAccount ra : accounts.values()) {
                pw.println(ra.username + "|" + ra.email + "|" + ra.passHash + "|" + ra.friendCode + "|"
                        + String.join(",", ra.friends) + "|" + String.join(",", ra.incoming));
            }
        } catch (IOException ignored) {}
    }

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 25566;
        RelayServer srv = new RelayServer();
        int bound = srv.start(port);
        System.out.println("JavaCraft RelayServer listening on TCP port " + bound);
        System.out.println("Press Ctrl+C to stop.");
        Thread.currentThread().join();
    }
}
