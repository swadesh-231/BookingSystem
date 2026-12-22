package com.repository;

import com.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    @Modifying
    @Query(nativeQuery = true, value = """
            insert into user_roles (user_id, role) values (:userId, 'HOTEL_MANAGER') on conflict do nothing""")
    void grantHotelManager(Long userId);
}
