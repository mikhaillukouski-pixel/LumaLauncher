package javacraft;

import java.io.*;
import java.nio.file.*;

final class Hotbars {
    private static final int VERSION = 21;
    private final Item.Stack[][] rows = new Item.Stack[5][];
    private Path folder;

    void open(Path root) {
        if (root.equals(folder)) return;
        folder = root;
        for (int i = 0; i < rows.length; i++) {
            rows[i] = null;
            Path file = file(i);
            if (!Files.isRegularFile(file)) continue;
            try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
                if (in.readInt() != VERSION) continue;
                Item.Stack[] items = new Item.Stack[9];
                for (int j = 0; j < 9; j++) {
                    Item.Stack st = World.readStack(in, VERSION);
                    if (st != null && (st.id >= Item.MAX || !Item.exists[st.id] || st.count < 1 || st.count > st.max()))
                        throw new IOException("Invalid item");
                    items[j] = st;
                }
                rows[i] = items;
            } catch (IOException | RuntimeException e) {
                System.err.println("Hotbar " + (i + 1) + ": " + e);
            }
        }
    }

    private Path file(int row) { return folder.resolve("bar-" + row + ".dat"); }
    Item.Stack[] row(int i) { return rows[i]; }

    void save(int i, Player player) throws IOException {
        Files.createDirectories(folder);
        Path temp = Files.createTempFile(folder, "bar", ".tmp");
        Item.Stack[] items = new Item.Stack[9];
        try {
            try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(temp)))) {
                out.writeInt(VERSION);
                for (int j = 0; j < 9; j++) {
                    Item.Stack st = player.inv[j];
                    items[j] = Item.empty(st) ? null : st.copy();
                    World.writeStack(out, items[j]);
                }
            }
            Files.move(temp, file(i), StandardCopyOption.REPLACE_EXISTING);
            rows[i] = items;
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    void apply(int i, Player player) {
        if (rows[i] == null) return;
        for (int j = 0; j < 9; j++) {
            Item.Stack st = rows[i][j];
            player.inv[j] = Item.empty(st) ? null : st.copy();
        }
        player.onSelectChanged();
    }
}

