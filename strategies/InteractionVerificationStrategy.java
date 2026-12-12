package strategies;

import enums.PostStatus;
import interfaces.VerificationStrategy;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import models.Post;
import models.engagement.Interaction;
import models.engagement.VerificationResult;

/**
 * Chiến lược kiểm chứng Tầng 1 dựa trên tỷ lệ cảm xúc tiêu cực/nghi vấn
 * (như ANGRY, HAHA) trên bài viết.
 */
public class InteractionVerificationStrategy implements VerificationStrategy {
    public static final int MIN_INTERACTIONS = 3;
    public static final double DISPUTED_THRESHOLD = 60.0;
    private static final double MAX_DELTA_PER_INTERACTION = 4.0;

    @Override
    public VerificationResult evaluate(Post post) {
        Objects.requireNonNull(post, "Post khong duoc null");
        List<Interaction> interactions = post.getInteractions();

        if (interactions.size() < MIN_INTERACTIONS) {
            return new VerificationResult(
                    PostStatus.UNVERIFIED,
                    0.0,
                    "Chua du luot tuong tac de danh gia (" + interactions.size() + "/" + MIN_INTERACTIONS + ")");
        }

        int totalDelta = interactions.stream()
                .mapToInt(interaction -> interaction.type().getSuspicionDelta())
                .sum();

        double rawScore = (totalDelta / (interactions.size() * MAX_DELTA_PER_INTERACTION)) * 100.0;
        double score = Math.max(0.0, Math.min(100.0, rawScore));

        PostStatus suggested = (score >= DISPUTED_THRESHOLD) ? PostStatus.DISPUTED : PostStatus.UNVERIFIED;
        String reason = String.format(
                Locale.US,
                "Interaction score=%.1f (%d tuong tac, delta=%d)",
                score,
                interactions.size(),
                totalDelta);
        return new VerificationResult(suggested, score, reason);
    }
}
