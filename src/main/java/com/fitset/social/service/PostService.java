package com.fitset.social.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset._common.dto.PageQuery;
import com.fitset._common.dto.PaginationResponse;
import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.social.domain.Post;
import com.fitset.social.dto.CreateCommentRequest;
import com.fitset.social.dto.CreatePostRequest;
import com.fitset.social.dto.PostDetailResponse;
import com.fitset.social.dto.PostSummaryResponse;
import com.fitset.social.repository.PostCommentRepository;
import com.fitset.social.repository.PostRepository;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.repository.WorkoutRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private final PostRepository postRepository;
    private final PostCommentRepository postCommentRepository;
    private final UserProfileRepository userProfileRepository;
    private final WorkoutRepository workoutRepository;

    public PaginationResponse<PostSummaryResponse> getPosts(UUID loginUserId, int page, int limit) {
        Slice<Post> found = postRepository.findFeedPage(PageQuery.of(page, limit).toPageRequest());
        List<UserProfile> authors = userProfileRepository.findAllByUserIdIn(
                found.getContent().stream().map(Post::getUserId).collect(toUnmodifiableSet()));

        return new PaginationResponse<>(
                PostSummaryResponse.ofAll(found.getContent(), authors, loginUserId), found.hasNext());
    }

    public PostDetailResponse getPost(UUID loginUserId, UUID postId) {
        Post found = postRepository.findById(postId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.POST_NOT_FOUND));
        List<UserProfile> participants = userProfileRepository.findAllByUserIdIn(found.participantUserIds());

        return PostDetailResponse.of(found, participants, loginUserId);
    }

    @Transactional
    public UUID createPost(UUID loginUserId, CreatePostRequest request) {
        verifyProfileExists(loginUserId);
        if (request.workoutId() != null) {
            Workout workout = workoutRepository.findById(request.workoutId())
                    .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.WORKOUT_NOT_FOUND));
            workout.verifyOwner(loginUserId);
        }

        return postRepository.save(request.toPost(loginUserId)).getId();
    }

    @Transactional
    public void deletePost(UUID loginUserId, UUID postId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.POST_NOT_FOUND));
        post.verifyOwner(loginUserId);

        postRepository.delete(post);
    }

    @Transactional
    public UUID createComment(UUID loginUserId, UUID postId, CreateCommentRequest request) {
        verifyProfileExists(loginUserId);
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.POST_NOT_FOUND));

        return postCommentRepository.save(request.addTo(post, loginUserId)).getId();
    }

    @Transactional
    public void deleteComment(UUID loginUserId, UUID postId, UUID commentId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.POST_NOT_FOUND));

        post.removeComment(commentId, loginUserId);
    }

    @Transactional
    public void likePost(UUID loginUserId, UUID postId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.POST_NOT_FOUND));

        post.like(loginUserId);
    }

    @Transactional
    public void unlikePost(UUID loginUserId, UUID postId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.POST_NOT_FOUND));

        post.unlike(loginUserId);
    }

    private void verifyProfileExists(UUID userId) {
        if (!userProfileRepository.existsByUserId(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND);
        }
    }
}
