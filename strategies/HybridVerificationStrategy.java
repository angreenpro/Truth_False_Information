package strategies;

import enums.PostStatus;
import interfaces.VerificationStrategy;
import java.util.Locale;
import java.util.Objects;
import models.Post;
import models.engagement.VerificationResult;

/**
 * Chiến lược kiểm chứng Tầng 1 kết hợp (Composite Strategy):
 * 40% điểm cảm xúc + 60% điểm bình luận + điểm cộng từ báo cáo vi phạm (tối đa +20).
 */
public class HybridVerificationStrategy implements VerificationStrategy {
    public static final double INTERACTION_WEIGHT = 0.4;
    public static final double COMMENT_WEIGHT = 0.6;
    public static final double REPORT_POINTS_EACH = 5.0;
    public static final double MAX_REPORT_BONUS = 20.0;
    public static final double DISPUTED_THRESHOLD = 60.0;

    private final InteractionVerificationStrategy interactionStrategy;
    private final CommentVerificationStrategy commentStrategy;

    public HybridVerificationStrategy() {
        this(new InteractionVerificationStrategy(), new CommentVerificationStrategy());
    }

    public HybridVerificationStrategy(
            InteractionVerificationStrategy interactionStrategy,
            CommentVerificationStrategy commentStrategy
    ) {
        this.interactionStrategy = Objects.requireNonNull(
                interactionStrategy, "InteractionVerificationStrategy khong duoc null");
        this.commentStrategy = Objects.requireNonNull(
                commentStrategy, "CommentVerificationStrategy khong duoc null");
    }

    @Override
    public VerificationResult evaluate(Post post) {
        Objects.requireNonNull(post, "Post khong duoc null");

        VerificationResult interResult = interactionStrategy.evaluate(post);
        VerificationResult commentResult = commentStrategy.evaluate(post);
        double reportBonus = Math.min(MAX_REPORT_BONUS, post.getReportCount() * REPORT_POINTS_EACH);

        double combined = (INTERACTION_WEIGHT * interResult.suspicionScore())
                + (COMMENT_WEIGHT * commentResult.suspicionScore())
                + reportBonus;
        double hybridScore = Math.max(0.0, Math.min(100.0, combined));

        PostStatus suggested = (hybridScore >= DISPUTED_THRESHOLD) ? PostStatus.DISPUTED : PostStatus.UNVERIFIED;
        String reason = String.format(
                Locale.US,
                "Hybrid score=%.1f (Interaction=%.1f, Comment=%.1f, ReportBonus=+%.0f)",
                hybridScore,
                interResult.suspicionScore(),
                commentResult.suspicionScore(),
                reportBonus);
        return new VerificationResult(suggested, hybridScore, reason);
    }
}
