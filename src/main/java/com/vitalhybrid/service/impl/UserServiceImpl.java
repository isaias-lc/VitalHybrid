package com.vitalhybrid.service.impl;

import com.vitalhybrid.domain.model.User;
import com.vitalhybrid.repository.UserRepository;
import com.vitalhybrid.repository.impl.UserRepositoryImpl;
import com.vitalhybrid.service.MetricsCalculator;
import com.vitalhybrid.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

/**
 * UserServiceImpl — implementación de la lógica de perfil.
 */
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserRepository userRepository;

    public UserServiceImpl() {
        this.userRepository = new UserRepositoryImpl();
    }

    // Constructor para tests.
    public UserServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public Optional<User> getCurrentUser() {
        return userRepository.findPrimaryUser();
    }

    @Override
    public User createProfile(User user) {
        validate(user);

        if (profileExists()) {
            throw new IllegalStateException(
                    "Ya existe un perfil. Debe utilizar updateProfile() en su lugar.");
        }

        log.info("Creando perfil de usuario: {}", user.getName());
        return userRepository.save(user);
    }

    @Override
    public User updateProfile(User user) {
        validate(user);

        if (user.getId() == null) {
            throw new IllegalStateException(
                    "No se puede actualizar un usuario sin ID.");
        }

        // Verifica que realmente existe antes de actualizar.
        userRepository.findById(user.getId())
                .orElseThrow(() -> new IllegalStateException(
                        "El usuario con ID " + user.getId() + " no existe."));

        log.info("Actualizando perfil de usuario: {}", user.getName());
        return userRepository.save(user);
    }

    @Override
    public boolean profileExists() {
        return userRepository.findPrimaryUser().isPresent();
    }

    @Override
    public Optional<Double> calculateCurrentBmi() {
        Optional<User> userOpt = getCurrentUser();

        if (userOpt.isEmpty()) {
            return Optional.empty();
        }

        User user = userOpt.get();

        // Sin peso o sin altura no se puede calcular: devolver vacío, es solo falta de datos no un error.
        if (user.getWeight() == null || user.getHeight() == null) {
            return Optional.empty();
        }

        double bmi = MetricsCalculator.bmi(user.getWeight(), user.getHeight());
        return Optional.of(MetricsCalculator.round(bmi, 2));
    }

    /**
     * Validación de reglas de negocio del perfil.
     */
    private void validate(User user) {
        if (user == null) {
            throw new IllegalArgumentException("El usuario no puede ser null.");
        }
        if (user.getName() == null || user.getName().isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio.");
        }
        if (user.getWeight() != null && user.getWeight() <= 0) {
            throw new IllegalArgumentException("El peso debe ser mayor que 0.");
        }
        if (user.getHeight() != null && user.getHeight() <= 0) {
            throw new IllegalArgumentException("La altura debe ser mayor que 0.");
        }
        if (user.getWeeklyFrequency() != null &&
                (user.getWeeklyFrequency() < 1 || user.getWeeklyFrequency() > 7)) {
            throw new IllegalArgumentException(
                    "La frecuencia semanal debe estar entre 1 y 7 días.");
        }
    }
}
