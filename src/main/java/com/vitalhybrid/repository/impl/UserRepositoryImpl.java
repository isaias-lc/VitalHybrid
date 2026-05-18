package com.vitalhybrid.repository.imple;

import com.vitalhybrid.config.HibernateUtil;
import com.vitalhybrid.domain.model.User;
import com.vitalhybrid.repository.UserRepository;
import org.hibernate.Session;
import java.util.List;
import java.util.Optional;

public class UserRepositoryImpl
        extends AbstractHibernateRepository<User, Long>
        implements UserRepository {

    public UserRepositoryImpl() {
        super(User.class);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            User user = session.createQuery(
                            "from User where email = :email", User.class)
                    .setParameter("email", email)
                    .uniqueResult();
            return Optional.ofNullable(user);
        } catch (Exception e) {
            log.error("Error findByEmail: {}", e.getMessage(), e);
            throw new RuntimeException("Error buscando usuario por email", e);
        }
    }

    @Override
    public Optional<User> findPrimaryUser() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<User> users = session.createQuery(
                            "from User order by id asc", User.class)
                    .setMaxResults(1)
                    .list();
            return users.isEmpty() ? Optional.empty() : Optional.of(users.get(0));
        } catch (Exception e) {
            log.error("Error findPrimaryUser: {}", e.getMessage(), e);
            throw new RuntimeException("Error buscando usuario principal", e);
        }
    }
}
