package javacraft;

import org.joml.Vector3f;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Real TCP Host/Client Multiplayer + UDP LAN Discovery + UPnP Port Mapping + Relay Room Client.
 * Runs socket I/O on background daemon threads and applies all world/player updates safely on main thread.
 */
public final class Net {
    public static final int DEFAULT_PORT = 25565;
    public static final int LAN_UDP_PORT = 4445;

    private static final int PKT_HELLO = 1;
    private static final int PKT_WELCOME = 2;
    private static final int PKT_BLOCK_SET = 3;
    private static final int PKT_BLOCK_BULK = 4;
    private static final int PKT_PLAYER_STATE = 5;
    private static final int PKT_PLAYER_REMOVE = 6;
    private static final int PKT_CHAT = 7;
    private static final int PKT_TIME_WEATHER = 8;
    private static final int PKT_PVP_HIT = 9;
    private static final int PKT_DISCONNECT = 10;
    private static final int PKT_DROP_SPAWN = 11;
    private static final int PKT_DROP_PICKUP = 12;

    public static volatile boolean suppressBroadcast = false;

    public static final class RemotePlayer {
        public final int id;
        public String username = "Игрок";
        public double x, y, z, prevX, prevY, prevZ;
        public float yaw, pitch, bodyYaw;
        public float walkPhase, prevWalkPhase, walkAmount, prevWalkAmount;
        public boolean sneaking, sprinting, swimming, gliding;
        public float swingAnim;
        public int hurtTimer;
        public int heldItemId;
        public final Item.Stack[] armor = new Item.Stack[4];
        public long lastUpdateMs = System.currentTimeMillis();

        RemotePlayer(int id) { this.id = id; }
    }

    public static final class LanEntry {
        public String worldName, hostName, hostIp;
        public int port, players, gameMode;
        public long lastSeenMs;
    }

    private static final int MAX_FRAME_LEN = 2_000_000;

    private static final class PeerConn {
        final int id;
        volatile String username = "";
        final Socket tcpSock;
        final DataOutputStream tcpOut;
        final boolean isRelay;
        volatile boolean welcomed;

        PeerConn(int id, Socket tcpSock, DataOutputStream tcpOut, boolean isRelay) {
            this.id = id;
            this.tcpSock = tcpSock;
            this.tcpOut = tcpOut;
            this.isRelay = isRelay;
        }
    }

    private volatile int mode = 0; // 0=idle, 1=host, 2=client
    private volatile int myClientId = 0;
    private volatile int hostPort = DEFAULT_PORT;
    private volatile int guestGameMode = 0;
    private volatile boolean allowGuestCheats = false;
    private volatile String activeRoomCode = "";
    private volatile String statusText = "";
    private volatile String disconnectReason = "";

    private volatile ServerSocket serverSock;
    private volatile Socket clientSock;
    private volatile DataOutputStream clientOut;
    private volatile Socket hostRelaySock;
    private volatile DataOutputStream hostRelayOut;
    private volatile boolean running;

    private final AtomicInteger nextPeerId = new AtomicInteger(1);
    private final ConcurrentHashMap<Integer, PeerConn> directPeers = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, PeerConn> relayPeers = new ConcurrentHashMap<>();
    public final ConcurrentHashMap<Integer, RemotePlayer> remotePlayers = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Integer> modifiedBlocks = new ConcurrentHashMap<>();
    private final ConcurrentLinkedQueue<Runnable> mainQueue = new ConcurrentLinkedQueue<>();

    private volatile DatagramSocket lanBcastSock;
    private volatile DatagramSocket lanListenSock;
    private volatile boolean lanListening;
    private final ConcurrentHashMap<String, LanEntry> lanMap = new ConcurrentHashMap<>();

    private World hostWorld;
    private long tickCounter = 0;
    private long lastBroadcastMs = 0;
    volatile boolean testClientOnly = false;
    volatile boolean testWelcomed = false;
    final ConcurrentHashMap<Long, Integer> testBlocks = new ConcurrentHashMap<>();
    final List<String> testChats = Collections.synchronizedList(new ArrayList<>());
    final List<Entities.Drop> testDrops = Collections.synchronizedList(new ArrayList<>());
    private int dropSeq = 0;

    public synchronized long nextDropId() {
        return ((long) (myClientId & 0xFFFF) << 32) | ((++dropSeq) & 0xFFFFFFFFL);
    }

    public boolean isActive() { return mode != 0 && running; }
    public boolean isHost() { return mode == 1 && running; }
    public boolean isClient() { return mode == 2 && running; }
    public int getHostPort() { return hostPort; }
    public String getActiveRoomCode() { return activeRoomCode; }
    public String getStatusText() { return statusText; }
    public String consumeDisconnectReason() { String s = disconnectReason; disconnectReason = ""; return s; }

    public int playerCount() {
        return (isActive() ? 1 : 0) + remotePlayers.size();
    }

    public List<LanEntry> getDiscoveredLan() {
        long now = System.currentTimeMillis();
        List<LanEntry> out = new ArrayList<>();
        Iterator<Map.Entry<String, LanEntry>> it = lanMap.entrySet().iterator();
        while (it.hasNext()) {
            LanEntry e = it.next().getValue();
            if (now - e.lastSeenMs > 5500L) it.remove();
            else out.add(e);
        }
        return out;
    }

    // ------------------------------------------------------------------ LAN Auto-Discovery (UDP 4445)
    public void startLanListener() {
        if (lanListening) return;
        lanListening = true;
        Thread t = new Thread(() -> {
            DatagramSocket ds = null;
            try {
                ds = new DatagramSocket(null);
                ds.setReuseAddress(true);
                ds.bind(new InetSocketAddress(LAN_UDP_PORT));
                ds.setSoTimeout(800);
                lanListenSock = ds;
                byte[] buf = new byte[512];
                while (lanListening && !ds.isClosed()) {
                    try {
                        DatagramPacket pkt = new DatagramPacket(buf, buf.length);
                        ds.receive(pkt);
                        String msg = new String(pkt.getData(), 0, pkt.getLength(), StandardCharsets.UTF_8);
                        if (!msg.startsWith("JC_LAN|")) continue;
                        String[] p = msg.split("\\|", -1);
                        if (p.length < 6) continue;
                        LanEntry le = new LanEntry();
                        le.worldName = p[1];
                        le.hostName = p[2];
                        le.port = Integer.parseInt(p[3]);
                        le.gameMode = Integer.parseInt(p[4]);
                        le.players = Integer.parseInt(p[5]);
                        le.hostIp = pkt.getAddress().getHostAddress();
                        le.lastSeenMs = System.currentTimeMillis();
                        if (!isHost() || le.port != hostPort || !isLocalAddr(pkt.getAddress())) {
                            lanMap.put(le.hostIp + ":" + le.port, le);
                        }
                    } catch (SocketTimeoutException ignored) {
                    } catch (Exception ignored) {}
                }
            } catch (IOException ignored) {
            } finally {
                if (ds != null) { try { ds.close(); } catch (Exception ignored) {} }
                if (lanListenSock == ds) {
                    lanListenSock = null;
                    lanListening = false;
                }
            }
        }, "JavaCraft-LanListener");
        t.setDaemon(true);
        t.start();
    }

    public void stopLanListener() {
        lanListening = false;
        if (lanListenSock != null) {
            try { lanListenSock.close(); } catch (Exception ignored) {}
            lanListenSock = null;
        }
    }

    private static boolean isLocalAddr(InetAddress addr) {
        if (addr == null) return false;
        if (addr.isLoopbackAddress()) return true;
        try { return NetworkInterface.getByInetAddress(addr) != null; } catch (Exception e) { return false; }
    }

    // ------------------------------------------------------------------ Host Server
    public String startHost(Game game, int port, int guestGm, boolean cheats, boolean publishRelay, boolean tryUpnp) {
        stop();
        if (game.world == null) return "Нет загруженного мира.";
        this.activeGameRef = game;
        this.hostWorld = game.world;
        this.hostWorld.boundNet = this;
        this.hostPort = port;
        this.guestGameMode = guestGm;
        this.allowGuestCheats = cheats;
        this.activeRoomCode = "";
        this.statusText = "Запуск сервера...";
        this.disconnectReason = "";
        this.modifiedBlocks.clear();
        this.remotePlayers.clear();

        try {
            serverSock = new ServerSocket(port);
            this.hostPort = serverSock.getLocalPort();
        } catch (IOException e) {
            return "Не удалось открыть порт " + port + ": " + e.getMessage();
        }
        this.mode = 1;
        this.running = true;

        final ServerSocket ss = serverSock;
        Thread acceptT = new Thread(() -> {
            while (running && ss != null && !ss.isClosed()) {
                try {
                    Socket cs = ss.accept();
                    cs.setTcpNoDelay(true);
                    int pid = nextPeerId.getAndIncrement();
                    DataOutputStream out = new DataOutputStream(new BufferedOutputStream(cs.getOutputStream()));
                    DataInputStream in = new DataInputStream(new BufferedInputStream(cs.getInputStream()));
                    PeerConn pc = new PeerConn(pid, cs, out, false);
                    directPeers.put(pid, pc);
                    Thread rt = new Thread(() -> readDirectPeerLoop(pc, in), "JC-Peer-" + pid);
                    rt.setDaemon(true);
                    rt.start();
                } catch (IOException ignored) {}
            }
        }, "JavaCraft-ServerAccept");
        acceptT.setDaemon(true);
        acceptT.start();

        startLanBroadcaster();
        if (publishRelay) connectHostToRelay();
        if (tryUpnp) tryUpnpMapAsync(this.hostPort);
        return null;
    }

    private void startLanBroadcaster() {
        Thread bt = new Thread(() -> {
            DatagramSocket ds = null;
            try {
                ds = new DatagramSocket();
                ds.setBroadcast(true);
                lanBcastSock = ds;
                while (running && mode == 1 && !ds.isClosed()) {
                    if (hostWorld != null) {
                        String payload = "JC_LAN|" + hostWorld.name.replace('|', ' ')
                                + "|" + Settings.safePlayerName().replace('|', ' ')
                                + "|" + hostPort + "|" + guestGameMode + "|" + playerCount();
                        byte[] data = payload.getBytes(StandardCharsets.UTF_8);
                        try {
                            ds.send(new DatagramPacket(data, data.length, InetAddress.getByName("255.255.255.255"), LAN_UDP_PORT));
                        } catch (Exception ignored) {}
                        try {
                            Enumeration<NetworkInterface> nis = NetworkInterface.getNetworkInterfaces();
                            while (nis.hasMoreElements()) {
                                NetworkInterface ni = nis.nextElement();
                                if (ni.isLoopback() || !ni.isUp()) continue;
                                for (InterfaceAddress ia : ni.getInterfaceAddresses()) {
                                    InetAddress bcast = ia.getBroadcast();
                                    if (bcast != null) {
                                        try { ds.send(new DatagramPacket(data, data.length, bcast, LAN_UDP_PORT)); } catch (Exception ignored2) {}
                                    }
                                }
                            }
                        } catch (Exception ignored) {}
                    }
                    Thread.sleep(1500);
                }
            } catch (Exception ignored) {
            } finally {
                if (ds != null) { try { ds.close(); } catch (Exception ignored) {} }
                if (lanBcastSock == ds) lanBcastSock = null;
            }
        }, "JavaCraft-LanBcast");
        bt.setDaemon(true);
        bt.start();
    }

    private void connectHostToRelay() {
        Thread rt = new Thread(() -> {
            String[] hp = Accounts.parseHostPort(Settings.relayServer, 25566);
            Socket rs = null;
            try {
                rs = new Socket();
                rs.connect(new InetSocketAddress(hp[0], Integer.parseInt(hp[1])), 3000);
                if (!running || mode != 1) return;
                rs.setTcpNoDelay(true);
                hostRelaySock = rs;
                DataOutputStream out = new DataOutputStream(new BufferedOutputStream(rs.getOutputStream()));
                DataInputStream in = new DataInputStream(new BufferedInputStream(rs.getInputStream()));
                hostRelayOut = out;
                out.writeByte('H');
                out.writeUTF(Settings.safePlayerName());
                out.writeUTF(hostWorld != null ? hostWorld.name : "Мир JavaCraft");
                out.writeByte(guestGameMode);
                out.flush();

                int ok = in.readByte();
                if (ok != 1) {
                    return;
                }
                String code = in.readUTF();
                activeRoomCode = code;
                mainQueue.add(() -> {
                    if (hostWorld != null) {
                        statusText = "Комната Relay: " + code;
                        Game g = activeGameRef;
                        if (g != null) g.ui.addChat("Relay-комната открыта! Код для друзей: " + code + " (" + Settings.relayServer + ")", 0xFF55FFAA);
                    }
                });
                Accounts.refreshRelayPresenceAsync(code, hostWorld != null ? hostWorld.name : "");

                while (running && mode == 1 && !rs.isClosed()) {
                    int guestId = in.readInt();
                    int len = in.readInt();
                    int mapKey = 1_000_000 + guestId;
                    if (len == 0) {
                        PeerConn pc = new PeerConn(mapKey, rs, out, true);
                        relayPeers.put(guestId, pc);
                    } else if (len < 0) {
                        PeerConn rem = relayPeers.remove(guestId);
                        handlePeerDisconnect(rem);
                    } else {
                        if (len > MAX_FRAME_LEN) break;
                        byte[] payload = new byte[len];
                        in.readFully(payload);
                        PeerConn pc = relayPeers.get(guestId);
                        if (pc == null) {
                            pc = new PeerConn(mapKey, rs, out, true);
                            relayPeers.put(guestId, pc);
                        }
                        handleHostIncomingPacket(pc, payload);
                    }
                }
            } catch (IOException e) {
                mainQueue.add(() -> {
                    Game g = activeGameRef;
                    if (g != null && isHost()) {
                        g.ui.addChat("Relay недоступен (" + hp[0] + ":" + hp[1] + ") — работает прямое/LAN подключение.", 0xFFFFAA55);
                    }
                });
            } finally {
                if (rs != null) { try { rs.close(); } catch (IOException ignored) {} }
                if (hostRelaySock == rs) {
                    hostRelaySock = null;
                    hostRelayOut = null;
                    activeRoomCode = "";
                }
                for (Integer gid : new ArrayList<>(relayPeers.keySet())) {
                    PeerConn rem = relayPeers.remove(gid);
                    handlePeerDisconnect(rem);
                }
            }
        }, "JavaCraft-HostRelay");
        rt.setDaemon(true);
        rt.start();
    }

    private void tryUpnpMapAsync(int port) {
        Thread ut = new Thread(() -> {
            try {
                String localIp = InetAddress.getLocalHost().getHostAddress();
                try (DatagramSocket ds = new DatagramSocket()) {
                    ds.setSoTimeout(1200);
                    String search = "M-SEARCH * HTTP/1.1\r\n"
                            + "HOST: 239.255.255.250:1900\r\n"
                            + "MAN: \"ssdp:discover\"\r\n"
                            + "MX: 2\r\n"
                            + "ST: urn:schemas-upnp-org:device:InternetGatewayDevice:1\r\n\r\n";
                    byte[] sb = search.getBytes(StandardCharsets.US_ASCII);
                    ds.send(new DatagramPacket(sb, sb.length, InetAddress.getByName("239.255.255.250"), 1900));
                    byte[] rb = new byte[2048];
                    DatagramPacket rp = new DatagramPacket(rb, rb.length);
                    ds.receive(rp);
                    String resp = new String(rp.getData(), 0, rp.getLength(), StandardCharsets.UTF_8);
                    String loc = extractHeader(resp, "LOCATION");
                    if (loc == null) return;
                    String descXml = httpGet(loc, 1200);
                    String[] svc = extractUpnpControlUrl(loc, descXml);
                    if (svc == null) return;
                    String soapAdd = "<?xml version=\"1.0\"?><s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" "
                            + "s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\"><s:Body>"
                            + "<u:AddPortMapping xmlns:u=\"" + svc[1] + "\">"
                            + "<NewRemoteHost></NewRemoteHost><NewExternalPort>" + port + "</NewExternalPort>"
                            + "<NewProtocol>TCP</NewProtocol><NewInternalPort>" + port + "</NewInternalPort>"
                            + "<NewInternalClient>" + localIp + "</NewInternalClient><NewEnabled>1</NewEnabled>"
                            + "<NewPortMappingDescription>JavaCraft</NewPortMappingDescription><NewLeaseDuration>0</NewLeaseDuration>"
                            + "</u:AddPortMapping></s:Body></s:Envelope>";
                    boolean ok = httpSoap(svc[0], svc[1] + "#AddPortMapping", soapAdd, 1200) != null;
                    if (ok) {
                        String soapIp = "<?xml version=\"1.0\"?><s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" "
                                + "s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\"><s:Body>"
                                + "<u:GetExternalIPAddress xmlns:u=\"" + svc[1] + "\"></u:GetExternalIPAddress></s:Body></s:Envelope>";
                        String ipXml = httpSoap(svc[0], svc[1] + "#GetExternalIPAddress", soapIp, 1200);
                        String extIp = extractXmlTag(ipXml, "NewExternalIPAddress");
                        mainQueue.add(() -> {
                            Game g = activeGameRef;
                            if (g != null) {
                                String msg = extIp != null && !extIp.isEmpty()
                                        ? "UPnP: внешний адрес " + extIp + ":" + port + " открыт!"
                                        : "UPnP: порт " + port + " успешно проброшен!";
                                g.ui.addChat(msg, 0xFF55FFAA);
                            }
                        });
                    }
                }
            } catch (Exception ignored) {}
        }, "JavaCraft-UPnP");
        ut.setDaemon(true);
        ut.start();
    }

    // ------------------------------------------------------------------ Client Connection (Direct TCP or Relay Room)
    public void connectDirect(Game game, String host, int port) {
        stop();
        this.activeGameRef = game;
        this.mode = 2;
        this.running = true;
        this.disconnectReason = "";
        this.statusText = "Подключение к " + host + ":" + port + "...";

        Thread ct = new Thread(() -> {
            try {
                Socket s = new Socket();
                s.connect(new InetSocketAddress(host, port), 5000);
                s.setTcpNoDelay(true);
                clientSock = s;
                DataOutputStream out = new DataOutputStream(new BufferedOutputStream(s.getOutputStream()));
                DataInputStream in = new DataInputStream(new BufferedInputStream(s.getInputStream()));
                clientOut = out;
                sendToHost(buildHelloPacket());
                readServerLoop(game, s, in);
            } catch (IOException e) {
                String err = "Не удалось подключиться: " + e.getMessage();
                statusText = err;
                disconnectReason = err;
                stop();
            }
        }, "JavaCraft-ClientDirect");
        ct.setDaemon(true);
        ct.start();
    }

    public void connectRelayRoom(Game game, String relayAddr, String roomCode) {
        stop();
        this.activeGameRef = game;
        this.mode = 2;
        this.running = true;
        this.disconnectReason = "";
        String cleanCode = roomCode != null ? roomCode.trim().toUpperCase(Locale.ROOT) : "";
        String[] hp = Accounts.parseHostPort(relayAddr, 25566);
        this.activeRoomCode = cleanCode;
        this.statusText = "Подключение к комнате " + cleanCode + "...";

        Thread ct = new Thread(() -> {
            try {
                Socket s = new Socket();
                s.connect(new InetSocketAddress(hp[0], Integer.parseInt(hp[1])), 5000);
                s.setTcpNoDelay(true);
                clientSock = s;
                DataOutputStream out = new DataOutputStream(new BufferedOutputStream(s.getOutputStream()));
                DataInputStream in = new DataInputStream(new BufferedInputStream(s.getInputStream()));
                clientOut = out;

                out.writeByte('J');
                out.writeUTF(cleanCode);
                out.writeUTF(Settings.safePlayerName());
                out.flush();

                int ok = in.readByte();
                if (ok != 1) {
                    String err = in.readUTF();
                    statusText = err;
                    disconnectReason = err;
                    s.close();
                    stop();
                    return;
                }
                in.readInt(); // relay assigned guestId
                sendToHost(buildHelloPacket());
                readServerLoop(game, s, in);
            } catch (IOException e) {
                String err = "Ошибка Relay: " + e.getMessage();
                statusText = err;
                disconnectReason = err;
                stop();
            }
        }, "JavaCraft-ClientRelay");
        ct.setDaemon(true);
        ct.start();
    }

    private static boolean isValidNetBlock(int bid) {
        return bid >= 0 && bid < Block.COUNT && (bid == Block.AIR || Block.exists[bid]);
    }

    private void readDirectPeerLoop(PeerConn pc, DataInputStream in) {
        try {
            while (running && mode == 1 && !pc.tcpSock.isClosed()) {
                int len = in.readInt();
                if (len <= 0 || len > MAX_FRAME_LEN) break;
                byte[] payload = new byte[len];
                in.readFully(payload);
                handleHostIncomingPacket(pc, payload);
            }
        } catch (IOException ignored) {
        } finally {
            directPeers.remove(pc.id);
            try { pc.tcpSock.close(); } catch (IOException ignored2) {}
            handlePeerDisconnect(pc);
        }
    }

    private void handlePeerDisconnect(PeerConn pc) {
        if (pc == null) return;
        remotePlayers.remove(pc.id);
        broadcastPacket(buildPlayerRemovePacket(pc.id), pc.id);
        if (pc.username != null && !pc.username.isEmpty()) {
            final String uname = pc.username;
            mainQueue.add(() -> {
                Game g = activeGameRef;
                if (g != null && g.world != null) g.ui.addChat(uname + " вышел из игры.", 0xFFFFFF55);
            });
            broadcastPacket(buildChatPacket("", uname + " вышел из игры.", 0xFFFFFF55), pc.id);
        }
    }

    private void handleHostIncomingPacket(PeerConn pc, byte[] payload) {
        try (DataInputStream pin = new DataInputStream(new ByteArrayInputStream(payload))) {
            int type = pin.readByte() & 255;
            if (type == PKT_HELLO) {
                pc.username = pin.readUTF();
                mainQueue.add(() -> {
                    if (hostWorld == null) return;
                    hostWorld.ensureDrySpawn(false);
                    sendToPeer(pc, buildWelcomePacket(pc.id, hostWorld));
                    if (!modifiedBlocks.isEmpty()) sendToPeer(pc, buildBulkBlocksPacket());
                    pc.welcomed = true;
                    Game g = activeGameRef;
                    String joinMsg = pc.username + " присоединился к игре.";
                    if (g != null) g.ui.addChat(joinMsg, 0xFF55FF55);
                    broadcastPacket(buildChatPacket("", joinMsg, 0xFF55FF55), pc.id);
                    if (g != null) {
                        sendToPeer(pc, buildPlayerStatePacket(0, Settings.safePlayerName(), g.player));
                    }
                    for (RemotePlayer other : remotePlayers.values()) {
                        if (other.id != pc.id) sendToPeer(pc, buildRemoteStatePacket(other));
                    }
                });
            } else if (type == PKT_PLAYER_STATE) {
                pin.readInt(); // ignore spoofed id
                PlayerStateSnap snap = readPlayerStateSnap(pin);
                if (pc.username != null && !pc.username.isEmpty()) snap.username = pc.username;
                mainQueue.add(() -> {
                    RemotePlayer rp = remotePlayers.computeIfAbsent(pc.id, RemotePlayer::new);
                    applyPlayerStateSnap(rp, snap);
                });
                broadcastPacket(buildSnapStatePacket(pc.id, snap), pc.id);
            } else if (type == PKT_BLOCK_SET) {
                int bx = pin.readInt(), by = pin.readInt(), bz = pin.readInt();
                int bid = pin.readInt(), meta = pin.readInt() & 0xFF;
                if (!isValidNetBlock(bid)) return;
                mainQueue.add(() -> {
                    if (hostWorld != null) {
                        suppressBroadcast = true;
                        try { hostWorld.setBlock(bx, by, bz, bid, meta, true); } finally { suppressBroadcast = false; }
                        recordModifiedBlock(bx, by, bz, bid, meta);
                        broadcastPacket(buildBlockSetPacket(bx, by, bz, bid, meta), pc.id);
                    }
                });
            } else if (type == PKT_CHAT) {
                String sender = pin.readUTF();
                String msg = pin.readUTF();
                int col = pin.readInt();
                String useSender = (pc.username != null && !pc.username.isEmpty()) ? pc.username : sender;
                String line = useSender.isEmpty() ? msg : ("<" + useSender + "> " + msg);
                mainQueue.add(() -> {
                    Game g = activeGameRef;
                    if (g != null) g.ui.addChat(line, col);
                });
                broadcastPacket(buildChatPacket(useSender, msg, col), -1);
            } else if (type == PKT_PVP_HIT) {
                int targetId = pin.readInt();
                float dmg = pin.readFloat();
                double kx = pin.readDouble(), ky = pin.readDouble(), kz = pin.readDouble();
                String att = (pc.username != null && !pc.username.isEmpty()) ? pc.username : pin.readUTF();
                if (targetId == 0) {
                    mainQueue.add(() -> {
                        Game g = activeGameRef;
                        if (g != null && g.world != null) {
                            g.player.hurt(g.world, g.entities, DamageSource.playerAttack(0, 0, 0, false, 0).withAttacker(att), dmg, kx, ky, kz);
                        }
                    });
                } else {
                    PeerConn dst = findPeerById(targetId);
                    if (dst != null) sendToPeer(dst, buildPvpPacket(targetId, dmg, kx, ky, kz, att));
                }
            } else if (type == PKT_DROP_SPAWN) {
                long netId = pin.readLong();
                double dx = pin.readDouble(), dy = pin.readDouble(), dz = pin.readDouble();
                double vx = pin.readDouble(), vy = pin.readDouble(), vz = pin.readDouble();
                int delay = pin.readInt();
                Item.Stack st = World.readStack(pin, 20);
                if (!Item.empty(st)) {
                    int recvDelay = Math.min(delay, 12);
                    mainQueue.add(() -> {
                        Game g = activeGameRef;
                        if (g != null && g.entities != null) {
                            g.entities.spawnRemoteDrop(netId, dx, dy, dz, st, vx, vy, vz, recvDelay);
                        }
                    });
                    broadcastPacket(buildDropSpawnPacket(netId, dx, dy, dz, vx, vy, vz, recvDelay, st), pc.id);
                }
            } else if (type == PKT_DROP_PICKUP) {
                long netId = pin.readLong();
                mainQueue.add(() -> {
                    Game g = activeGameRef;
                    if (g != null && g.entities != null) g.entities.removeDropByNetId(netId);
                });
                broadcastPacket(buildDropPickupPacket(netId), pc.id);
            }
        } catch (IOException ignored) {}
    }

    private void readServerLoop(Game game, Socket s, DataInputStream in) {
        try {
            while (running && mode == 2 && !s.isClosed()) {
                int len = in.readInt();
                if (len <= 0 || len > MAX_FRAME_LEN) break;
                byte[] payload = new byte[len];
                in.readFully(payload);
                handleClientIncomingPacket(game, payload);
            }
        } catch (IOException e) {
            if (running && disconnectReason.isEmpty()) disconnectReason = "Соединение разорвано: " + e.getMessage();
        } finally {
            if (running) {
                mainQueue.add(() -> {
                    if (disconnectReason.isEmpty()) disconnectReason = "Соединение с сервером закрыто.";
                    Game g = activeGameRef;
                    if (!testClientOnly && g != null && g.world != null && g.world.isRemoteClient) {
                        g.returnToTitleWithNotice(disconnectReason);
                    }
                    stop();
                });
            }
        }
    }

    private void handleClientIncomingPacket(Game game, byte[] payload) {
        try (DataInputStream pin = new DataInputStream(new ByteArrayInputStream(payload))) {
            int type = pin.readByte() & 255;
            if (type == PKT_WELCOME) {
                myClientId = pin.readInt();
                long seed = pin.readLong();
                int wType = pin.readByte() & 255;
                int sBiome = pin.readByte() & 255;
                boolean genStruct = pin.readBoolean();
                int dim = pin.readByte();
                int gm = pin.readByte() & 255;
                int diff = pin.readByte() & 255;
                boolean allowCmd = pin.readBoolean();
                long time = pin.readLong();
                boolean rain = pin.readBoolean();
                boolean thund = pin.readBoolean();
                double sx = pin.readDouble(), sy = pin.readDouble(), sz = pin.readDouble();
                statusText = "Загрузка мира...";
                if (testClientOnly) {
                    testWelcomed = true;
                } else {
                    mainQueue.add(() -> game.joinMultiplayerWorld(seed, wType, sBiome, genStruct, dim, gm, diff, allowCmd, time, rain, thund, sx, sy, sz));
                }
            } else if (type == PKT_BLOCK_SET) {
                int bx = pin.readInt(), by = pin.readInt(), bz = pin.readInt();
                int bid = pin.readInt(), meta = pin.readInt() & 0xFF;
                if (!isValidNetBlock(bid)) return;
                if (testClientOnly) {
                    testBlocks.put(World.blockKey(bx, by, bz), (bid << 8) | meta);
                } else {
                    mainQueue.add(() -> {
                        if (game.world != null) {
                            suppressBroadcast = true;
                            try { game.world.applyRemoteBlock(bx, by, bz, bid, meta, true); } finally { suppressBroadcast = false; }
                        }
                    });
                }
            } else if (type == PKT_BLOCK_BULK) {
                int count = pin.readInt();
                if (count < 0 || count > (payload.length - 5) / 20 || count > 65_536) return;
                int[] xs = new int[count], ys = new int[count], zs = new int[count], ids = new int[count], ms = new int[count];
                for (int i = 0; i < count; i++) {
                    xs[i] = pin.readInt(); ys[i] = pin.readInt(); zs[i] = pin.readInt();
                    ids[i] = pin.readInt(); ms[i] = pin.readInt() & 0xFF;
                }
                if (testClientOnly) {
                    for (int i = 0; i < count; i++) {
                        if (!isValidNetBlock(ids[i])) continue;
                        testBlocks.put(World.blockKey(xs[i], ys[i], zs[i]), (ids[i] << 8) | ms[i]);
                    }
                } else {
                    mainQueue.add(() -> {
                        if (game.world != null) {
                            suppressBroadcast = true;
                            try {
                                for (int i = 0; i < count; i++) {
                                    if (!isValidNetBlock(ids[i])) continue;
                                    game.world.applyRemoteBlock(xs[i], ys[i], zs[i], ids[i], ms[i], false);
                                }
                                game.world.markAllDirty();
                            } finally {
                                suppressBroadcast = false;
                            }
                        }
                    });
                }
            } else if (type == PKT_PLAYER_STATE) {
                int pid = pin.readInt();
                if (pid == myClientId) return;
                PlayerStateSnap snap = readPlayerStateSnap(pin);
                if (testClientOnly) {
                    RemotePlayer rp = remotePlayers.computeIfAbsent(pid, RemotePlayer::new);
                    applyPlayerStateSnap(rp, snap);
                } else {
                    mainQueue.add(() -> {
                        RemotePlayer rp = remotePlayers.computeIfAbsent(pid, RemotePlayer::new);
                        applyPlayerStateSnap(rp, snap);
                    });
                }
            } else if (type == PKT_PLAYER_REMOVE) {
                int pid = pin.readInt();
                if (testClientOnly) remotePlayers.remove(pid);
                else mainQueue.add(() -> remotePlayers.remove(pid));
            } else if (type == PKT_CHAT) {
                String sender = pin.readUTF();
                String msg = pin.readUTF();
                int col = pin.readInt();
                String line = sender.isEmpty() ? msg : ("<" + sender + "> " + msg);
                if (testClientOnly) {
                    testChats.add(line);
                } else {
                    mainQueue.add(() -> game.ui.addChat(line, col));
                }
            } else if (type == PKT_TIME_WEATHER) {
                long time = pin.readLong();
                boolean rain = pin.readBoolean();
                boolean thund = pin.readBoolean();
                pin.readByte();
                if (!testClientOnly) {
                    mainQueue.add(() -> {
                        if (game.world != null) {
                            game.world.time = time;
                            game.world.raining = rain;
                            game.world.thundering = thund;
                            game.world.rainLevel = rain ? 1f : 0f;
                            game.world.thunderLevel = thund ? 1f : 0f;
                        }
                    });
                }
            } else if (type == PKT_PVP_HIT) {
                int tid = pin.readInt();
                float dmg = pin.readFloat();
                double kx = pin.readDouble(), ky = pin.readDouble(), kz = pin.readDouble();
                String att = pin.readUTF();
                if (tid == myClientId && !testClientOnly) {
                    mainQueue.add(() -> {
                        if (game.world != null) {
                            game.player.hurt(game.world, game.entities, DamageSource.playerAttack(0, 0, 0, false, 0).withAttacker(att), dmg, kx, ky, kz);
                        }
                    });
                }
            } else if (type == PKT_DISCONNECT) {
                disconnectReason = pin.readUTF();
            } else if (type == PKT_DROP_SPAWN) {
                long netId = pin.readLong();
                double dx = pin.readDouble(), dy = pin.readDouble(), dz = pin.readDouble();
                double vx = pin.readDouble(), vy = pin.readDouble(), vz = pin.readDouble();
                int delay = pin.readInt();
                Item.Stack st = World.readStack(pin, 20);
                if (!Item.empty(st)) {
                    if (testClientOnly) {
                        Entities.Drop td = new Entities.Drop(dx, dy, dz, st, delay);
                        td.netId = netId;
                        testDrops.add(td);
                    } else {
                        mainQueue.add(() -> {
                            if (game.entities != null) {
                                game.entities.spawnRemoteDrop(netId, dx, dy, dz, st, vx, vy, vz, Math.min(delay, 12));
                            }
                        });
                    }
                }
            } else if (type == PKT_DROP_PICKUP) {
                long netId = pin.readLong();
                if (testClientOnly) {
                    testDrops.removeIf(d -> d.netId == netId);
                } else {
                    mainQueue.add(() -> {
                        if (game.entities != null) game.entities.removeDropByNetId(netId);
                    });
                }
            }
        } catch (IOException ignored) {}
    }

    // ------------------------------------------------------------------ Game Loop Tick & Outgoing API
    private volatile Game activeGameRef;

    public void tick(Game game) {
        this.activeGameRef = game;
        Runnable r;
        int guard = 256;
        while (guard-- > 0 && (r = mainQueue.poll()) != null) {
            r.run();
        }
        if (!isActive() || game.world == null) return;

        long now = System.currentTimeMillis();
        if (now - lastBroadcastMs >= 50L) {
            lastBroadcastMs = now;
            if (isHost()) {
                byte[] pkt = buildPlayerStatePacket(0, Settings.safePlayerName(), game.player);
                broadcastPacket(pkt, -1);
                if ((++tickCounter % 20) == 0) {
                    broadcastPacket(buildTimeWeatherPacket(game.world), -1);
                    if (!activeRoomCode.isEmpty()) {
                        Accounts.refreshRelayPresenceAsync(activeRoomCode, game.world.name);
                    }
                }
            } else if (isClient() && game.world.isRemoteClient) {
                sendToHost(buildPlayerStatePacket(myClientId, Settings.safePlayerName(), game.player));
            }
        }
    }

    public void sendBlockChange(int x, int y, int z, int id, int meta) {
        if (!isActive() || suppressBroadcast) return;
        if (isHost()) {
            recordModifiedBlock(x, y, z, id, meta);
            broadcastPacket(buildBlockSetPacket(x, y, z, id, meta), -1);
        } else if (isClient()) {
            sendToHost(buildBlockSetPacket(x, y, z, id, meta));
        }
    }

    public void sendChat(Game game, String sender, String msg, int color) {
        if (!isActive()) return;
        byte[] pkt = buildChatPacket(sender, msg, color);
        if (isHost()) {
            game.ui.addChat(sender.isEmpty() ? msg : ("<" + sender + "> " + msg), color);
            broadcastPacket(pkt, -1);
        } else {
            sendToHost(pkt);
        }
    }

    public void sendPvpHit(RemotePlayer target, float dmg, double kx, double ky, double kz) {
        if (!isActive() || target == null) return;
        byte[] pkt = buildPvpPacket(target.id, dmg, kx, ky, kz, Settings.safePlayerName());
        if (isHost()) {
            PeerConn dst = findPeerById(target.id);
            if (dst != null) sendToPeer(dst, pkt);
        } else {
            sendToHost(pkt);
        }
    }

    public void sendDropSpawn(Entities.Drop d) {
        if (!isActive() || suppressBroadcast || d == null || Item.empty(d.stack)) return;
        byte[] pkt = buildDropSpawnPacket(d.netId, d.x, d.y, d.z, d.vx, d.vy, d.vz, Math.min(d.pickupDelay, 12), d.stack);
        if (isHost()) broadcastPacket(pkt, -1);
        else if (isClient()) sendToHost(pkt);
    }

    public void sendDropPickup(long netId) {
        if (!isActive() || suppressBroadcast || netId == 0) return;
        byte[] pkt = buildDropPickupPacket(netId);
        if (isHost()) broadcastPacket(pkt, -1);
        else if (isClient()) sendToHost(pkt);
    }

    public RemotePlayer raycastRemotePlayer(double ox, double oy, double oz, double dx, double dy, double dz, double maxDist) {
        if (!isActive() || remotePlayers.isEmpty()) return null;
        RemotePlayer best = null;
        double bestT = maxDist;
        for (RemotePlayer rp : remotePlayers.values()) {
            double lx = rp.x - ox, lz = rp.z - oz;
            double horizD2 = dx * dx + dz * dz;
            double proj = horizD2 > 1e-6 ? (lx * dx + lz * dz) / horizD2 : Math.hypot(lx, lz);
            if (proj < 0 || proj > bestT) continue;
            double hx = ox + dx * proj, hy = oy + dy * proj, hz = oz + dz * proj;
            if (Math.hypot(hx - rp.x, hz - rp.z) <= 0.48 && hy >= rp.y - 0.1 && hy <= rp.y + 1.9) {
                bestT = proj;
                best = rp;
            }
        }
        return best;
    }

    public void stop() {
        running = false;
        mode = 0;
        activeRoomCode = "";
        if (hostWorld != null && hostWorld.boundNet == this) hostWorld.boundNet = null;
        hostWorld = null;
        if (serverSock != null) { try { serverSock.close(); } catch (IOException ignored) {} serverSock = null; }
        if (clientSock != null) { try { clientSock.close(); } catch (IOException ignored) {} clientSock = null; }
        clientOut = null;
        if (hostRelaySock != null) { try { hostRelaySock.close(); } catch (IOException ignored) {} hostRelaySock = null; }
        hostRelayOut = null;
        if (lanBcastSock != null) { try { lanBcastSock.close(); } catch (Exception ignored) {} lanBcastSock = null; }
        for (PeerConn pc : directPeers.values()) { try { pc.tcpSock.close(); } catch (IOException ignored) {} }
        directPeers.clear();
        relayPeers.clear();
        remotePlayers.clear();
        mainQueue.clear();
    }

    // ------------------------------------------------------------------ Helpers & Packet Codecs
    private void recordModifiedBlock(int x, int y, int z, int id, int meta) {
        if (modifiedBlocks.size() > 50_000) return;
        modifiedBlocks.put(World.blockKey(x, y, z), (id << 8) | (meta & 255));
    }

    private PeerConn findPeerById(int id) {
        PeerConn pc = directPeers.get(id);
        if (pc != null) return pc;
        for (PeerConn rp : relayPeers.values()) if (rp.id == id) return rp;
        return null;
    }

    private void broadcastPacket(byte[] payload, int excludePeerId) {
        for (PeerConn pc : directPeers.values()) {
            if (pc.welcomed && pc.id != excludePeerId) sendToPeer(pc, payload);
        }
        if (hostRelayOut != null && !relayPeers.isEmpty()) {
            for (Map.Entry<Integer, PeerConn> e : relayPeers.entrySet()) {
                if (e.getValue().welcomed && e.getValue().id != excludePeerId) {
                    sendToRelayGuest(e.getKey(), payload);
                }
            }
        }
    }

    private void sendToPeer(PeerConn pc, byte[] payload) {
        if (pc == null) return;
        if (!pc.isRelay) {
            try {
                synchronized (pc.tcpOut) {
                    pc.tcpOut.writeInt(payload.length);
                    pc.tcpOut.write(payload);
                    pc.tcpOut.flush();
                }
            } catch (IOException ignored) {}
        } else {
            sendToRelayGuest(pc.id - 1_000_000, payload);
        }
    }

    private void sendToRelayGuest(int guestId, byte[] payload) {
        DataOutputStream ro = hostRelayOut;
        if (ro == null) return;
        try {
            synchronized (ro) {
                ro.writeInt(guestId);
                ro.writeInt(payload.length);
                ro.write(payload);
                ro.flush();
            }
        } catch (IOException ignored) {}
    }

    private void sendToHost(byte[] payload) {
        DataOutputStream co = clientOut;
        if (co == null) return;
        try {
            synchronized (co) {
                co.writeInt(payload.length);
                co.write(payload);
                co.flush();
            }
        } catch (IOException ignored) {}
    }

    private static byte[] buildHelloPacket() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream(64);
        DataOutputStream out = new DataOutputStream(baos);
        out.writeByte(PKT_HELLO);
        out.writeUTF(Settings.safePlayerName());
        return baos.toByteArray();
    }

    private byte[] buildWelcomePacket(int assignId, World w) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(128);
            DataOutputStream out = new DataOutputStream(baos);
            out.writeByte(PKT_WELCOME);
            out.writeInt(assignId);
            out.writeLong(w.seed);
            out.writeByte(w.worldType);
            out.writeByte(w.singleBiome);
            out.writeBoolean(w.generateStructures);
            out.writeByte(w.dimension);
            out.writeByte(guestGameMode);
            out.writeByte(w.worldDifficulty);
            out.writeBoolean(allowGuestCheats);
            out.writeLong(w.time);
            out.writeBoolean(w.raining);
            out.writeBoolean(w.thundering);
            out.writeDouble(w.spawnX);
            out.writeDouble(w.spawnY);
            out.writeDouble(w.spawnZ);
            return baos.toByteArray();
        } catch (IOException e) { return new byte[0]; }
    }

    private byte[] buildBulkBlocksPacket() {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(256);
            DataOutputStream out = new DataOutputStream(baos);
            List<Map.Entry<Long, Integer>> list = new ArrayList<>(modifiedBlocks.entrySet());
            out.writeByte(PKT_BLOCK_BULK);
            out.writeInt(list.size());
            for (Map.Entry<Long, Integer> e : list) {
                long k = e.getKey();
                int x = World.keyX(k), y = World.keyY(k), z = World.keyZ(k);
                int packed = e.getValue();
                out.writeInt(x); out.writeInt(y); out.writeInt(z);
                out.writeInt(packed >>> 8); out.writeInt(packed & 255);
            }
            return baos.toByteArray();
        } catch (IOException e) { return new byte[0]; }
    }

    private static byte[] buildBlockSetPacket(int x, int y, int z, int id, int meta) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(32);
            DataOutputStream out = new DataOutputStream(baos);
            out.writeByte(PKT_BLOCK_SET);
            out.writeInt(x); out.writeInt(y); out.writeInt(z);
            out.writeInt(id); out.writeInt(meta);
            return baos.toByteArray();
        } catch (IOException e) { return new byte[0]; }
    }

    private static byte[] buildPlayerStatePacket(int pid, String uname, Player p) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(128);
            DataOutputStream out = new DataOutputStream(baos);
            out.writeByte(PKT_PLAYER_STATE);
            out.writeInt(pid);
            out.writeUTF(uname);
            out.writeDouble(p.x); out.writeDouble(p.y); out.writeDouble(p.z);
            out.writeFloat(p.yaw); out.writeFloat(p.pitch); out.writeFloat(p.bodyYaw);
            out.writeFloat(p.walkPhase); out.writeFloat(p.walkAmount);
            int flags = (p.sneaking ? 1 : 0) | (p.sprinting ? 2 : 0) | (p.swimming ? 4 : 0) | (p.gliding ? 8 : 0);
            out.writeByte(flags);
            out.writeFloat(p.swingAnim);
            out.writeByte(Math.min(127, p.hurtTimer));
            out.writeInt(!Item.empty(p.held()) ? p.held().id : 0);
            for (int i = 0; i < 4; i++) out.writeInt(!Item.empty(p.armor[i]) ? p.armor[i].id : 0);
            return baos.toByteArray();
        } catch (IOException e) { return new byte[0]; }
    }

    private static byte[] buildRemoteStatePacket(RemotePlayer rp) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(128);
            DataOutputStream out = new DataOutputStream(baos);
            out.writeByte(PKT_PLAYER_STATE);
            out.writeInt(rp.id);
            out.writeUTF(rp.username);
            out.writeDouble(rp.x); out.writeDouble(rp.y); out.writeDouble(rp.z);
            out.writeFloat(rp.yaw); out.writeFloat(rp.pitch); out.writeFloat(rp.bodyYaw);
            out.writeFloat(rp.walkPhase); out.writeFloat(rp.walkAmount);
            int flags = (rp.sneaking ? 1 : 0) | (rp.sprinting ? 2 : 0) | (rp.swimming ? 4 : 0) | (rp.gliding ? 8 : 0);
            out.writeByte(flags);
            out.writeFloat(rp.swingAnim);
            out.writeByte(Math.min(127, rp.hurtTimer));
            out.writeInt(rp.heldItemId);
            for (int i = 0; i < 4; i++) out.writeInt(!Item.empty(rp.armor[i]) ? rp.armor[i].id : 0);
            return baos.toByteArray();
        } catch (IOException e) { return new byte[0]; }
    }

    private static final class PlayerStateSnap {
        String username;
        double x, y, z;
        float yaw, pitch, bodyYaw, walkPhase, walkAmount, swingAnim;
        int flags, hurtTimer, heldItemId;
        final int[] armorIds = new int[4];
    }

    private static PlayerStateSnap readPlayerStateSnap(DataInputStream pin) throws IOException {
        PlayerStateSnap s = new PlayerStateSnap();
        s.username = pin.readUTF();
        s.x = pin.readDouble(); s.y = pin.readDouble(); s.z = pin.readDouble();
        s.yaw = pin.readFloat(); s.pitch = pin.readFloat(); s.bodyYaw = pin.readFloat();
        s.walkPhase = pin.readFloat(); s.walkAmount = pin.readFloat();
        s.flags = pin.readByte() & 255;
        s.swingAnim = pin.readFloat();
        s.hurtTimer = pin.readByte() & 255;
        s.heldItemId = pin.readInt();
        for (int i = 0; i < 4; i++) s.armorIds[i] = pin.readInt();
        return s;
    }

    private static void applyPlayerStateSnap(RemotePlayer rp, PlayerStateSnap s) {
        rp.prevX = rp.x; rp.prevY = rp.y; rp.prevZ = rp.z;
        rp.prevWalkPhase = rp.walkPhase; rp.prevWalkAmount = rp.walkAmount;
        rp.username = s.username;
        rp.x = s.x; rp.y = s.y; rp.z = s.z;
        if (rp.prevX == 0 && rp.prevY == 0 && rp.prevZ == 0) { rp.prevX = rp.x; rp.prevY = rp.y; rp.prevZ = rp.z; }
        rp.yaw = s.yaw; rp.pitch = s.pitch; rp.bodyYaw = s.bodyYaw;
        rp.walkPhase = s.walkPhase; rp.walkAmount = s.walkAmount;
        rp.sneaking = (s.flags & 1) != 0;
        rp.sprinting = (s.flags & 2) != 0;
        rp.swimming = (s.flags & 4) != 0;
        rp.gliding = (s.flags & 8) != 0;
        rp.swingAnim = s.swingAnim;
        rp.hurtTimer = s.hurtTimer;
        rp.heldItemId = s.heldItemId;
        for (int i = 0; i < 4; i++) {
            int aid = s.armorIds[i];
            rp.armor[i] = (aid > 0 && aid < Item.exists.length && Item.exists[aid]) ? new Item.Stack(aid, 1) : null;
        }
        rp.lastUpdateMs = System.currentTimeMillis();
    }

    private static byte[] buildSnapStatePacket(int pid, PlayerStateSnap s) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(128);
            DataOutputStream out = new DataOutputStream(baos);
            out.writeByte(PKT_PLAYER_STATE);
            out.writeInt(pid);
            out.writeUTF(s.username != null ? s.username : "Игрок");
            out.writeDouble(s.x); out.writeDouble(s.y); out.writeDouble(s.z);
            out.writeFloat(s.yaw); out.writeFloat(s.pitch); out.writeFloat(s.bodyYaw);
            out.writeFloat(s.walkPhase); out.writeFloat(s.walkAmount);
            out.writeByte(s.flags);
            out.writeFloat(s.swingAnim);
            out.writeByte(Math.min(127, s.hurtTimer));
            out.writeInt(s.heldItemId);
            for (int i = 0; i < 4; i++) out.writeInt(s.armorIds[i]);
            return baos.toByteArray();
        } catch (IOException e) { return new byte[0]; }
    }

    private static byte[] buildPlayerRemovePacket(int pid) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(8);
            DataOutputStream out = new DataOutputStream(baos);
            out.writeByte(PKT_PLAYER_REMOVE);
            out.writeInt(pid);
            return baos.toByteArray();
        } catch (IOException e) { return new byte[0]; }
    }

    private static byte[] buildChatPacket(String sender, String msg, int col) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(96);
            DataOutputStream out = new DataOutputStream(baos);
            out.writeByte(PKT_CHAT);
            out.writeUTF(sender);
            out.writeUTF(msg);
            out.writeInt(col);
            return baos.toByteArray();
        } catch (IOException e) { return new byte[0]; }
    }

    private static byte[] buildTimeWeatherPacket(World w) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(16);
            DataOutputStream out = new DataOutputStream(baos);
            out.writeByte(PKT_TIME_WEATHER);
            out.writeLong(w.time);
            out.writeBoolean(w.raining);
            out.writeBoolean(w.thundering);
            out.writeByte(w.dimension);
            return baos.toByteArray();
        } catch (IOException e) { return new byte[0]; }
    }

    private static byte[] buildPvpPacket(int tid, float dmg, double kx, double ky, double kz, String att) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(64);
            DataOutputStream out = new DataOutputStream(baos);
            out.writeByte(PKT_PVP_HIT);
            out.writeInt(tid);
            out.writeFloat(dmg);
            out.writeDouble(kx); out.writeDouble(ky); out.writeDouble(kz);
            out.writeUTF(att != null ? att : "");
            return baos.toByteArray();
        } catch (IOException e) { return new byte[0]; }
    }

    private static byte[] buildDropSpawnPacket(long netId, double x, double y, double z,
                                               double vx, double vy, double vz, int delay, Item.Stack st) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(96);
            DataOutputStream out = new DataOutputStream(baos);
            out.writeByte(PKT_DROP_SPAWN);
            out.writeLong(netId);
            out.writeDouble(x); out.writeDouble(y); out.writeDouble(z);
            out.writeDouble(vx); out.writeDouble(vy); out.writeDouble(vz);
            out.writeInt(delay);
            World.writeStack(out, st);
            return baos.toByteArray();
        } catch (IOException e) { return new byte[0]; }
    }

    private static byte[] buildDropPickupPacket(long netId) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(16);
            DataOutputStream out = new DataOutputStream(baos);
            out.writeByte(PKT_DROP_PICKUP);
            out.writeLong(netId);
            return baos.toByteArray();
        } catch (IOException e) { return new byte[0]; }
    }

    private static String extractHeader(String raw, String name) {
        for (String line : raw.split("\\r?\\n")) {
            int col = line.indexOf(':');
            if (col > 0 && line.substring(0, col).trim().equalsIgnoreCase(name)) {
                return line.substring(col + 1).trim();
            }
        }
        return null;
    }

    private static String httpGet(String urlStr, int timeoutMs) throws IOException {
        HttpURLConnection c = (HttpURLConnection) URI.create(urlStr).toURL().openConnection();
        c.setConnectTimeout(timeoutMs);
        c.setReadTimeout(timeoutMs);
        try (InputStream is = c.getInputStream()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String[] extractUpnpControlUrl(String baseUrl, String xml) {
        if (xml == null) return null;
        String[] types = {"urn:schemas-upnp-org:service:WANIPConnection:1", "urn:schemas-upnp-org:service:WANPPPConnection:1"};
        for (String st : types) {
            int idx = xml.indexOf(st);
            if (idx >= 0) {
                int end = xml.indexOf("</service>", idx);
                String chunk = end > idx ? xml.substring(idx, end) : xml.substring(idx);
                String ctrl = extractXmlTag(chunk, "controlURL");
                if (ctrl != null && !ctrl.isEmpty()) {
                    try {
                        URI resolved = URI.create(baseUrl).resolve(ctrl);
                        return new String[]{resolved.toString(), st};
                    } catch (Exception ignored) {}
                }
            }
        }
        return null;
    }

    private static String extractXmlTag(String xml, String tag) {
        if (xml == null) return null;
        String open = "<" + tag + ">", close = "</" + tag + ">";
        int a = xml.indexOf(open), b = xml.indexOf(close, a + open.length());
        return (a >= 0 && b > a) ? xml.substring(a + open.length(), b).trim() : null;
    }

    private static String httpSoap(String urlStr, String action, String body, int timeoutMs) {
        try {
            HttpURLConnection c = (HttpURLConnection) URI.create(urlStr).toURL().openConnection();
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setConnectTimeout(timeoutMs);
            c.setReadTimeout(timeoutMs);
            c.setRequestProperty("Content-Type", "text/xml; charset=\"utf-8\"");
            c.setRequestProperty("SOAPAction", "\"" + action + "\"");
            try (OutputStream os = c.getOutputStream()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }
            if (c.getResponseCode() >= 200 && c.getResponseCode() < 300) {
                try (InputStream is = c.getInputStream()) {
                    return new String(is.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        } catch (Exception ignored) {}
        return null;
    }
}
