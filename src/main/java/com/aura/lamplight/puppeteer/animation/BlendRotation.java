package com.aura.lamplight.puppeteer.animation;

public final class BlendRotation {
    private BlendRotation() {}

    public static Vector3 shortest(final Vector3 degrees) {
        Vector3 direct = new Vector3(wrap(degrees.x()), wrap(degrees.y()), wrap(degrees.z()));
        Vector3 flipped = new Vector3(wrap(degrees.x() + 180.0F), wrap(180.0F - degrees.y()), wrap(degrees.z() + 180.0F));
        return lengthSquared(flipped) < lengthSquared(direct) ? flipped : direct;
    }

    private static float wrap(final float degrees) {
        float wrapped = degrees % 360.0F;
        if (wrapped >= 180.0F) {
            wrapped -= 360.0F;
        } else if (wrapped < -180.0F) {
            wrapped += 360.0F;
        }
        return wrapped;
    }

    private static float lengthSquared(final Vector3 v) {
        return v.x() * v.x() + v.y() * v.y() + v.z() * v.z();
    }
}
