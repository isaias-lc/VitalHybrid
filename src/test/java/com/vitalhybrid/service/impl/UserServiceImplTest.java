package com.vitalhybrid.service.impl;

import com.vitalhybrid.domain.model.User;
import com.vitalhybrid.repository.UserRepository;

import com.vitalhybrid.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests de UserServiceImpl.
 *
 * EL servicio recibe un UserRepository SIMULADO (mock) con Mockito. No se toca
 * la base de datos real;
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("UserServiceImpl - lógica de perfil")
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    private UserService userService;

    @BeforeEach
    void setUp() {
        // Inyecta el mock por el constructor de test.
        userService = new UserServiceImpl(userRepository);
    }

    @Test
    @DisplayName("createProfile guarda un usuario válido")
    void createProfile_validUser_saves() {
        User user = new User("Isaías", "isaias@example.com");
        user.setWeight(75.0);
        user.setHeight(178.0);

        when(userRepository.findPrimaryUser()).thenReturn(Optional.empty());
        when(userRepository.save(user)).thenReturn(user);

        User result = userService.createProfile(user);

        assertNotNull(result);
        assertEquals("Isaías", result.getName());
        verify(userRepository).save(user); // se llamó a save exactamente
    }

    @Test
    @DisplayName("createProfile sin nombre lanza excepción")
    void createProfile_noName_throws() {
        User user = new User("", "x@example.com");

        assertThrows(IllegalArgumentException.class,
                () -> userService.createProfile(user));

        // Nunca debe llegar a guardar si la validación falla.
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("createProfile con peso negativo lanza excepción")
    void createProfile_negativeWeight_throws() {
        User user = new User("Ana", "ana@example.com");
        user.setWeight(-10.0);

        assertThrows(IllegalArgumentException.class,
                () -> userService.createProfile(user));
    }

    @Test
    @DisplayName("createProfile falla si ya existe un perfil")
    void createProfile_profileExists_throws() {
        User existing = new User("Existente", "e@example.com");
        User nuevo = new User("Nuevo", "n@example.com");

        when(userRepository.findPrimaryUser()).thenReturn(Optional.of(existing));

        assertThrows(IllegalStateException.class,
                () -> userService.createProfile(nuevo));
    }

    @Test
    @DisplayName("calculateCurrentBmi devuelve el IMC redondeado")
    void calculateBmi_validData_returnsValue() {
        User user = new User("Isaías", "i@example.com");
        user.setWeight(80.0);
        user.setHeight(180.0);

        when(userRepository.findPrimaryUser()).thenReturn(Optional.of(user));

        Optional<Double> bmi = userService.calculateCurrentBmi();

        assertTrue(bmi.isPresent());
        // 80 / 1.8^2 = 24.69
        assertEquals(24.69, bmi.get(), 0.01);
    }

    @Test
    @DisplayName("calculateCurrentBmi sin altura devuelve vacío")
    void calculateBmi_noHeight_returnsEmpty() {
        User user = new User("Isaías", "i@example.com");
        user.setWeight(80.0);
        // sin altura

        when(userRepository.findPrimaryUser()).thenReturn(Optional.of(user));

        Optional<Double> bmi = userService.calculateCurrentBmi();

        assertTrue(bmi.isEmpty());
    }

    @Test
    @DisplayName("calculateCurrentBmi sin usuario devuelve vacío")
    void calculateBmi_noUser_returnsEmpty() {
        when(userRepository.findPrimaryUser()).thenReturn(Optional.empty());

        Optional<Double> bmi = userService.calculateCurrentBmi();

        assertTrue(bmi.isEmpty());
    }

    @Test
    @DisplayName("profileExists devuelve true si hay usuario")
    void profileExists_withUser_returnsTrue() {
        when(userRepository.findPrimaryUser())
                .thenReturn(Optional.of(new User("X", "x@example.com")));

        assertTrue(userService.profileExists());
    }

    @Test
    @DisplayName("updateProfile sin ID lanza excepción")
    void updateProfile_noId_throws() {
        User user = new User("Isaías", "i@example.com");
        // sin ID (usuario no persistido)

        assertThrows(IllegalStateException.class,
                () -> userService.updateProfile(user));
    }
}
