package io.github.osta2115.recipeapp.security;

import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.servlet.HandlerExceptionResolver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class ProblemDetailAccessDeniedHandlerTest {

    @Test
    void shouldFallBackToForbiddenWhenResolverDoesNotHandleException() {
        HandlerExceptionResolver resolver = mock(HandlerExceptionResolver.class); // resolveException → null
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        new ProblemDetailAccessDeniedHandler(resolver).handle(request, response, new AccessDeniedException("test"));

        assertThat(response.getStatus()).isEqualTo(403);
    }

    @Test
    void shouldNotChangeStatusWhenResponseAlreadyCommitted() {
        HandlerExceptionResolver resolver = mock(HandlerExceptionResolver.class); // resolveException → null
        MockHttpServletRequest request = new MockHttpServletRequest();
        HttpServletResponse response = mock(HttpServletResponse.class);
        given(response.isCommitted()).willReturn(true);

        new ProblemDetailAccessDeniedHandler(resolver).handle(request, response, new AccessDeniedException("test"));

        verify(response, never()).setStatus(anyInt());
    }
}