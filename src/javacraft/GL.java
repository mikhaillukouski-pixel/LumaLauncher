package javacraft;

import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.HashMap;

import static org.lwjgl.opengl.GL33.*;

/** Small OpenGL helpers: shaders, textures, meshes, vertex builders. */
public final class GL {
    private GL() {}

    // ---------------------------------------------------------------- Shader
    public static final class Shader {
        public final int id;
        private final HashMap<String, Integer> locs = new HashMap<>();
        private static final FloatBuffer MAT = BufferUtils.createFloatBuffer(16);

        public Shader(String vs, String fs) {
            int v = compile(GL_VERTEX_SHADER, vs), f = compile(GL_FRAGMENT_SHADER, fs);
            id = glCreateProgram();
            glAttachShader(id, v); glAttachShader(id, f);
            glLinkProgram(id);
            if (glGetProgrami(id, GL_LINK_STATUS) == 0) throw new RuntimeException("Link: " + glGetProgramInfoLog(id));
            glDeleteShader(v); glDeleteShader(f);
        }
        private static int compile(int type, String src) {
            int s = glCreateShader(type);
            glShaderSource(s, src);
            glCompileShader(s);
            if (glGetShaderi(s, GL_COMPILE_STATUS) == 0) throw new RuntimeException("Shader: " + glGetShaderInfoLog(s) + "\n" + src);
            return s;
        }
        public void use() { glUseProgram(id); }
        int loc(String n) { return locs.computeIfAbsent(n, k -> glGetUniformLocation(id, k)); }
        public void set(String n, Matrix4f m) { m.get(MAT); glUniformMatrix4fv(loc(n), false, MAT); }
        public void set(String n, float v) { glUniform1f(loc(n), v); }
        public void seti(String n, int v) { glUniform1i(loc(n), v); }
        public void set(String n, float a, float b, float c) { glUniform3f(loc(n), a, b, c); }
        public void set(String n, float a, float b, float c, float d) { glUniform4f(loc(n), a, b, c, d); }
        public void delete() { glDeleteProgram(id); }
    }

    // ---------------------------------------------------------------- Texture
    public static int texture(int[] argb, int w, int h, boolean linear) {
        return texture(argb, w, h, linear, 0);
    }

    public static int texture(int[] argb, int w, int h, boolean linear, int mipLevels) {
        ByteBuffer buf = BufferUtils.createByteBuffer(w * h * 4);
        for (int p : argb) {
            buf.put((byte) (p >> 16)).put((byte) (p >> 8)).put((byte) p).put((byte) (p >>> 24));
        }
        buf.flip();
        int t = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, t);
        glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, buf);
        if (mipLevels > 0) {
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAX_LEVEL, mipLevels);
            glGenerateMipmap(GL_TEXTURE_2D);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST_MIPMAP_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        } else {
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, linear ? GL_LINEAR : GL_NEAREST);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, linear ? GL_LINEAR : GL_NEAREST);
        }
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        return t;
    }

    public static void updateTexture(int texId, int[] argb, int w, int h) {
        ByteBuffer buf = BufferUtils.createByteBuffer(w * h * 4);
        for (int p : argb) {
            buf.put((byte) (p >> 16)).put((byte) (p >> 8)).put((byte) p).put((byte) (p >>> 24));
        }
        buf.flip();
        glBindTexture(GL_TEXTURE_2D, texId);
        glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
        glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, buf);
    }

    public static void updateAtlasMipmaps(int texId, int mipLevels) {
        glBindTexture(GL_TEXTURE_2D, texId);
        if (mipLevels > 0) {
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAX_LEVEL, mipLevels);
            glGenerateMipmap(GL_TEXTURE_2D);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST_MIPMAP_LINEAR);
        } else {
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAX_LEVEL, 0);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        }
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
    }

    // ---------------------------------------------------------------- Vertex builder
    /** Growable direct byte buffer for vertex data. */
    public static final class VB {
        public ByteBuffer buf;
        public int verts;
        public VB(int cap) { buf = MemoryUtil.memAlloc(cap); }
        public void ensure(int more) {
            if (buf.remaining() < more) {
                int ncap = Math.max(buf.capacity() * 2, buf.position() + more);
                buf = MemoryUtil.memRealloc(buf, ncap);
            }
        }
        public VB f(float v) { buf.putFloat(v); return this; }
        public VB b(int v) { buf.put((byte) v); return this; }
        public void reset() { buf.clear(); verts = 0; }
        public void free() {
            if (buf != null) {
                MemoryUtil.memFree(buf);
                buf = null;
            }
        }
    }

    // ---------------------------------------------------------------- Mesh
    /** VAO+VBO with an attribute layout. Layout entries: {size, type(0=float,1=ubyte norm,2=ubyte raw)} */
    public static final class Mesh {
        public final int vao, vbo;
        public int count; // vertices or indices
        final int stride;
        public Mesh(int[][] layout, boolean quadIndexed) {
            vao = glGenVertexArrays(); vbo = glGenBuffers();
            glBindVertexArray(vao);
            glBindBuffer(GL_ARRAY_BUFFER, vbo);
            int s = 0;
            for (int[] a : layout) s += a[1] == 0 ? a[0] * 4 : a[0];
            stride = s;
            int off = 0;
            for (int i = 0; i < layout.length; i++) {
                int[] a = layout[i];
                glEnableVertexAttribArray(i);
                if (a[1] == 0) { glVertexAttribPointer(i, a[0], GL_FLOAT, false, stride, off); off += a[0] * 4; }
                else { glVertexAttribPointer(i, a[0], GL_UNSIGNED_BYTE, a[1] == 1, stride, off); off += a[0]; }
            }
            if (quadIndexed) glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, quadEbo());
            glBindVertexArray(0);
        }
        /** Upload vb contents. If quad indexed, count = quads*6 indices. */
        public void upload(VB vb, boolean quads) {
            ByteBuffer b = vb.buf.duplicate(); b.flip();
            if (quads) ensureQuadEbo(vb.verts / 4);
            glBindBuffer(GL_ARRAY_BUFFER, vbo);
            glBufferData(GL_ARRAY_BUFFER, b, GL_DYNAMIC_DRAW);
            count = quads ? vb.verts / 4 * 6 : vb.verts;
        }
        public void uploadRaw(ByteBuffer b, int verts, boolean quads) {
            if (quads) ensureQuadEbo(verts / 4);
            glBindBuffer(GL_ARRAY_BUFFER, vbo);
            glBufferData(GL_ARRAY_BUFFER, b, GL_STATIC_DRAW);
            count = quads ? verts / 4 * 6 : verts;
        }
        public void drawQuads() {
            if (count == 0) return;
            glBindVertexArray(vao);
            glDrawElements(GL_TRIANGLES, count, GL_UNSIGNED_INT, 0);
        }
        public void draw(int mode) {
            if (count == 0) return;
            glBindVertexArray(vao);
            glDrawArrays(mode, 0, count);
        }
        public void delete() { glDeleteBuffers(vbo); glDeleteVertexArrays(vao); }
    }

    private static int quadEbo = 0;
    public static final int MAX_QUADS = 1 << 17;
    private static int currentMaxQuads = 0;

    static int quadEbo() {
        if (quadEbo == 0) {
            quadEbo = glGenBuffers();
            ensureQuadEbo(MAX_QUADS);
        }
        return quadEbo;
    }

    static void ensureQuadEbo(int quads) {
        if (quadEbo == 0) quadEbo = glGenBuffers();
        if (quads <= currentMaxQuads) return;
        int target = Math.max(MAX_QUADS, currentMaxQuads);
        while (target < quads) target <<= 1;
        IntBuffer ib = MemoryUtil.memAllocInt(target * 6);
        try {
            RenderAddon addon=RenderAddon.Registry.get();
            if(addon!=null){
                addon.indices(MemoryUtil.memByteBuffer(MemoryUtil.memAddress(ib),target*24),target);
                ib.position(target*6);
            } else for (int i = 0; i < target; i++) {
                int b = i * 4;
                ib.put(b).put(b + 1).put(b + 2).put(b).put(b + 2).put(b + 3);
            }
            ib.flip();
            int prevVao = glGetInteger(GL_VERTEX_ARRAY_BINDING);
            glBindVertexArray(0);
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, quadEbo);
            glBufferData(GL_ELEMENT_ARRAY_BUFFER, ib, GL_STATIC_DRAW);
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);
            glBindVertexArray(prevVao);
            currentMaxQuads = target;
        } finally {
            MemoryUtil.memFree(ib);
        }
    }
}
