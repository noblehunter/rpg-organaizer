
package ru.rpgorganizer.auth.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.rpgorganizer.auth.dto.LoginRequest;
import ru.rpgorganizer.auth.dto.RegisterRequest;
import ru.rpgorganizer.user.entity.User;
import ru.rpgorganizer.user.repository.UserRepository;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User register(RegisterRequest request) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        String username = request.username().trim();

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException(
                    "Пользователь с таким email уже существует"
            );
        }

        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException(
                    "Это имя пользователя уже занято"
            );
        }

        User user = User.create();

        user.setEmail(email);
        user.setUsername(username);
        user.setPasswordHash(
                passwordEncoder.encode(request.password())
        );

        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setActive(true);

        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public User login(LoginRequest request) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(email)
                .orElseThrow(InvalidCredentialsException::new);

        if (!Boolean.TRUE.equals(user.getActive())
                || !passwordEncoder.matches(
                        request.password(),
                        user.getPasswordHash()
                )) {
            throw new InvalidCredentialsException();
        }

        return user;
    }
}
