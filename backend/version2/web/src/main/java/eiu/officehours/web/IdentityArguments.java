package eiu.officehours.web;

import eiu.officehours.application.port.AccessIdentity;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.MethodParameter;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.*;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
public class IdentityArguments implements WebMvcConfigurer {
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(
                new HandlerMethodArgumentResolver() {
                    public boolean supportsParameter(MethodParameter parameter) {
                        return parameter.hasParameterAnnotation(AuthenticatedIdentity.class)
                                && parameter.getParameterType() == AccessIdentity.class;
                    }

                    public Object resolveArgument(
                            MethodParameter parameter,
                            ModelAndViewContainer container,
                            NativeWebRequest request,
                            WebDataBinderFactory binder) {
                        var authentication = SecurityContextHolder.getContext().getAuthentication();
                        if (authentication == null
                                || !(authentication.getPrincipal() instanceof Jwt jwt)) {
                            throw new eiu.officehours.domain.error.AppException(
                                    eiu.officehours.domain.error.categories.AuthError
                                            .UNAUTHENTICATED);
                        }
                        return IdentityAdapter.from(jwt);
                    }
                });
    }
}
