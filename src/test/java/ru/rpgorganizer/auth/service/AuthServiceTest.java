package ru.rpgorganizer.auth.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import ru.rpgorganizer.auth.dto.LoginRequest;
import ru.rpgorganizer.auth.dto.RegisterRequest;
import ru.rpgorganizer.user.entity.User;
import ru.rpgorganizer.user.repository.UserRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    private RegisterRequest registerRequest;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest(
                "test@example.com",
                "test_user",
                "Password123!",
                "Test",
                "User"
        );
    }

    @Test
    void registerShouldCreateUser() {
        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(false);
        when(userRepository.existsByUsername("test_user"))
                .thenReturn(false);
        when(passwordEncoder.encode("Password123!"))
                .thenReturn("encoded_password");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User user = authService.register(registerRequest);

        assertEquals("test@example.com", user.getEmail());
        assertEquals("test_user", user.getUsername());
        assertEquals("encoded_password", user.getPasswordHash());
        assertTrue(user.getActive());

        verify(userRepository).save(any(User.class));
        verify(passwordEncoder).encode("Password123!");
    }

    @Test
    void registerShouldRejectExistingEmail() {
        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.register(registerRequest)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void registerShouldRejectExistingUsername() {
        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(false);
        when(userRepository.existsByUsername("test_user"))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.register(registerRequest)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void loginShouldReturnUserWithCorrectPassword() {
        User user = User.create();
        user.setEmail("test@example.com");
        user.setUsername("test_user");
        user.setPasswordHash("encoded_password");
        user.setActive(true);

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches(
                "Password123!",
                "encoded_password"
        )).thenReturn(true);

        User result = authService.login(
                new LoginRequest("test@example.com", "Password123!")
        );

        assertEquals(user, result);
    }

    @Test
    void loginShouldRejectIncorrectPassword() {
        User user = User.create();
        user.setEmail("test@example.com");
        user.setPasswordHash("encoded_password");
        user.setActive(true);

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches(
                "WrongPassword123!",
                "encoded_password"
        )).thenReturn(false);

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(
                        new LoginRequest(
                                "test@example.com",
                                "WrongPassword123!"
                        )
                )
        );
    }

    @Test
    void loginShouldRejectInactiveUser() {
        User user = User.create();
        user.setEmail("test@example.com");
        user.setPasswordHash("encoded_password");
        user.setActive(false);

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(
                        new LoginRequest(
                                "test@example.com",
                                "Password123!"
                        )
                )
        );

        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    void loginShouldRejectUnknownEmail() {
        when(userRepository.findByEmail("unknown@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(
                        new LoginRequest(
                                "unknown@example.com",
                                "Password123!"
                        )
                )
        );
    }
}

