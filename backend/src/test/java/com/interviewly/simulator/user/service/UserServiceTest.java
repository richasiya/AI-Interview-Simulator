package com.interviewly.simulator.user.service;

import com.interviewly.simulator.auth.dto.RegisterRequest;
import com.interviewly.simulator.user.entity.User;
import com.interviewly.simulator.user.exception.EmailAlreadyRegisteredException;
import com.interviewly.simulator.user.exception.PasswordTooLongException;
import com.interviewly.simulator.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void registerNormalizesEmailAndStoresOnlyTheEncodedPassword() {
        RegisterRequest request = new RegisterRequest(
                "  Taylor Example ",
                "TAYLOR@EXAMPLE.COM",
                "a-very-strong-password"
        );
        when(userRepository.existsByEmailIgnoreCase("taylor@example.com")).thenReturn(false);
        when(passwordEncoder.encode(request.password())).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = userService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertEquals("Taylor Example", userCaptor.getValue().getName());
        assertEquals("taylor@example.com", userCaptor.getValue().getEmail());
        assertEquals("encoded-password", userCaptor.getValue().getPasswordHash());
        assertEquals("Taylor Example", response.name());
        assertEquals("taylor@example.com", response.email());
    }

    @Test
    void registerRejectsAnEmailThatAlreadyExists() {
        RegisterRequest request = new RegisterRequest(
                "Taylor",
                "taylor@example.com",
                "a-very-strong-password"
        );
        when(userRepository.existsByEmailIgnoreCase("taylor@example.com")).thenReturn(true);

        assertThrows(EmailAlreadyRegisteredException.class, () -> userService.register(request));

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void registerRejectsPasswordsOverTheBcryptByteLimit() {
        String password = "\uD83D\uDE00".repeat(19);
        assertEquals(76, password.getBytes(StandardCharsets.UTF_8).length);

        RegisterRequest request = new RegisterRequest("Taylor", "taylor@example.com", password);

        assertThrows(PasswordTooLongException.class, () -> userService.register(request));

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(any());
    }
}
