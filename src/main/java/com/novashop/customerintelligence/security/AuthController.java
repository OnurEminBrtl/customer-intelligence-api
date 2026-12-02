package com.novashop.customerintelligence.security;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/v1/auth")
public class AuthController {
    public record Token(String token,String headerName) { }
    public record User(String username,List<String> roles) { }
    @GetMapping("/csrf") public Token csrf(CsrfToken token) { return new Token(token.getToken(),token.getHeaderName()); }
    @GetMapping("/me") public User me(Authentication authentication) {
        return new User(authentication.getName(),authentication.getAuthorities().stream().map(a->a.getAuthority().replace("ROLE_", "")).toList());
    }
}
