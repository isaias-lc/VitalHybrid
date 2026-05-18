package com.vitalhybrid.repository;

import com.vitalhybrid.domain.model.User;
import java.util.Optional;

public interface UserRepository extends GenericRepository<User, Long> {

    /** Busca un usuario por email. */
    Optional<User> findByEmail(String email);

    /**
     * Devuelve el usuario principal de la app.
     */
    Optional<User> findPrimaryUser();
}