package wraith.alloyforgery.recipe;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record OverrideRange(int lowerBound, int upperBound) {

    public static final int UNBOUNDED = -1;

    private static final Pattern OPEN_RANGE = Pattern.compile("(\\d+)\\+");
    private static final Pattern CLOSED_RANGE = Pattern.compile("(\\d+) to (\\d+)");
    private static final Pattern SINGLE_TIER = Pattern.compile("\\d+");

    public OverrideRange {
        if (lowerBound < 0) {
            throw new IllegalArgumentException("Lower bound must not be negative: " + lowerBound);
        }
        if (upperBound != UNBOUNDED && upperBound < lowerBound) {
            throw new IllegalArgumentException("Upper bound " + upperBound + " is below lower bound " + lowerBound);
        }
    }

    public static OverrideRange atLeast(int lowerBound) {
        return new OverrideRange(lowerBound, UNBOUNDED);
    }

    public static Optional<OverrideRange> parse(String token) {
        Matcher open = OPEN_RANGE.matcher(token);
        if (open.matches()) {
            return Optional.of(atLeast(Integer.parseInt(open.group(1))));
        }

        Matcher closed = CLOSED_RANGE.matcher(token);
        if (closed.matches()) {
            int lower = Integer.parseInt(closed.group(1));
            int upper = Integer.parseInt(closed.group(2));
            return upper < lower ? Optional.empty() : Optional.of(new OverrideRange(lower, upper));
        }

        if (SINGLE_TIER.matcher(token).matches()) {
            int tier = Integer.parseInt(token);
            return Optional.of(new OverrideRange(tier, tier));
        }

        return Optional.empty();
    }

    public boolean test(int tier) {
        return tier >= lowerBound && (upperBound == UNBOUNDED || tier <= upperBound);
    }

    public String label() {
        if (upperBound == UNBOUNDED) {
            return lowerBound + "+";
        }
        return upperBound == lowerBound ? String.valueOf(lowerBound) : lowerBound + "–" + upperBound;
    }

    @Override
    public String toString() {
        if (upperBound == UNBOUNDED) {
            return lowerBound + "+";
        }
        return upperBound == lowerBound ? String.valueOf(lowerBound) : lowerBound + " to " + upperBound;
    }
}
