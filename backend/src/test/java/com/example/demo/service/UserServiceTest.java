package com.example.demo.service;

import com.example.demo.dto.ChangePasswordRequestDTO;
import com.example.demo.dto.CreateAccountRequestDTO;
import com.example.demo.dto.UserLoginRequestDTO;
import com.example.demo.entity.User;
import com.example.demo.entity.UserRole;
import com.example.demo.repository.PeopleRepository;
import com.example.demo.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PeopleRepository peopleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private UserService userService;

    @Test
    void loginReturnsJwtForActiveUserWithCorrectPassword() {
        User user = User.builder()
                .id(7L)
                .username("manager")
                .passwordHash("bcrypt-hash")
                .role(UserRole.MANAGER)
                .active(true)
                .build();
        when(userRepository.findByUsername("manager")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "bcrypt-hash")).thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn("signed-token");
        when(jwtService.getExpiresInSeconds()).thenReturn(3600L);

        var response = userService.login(new UserLoginRequestDTO("manager", "password123"));

        assertThat(response.getAccessToken()).isEqualTo("signed-token");
        assertThat(response.getRole()).isEqualTo(UserRole.MANAGER);
    }

    @Test
    void loginRejectsUnknownAccount() {
        when(userRepository.findByUsername("manager")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.login(
                new UserLoginRequestDTO("manager", "wrong-password")))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

            @Test
            void loginRejectsInactiveAccount() {
            User inactiveUser = User.builder()
                .username("manager")
                .passwordHash("bcrypt-hash")
                .role(UserRole.MANAGER)
                .active(false)
                .build();
            when(userRepository.findByUsername("manager")).thenReturn(Optional.of(inactiveUser));

            assertThatThrownBy(() -> userService.login(
                new UserLoginRequestDTO("manager", "password123")))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
            }

    @Test
    void createAccountHashesPasswordAndSetsRequestedRole() {
        when(userRepository.findByUsername("manager2")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("password123")).thenReturn("bcrypt-hash");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setId(12L);
            return saved;
        });

        var response = userService.createAccount(
                new CreateAccountRequestDTO(" manager2 ", "password123", UserRole.MANAGER, null));

        assertThat(response.getUserId()).isEqualTo(12L);
        assertThat(response.getUsername()).isEqualTo("manager2");
        assertThat(response.getRole()).isEqualTo(UserRole.MANAGER);
        verify(passwordEncoder).encode("password123");
    }

    @Test
    void changePasswordRequiresCurrentPasswordAndStoresNewHash() {
        User user = User.builder()
                .username("manager")
                .passwordHash("old-hash")
                .active(true)
                .build();
        when(userRepository.findByUsername("manager")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("old-password", "old-hash")).thenReturn(true);
        when(passwordEncoder.matches("new-password", "old-hash")).thenReturn(false);
        when(passwordEncoder.encode("new-password")).thenReturn("new-hash");

        userService.changePassword("manager",
                new ChangePasswordRequestDTO("old-password", "new-password"));

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        verify(userRepository).save(user);
    }
}