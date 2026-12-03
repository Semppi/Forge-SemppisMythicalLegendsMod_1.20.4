package net.semppi.semppis_mythical_legends_mod.world;

/**
 * Stable, seed-derived shape recipes for the second-generation Raw continent
 * geometry.
 *
 * <p>This class is deliberately pure geometry. It never reads or writes a
 * chunk, biome, density function or other Minecraft world-generation state.
 * The profiles only change how SML's overlay compares its own candidate
 * sites.</p>
 */
public final class ContinentShapeV2 {
    public static final int VERSION = 2;

    private static final long SALT_ARCHETYPE = 0x4C957F2D18B6A30EL;
    private static final long SALT_SIZE = 0x71A30CE49D285B6FL;
    private static final long SALT_ROTATION = 0x2F6B84D10AC7953EL;
    private static final long SALT_PROPORTION = 0x63D19A4F27B850CEL;
    private static final long SALT_TAPER = 0x18C5E73A9B406D2FL;

    private ContinentShapeV2() {}

    /** The deliberately small Step-1 collection. */
    public enum Archetype {
        SIMPLE_POTATO,
        ELONGATED_POTATO,
        ROUNDED_WEDGE
    }

    public enum Size {
        SMALL(0.92),
        MEDIUM(1.00),
        LARGE(1.08);

        private final double scale;

        Size(double scale) {
            this.scale = scale;
        }

        double scale() {
            return scale;
        }
    }

    /**
     * A complete stable recipe. Direction labels are intentionally absent:
     * Southern, Western and similar identities do not determine map-space
     * position, rotation or silhouette.
     */
    public record Profile(
            Archetype archetype,
            Size size,
            double rotationRadians,
            double axisRatio,
            double taperStrength
    ) {}

    public static Profile profile(long stableKey) {
        int archetypeRoll = (int) Math.floorMod(
                mix64(stableKey ^ SALT_ARCHETYPE), 10L
        );
        Archetype archetype = archetypeRoll < 5
                ? Archetype.SIMPLE_POTATO
                : archetypeRoll < 8
                ? Archetype.ELONGATED_POTATO
                : Archetype.ROUNDED_WEDGE;

        int sizeRoll = (int) Math.floorMod(
                mix64(stableKey ^ SALT_SIZE), 4L
        );
        Size size = sizeRoll == 0
                ? Size.SMALL
                : sizeRoll == 3 ? Size.LARGE : Size.MEDIUM;

        double rotation = unit(mix64(stableKey ^ SALT_ROTATION))
                * Math.PI * 2.0;
        double proportion = unit(mix64(stableKey ^ SALT_PROPORTION));
        double taper = unit(mix64(stableKey ^ SALT_TAPER));

        double axisRatio = switch (archetype) {
            case SIMPLE_POTATO -> 0.96 + proportion * 0.08;
            case ELONGATED_POTATO -> 1.20 + proportion * 0.18;
            case ROUNDED_WEDGE -> 1.06 + proportion * 0.10;
        };
        double taperStrength = archetype == Archetype.ROUNDED_WEDGE
                ? 0.20 + taper * 0.10 : 0.0;

        return new Profile(
                archetype, size, rotation, axisRatio, taperStrength
        );
    }

    /**
     * Returns the candidate's shaped squared distance. Competing sites share
     * the same point, so selecting the smallest result creates one complete
     * puzzle partition without gaps or overlaps.
     */
    public static double distanceSquared(
            double deltaX, double deltaZ, double baseScale,
            Profile profile) {
        double cosine = Math.cos(profile.rotationRadians());
        double sine = Math.sin(profile.rotationRadians());
        double along = deltaX * cosine + deltaZ * sine;
        double across = -deltaX * sine + deltaZ * cosine;

        double rootRatio = Math.sqrt(profile.axisRatio());
        double lengthScale = profile.size().scale() * rootRatio;
        double widthScale = profile.size().scale() / rootRatio;

        if (profile.archetype() == Archetype.ROUNDED_WEDGE) {
            double normalizedAlong = clamp(
                    along / (baseScale * lengthScale), -1.0, 1.0
            );
            widthScale *= 1.0
                    + profile.taperStrength() * normalizedAlong;
        }

        double shapedAlong = along / lengthScale;
        double shapedAcross = across / widthScale;
        return shapedAlong * shapedAlong + shapedAcross * shapedAcross;
    }

    private static double clamp(double value, double minimum,
                                double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private static double unit(long value) {
        return (value >>> 11) * 0x1.0p-53;
    }

    private static long mix64(long value) {
        value ^= value >>> 33;
        value *= 0xFF51AFD7ED558CCDL;
        value ^= value >>> 33;
        value *= 0xC4CEB9FE1A85EC53L;
        value ^= value >>> 33;
        return value;
    }
}
