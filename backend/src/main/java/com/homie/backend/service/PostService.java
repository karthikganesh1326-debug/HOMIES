package com.homie.backend.service;

import com.homie.backend.dto.*;
import com.homie.backend.entity.*;
import com.homie.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

@Service
@RequiredArgsConstructor
public class PostService {
    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final PostLikeRepository postLikeRepository;
    private final PostSaveRepository postSaveRepository;
    private final PostCommentRepository postCommentRepository;
    private final PrivacyService privacyService;

    @Transactional(readOnly = true)
    public List<PostResponse> getPosts(String email) {
        User viewer = getUser(email);
        return postRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(post -> privacyService.canView(post.getUser(), viewer.getId()))
                .map(post -> toResponse(post, viewer.getId())).toList();
    }

    @Transactional(readOnly = true)
    public PostFeedResponse getPostFeed(String email, int page, int size) {
        User viewer = getUser(email);
        Page<Post> result = postRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size));
        List<PostResponse> visible = result.getContent().stream()
                .filter(post -> privacyService.canView(post.getUser(), viewer.getId()))
                .map(post -> toResponse(post, viewer.getId())).toList();
        return new PostFeedResponse(visible, result.getNumber(), result.getSize(), result.hasNext());
    }

    @Transactional(readOnly = true)
    public List<PostResponse> getPostsByUser(String email, Long userId) {
        User viewer = getUser(email);
        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        privacyService.requireCanView(owner, viewer.getId());
        return postRepository.findAllByUser_IdOrderByCreatedAtDesc(userId).stream()
                .map(post -> toResponse(post, viewer.getId())).toList();
    }

    @Transactional
    public PostResponse createPost(String email, PostCreateRequest request) {
        Post post = new Post();
        post.setUser(getUser(email));
        post.setImage(request.image());
        post.setOriginalImage(request.originalImage() == null ? request.image() : request.originalImage());
        post.setCaption(request.caption() == null ? "" : request.caption().trim());
        return toResponse(postRepository.save(post), post.getUser().getId());
    }

    @Transactional
    public PostResponse updatePost(String email, Long postId, PostUpdateRequest request) {
        User user = getUser(email);
        Post post = getVisiblePost(postId, user);
        requireOwner(post, user);
        if (request.image() != null) post.setImage(request.image());
        if (request.originalImage() != null) post.setOriginalImage(request.originalImage());
        if (request.caption() != null) post.setCaption(request.caption().trim());
        return toResponse(postRepository.save(post), user.getId());
    }

    @Transactional
    public void deletePost(String email, Long postId) {
        User user = getUser(email);
        Post post = getVisiblePost(postId, user);
        requireOwner(post, user);
        postLikeRepository.deleteAllByPost_Id(postId);
        postSaveRepository.deleteAllByPost_Id(postId);
        postCommentRepository.deleteAllByPost_Id(postId);
        postRepository.delete(post);
    }

    @Transactional
    public PostResponse toggleLike(String email, Long postId) {
        User user = getUser(email);
        Post post = getVisiblePost(postId, user);
        var existing = postLikeRepository.findByPost_IdAndUser_Id(postId, user.getId());
        if (existing.isPresent()) postLikeRepository.delete(existing.get());
        else {
            PostLike like = new PostLike();
            like.setPost(post);
            like.setUser(user);
            postLikeRepository.save(like);
        }
        return toResponse(post, user.getId());
    }

    @Transactional
    public PostResponse toggleSave(String email, Long postId) {
        User user = getUser(email);
        Post post = getVisiblePost(postId, user);
        var existing = postSaveRepository.findByPost_IdAndUser_Id(postId, user.getId());
        if (existing.isPresent()) postSaveRepository.delete(existing.get());
        else {
            PostSave save = new PostSave();
            save.setPost(post);
            save.setUser(user);
            postSaveRepository.save(save);
        }
        return toResponse(post, user.getId());
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> getComments(String email, Long postId) {
        getVisiblePost(postId, getUser(email));
        return postCommentRepository.findAllByPost_IdOrderByCreatedAtAsc(postId).stream()
                .map(this::toCommentResponse).toList();
    }

    @Transactional
    public CommentResponse addComment(String email, Long postId, CommentCreateRequest request) {
        PostComment comment = new PostComment();
        User user = getUser(email);
        comment.setPost(getVisiblePost(postId, user));
        comment.setUser(user);
        comment.setContent(request.content().trim());
        return toCommentResponse(postCommentRepository.save(comment));
    }

    @Transactional
    public void deleteComment(String email, Long commentId) {
        User user = getUser(email);
        PostComment comment = postCommentRepository.findById(commentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found"));
        privacyService.requireCanView(comment.getPost().getUser(), user.getId());
        if (!comment.getUser().getId().equals(user.getId()) && !comment.getPost().getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot delete this comment");
        }
        postCommentRepository.delete(comment);
    }

    private PostResponse toResponse(Post post, Long viewerId) {
        User author = post.getUser();
        return new PostResponse(
                post.getId(),
                new PostResponse.UserSummary(author.getId(), author.getUsername(), author.getProfile()),
                post.getImage(), post.getCaption(), postLikeRepository.countByPost_Id(post.getId()),
                postLikeRepository.existsByPost_IdAndUser_Id(post.getId(), viewerId),
                postCommentRepository.countByPost_Id(post.getId()),
                postSaveRepository.existsByPost_IdAndUser_Id(post.getId(), viewerId),
                post.getCreatedAt()
        );
    }

    private CommentResponse toCommentResponse(PostComment comment) {
        User author = comment.getUser();
        return new CommentResponse(comment.getId(), comment.getPost().getId(),
                new PostResponse.UserSummary(author.getId(), author.getUsername(), author.getProfile()),
                comment.getContent(), comment.getCreatedAt());
    }

    private User getUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private Post getPost(Long id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));
    }

    private Post getVisiblePost(Long id, User viewer) {
        Post post = getPost(id);
        privacyService.requireCanView(post.getUser(), viewer.getId());
        return post;
    }

    private void requireOwner(Post post, User user) {
        if (!post.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only change your own post");
        }
    }
}
