package com.vitalhybrid.service;

import com.vitalhybrid.domain.model.User;

import java.util.Optional;

/**
 * UserService — lógica de negocio del perfil de usuario.
 *
 * La UI nunca accede al UserRepository directamente: siempre pasa
 * por aquí, donde se aplican validaciones y reglas de negocio.
 *
 * Definimos el contrato y UserServiceImpl lo implementa.
 */
public interface UserService {

    /**
     * Recupera el usuario principal de la aplicación.
     * Al ser monousuario, normalmente habrá uno solo.
     */
    Optional<User> getCurrentUser();

    /**
     * Crea el perfil inicial del usuario.
     * Valida los datos antes de persistir.
     */
    User createProfile(User user);

    /**
     * Actualiza el perfil existente.
     */
    User updateProfile(User user);

    /**
     * Indica si ya existe un perfil creado.
     */
    boolean profileExists();

    /**
     * Calcula el IMC del usuario actual.
     */
    Optional<Double> calculateCurrentBmi();
}
