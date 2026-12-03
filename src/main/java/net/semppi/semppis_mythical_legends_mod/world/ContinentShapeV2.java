package net.semppi.semppis_mythical_legends_mod.world;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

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
    public static final int IMPLEMENTATION_STEP = 2;

    private static final long SALT_ARCHETYPE = 0x4C957F2D18B6A30EL;
    private static final long SALT_SIZE = 0x71A30CE49D285B6FL;
    private static final long SALT_ROTATION = 0x2F6B84D10AC7953EL;
    private static final long SALT_PROPORTION = 0x63D19A4F27B850CEL;
    private static final long SALT_TAPER = 0x18C5E73A9B406D2FL;
    private static final long SALT_FEATURE = 0x52B7D18C390E64AFL;
    private static final long SALT_FEATURE_ANGLE = 0x0D68A43F2B91C75EL;
    private static final long SALT_FEATURE_SCALE = 0x7E21C5B8493AD60FL;
    private static final int MAX_CACHED_PROFILES = 4_096;
    private static final double SHOULDER_ANGLE = 0.52;
    private static final double SHOULDER_COSINE = Math.cos(SHOULDER_ANGLE);
    private static final double SHOULDER_SINE = Math.sin(SHOULDER_ANGLE);
    private static final Map<Long, Profile> PROFILE_CACHE =
            new ConcurrentHashMap<>();

    private ContinentShapeV2() {}

    /** The deliberately restrained V2 foundation collection. */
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
     * Optional Step-2 personality laid over the foundational body. NONE is
     * intentionally common so many regions remain pleasantly potato-like.
     */
    public enum Feature {
        NONE,
        HAT,
        SHOULDER,
        TAIL,
        BROAD_LOBE,
        BROAD_INDENTATION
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
            double taperStrength,
            Feature feature,
            double featureAngleRadians,
            double featureScale,
            double rotationCosine,
            double rotationSine,
            double featureCosine,
            double featureSine
    ) {}

    public static Profile profile(long stableKey) {
        Profile cached = PROFILE_CACHE.get(stableKey);
        if (cached != null) {
            return cached;
        }

        Profile created = createProfile(stableKey);
        if (PROFILE_CACHE.size() >= MAX_CACHED_PROFILES) {
            PROFILE_CACHE.clear();
        }
        Profile previous = PROFILE_CACHE.putIfAbsent(stableKey, created);
        return previous == null ? created : previous;
    }

    private static Profile createProfile(long stableKey) {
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
        int featureRoll = (int) Math.floorMod(
                mix64(stableKey ^ SALT_FEATURE), 20L
        );
        Feature feature = featureRoll < 8
                ? Feature.NONE
                : featureRoll < 12
                ? Feature.HAT
                : featureRoll < 15
                ? Feature.SHOULDER
                : featureRoll < 17
                ? Feature.TAIL
                : featureRoll < 19
                ? Feature.BROAD_LOBE
                : Feature.BROAD_INDENTATION;
        double featureAngle = unit(
                mix64(stableKey ^ SALT_FEATURE_ANGLE)
        ) * Math.PI * 2.0;
        double featureScale = 0.88 + unit(
                mix64(stableKey ^ SALT_FEATURE_SCALE)
        ) * 0.24;

        double axisRatio = switch (archetype) {
            case SIMPLE_POTATO -> 0.96 + proportion * 0.08;
            case ELONGATED_POTATO -> 1.20 + proportion * 0.18;
            case ROUNDED_WEDGE -> 1.06 + proportion * 0.10;
        };
        double taperStrength = archetype == Archetype.ROUNDED_WEDGE
                ? 0.20 + taper * 0.10 : 0.0;

        return new Profile(
                archetype, size, rotation, axisRatio, taperStrength,
                feature, featureAngle, featureScale,
                Math.cos(rotation), Math.sin(rotation),
                Math.cos(featureAngle), Math.sin(featureAngle)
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
        double cosine = profile.rotationCosine();
        double sine = profile.rotationSine();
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
        double baseDistance = shapedAlong * shapedAlong
                + shapedAcross * shapedAcross;

        return switch (profile.feature()) {
            case NONE -> baseDistance;
            case HAT -> attachmentDistance(
                    baseDistance,
                    lobeDistance(
                            deltaX, deltaZ, baseScale, profile,
                            profile.featureCosine(), profile.featureSine(),
                            0.55, 0.56, 0.50, 0.18
                    )
            );
            case SHOULDER -> attachmentDistance(
                    baseDistance,
                    Math.min(
                            lobeDistance(
                                    deltaX, deltaZ, baseScale, profile,
                                    shoulderCosine(profile, false),
                                    shoulderSine(profile, false),
                                    0.47, 0.52, 0.44, 0.20
                            ),
                            lobeDistance(
                                    deltaX, deltaZ, baseScale, profile,
                                    shoulderCosine(profile, true),
                                    shoulderSine(profile, true),
                                    0.47, 0.52, 0.44, 0.20
                            )
                    )
            );
            case TAIL -> attachmentDistance(
                    baseDistance,
                    lobeDistance(
                            deltaX, deltaZ, baseScale, profile,
                            profile.featureCosine(), profile.featureSine(),
                            0.63, 0.70, 0.30, 0.22
                    )
            );
            case BROAD_LOBE -> attachmentDistance(
                    baseDistance,
                    lobeDistance(
                            deltaX, deltaZ, baseScale, profile,
                            profile.featureCosine(), profile.featureSine(),
                            0.46, 0.70, 0.62, 0.16
                    )
            );
            case BROAD_INDENTATION -> baseDistance
                    + indentationPenalty(
                            deltaX, deltaZ, baseScale, profile
                    );
        };
    }

    /**
     * A feature may improve its owner's score, but never replace the body's
     * score with an unrelated second minimum. This keeps hats, tails and lobes
     * attached to their potato instead of behaving like miniature islands.
     */
    private static double attachmentDistance(double baseDistance,
                                             double featureDistance) {
        return Math.min(
                baseDistance,
                Math.max(featureDistance, baseDistance * 0.62)
        );
    }

    private static double lobeDistance(
            double deltaX, double deltaZ, double baseScale,
            Profile profile, double cosine, double sine,
            double offsetFactor,
            double lengthFactor, double widthFactor, double biasFactor) {
        double featureScale = profile.featureScale();
        double offset = baseScale * profile.size().scale()
                * offsetFactor * featureScale;
        double localX = deltaX - cosine * offset;
        double localZ = deltaZ - sine * offset;
        double along = localX * cosine + localZ * sine;
        double across = -localX * sine + localZ * cosine;

        double lengthScale = profile.size().scale()
                * lengthFactor * featureScale;
        double widthScale = profile.size().scale()
                * widthFactor * featureScale;
        double bias = baseScale * biasFactor;
        return square(along / lengthScale)
                + square(across / widthScale)
                + bias * bias;
    }

    /**
     * Raises this site's score only in a broad boundary-facing pocket. The
     * pocket never reaches the site centre, so it can form a bay or bite but
     * cannot punch a hole through the owning region by itself.
     */
    private static double indentationPenalty(
            double deltaX, double deltaZ, double baseScale,
            Profile profile) {
        double cosine = profile.featureCosine();
        double sine = profile.featureSine();
        double offset = baseScale * profile.size().scale()
                * 0.76 * profile.featureScale();
        double localX = deltaX - cosine * offset;
        double localZ = deltaZ - sine * offset;
        double along = localX * cosine + localZ * sine;
        double across = -localX * sine + localZ * cosine;
        double radiusAlong = baseScale * 0.52 * profile.featureScale();
        double radiusAcross = baseScale * 0.44 * profile.featureScale();
        double normalized = square(along / radiusAlong)
                + square(across / radiusAcross);
        if (normalized >= 1.0) {
            return 0.0;
        }
        double falloff = 1.0 - normalized;
        return square(baseScale) * 0.16 * falloff * falloff;
    }

    private static double square(double value) {
        return value * value;
    }

    private static double shoulderCosine(Profile profile, boolean positive) {
        double product = profile.featureSine() * SHOULDER_SINE;
        return profile.featureCosine() * SHOULDER_COSINE
                + (positive ? -product : product);
    }

    private static double shoulderSine(Profile profile, boolean positive) {
        double product = profile.featureCosine() * SHOULDER_SINE;
        return profile.featureSine() * SHOULDER_COSINE
                + (positive ? product : -product);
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
