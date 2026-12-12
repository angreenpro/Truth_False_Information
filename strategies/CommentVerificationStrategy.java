package strategies;

import enums.CommentStance;
import enums.PostStatus;
import interfaces.VerificationStrategy;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import models.Post;
import models.engagement.Comment;
import models.engagement.CommunityNote;
import models.engagement.VerificationResult;

/**
 * Chiến lược kiểm chứng Tầng 1 dựa trên lập trường bình luận nhân với uy tín tác giả
 * (xử lý riêng {@link CommentStance#BOT_SPAM} để nhận diện hiệu ứng seeding ảo) và ghi chú cộng đồng.
 */
public class CommentVerificationStrategy implements VerificationStrategy {
    public static final int MIN_COMMENTS = 2;
    public static final double HIGH_CONFIDENCE_WEIGHTED_SUM = 10.0;
    public static final double HELPFUL_NOTE_BONUS = 20.0;
    public static final double DISPUTED_THRESHOLD = 60.0;
    private static final double MAX_STANCE_WEIGHT = 5.0;

    @Override
    public VerificationResult evaluate(Post post) {
        Objects.requireNonNull(post, "Post khong duoc null");
        List<Comment> comments = post.getComments();

        double weightedSum = 0.0;
        double weightDenom = 0.0;

        for (Comment comment : comments) {
            if (comment.stance() == CommentStance.BOT_SPAM) {
                // Không nhân với trọng số thấp 0.2 của Bot để phát hiện làn sóng seeding ảo
                weightedSum += comment.stance().getSuspicionWeight();
                weightDenom += MAX_STANCE_WEIGHT;
            } else {
                weightedSum += comment.stance().getSuspicionWeight() * comment.credibilityWeight();
                weightDenom += Math.max(0.2, comment.credibilityWeight()) * MAX_STANCE_WEIGHT;
            }
        }

        double baseScore = 0.0;
        if (!comments.isEmpty()
                && (comments.size() >= MIN_COMMENTS || weightedSum >= HIGH_CONFIDENCE_WEIGHTED_SUM)
                && weightDenom > 0.0) {
            double rawScore = (weightedSum / weightDenom) * 100.0;
            baseScore = Math.max(0.0, Math.min(100.0, rawScore));
        }

        boolean hasHelpfulNote = post.getCommunityNotes().stream().anyMatch(CommunityNote::isHelpful);
        double totalScore = Math.max(0.0, Math.min(100.0, baseScore + (hasHelpfulNote ? HELPFUL_NOTE_BONUS : 0.0)));

        PostStatus suggested = (totalScore >= DISPUTED_THRESHOLD) ? PostStatus.DISPUTED : PostStatus.UNVERIFIED;
        String reason = String.format(
                Locale.US,
                "Comment score=%.1f (%d binh luan%s)",
                totalScore,
                comments.size(),
                hasHelpfulNote ? ", co CommunityNote huu ich" : "");
        return new VerificationResult(suggested, totalScore, reason);
    }
}
