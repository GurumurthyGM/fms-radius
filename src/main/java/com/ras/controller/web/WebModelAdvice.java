package com.ras.controller.web;

import com.ras.entity.RadiusOperator;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Model attributes every admin page needs. Exposing them here avoids a
 * dependency on the Thymeleaf Spring Security dialect.
 */
@ControllerAdvice(basePackages = "com.ras.controller.web")
public class WebModelAdvice {

    @ModelAttribute("currentUser")
    public String currentUser(Authentication authentication) {
        return authentication == null ? null : authentication.getName();
    }

    /** Drives whether write controls (buttons, forms) are rendered. The server enforces it regardless. */
    @ModelAttribute("isAdmin")
    public boolean isAdmin(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    /** Operators offered in attribute forms. */
    @ModelAttribute("operators")
    public RadiusOperator[] operators() {
        return RadiusOperator.values();
    }

    /**
     * The current URL (without context path and without the page parameter),
     * ending in '?' or '&amp;', so the pagination fragment can append "page=N"
     * while keeping the active search filters.
     */
    @ModelAttribute("pageBase")
    public String pageBase(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        String url = UriComponentsBuilder.fromPath(path)
                .query(request.getQueryString())
                .replaceQueryParam("page")
                .build()
                .toUriString();
        return url + (url.contains("?") ? "&" : "?");
    }
}
