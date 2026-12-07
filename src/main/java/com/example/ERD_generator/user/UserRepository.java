package com.example.ERD_generator.user;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    @EntityGraph(attributePaths = {"workSpaces", "selectedWorkSpace"})
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    /**
     * 사용자 행을 쓰기 잠금(SELECT ... FOR UPDATE)으로 읽는다.
     * 같은 사용자의 요청을 줄 세워야 할 때 쓴다. 예: 실습 시작을 동시에 두 번 보내면 두 번째 요청은 첫 번째가 끝날 때까지 기다린 뒤
     * 첫 번째가 만든 실습 작업 공간을 찾는다.
     *
     * @param id 사용자 id
     * @return 잠근 사용자. 없으면 빈 값
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);
}
