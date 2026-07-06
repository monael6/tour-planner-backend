package tourplanner.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tourplanner.model.User;

import java.util.Optional;

/**
 * Data Access Layer: User Repository.
 * Spring Data JPA generates all SQL automatically via ORM (Hibernate).
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);
}
