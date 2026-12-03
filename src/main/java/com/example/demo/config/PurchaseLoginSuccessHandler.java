package com.example.demo.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;

/** 購入途中のログイン後は、決済を自動実行せず確認画面へ戻す。 */
public class PurchaseLoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {
    private final HttpSessionRequestCache requestCache;

    public PurchaseLoginSuccessHandler(HttpSessionRequestCache requestCache) {
        this.requestCache = requestCache;
        setRequestCache(requestCache);
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        var saved = requestCache.getRequest(request, response);
        if (saved != null) {
            String path = URI.create(saved.getRedirectUrl()).getPath();
            String checkout = request.getContextPath() + "/checkout";
            if (path.equals(checkout) || path.startsWith(checkout + "/")) {
                requestCache.removeRequest(request, response);
                clearAuthenticationAttributes(request);
                getRedirectStrategy().sendRedirect(request, response, checkout);
                return;
            }
        }
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
