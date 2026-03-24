package com.dealersauto.inventory.shared.security;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * <b>Demo-only</b> token endpoint.
 *
 * <p>In a real production deployment this would be replaced by an
 * Identity Provider (Keycloak, Auth0, Cognito, etc.).  This class
 * exists purely to let reviewers exercise the API without an external
 * auth server.</p>
 *
 * <p>Example curl:</p>
 * <pre>
 *   curl -s -X POST http://localhost:8080/auth/token \
 *     -H 'Content-Type: application/json' \
 *     -d '{"username":"alice","role":"TENANT_USER","tenantId":"tenant-001"}'
 * </pre>
 */
@Tag(name = "Auth (Demo)", description = "Token generation – demo only, not for production")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final JwtService jwtService;

    record TokenRequest(
            @NotBlank String username,
            @NotBlank String role,          // TENANT_USER | GLOBAL_ADMIN
                      String tenantId
    ) {}

    @Operation(summary = "Generate a demo JWT token")
    @PostMapping("/token")
    public ResponseEntity<Map<String, String>> generateToken(
            @Valid @RequestBody TokenRequest req) {

        Role role = Role.valueOf(req.role().toUpperCase());
        String token = jwtService.generateToken(req.username(), role, req.tenantId());
        return ResponseEntity.ok(Map.of("token", token, "type", "Bearer"));
    }
}
