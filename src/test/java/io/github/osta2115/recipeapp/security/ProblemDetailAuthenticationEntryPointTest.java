package io.github.osta2115.recipeapp.security;

import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.web.servlet.HandlerExceptionResolver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class ProblemDetailAuthenticationEntryPointTest {

    @Test
    void shouldFallBackToUnauthorizedWhenResolverDoesNotHandleException() {
        HandlerExceptionResolver resolver = mock(HandlerExceptionResolver.class); // resolveException → null
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        new ProblemDetailAuthenticationEntryPoint(resolver).commence(request, response, new InsufficientAuthenticationException("test"));

        assertThat(response.getStatus()).isEqualTo(401);
    }

    @Test
    void shouldNotChangeStatusWhenResponseAlreadyCommitted() {
        HandlerExceptionResolver resolver = mock(HandlerExceptionResolver.class); // resolveException → null
        MockHttpServletRequest request = new MockHttpServletRequest();
        HttpServletResponse response = mock(HttpServletResponse.class);
        given(response.isCommitted()).willReturn(true);

        new ProblemDetailAuthenticationEntryPoint(resolver).commence(request, response, new InsufficientAuthenticationException("test"));

        verify(response, never()).setStatus(anyInt());
    }
}