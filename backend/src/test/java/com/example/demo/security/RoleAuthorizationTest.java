package com.example.demo.security;

import com.example.demo.controller.ApartmentController;
import com.example.demo.controller.ContributionController;
import com.example.demo.service.ApartmentService;
import com.example.demo.service.ContributionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = RoleAuthorizationTest.TestConfig.class)
class RoleAuthorizationTest {

    @Autowired
    private ApartmentController apartmentController;

    @Autowired
    private ContributionController contributionController;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void residentCannotCreateApartment() {
        authenticateAs("ROLE_RESIDENT");

        assertThatThrownBy(() -> apartmentController.createApartment(null))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void residentCannotReadAllContributions() {
        authenticateAs("ROLE_RESIDENT");

        assertThatThrownBy(() -> contributionController.getContributions(null, null))
                .isInstanceOf(AccessDeniedException.class);
    }

    private void authenticateAs(String role) {
        var authentication = new UsernamePasswordAuthenticationToken(
                "resident-user", null, List.of(new SimpleGrantedAuthority(role)));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @Configuration(proxyBeanMethods = false)
    @EnableMethodSecurity
    static class TestConfig {

        @Bean
        ApartmentController apartmentController() {
            return new ApartmentController(mock(ApartmentService.class));
        }

        @Bean
        ContributionController contributionController() {
            return new ContributionController(mock(ContributionService.class));
        }
    }
}
