package com.vitalhybrid.repository;

import java.util.List;
import java.util.Optional;

/**
 * GenericRepository — contrato CRUD común a todas las entidades.
 *
 * @param <T>  tipo de la entidad
 * @param <ID> tipo de la clave primaria
 *
 * Define las operaciones que toda entidad necesita. Los repositorios
 * específicos extienden esta interfaz y añaden sus consultas propias.
 */

public interface GenericRepository<T, ID> {

    /** Persiste una entidad nueva o actualiza una existente. */
    T save(T entity);

    /** Busca por clave primaria. Optional.empty() si no existe. */
    Optional<T> findById(ID id);

    /** Devuelve todas las entidades de este tipo. */
    List<T> findAll();

    /** Elimina la entidad indicada. */
    void delete(T entity);

    /** Elimina por clave primaria. */
    void deleteById(ID id);

    /** Cuenta el total de registros. */
    long count();
}
