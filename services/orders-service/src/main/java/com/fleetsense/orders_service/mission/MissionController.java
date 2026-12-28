package com.fleetsense.orders_service.mission;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fleetsense.orders_service.order.StatusUpdate;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/missions")
public class MissionController {

    private final MissionService service;

    public MissionController(MissionService service) {
        this.service = service;
    }

    @GetMapping
    public List<MissionView> list(@AuthenticationPrincipal Jwt jwt, Authentication auth,
                                  @RequestParam(defaultValue = "false") boolean includeDelivered) {
        return service.list(jwt.getSubject(), isStaff(auth), includeDelivered);
    }

    @GetMapping("/{id}")
    public MissionView get(@PathVariable Integer id, @AuthenticationPrincipal Jwt jwt, Authentication auth) {
        return service.get(id, jwt.getSubject(), isStaff(auth));
    }

    @PatchMapping("/{id}/status")
    public MissionView updateStatus(@PathVariable Integer id, @Valid @RequestBody StatusUpdate body,
                                    @AuthenticationPrincipal Jwt jwt, Authentication auth) {
        return service.updateStatus(id, body.status(), jwt.getSubject(), isStaff(auth));
    }

    private static boolean isStaff(Authentication auth) {
        return auth.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .anyMatch(r -> r.equals("ROLE_MANAGER") || r.equals("ROLE_ADMIN"));
    }
}