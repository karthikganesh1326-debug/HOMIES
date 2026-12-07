package com.homie.backend;

import com.homie.backend.entity.*;
import com.homie.backend.repository.*;
import com.homie.backend.service.AccountDeletionWorkflowService;
import com.homie.backend.service.AuthEmailService;
import com.homie.backend.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;

@SpringBootTest
@Transactional
class AccountDeletionTests {
    @Autowired private AuthService authService;
    @Autowired private AccountDeletionWorkflowService deletionWorkflow;
    @Autowired private UserRepository userRepository;
    @Autowired private AuthOtpRepository authOtpRepository;
    @Autowired private PostRepository postRepository;
    @Autowired private PostCommentRepository commentRepository;
    @Autowired private PostLikeRepository postLikeRepository;
    @Autowired private PostSaveRepository postSaveRepository;
    @Autowired private ReelRepository reelRepository;
    @Autowired private ReelLikeRepository reelLikeRepository;
    @Autowired private StoryRepository storyRepository;
    @Autowired private FollowRepository followRepository;
    @Autowired private HomiePaymentRepository paymentRepository;
    @MockitoBean private AuthEmailService emailService;

    @Test
    void validOwnerOtpDeletesOwnedDataAndKeepsOtherUsersAccountAndContent() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        User deleting = saveUser("deleting_" + suffix, "deleting-" + suffix + "@example.test");
        User other = saveUser("other_" + suffix, "other-" + suffix + "@example.test");
        Post ownPost = savePost(deleting, "own-post-" + suffix);
        Post otherPost = savePost(other, "other-post-" + suffix);
        saveComment(ownPost, other, "comment on account-owned post");
        saveComment(otherPost, deleting, "comment authored by account owner");
        PostComment keepComment = saveComment(otherPost, other, "unrelated comment");
        savePostLike(ownPost, other);
        savePostLike(otherPost, deleting);
        savePostSave(ownPost, other);
        savePostSave(otherPost, deleting);
        Reel ownReel = saveReel(deleting);
        Reel otherReel = saveReel(other);
        saveReelLike(ownReel, other);
        saveReelLike(otherReel, deleting);
        saveStory(deleting);
        saveFollow(deleting, other);
        saveFollow(other, deleting);
        String orderId = "order_" + suffix;
        savePayment(deleting, orderId);

        AtomicReference<String> sentCode = new AtomicReference<>();
        doAnswer(invocation -> { sentCode.set(invocation.getArgument(1)); return null; })
                .when(emailService).sendAccountDeletionCode(anyString(), anyString());
        authService.requestAccountDeletionOtp(deleting.getEmail());
        assertTrue(userRepository.existsById(deleting.getId()));

        String wrongCode = "999999".equals(sentCode.get()) ? "999998" : "999999";
        assertThrows(ResponseStatusException.class, () -> deletionWorkflow.deleteOwnAccount(deleting.getEmail(), wrongCode));
        assertTrue(userRepository.existsById(deleting.getId()), "Invalid OTP must not delete the account");

        deletionWorkflow.deleteOwnAccount(deleting.getEmail(), sentCode.get());

        assertFalse(userRepository.existsById(deleting.getId()));
        assertTrue(userRepository.existsById(other.getId()));
        assertFalse(postRepository.existsById(ownPost.getId()));
        assertTrue(postRepository.existsById(otherPost.getId()));
        assertTrue(commentRepository.existsById(keepComment.getId()));
        assertFalse(postLikeRepository.existsByPost_IdAndUser_Id(otherPost.getId(), deleting.getId()));
        assertFalse(postSaveRepository.existsByPost_IdAndUser_Id(otherPost.getId(), deleting.getId()));
        assertFalse(reelRepository.existsById(ownReel.getId()));
        assertTrue(reelRepository.existsById(otherReel.getId()));
        assertFalse(reelLikeRepository.existsByReel_IdAndUser_Id(otherReel.getId(), deleting.getId()));
        assertTrue(storyRepository.findAll().stream().noneMatch(story -> story.getUser().getId().equals(deleting.getId())));
        assertTrue(followRepository.findByFollower_Id(deleting.getId()).isEmpty());
        assertTrue(followRepository.findByFollowing_Id(deleting.getId()).isEmpty());
        assertTrue(paymentRepository.findByRazorpayOrderId(orderId).isEmpty());
        assertTrue(authOtpRepository.findByEmailAndPurpose(deleting.getEmail(), AuthOtp.Purpose.ACCOUNT_DELETION).isEmpty());
    }

    @Test
    void expiredDeletionOtpCannotDeleteAccount() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        User user = saveUser("expired_" + suffix, "expired-" + suffix + "@example.test");
        authService.requestAccountDeletionOtp(user.getEmail());
        AuthOtp otp = authOtpRepository.findByEmailAndPurpose(user.getEmail(), AuthOtp.Purpose.ACCOUNT_DELETION).orElseThrow();
        otp.setExpiresAt(Instant.now().minusSeconds(1));
        authOtpRepository.saveAndFlush(otp);

        assertThrows(ResponseStatusException.class, () -> deletionWorkflow.deleteOwnAccount(user.getEmail(), "123456"));
        assertTrue(userRepository.existsById(user.getId()));
    }

    private User saveUser(String username, String email) {
        return userRepository.saveAndFlush(User.builder().username(username).email(email).password("encoded-test").build());
    }

    private Post savePost(User owner, String image) {
        Post post = new Post(); post.setUser(owner); post.setImage(image); post.setCaption("test");
        return postRepository.saveAndFlush(post);
    }

    private PostComment saveComment(Post post, User author, String content) {
        PostComment comment = new PostComment(); comment.setPost(post); comment.setUser(author); comment.setContent(content);
        return commentRepository.saveAndFlush(comment);
    }

    private void savePostLike(Post post, User author) {
        PostLike like = new PostLike(); like.setPost(post); like.setUser(author); postLikeRepository.saveAndFlush(like);
    }

    private void savePostSave(Post post, User author) {
        PostSave save = new PostSave(); save.setPost(post); save.setUser(author); postSaveRepository.saveAndFlush(save);
    }

    private Reel saveReel(User owner) {
        Reel reel = new Reel(); reel.setUser(owner); reel.setVideo("data:video/mp4;base64,AA=="); reel.setCaption("test");
        return reelRepository.saveAndFlush(reel);
    }

    private void saveReelLike(Reel reel, User author) {
        ReelLike like = new ReelLike(); like.setReel(reel); like.setUser(author); reelLikeRepository.saveAndFlush(like);
    }

    private void saveStory(User owner) {
        Story story = new Story(); story.setUser(owner); story.setImage("data:image/jpeg;base64,AA=="); storyRepository.saveAndFlush(story);
    }

    private void saveFollow(User follower, User following) {
        Follow follow = new Follow(); follow.setFollower(follower); follow.setFollowing(following); followRepository.saveAndFlush(follow);
    }

    private void savePayment(User owner, String orderId) {
        HomiePayment payment = new HomiePayment(); payment.setUser(owner); payment.setRazorpayOrderId(orderId);
        payment.setAmount(100); payment.setCurrency("INR"); payment.setStatus("CREATED"); paymentRepository.saveAndFlush(payment);
    }
}
