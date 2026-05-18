package com.vitalhybrid.repository.imple;

import com.vitalhybrid.config.HibernateUtil;
import com.vitalhybrid.repository.GenericRepository;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Optional;

/**
 * AbstractHibernateRepository — implementación CRUD común.
 *
 * Centraliza el patrón repetitivo de Hibernate:
 * abrir Session → abrir Transaction → operar → commit → cerrar.
 *
 * Cada repositorio concreto solo declara su clase de entidad
 * y añade sus consultas específicas, sin reescribir el CRUD.
 *
 * @param <T>  tipo de entidad
 * @param <ID> tipo de clave primaria
 */
public abstract class AbstractHibernateRepository<T, ID>
        implements GenericRepository<T, ID> {

    protected final Logger log = LoggerFactory.getLogger(getClass());

    // Clase de la entidad — necesaria para las consultas genéricas.
    private final Class<T> entityClass;

    protected AbstractHibernateRepository(Class<T> entityClass) {
        this.entityClass = entityClass;
    }

    /**
     * save() sirve tanto para insertar como para actualizar.
     * merge() devuelve la instancia gestionada (managed) por Hibernate.
     */
    @Override
    public T save(T entity) {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();
            T merged = session.merge(entity);
            tx.commit();
            return merged;
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            log.error("Error guardando {}: {}", entityClass.getSimpleName(), e.getMessage(), e);
            throw new RuntimeException("No se pudo guardar la entidad", e);
        }
    }

    @Override
    public Optional<T> findById(ID id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            T entity = session.get(entityClass, (Object) id);
            return Optional.ofNullable(entity);
        } catch (Exception e) {
            log.error("Error buscando {} con id {}: {}",
                    entityClass.getSimpleName(), id, e.getMessage(), e);
            throw new RuntimeException("No se pudo buscar la entidad", e);
        }
    }

    /**
     * findAll() usa HQL: "from EntityName".
     */
    @Override
    public List<T> findAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String hql = "from " + entityClass.getName();
            return session.createQuery(hql, entityClass).list();
        } catch (Exception e) {
            log.error("Error listando {}: {}",
                    entityClass.getSimpleName(), e.getMessage(), e);
            throw new RuntimeException("No se pudieron listar las entidades", e);
        }
    }

    @Override
    public void delete(T entity) {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();
            session.remove(session.contains(entity) ? entity : session.merge(entity));
            tx.commit();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            log.error("Error eliminando {}: {}",
                    entityClass.getSimpleName(), e.getMessage(), e);
            throw new RuntimeException("No se pudo eliminar la entidad", e);
        }
    }

    @Override
    public void deleteById(ID id) {
        findById(id).ifPresent(this::delete);
    }

    @Override
    public long count() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String hql = "select count(*) from " + entityClass.getName();
            return session.createQuery(hql, Long.class).uniqueResult();
        } catch (Exception e) {
            log.error("Error contando {}: {}",
                    entityClass.getSimpleName(), e.getMessage(), e);
            throw new RuntimeException("No se pudo contar las entidades", e);
        }
    }

    protected <R> List<R> executeQuery(String hql, Class<R> resultType,
                                       QueryParamSetter setter) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            var query = session.createQuery(hql, resultType);
            if (setter != null) {
                setter.setParams(query);
            }
            return query.list();
        } catch (Exception e) {
            log.error("Error en consulta [{}]: {}", hql, e.getMessage(), e);
            throw new RuntimeException("Error ejecutando la consulta", e);
        }
    }

    /** Functional interface para inyectar parámetros en las queries. */
    @FunctionalInterface
    protected interface QueryParamSetter {
        void setParams(org.hibernate.query.Query<?> query);
    }
}
