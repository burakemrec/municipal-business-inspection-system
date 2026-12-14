package com.municipality.inspection.user.repository;

import com.municipality.inspection.user.entity.User;
import com.municipality.inspection.user.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    @Query("""
            SELECT user
            FROM User user
            WHERE (:query = ''
                OR lower(user.firstName) LIKE lower(concat('%', :query, '%'))
                OR lower(user.lastName) LIKE lower(concat('%', :query, '%'))
                OR lower(user.email) LIKE lower(concat('%', :query, '%')))
              AND (:role IS NULL OR user.role = :role)
              AND (:active IS NULL OR user.active = :active)
            """)
    Page<User> search(
            @Param("query") String query,
            @Param("role") Role role,
            @Param("active") Boolean active,
            Pageable pageable);

    @Query("""
            SELECT count(user) AS totalUsers,
                   sum(CASE WHEN user.active = true THEN 1 ELSE 0 END)
                       AS activeUsers,
                   sum(CASE WHEN user.role =
                       com.municipality.inspection.user.entity.Role.CITIZEN
                       THEN 1 ELSE 0 END)
                       AS citizens,
                   sum(CASE WHEN user.role =
                       com.municipality.inspection.user.entity.Role.OFFICER
                       THEN 1 ELSE 0 END)
                       AS officers,
                   sum(CASE WHEN user.role =
                       com.municipality.inspection.user.entity.Role.ADMIN
                       THEN 1 ELSE 0 END)
                       AS admins
            FROM User user
            """)
    UserStatisticsProjection getDashboardStatistics();

    interface UserStatisticsProjection {

        Long getTotalUsers();

        Long getActiveUsers();

        Long getCitizens();

        Long getOfficers();

        Long getAdmins();
    }
}
