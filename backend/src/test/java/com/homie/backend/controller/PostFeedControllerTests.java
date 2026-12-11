package com.homie.backend.controller;

import com.homie.backend.dto.PostFeedResponse;
import com.homie.backend.service.PostService;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PostFeedControllerTests {
    @Test
    void feedForwardsAuthenticatedEmailAndPagedDefaultsToService() {
        PostService service = mock(PostService.class);
        PostController controller = new PostController(service);
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                "person@example.test", null, List.of());
        var expected = new PostFeedResponse(List.of(), 0, 8, false);
        when(service.getPostFeed("person@example.test", 0, 8)).thenReturn(expected);

        assertSame(expected, controller.getPostFeed(0, 8, authentication));
        verify(service).getPostFeed("person@example.test", 0, 8);
    }

    @Test
    void feedRejectsNegativePageAndCapsRequestedPageSize() {
        PostService service = mock(PostService.class);
        PostController controller = new PostController(service);
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                "person@example.test", null, List.of());
        when(service.getPostFeed("person@example.test", 2, 20))
                .thenReturn(new PostFeedResponse(List.of(), 2, 20, false));

        assertThrows(ResponseStatusException.class, () -> controller.getPostFeed(-1, 8, authentication));
        assertEquals(20, controller.getPostFeed(2, 100, authentication).size());
        verify(service, never()).getPostFeed("person@example.test", -1, 8);
        verify(service).getPostFeed("person@example.test", 2, 20);
    }
}
