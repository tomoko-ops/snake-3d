package snake3d.graphics;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Procedural 3D geometry generator producing clean watertight meshes with accurate normals.
 */
public final class MeshBuilder {
    private MeshBuilder() {
    }

    private static final class Builder {
        final List<Float> verts = new ArrayList<>();
        final List<Integer> indices = new ArrayList<>();

        int addVertex(float px, float py, float pz, float nx, float ny, float nz, float u, float v) {
            int idx = verts.size() / 8;
            verts.add(px);
            verts.add(py);
            verts.add(pz);
            verts.add(nx);
            verts.add(ny);
            verts.add(nz);
            verts.add(u);
            verts.add(v);
            return idx;
        }

        void addTri(int a, int b, int c) {
            indices.add(a);
            indices.add(b);
            indices.add(c);
        }

        void addQuad(int a, int b, int c, int d) {
            addTri(a, b, c);
            addTri(a, c, d);
        }

        Mesh build() {
            float[] v = new float[verts.size()];
            for (int i = 0; i < v.length; i++) {
                v[i] = verts.get(i);
            }
            int[] idx = new int[indices.size()];
            for (int i = 0; i < idx.length; i++) {
                idx[i] = indices.get(i);
            }
            return new Mesh(v, idx);
        }
    }

    /**
     * Chamfered box centered at origin with dimensions (w, h, d) and edge bevel.
     * Built via subdivided cube projection with analytical chamfer normals for crisp specular edge highlights.
     */
    public static Mesh createBeveledBox(float w, float h, float d, float bevel) {
        Builder b = new Builder();
        float hx = w * 0.5f;
        float hy = h * 0.5f;
        float hz = d * 0.5f;
        float r = Math.max(0.001f, Math.min(bevel, Math.min(hx, Math.min(hy, hz)) * 0.45f));

        // Inner core half-extents
        float ix = hx - r;
        float iy = hy - r;
        float iz = hz - r;

        // 6 faces, each a 3x3 grid of quads -> smooth chamfered edges and corners
        int[][] faceAxes = {
                {0, 1, 2, 1},  // +Z
                {0, 1, 2, -1}, // -Z
                {2, 1, 0, 1},  // +X
                {2, 1, 0, -1}, // -X
                {0, 2, 1, 1},  // +Y
                {0, 2, 1, -1}  // -Y
        };

        float[] half = {hx, hy, hz};
        float[] inner = {ix, iy, iz};

        for (int f = 0; f < 6; f++) {
            int axU = faceAxes[f][0];
            int axV = faceAxes[f][1];
            int axN = faceAxes[f][2];
            int sign = faceAxes[f][3];

            // Determine UV orientation so triangle winding is CCW outward
            float[] uVals = {-half[axU], -inner[axU], inner[axU], half[axU]};
            float[] vVals = {-half[axV], -inner[axV], inner[axV], half[axV]};

            int[][] grid = new int[4][4];
            for (int iv = 0; iv < 4; iv++) {
                for (int iu = 0; iu < 4; iu++) {
                    float[] p = new float[3];
                    p[axU] = uVals[iu];
                    p[axV] = vVals[iv];
                    p[axN] = sign * half[axN];

                    // Clamp to inner box to find nearest point on core, then normalize offset for chamfer
                    float cx = Math.max(-ix, Math.min(ix, p[0]));
                    float cy = Math.max(-iy, Math.min(iy, p[1]));
                    float cz = Math.max(-iz, Math.min(iz, p[2]));

                    Vector3f dir = new Vector3f(p[0] - cx, p[1] - cy, p[2] - cz);
                    if (dir.lengthSquared() < 1e-8f) {
                        dir.set(0, 0, 0);
                        dir.setComponent(axN, sign);
                    } else {
                        dir.normalize();
                    }

                    float px = cx + dir.x * r;
                    float py = cy + dir.y * r;
                    float pz = cz + dir.z * r;

                    float u = (uVals[iu] + half[axU]) / (2.0f * half[axU]);
                    float v = (vVals[iv] + half[axV]) / (2.0f * half[axV]);
                    grid[iv][iu] = b.addVertex(px, py, pz, dir.x, dir.y, dir.z, u, v);
                }
            }

            // Ensure outward CCW winding by testing the center quad normal
            boolean flip = shouldFlipFace(axU, axV, axN, sign);
            for (int iv = 0; iv < 3; iv++) {
                for (int iu = 0; iu < 3; iu++) {
                    int v00 = grid[iv][iu];
                    int v10 = grid[iv][iu + 1];
                    int v11 = grid[iv + 1][iu + 1];
                    int v01 = grid[iv + 1][iu];
                    if (flip) {
                        b.addQuad(v00, v01, v11, v10);
                    } else {
                        b.addQuad(v00, v10, v11, v01);
                    }
                }
            }
        }
        return b.build();
    }

    private static boolean shouldFlipFace(int axU, int axV, int axN, int sign) {
        Vector3f u = new Vector3f();
        Vector3f v = new Vector3f();
        Vector3f n = new Vector3f();
        u.setComponent(axU, 1.0f);
        v.setComponent(axV, 1.0f);
        n.setComponent(axN, sign);
        Vector3f cross = new Vector3f(u).cross(v);
        return cross.dot(n) < 0.0f;
    }

    public static Mesh createSphere(int stacks, int slices) {
        Builder b = new Builder();
        int[][] grid = new int[stacks + 1][slices + 1];

        for (int i = 0; i <= stacks; i++) {
            double phi = Math.PI * i / stacks;
            float y = (float) Math.cos(phi);
            float ringR = (float) Math.sin(phi);
            float v = (float) i / stacks;

            for (int j = 0; j <= slices; j++) {
                double theta = 2.0 * Math.PI * j / slices;
                float x = ringR * (float) Math.cos(theta);
                float z = ringR * (float) Math.sin(theta);
                float u = (float) j / slices;
                grid[i][j] = b.addVertex(x, y, z, x, y, z, u, v);
            }
        }

        for (int i = 0; i < stacks; i++) {
            for (int j = 0; j < slices; j++) {
                int a = grid[i][j];
                int c = grid[i + 1][j];
                int d = grid[i + 1][j + 1];
                int e = grid[i][j + 1];
                // Outward CCW winding
                if (i != 0) {
                    b.addTri(a, e, c);
                }
                if (i != stacks - 1) {
                    b.addTri(e, d, c);
                }
            }
        }
        return b.build();
    }

    public static Mesh createCylinder(int slices) {
        Builder b = new Builder();
        int[] topRing = new int[slices + 1];
        int[] botRing = new int[slices + 1];

        for (int j = 0; j <= slices; j++) {
            double theta = 2.0 * Math.PI * j / slices;
            float x = (float) Math.cos(theta);
            float z = (float) Math.sin(theta);
            float u = (float) j / slices;
            topRing[j] = b.addVertex(x, 0.5f, z, x, 0.0f, z, u, 1.0f);
            botRing[j] = b.addVertex(x, -0.5f, z, x, 0.0f, z, u, 0.0f);
        }

        for (int j = 0; j < slices; j++) {
            b.addQuad(botRing[j], topRing[j], topRing[j + 1], botRing[j + 1]);
        }

        // Top and bottom caps
        int topCenter = b.addVertex(0, 0.5f, 0, 0, 1, 0, 0.5f, 0.5f);
        int botCenter = b.addVertex(0, -0.5f, 0, 0, -1, 0, 0.5f, 0.5f);
        int[] topCap = new int[slices + 1];
        int[] botCap = new int[slices + 1];
        for (int j = 0; j <= slices; j++) {
            double theta = 2.0 * Math.PI * j / slices;
            float x = (float) Math.cos(theta);
            float z = (float) Math.sin(theta);
            topCap[j] = b.addVertex(x, 0.5f, z, 0, 1, 0, x * 0.5f + 0.5f, z * 0.5f + 0.5f);
            botCap[j] = b.addVertex(x, -0.5f, z, 0, -1, 0, x * 0.5f + 0.5f, z * 0.5f + 0.5f);
        }
        for (int j = 0; j < slices; j++) {
            b.addTri(topCenter, topCap[j + 1], topCap[j]);
            b.addTri(botCenter, botCap[j], botCap[j + 1]);
        }

        return b.build();
    }

    /**
     * Sculpted sleek 3D snake head facing +Z with tapered snout, jaw widening, and brow ridges.
     */
    public static Mesh createSnakeHead() {
        int stacks = 24;
        int slices = 30;
        int vertCount = (stacks + 1) * (slices + 1);
        Vector3f[] positions = new Vector3f[vertCount];
        Vector3f[] normals = new Vector3f[vertCount];
        float[] us = new float[vertCount];
        float[] vs = new float[vertCount];

        for (int i = 0; i <= stacks; i++) {
            double phi = Math.PI * i / stacks; // 0 = nose (+Z), PI = back (-Z)
            float zBase = (float) Math.cos(phi);
            float ringR = (float) Math.sin(phi);

            // t=0 at nose (+Z), t=1 at back of head (-Z)
            float t = (1.0f - zBase) * 0.5f;
            // Tapered snout -> widest at jaw/cheek (t ~ 0.58) -> smoothly meets neck at back (t=1)
            float widthProfile = 0.34f + 0.68f * (float) Math.sin(Math.pow(t, 0.70) * Math.PI * 0.78);
            float heightProfile = 0.28f + 0.44f * (float) Math.sin(Math.pow(t, 0.75) * Math.PI * 0.80);
            float zPos = zBase * 0.68f + 0.08f;

            for (int j = 0; j <= slices; j++) {
                double theta = 2.0 * Math.PI * j / slices;
                float cx = (float) Math.cos(theta);
                float cy = (float) Math.sin(theta);

                float px = ringR * cx * widthProfile;
                float py = ringR * cy * heightProfile;

                if (py < 0.0f) {
                    py *= 0.58f;
                } else {
                    float browZone = (float) Math.exp(-Math.pow((zPos - 0.18f) / 0.22f, 2.0));
                    float browRidge = browZone * (float) Math.pow(Math.max(0.0f, Math.abs(cx) * 0.85f), 2.0) * 0.10f;
                    py += browRidge * ringR;
                }

                int idx = i * (slices + 1) + j;
                positions[idx] = new Vector3f(px, py, zPos);
                normals[idx] = new Vector3f();
                us[idx] = (float) j / slices;
                vs[idx] = (float) i / stacks;
            }
        }

        List<Integer> tris = new ArrayList<>();
        for (int i = 0; i < stacks; i++) {
            for (int j = 0; j < slices; j++) {
                int a = i * (slices + 1) + j;
                int c = (i + 1) * (slices + 1) + j;
                int d = (i + 1) * (slices + 1) + (j + 1);
                int e = i * (slices + 1) + (j + 1);

                // Orientation: from +Z tip toward -Z back, theta CCW around +Z
                if (i != 0) {
                    addAccumulatedTri(tris, positions, normals, a, c, e);
                }
                if (i != stacks - 1) {
                    addAccumulatedTri(tris, positions, normals, e, c, d);
                }
            }
        }

        // Blend seam normals across j=0 and j=slices
        for (int i = 0; i <= stacks; i++) {
            int first = i * (slices + 1);
            int last = first + slices;
            Vector3f sum = new Vector3f(normals[first]).add(normals[last]);
            if (sum.lengthSquared() > 1e-8f) {
                sum.normalize();
                normals[first].set(sum);
                normals[last].set(sum);
            }
        }

        float[] verts = new float[vertCount * 8];
        for (int k = 0; k < vertCount; k++) {
            Vector3f p = positions[k];
            Vector3f n = normals[k];
            if (n.lengthSquared() > 1e-8f) {
                n.normalize();
            } else {
                n.set(0, 1, 0);
            }
            int base = k * 8;
            verts[base] = p.x;
            verts[base + 1] = p.y;
            verts[base + 2] = p.z;
            verts[base + 3] = n.x;
            verts[base + 4] = n.y;
            verts[base + 5] = n.z;
            verts[base + 6] = us[k];
            verts[base + 7] = vs[k];
        }

        int[] idxArr = new int[tris.size()];
        for (int k = 0; k < idxArr.length; k++) {
            idxArr[k] = tris.get(k);
        }
        return new Mesh(verts, idxArr);
    }

    private static void addAccumulatedTri(List<Integer> tris, Vector3f[] pos, Vector3f[] norm, int i0, int i1, int i2) {
        tris.add(i0);
        tris.add(i1);
        tris.add(i2);
        Vector3f e1 = new Vector3f(pos[i1]).sub(pos[i0]);
        Vector3f e2 = new Vector3f(pos[i2]).sub(pos[i0]);
        Vector3f fn = e1.cross(e2);
        norm[i0].add(fn);
        norm[i1].add(fn);
        norm[i2].add(fn);
    }

    /**
     * Flat-shaded faceted cut gem crystal for the Golden Bonus pickup.
     */
    public static Mesh createFacetedCrystal() {
        Builder b = new Builder();
        int sides = 8;
        float rMid = 0.62f;
        float rCrown = 0.36f;
        float yTop = 0.92f;
        float yCrown = 0.34f;
        float yGirdle = 0.0f;
        float yBot = -0.85f;

        Vector3f top = new Vector3f(0, yTop, 0);
        Vector3f bot = new Vector3f(0, yBot, 0);
        Vector3f[] crown = new Vector3f[sides];
        Vector3f[] girdle = new Vector3f[sides];

        for (int i = 0; i < sides; i++) {
            double a1 = 2.0 * Math.PI * i / sides;
            double a2 = a1 + Math.PI / sides;
            girdle[i] = new Vector3f((float) Math.cos(a1) * rMid, yGirdle, (float) Math.sin(a1) * rMid);
            crown[i] = new Vector3f((float) Math.cos(a2) * rCrown, yCrown, (float) Math.sin(a2) * rCrown);
        }

        for (int i = 0; i < sides; i++) {
            int next = (i + 1) % sides;
            // Top pyramid facets
            addFlatTri(b, top, crown[next], crown[i]);
            // Upper crown facets
            addFlatTri(b, crown[i], crown[next], girdle[next]);
            addFlatTri(b, crown[i], girdle[next], girdle[i]);
            // Lower pavilion facets
            addFlatTri(b, girdle[i], girdle[next], bot);
        }
        return b.build();
    }

    private static void addFlatTri(Builder b, Vector3f p0, Vector3f p1, Vector3f p2) {
        Vector3f e1 = new Vector3f(p1).sub(p0);
        Vector3f e2 = new Vector3f(p2).sub(p0);
        Vector3f n = e1.cross(e2);
        if (n.lengthSquared() < 1e-8f) {
            return;
        }
        n.normalize();
        int i0 = b.addVertex(p0.x, p0.y, p0.z, n.x, n.y, n.z, 0, 0);
        int i1 = b.addVertex(p1.x, p1.y, p1.z, n.x, n.y, n.z, 1, 0);
        int i2 = b.addVertex(p2.x, p2.y, p2.z, n.x, n.y, n.z, 0.5f, 1);
        b.addTri(i0, i1, i2);
    }

    public static Mesh createTorus(float majorR, float minorR, int majorSegs, int minorSegs) {
        Builder b = new Builder();
        int[][] grid = new int[majorSegs + 1][minorSegs + 1];

        for (int i = 0; i <= majorSegs; i++) {
            double u = 2.0 * Math.PI * i / majorSegs;
            float cu = (float) Math.cos(u);
            float su = (float) Math.sin(u);

            for (int j = 0; j <= minorSegs; j++) {
                double v = 2.0 * Math.PI * j / minorSegs;
                float cv = (float) Math.cos(v);
                float sv = (float) Math.sin(v);

                float r = majorR + minorR * cv;
                float px = r * cu;
                float py = minorR * sv;
                float pz = r * su;

                float nx = cv * cu;
                float ny = sv;
                float nz = cv * su;

                grid[i][j] = b.addVertex(px, py, pz, nx, ny, nz, (float) i / majorSegs, (float) j / minorSegs);
            }
        }

        for (int i = 0; i < majorSegs; i++) {
            for (int j = 0; j < minorSegs; j++) {
                int a = grid[i][j];
                int c = grid[i + 1][j];
                int d = grid[i + 1][j + 1];
                int e = grid[i][j + 1];
                b.addQuad(a, e, d, c);
            }
        }
        return b.build();
    }

    public static Mesh createFullscreenQuad() {
        Builder b = new Builder();
        int a = b.addVertex(-1.0f, -1.0f, 0.0f, 0, 0, 1, 0.0f, 0.0f);
        int c = b.addVertex(1.0f, -1.0f, 0.0f, 0, 0, 1, 1.0f, 0.0f);
        int d = b.addVertex(1.0f, 1.0f, 0.0f, 0, 0, 1, 1.0f, 1.0f);
        int e = b.addVertex(-1.0f, 1.0f, 0.0f, 0, 0, 1, 0.0f, 1.0f);
        b.addQuad(a, c, d, e);
        return b.build();
    }

    /**
     * Smooth unit cone along +Y (y in [-0.5, 0.5], base radius 1.0 at y=-0.5, apex at y=+0.5).
     */
    public static Mesh createCone(int slices) {
        Builder b = new Builder();
        float ny = (float) (1.0 / Math.sqrt(2.0));
        float nr = (float) (1.0 / Math.sqrt(2.0));

        int[] baseVerts = new int[slices + 1];
        int[] apexVerts = new int[slices + 1];
        for (int i = 0; i <= slices; i++) {
            double theta = 2.0 * Math.PI * i / slices;
            float cx = (float) Math.cos(theta);
            float sz = (float) Math.sin(theta);
            baseVerts[i] = b.addVertex(cx, -0.5f, sz, cx * nr, ny, sz * nr, (float) i / slices, 0.0f);
            apexVerts[i] = b.addVertex(0.0f, 0.5f, 0.0f, cx * nr, ny, sz * nr, (float) i / slices, 1.0f);
        }

        for (int i = 0; i < slices; i++) {
            b.addTri(baseVerts[i], apexVerts[i], baseVerts[i + 1]);
        }

        // Bottom cap
        int botCenter = b.addVertex(0.0f, -0.5f, 0.0f, 0.0f, -1.0f, 0.0f, 0.5f, 0.5f);
        int[] capVerts = new int[slices + 1];
        for (int i = 0; i <= slices; i++) {
            double theta = 2.0 * Math.PI * i / slices;
            float cx = (float) Math.cos(theta);
            float sz = (float) Math.sin(theta);
            capVerts[i] = b.addVertex(cx, -0.5f, sz, 0.0f, -1.0f, 0.0f, cx * 0.5f + 0.5f, sz * 0.5f + 0.5f);
        }
        for (int i = 0; i < slices; i++) {
            b.addTri(botCenter, capVerts[i], capVerts[i + 1]);
        }

        return b.build();
    }

    /**
     * Flat-shaded 4-sided pyramid (y in [-0.5, 0.5], base 1.0 x 1.0).
     */
    public static Mesh createPyramid() {
        Builder b = new Builder();
        Vector3f apex = new Vector3f(0.0f, 0.5f, 0.0f);
        Vector3f p0 = new Vector3f(-0.5f, -0.5f, -0.5f);
        Vector3f p1 = new Vector3f(0.5f, -0.5f, -0.5f);
        Vector3f p2 = new Vector3f(0.5f, -0.5f, 0.5f);
        Vector3f p3 = new Vector3f(-0.5f, -0.5f, 0.5f);

        addFlatTri(b, p0, apex, p1);
        addFlatTri(b, p1, apex, p2);
        addFlatTri(b, p2, apex, p3);
        addFlatTri(b, p3, apex, p0);

        addFlatTri(b, p0, p1, p2);
        addFlatTri(b, p0, p2, p3);
        return b.build();
    }
}
