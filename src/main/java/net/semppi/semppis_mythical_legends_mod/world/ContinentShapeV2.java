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
    public static final String IMPLEMENTATION_STEP = "4.2";

    private static final long SALT_ARCHETYPE = 0x4C957F2D18B6A30EL;
    private static final long SALT_SIZE = 0x71A30CE49D285B6FL;
    private static final long SALT_ROTATION = 0x2F6B84D10AC7953EL;
    private static final long SALT_PROPORTION = 0x63D19A4F27B850CEL;
    private static final long SALT_TAPER = 0x18C5E73A9B406D2FL;
    private static final long SALT_FEATURE = 0x52B7D18C390E64AFL;
    private static final long SALT_FEATURE_ANGLE = 0x0D68A43F2B91C75EL;
    private static final long SALT_FEATURE_SCALE = 0x7E21C5B8493AD60FL;
    private static final long SALT_ADVANCED_SHAPE = 0x294FC681D73A5B0EL;
    private static final long SALT_SHAPE_INTENSITY = 0x6B1D92A74E30C85FL;
    private static final long SALT_BORDER_STYLE = 0x13E87AC54D269B0FL;
    private static final long SALT_BORDER_PHASE = 0x7854C31B96A20DEFL;
    private static final int MAX_CACHED_PROFILES = 4_096;
    private static final int VALIDATION_GRID = 65;
    private static final int VALIDATION_CENTER = VALIDATION_GRID / 2;
    private static final double VALIDATION_EXTENT = 1.80;
    private static final double VALIDATION_STEP =
            VALIDATION_EXTENT * 2.0 / (VALIDATION_GRID - 1);
    private static final int NECK_EROSION_PASSES = 2;
    private static final double SHOULDER_ANGLE = 0.52;
    private static final double SHOULDER_COSINE = Math.cos(SHOULDER_ANGLE);
    private static final double SHOULDER_SINE = Math.sin(SHOULDER_ANGLE);
    private static final double COS_046 = Math.cos(0.46);
    private static final double SIN_046 = Math.sin(0.46);
    private static final double COS_058 = Math.cos(0.58);
    private static final double SIN_058 = Math.sin(0.58);
    private static final double COS_062 = Math.cos(0.62);
    private static final double SIN_062 = Math.sin(0.62);
    private static final double COS_068 = Math.cos(0.68);
    private static final double SIN_068 = Math.sin(0.68);
    private static final double COS_072 = Math.cos(0.72);
    private static final double SIN_072 = Math.sin(0.72);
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

    /** Uncommon Step-3 silhouettes; most profiles retain a Step-1/2 body. */
    public enum AdvancedShape {
        NONE,
        HOOK,
        BENT_BEAN,
        CRESCENT,
        SPLIT_LOBE
    }

    /** How plainly an uncommon silhouette should read on a large map. */
    public enum Intensity {
        SUBTLE(0.94),
        STANDARD(1.08),
        BOLD(1.22);

        private final double scale;

        Intensity(double scale) {
            this.scale = scale;
        }

        double scale() {
            return scale;
        }
    }

    /**
     * Macro border character. MIXED deliberately changes character partway
     * around a body instead of assigning one treatment to a cardinal side.
     */
    public enum BorderStyle {
        STRAIGHT,
        GENTLE_MEANDER,
        MIXED,
        STEPPED
    }

    public enum RejectionReason {
        NONE,
        DISCONNECTED_FRAGMENT,
        NARROW_NECK,
        AREA_TOO_SMALL,
        AREA_TOO_LARGE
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
            AdvancedShape advancedShape,
            Intensity intensity,
            BorderStyle borderStyle,
            RejectionReason rejectionReason,
            double featureAngleRadians,
            double featureScale,
            double borderPhase,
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
        double featureScale = 0.92 + unit(
                mix64(stableKey ^ SALT_FEATURE_SCALE)
        ) * 0.26;
        int advancedRoll = (int) Math.floorMod(
                mix64(stableKey ^ SALT_ADVANCED_SHAPE), 40L
        );
        AdvancedShape advancedShape = advancedRoll < 3
                ? AdvancedShape.HOOK
                : advancedRoll < 5
                ? AdvancedShape.BENT_BEAN
                : advancedRoll < 7
                ? AdvancedShape.CRESCENT
                : advancedRoll == 7
                ? AdvancedShape.SPLIT_LOBE
                : AdvancedShape.NONE;
        int intensityRoll = (int) Math.floorMod(
                mix64(stableKey ^ SALT_SHAPE_INTENSITY), 10L
        );
        Intensity intensity = advancedShape == AdvancedShape.NONE
                ? Intensity.SUBTLE
                : intensityRoll < 4
                ? Intensity.SUBTLE
                : intensityRoll < 9 ? Intensity.STANDARD : Intensity.BOLD;
        int borderRoll = (int) Math.floorMod(
                mix64(stableKey ^ SALT_BORDER_STYLE), 12L
        );
        BorderStyle borderStyle = borderRoll < 4
                ? BorderStyle.STRAIGHT
                : borderRoll < 7
                ? BorderStyle.GENTLE_MEANDER
                : borderRoll < 11 ? BorderStyle.MIXED : BorderStyle.STEPPED;
        double borderPhase = unit(mix64(stableKey ^ SALT_BORDER_PHASE))
                * Math.PI * 2.0;
        if (advancedShape != AdvancedShape.NONE) {
            // Advanced silhouettes replace rather than stack with Step-2
            // personality. Stacking both makes area and necks unpredictable.
            feature = Feature.NONE;
        }

        double axisRatio = switch (archetype) {
            case SIMPLE_POTATO -> 0.96 + proportion * 0.08;
            case ELONGATED_POTATO -> 1.20 + proportion * 0.18;
            case ROUNDED_WEDGE -> 1.06 + proportion * 0.10;
        };
        double taperStrength = archetype == Archetype.ROUNDED_WEDGE
                ? 0.20 + taper * 0.10 : 0.0;

        Profile candidate = new Profile(
                archetype, size, rotation, axisRatio, taperStrength,
                feature, advancedShape, intensity, borderStyle,
                RejectionReason.NONE,
                featureAngle,
                featureScale * (advancedShape == AdvancedShape.NONE
                        ? 1.0 : intensity.scale()),
                borderPhase,
                Math.cos(rotation), Math.sin(rotation),
                Math.cos(featureAngle), Math.sin(featureAngle)
        );
        // Step-1/2 recipes are already constrained by their attachment rule.
        // Raster validation is reserved for the uncommon advanced recipes so
        // normal region lookup never pays unnecessary setup work.
        ValidationResult validation = advancedShape == AdvancedShape.NONE
                ? new ValidationResult(RejectionReason.NONE, 0)
                : validate(candidate);
        if (validation.reason() == RejectionReason.NONE) {
            return candidate;
        }

        // Rejected recipes retain their size, rotation and foundational body.
        // This is the deterministic fragment-rejection fallback.
        return new Profile(
                archetype, size, rotation, axisRatio, taperStrength,
                Feature.NONE, AdvancedShape.NONE, Intensity.SUBTLE,
                borderStyle, validation.reason(),
                featureAngle, featureScale, borderPhase,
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

        double shapedAlong = along / (baseScale * lengthScale);
        double shapedAcross = across / (baseScale * widthScale);
        double baseDistance = shapedAlong * shapedAlong
                + shapedAcross * shapedAcross;
        baseDistance *= borderModulation(shapedAlong, shapedAcross, profile);

        if (profile.advancedShape() != AdvancedShape.NONE) {
            return advancedDistance(
                    deltaX, deltaZ, baseScale, profile, baseDistance
            );
        }

        return switch (profile.feature()) {
            case NONE -> baseDistance;
            case HAT -> attachmentDistance(
                    baseDistance,
                    lobeDistance(
                            deltaX, deltaZ, baseScale, profile,
                            profile.featureCosine(), profile.featureSine(),
                            0.58, 0.62, 0.52, 0.15
                    )
            );
            case SHOULDER -> attachmentDistance(
                    baseDistance,
                    Math.min(
                            lobeDistance(
                                    deltaX, deltaZ, baseScale, profile,
                                    shoulderCosine(profile, false),
                                    shoulderSine(profile, false),
                                    0.50, 0.58, 0.47, 0.17
                            ),
                            lobeDistance(
                                    deltaX, deltaZ, baseScale, profile,
                                    shoulderCosine(profile, true),
                                    shoulderSine(profile, true),
                                    0.50, 0.58, 0.47, 0.17
                            )
                    )
            );
            case TAIL -> attachmentDistance(
                    baseDistance,
                    lobeDistance(
                            deltaX, deltaZ, baseScale, profile,
                            profile.featureCosine(), profile.featureSine(),
                            0.68, 0.78, 0.34, 0.18
                    )
            );
            case BROAD_LOBE -> attachmentDistance(
                    baseDistance,
                    lobeDistance(
                            deltaX, deltaZ, baseScale, profile,
                            profile.featureCosine(), profile.featureSine(),
                            0.50, 0.78, 0.68, 0.13
                    )
            );
            case BROAD_INDENTATION -> baseDistance
                    + indentationPenalty(
                            deltaX, deltaZ, baseScale, profile
                    );
        };
    }

    private static double advancedDistance(
            double deltaX, double deltaZ, double baseScale,
            Profile profile, double baseDistance) {
        double cosine = profile.featureCosine();
        double sine = profile.featureSine();
        return switch (profile.advancedShape()) {
            case NONE -> baseDistance;
            case HOOK -> {
                double first = lobeDistance(
                        deltaX, deltaZ, baseScale, profile,
                        cosine, sine, 0.47, 0.70, 0.42, 0.14
                );
                double second = lobeDistance(
                        deltaX, deltaZ, baseScale, profile,
                        rotatedCosine(profile, COS_062, SIN_062),
                        rotatedSine(profile, COS_062, SIN_062),
                        0.74, 0.78, 0.34, 0.18
                );
                yield advancedAttachmentDistance(
                        advancedAttachmentDistance(
                                baseDistance, first, profile
                        ), second, profile
                );
            }
            case BENT_BEAN -> {
                double outer = lobeDistance(
                        deltaX, deltaZ, baseScale, profile,
                        rotatedCosine(profile, COS_046, SIN_046),
                        rotatedSine(profile, COS_046, SIN_046),
                        0.60, 0.80, 0.42, 0.16
                );
                double shaped = advancedAttachmentDistance(
                        baseDistance, outer, profile
                );
                yield shaped + directionalIndentationPenalty(
                        deltaX, deltaZ, baseScale, profile,
                        rotatedCosine(profile, COS_058, -SIN_058),
                        rotatedSine(profile, COS_058, -SIN_058),
                        0.74, 0.54, 0.42, 0.14
                );
            }
            case CRESCENT -> {
                double first = lobeDistance(
                        deltaX, deltaZ, baseScale, profile,
                        rotatedCosine(profile, COS_072, -SIN_072),
                        rotatedSine(profile, COS_072, -SIN_072),
                        0.58, 0.72, 0.40, 0.16
                );
                double second = lobeDistance(
                        deltaX, deltaZ, baseScale, profile,
                        rotatedCosine(profile, COS_072, SIN_072),
                        rotatedSine(profile, COS_072, SIN_072),
                        0.58, 0.72, 0.40, 0.16
                );
                double shaped = advancedAttachmentDistance(
                        advancedAttachmentDistance(
                                baseDistance, first, profile
                        ), second, profile
                );
                yield shaped + directionalIndentationPenalty(
                        deltaX, deltaZ, baseScale, profile,
                        cosine, sine, 0.68, 0.60, 0.50, 0.20
                );
            }
            case SPLIT_LOBE -> {
                double first = lobeDistance(
                        deltaX, deltaZ, baseScale, profile,
                        rotatedCosine(profile, COS_068, -SIN_068),
                        rotatedSine(profile, COS_068, -SIN_068),
                        0.52, 0.74, 0.58, 0.14
                );
                double second = lobeDistance(
                        deltaX, deltaZ, baseScale, profile,
                        rotatedCosine(profile, COS_068, SIN_068),
                        rotatedSine(profile, COS_068, SIN_068),
                        0.52, 0.74, 0.58, 0.14
                );
                yield advancedAttachmentDistance(
                        advancedAttachmentDistance(
                                baseDistance, first, profile
                        ), second, profile
                );
            }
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

    /**
     * Step-4 polish lets validated advanced silhouettes read more clearly at
     * map scale. They still retain over half of the foundational body's score,
     * while structural validation rejects unsafe necks or fragments.
     */
    private static double advancedAttachmentDistance(
            double baseDistance, double featureDistance, Profile profile) {
        double bodyFloor = switch (profile.intensity()) {
            case SUBTLE -> 0.56;
            case STANDARD -> 0.49;
            case BOLD -> 0.43;
        };
        return Math.min(
                baseDistance,
                Math.max(featureDistance, baseDistance * bodyFloor)
        );
    }

    /**
     * Adds only long, continuous border bends. There is no cell noise here:
     * that is what keeps extra character from turning into freckles or tiny
     * detached islands. MIXED uses a broad envelope, so waviness can begin
     * halfway along an edge, flow around a corner, and fade out again.
     */
    private static double borderModulation(
            double along, double across, Profile profile) {
        if (profile.borderStyle() == BorderStyle.STRAIGHT) {
            return 1.0;
        }

        double angle = Math.atan2(across, along) + profile.borderPhase();
        double broad = Math.sin(angle * 2.0 + 0.41);
        double detail = Math.sin(angle * 5.0 - 0.73);
        double displacement;
        switch (profile.borderStyle()) {
            case STRAIGHT -> displacement = 0.0;
            case GENTLE_MEANDER -> displacement =
                    broad * 0.025 + detail * 0.012;
            case MIXED -> {
                // Smoothly confines the stronger bend to roughly half of the
                // perimeter. The opposite half stays almost surveyed-straight.
                double envelope = square(Math.max(0.0, Math.cos(angle - 0.36)));
                displacement = envelope
                        * (broad * 0.050 + detail * 0.024);
            }
            case STEPPED -> {
                // Rounded plateaus create the liked landmark jog without a
                // discontinuity that could seed one-pixel ownership islands.
                double plateau = Math.tanh(Math.sin(angle * 3.0 + 0.22) * 2.4);
                displacement = plateau * 0.037 + detail * 0.010;
            }
            default -> displacement = 0.0;
        }
        return clamp(1.0 + displacement, 0.91, 1.09);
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

        double lengthScale = baseScale * profile.size().scale()
                * lengthFactor * featureScale;
        double widthScale = baseScale * profile.size().scale()
                * widthFactor * featureScale;
        double bias = biasFactor;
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
        return directionalIndentationPenalty(
                deltaX, deltaZ, baseScale, profile,
                profile.featureCosine(), profile.featureSine(),
                0.74, 0.58, 0.48, 0.20
        );
    }

    private static double directionalIndentationPenalty(
            double deltaX, double deltaZ, double baseScale,
            Profile profile, double cosine, double sine,
            double offsetFactor, double radiusAlongFactor,
            double radiusAcrossFactor, double strength) {
        double offset = baseScale * profile.size().scale()
                * offsetFactor * profile.featureScale();
        double localX = deltaX - cosine * offset;
        double localZ = deltaZ - sine * offset;
        double along = localX * cosine + localZ * sine;
        double across = -localX * sine + localZ * cosine;
        double radiusAlong = baseScale * radiusAlongFactor
                * profile.featureScale();
        double radiusAcross = baseScale * radiusAcrossFactor
                * profile.featureScale();
        double normalized = square(along / radiusAlong)
                + square(across / radiusAcross);
        if (normalized >= 1.0) {
            return 0.0;
        }
        double falloff = 1.0 - normalized;
        return strength * falloff * falloff;
    }

    private static double square(double value) {
        return value * value;
    }

    private static double rotatedCosine(Profile profile, double cosine,
                                        double sine) {
        return profile.featureCosine() * cosine
                - profile.featureSine() * sine;
    }

    private static double rotatedSine(Profile profile, double cosine,
                                      double sine) {
        return profile.featureSine() * cosine
                + profile.featureCosine() * sine;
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

    /**
     * Validates the recipe's intrinsic coarse silhouette before it can
     * participate in shared ownership. This is intentionally independent of
     * Minecraft chunks and biomes and runs once per cached stable profile.
     */
    private static ValidationResult validate(Profile profile) {
        boolean[] mask = new boolean[VALIDATION_GRID * VALIDATION_GRID];
        int area = 0;
        for (int z = 0; z < VALIDATION_GRID; z++) {
            double sampleZ = (z - VALIDATION_CENTER) * VALIDATION_STEP;
            for (int x = 0; x < VALIDATION_GRID; x++) {
                double sampleX = (x - VALIDATION_CENTER) * VALIDATION_STEP;
                int index = z * VALIDATION_GRID + x;
                boolean inside = distanceSquared(
                        sampleX, sampleZ, 1.0, profile
                ) <= 1.0;
                mask[index] = inside;
                if (inside) area++;
            }
        }

        if (componentCount(mask, 1) != 1) {
            return new ValidationResult(
                    RejectionReason.DISCONNECTED_FRAGMENT, area
            );
        }

        double expectedArea = Math.PI
                * square(profile.size().scale())
                / square(VALIDATION_STEP);
        if (area < expectedArea * 0.60) {
            return new ValidationResult(RejectionReason.AREA_TOO_SMALL, area);
        }
        if (area > expectedArea * 1.62) {
            return new ValidationResult(RejectionReason.AREA_TOO_LARGE, area);
        }

        boolean[] eroded = mask;
        for (int pass = 0; pass < NECK_EROSION_PASSES; pass++) {
            eroded = erode(eroded);
        }
        int erodedArea = countTrue(eroded);
        if (erodedArea < area * 0.16 || componentCount(eroded, 6) > 1) {
            return new ValidationResult(RejectionReason.NARROW_NECK, area);
        }

        return new ValidationResult(RejectionReason.NONE, area);
    }

    private static boolean[] erode(boolean[] source) {
        boolean[] result = new boolean[source.length];
        for (int z = 1; z < VALIDATION_GRID - 1; z++) {
            for (int x = 1; x < VALIDATION_GRID - 1; x++) {
                int index = z * VALIDATION_GRID + x;
                result[index] = source[index]
                        && source[index - 1]
                        && source[index + 1]
                        && source[index - VALIDATION_GRID]
                        && source[index + VALIDATION_GRID];
            }
        }
        return result;
    }

    private static int componentCount(boolean[] mask, int minimumArea) {
        boolean[] visited = new boolean[mask.length];
        int[] queue = new int[mask.length];
        int components = 0;

        for (int start = 0; start < mask.length; start++) {
            if (!mask[start] || visited[start]) continue;
            int head = 0;
            int tail = 0;
            int area = 0;
            queue[tail++] = start;
            visited[start] = true;

            while (head < tail) {
                int current = queue[head++];
                area++;
                int x = current % VALIDATION_GRID;
                int z = current / VALIDATION_GRID;
                if (x > 0) {
                    tail = enqueue(mask, visited, queue, tail, current - 1);
                }
                if (x + 1 < VALIDATION_GRID) {
                    tail = enqueue(mask, visited, queue, tail, current + 1);
                }
                if (z > 0) {
                    tail = enqueue(
                            mask, visited, queue, tail,
                            current - VALIDATION_GRID
                    );
                }
                if (z + 1 < VALIDATION_GRID) {
                    tail = enqueue(
                            mask, visited, queue, tail,
                            current + VALIDATION_GRID
                    );
                }
            }

            if (area >= minimumArea) components++;
        }
        return components;
    }

    private static int enqueue(boolean[] mask, boolean[] visited,
                               int[] queue, int tail, int candidate) {
        if (mask[candidate] && !visited[candidate]) {
            visited[candidate] = true;
            queue[tail++] = candidate;
        }
        return tail;
    }

    private static int countTrue(boolean[] mask) {
        int count = 0;
        for (boolean value : mask) {
            if (value) count++;
        }
        return count;
    }

    private record ValidationResult(RejectionReason reason, int area) {}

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
