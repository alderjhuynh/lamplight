package com.aura.lamplight.folio.spell;

import java.util.ArrayList;
import java.util.List;

public final class GalefistGeometry {
    private GalefistGeometry() {}

    public static final double BOX_SIZE = 2.0D;

    public static final double RENDER_SIZE = 2.0D;
    public static final double START_DISTANCE = 0.5D;
    public static final double FACE_OFFSET = -0.25D;
    public static final float FLARE_DEGREES = 10.0F;
    public static final float WALL_SCALE_X = 2.0F;
    public static final float WALL_SCALE_Y = 1.0F;

    public static final int FRAME_COUNT = 5;
    public static final int TICKS_PER_FRAME = 1;
    public static final int LIFETIME_TICKS = FRAME_COUNT * TICKS_PER_FRAME;

    public record Frame(
        double fx, double fy, double fz,
        double rx, double ry, double rz,
        double ux, double uy, double uz
    ) {}

    public record Quad(
        float x, float y, float z,
        float qx, float qy, float qz, float qw,
        float halfX, float halfY
    ) {}

    public record Cube(double cx, double cy, double cz, Frame frame, double half) {

        public double[] bounds() {
            double ex = half * (Math.abs(frame.fx()) + Math.abs(frame.rx()) + Math.abs(frame.ux()));
            double ey = half * (Math.abs(frame.fy()) + Math.abs(frame.ry()) + Math.abs(frame.uy()));
            double ez = half * (Math.abs(frame.fz()) + Math.abs(frame.rz()) + Math.abs(frame.uz()));
            return new double[] {cx - ex, cy - ey, cz - ez, cx + ex, cy + ey, cz + ez};
        }

        public boolean intersects(
            final double minX, final double minY, final double minZ,
            final double maxX, final double maxY, final double maxZ
        ) {
            double ex = (maxX - minX) * 0.5D;
            double ey = (maxY - minY) * 0.5D;
            double ez = (maxZ - minZ) * 0.5D;
            double tx = (minX + maxX) * 0.5D - cx;
            double ty = (minY + maxY) * 0.5D - cy;
            double tz = (minZ + maxZ) * 0.5D - cz;

            double[][] cubeAxes = {
                {frame.fx(), frame.fy(), frame.fz()},
                {frame.rx(), frame.ry(), frame.rz()},
                {frame.ux(), frame.uy(), frame.uz()}
            };
            double[][] worldAxes = {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}};

            for (double[] axis : worldAxes) {
                if (separated(axis, tx, ty, tz, ex, ey, ez, cubeAxes)) {
                    return false;
                }
            }
            for (double[] axis : cubeAxes) {
                if (separated(axis, tx, ty, tz, ex, ey, ez, cubeAxes)) {
                    return false;
                }
            }
            for (double[] w : worldAxes) {
                for (double[] c : cubeAxes) {
                    double[] axis = cross(w, c);
                    if (axis[0] * axis[0] + axis[1] * axis[1] + axis[2] * axis[2] < 1.0E-9D) {
                        continue;
                    }
                    if (separated(axis, tx, ty, tz, ex, ey, ez, cubeAxes)) {
                        return false;
                    }
                }
            }
            return true;
        }

        private boolean separated(
            final double[] axis,
            final double tx, final double ty, final double tz,
            final double ex, final double ey, final double ez,
            final double[][] cubeAxes
        ) {
            double rBox = ex * Math.abs(axis[0]) + ey * Math.abs(axis[1]) + ez * Math.abs(axis[2]);
            double rCube = half * (Math.abs(dot(cubeAxes[0], axis))
                + Math.abs(dot(cubeAxes[1], axis))
                + Math.abs(dot(cubeAxes[2], axis)));
            return Math.abs(tx * axis[0] + ty * axis[1] + tz * axis[2]) > rBox + rCube;
        }
    }

    public static Frame frame(final float yawDegrees, final float pitchDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        double pitch = Math.toRadians(pitchDegrees);

        double fx = -Math.sin(yaw) * Math.cos(pitch);
        double fy = -Math.sin(pitch);
        double fz = Math.cos(yaw) * Math.cos(pitch);

        double rx = -Math.cos(yaw);
        double ry = 0.0D;
        double rz = -Math.sin(yaw);

        double[] up = cross(new double[] {rx, ry, rz}, new double[] {fx, fy, fz});
        return new Frame(fx, fy, fz, rx, ry, rz, up[0], up[1], up[2]);
    }

    public static Cube cube(
        final double eyeX, final double eyeY, final double eyeZ, final float yawDegrees, final float pitchDegrees
    ) {
        Frame frame = frame(yawDegrees, pitchDegrees);
        double half = BOX_SIZE * 0.5D;
        double distance = START_DISTANCE + half;
        return new Cube(
            eyeX + frame.fx() * distance,
            eyeY + frame.fy() * distance,
            eyeZ + frame.fz() * distance,
            frame,
            half
        );
    }

    public static List<Quad> quads(
        final Frame frame,
        final double renderHalf,
        final double faceOffset,
        final float flareDegrees,
        final float wallScaleX,
        final float wallScaleY
    ) {
        double[] forward = {frame.fx(), frame.fy(), frame.fz()};
        double[] right = {frame.rx(), frame.ry(), frame.rz()};
        double[] up = {frame.ux(), frame.uy(), frame.uz()};

        double[][] wallNormals = {up, neg(up), neg(right), right};

        double theta = Math.toRadians(flareDegrees);
        double sin = Math.sin(theta);
        double cos = Math.cos(theta);

        float halfX = (float) (renderHalf * wallScaleX);
        float halfY = (float) (renderHalf * wallScaleY);

        List<Quad> quads = new ArrayList<>(8);
        for (double[] n : wallNormals) {
            // Wall hinged on its front edge; the back edge swings outward (towards +n) by theta.
            double[] along = add(scale(forward, -cos), scale(n, sin));
            double[] facing = add(scale(n, cos), scale(forward, sin));
            double[] centre = add(
                add(scale(n, renderHalf * (1.0D + sin)), scale(forward, renderHalf * (1.0D - cos))),
                scale(n, faceOffset));

            quads.add(quad(centre, along, facing, halfX, halfY));
            quads.add(quad(centre, along, neg(facing), halfX, halfY));
        }
        return quads;
    }

    private static Quad quad(
        final double[] centre,
        final double[] along,
        final double[] facing,
        final float halfX,
        final float halfY
    ) {
        double[] y = cross(facing, along);
        float[] q = toQuaternion(along, y, facing);
        return new Quad(
            (float) centre[0], (float) centre[1], (float) centre[2],
            q[0], q[1], q[2], q[3],
            halfX, halfY);
    }

    static float[] toQuaternion(final double[] xAxis, final double[] yAxis, final double[] zAxis) {
        double m00 = xAxis[0], m10 = xAxis[1], m20 = xAxis[2];
        double m01 = yAxis[0], m11 = yAxis[1], m21 = yAxis[2];
        double m02 = zAxis[0], m12 = zAxis[1], m22 = zAxis[2];

        double x;
        double y;
        double z;
        double w;
        double trace = m00 + m11 + m22;
        if (trace > 0.0D) {
            double s = Math.sqrt(trace + 1.0D) * 2.0D;
            w = 0.25D * s;
            x = (m21 - m12) / s;
            y = (m02 - m20) / s;
            z = (m10 - m01) / s;
        } else if (m00 > m11 && m00 > m22) {
            double s = Math.sqrt(1.0D + m00 - m11 - m22) * 2.0D;
            w = (m21 - m12) / s;
            x = 0.25D * s;
            y = (m01 + m10) / s;
            z = (m02 + m20) / s;
        } else if (m11 > m22) {
            double s = Math.sqrt(1.0D + m11 - m00 - m22) * 2.0D;
            w = (m02 - m20) / s;
            x = (m01 + m10) / s;
            y = 0.25D * s;
            z = (m12 + m21) / s;
        } else {
            double s = Math.sqrt(1.0D + m22 - m00 - m11) * 2.0D;
            w = (m10 - m01) / s;
            x = (m02 + m20) / s;
            y = (m12 + m21) / s;
            z = 0.25D * s;
        }
        return new float[] {(float) x, (float) y, (float) z, (float) w};
    }

    private static double[] add(final double[] a, final double[] b) {
        return new double[] {a[0] + b[0], a[1] + b[1], a[2] + b[2]};
    }

    private static double[] scale(final double[] a, final double s) {
        return new double[] {a[0] * s, a[1] * s, a[2] * s};
    }

    private static double[] neg(final double[] a) {
        return scale(a, -1.0D);
    }

    private static double dot(final double[] a, final double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] cross(final double[] a, final double[] b) {
        return new double[] {
            a[1] * b[2] - a[2] * b[1],
            a[2] * b[0] - a[0] * b[2],
            a[0] * b[1] - a[1] * b[0]
        };
    }
}
