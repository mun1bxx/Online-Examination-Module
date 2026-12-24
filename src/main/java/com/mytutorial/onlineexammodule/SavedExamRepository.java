package com.mytutorial.onlineexammodule;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface SavedExamRepository extends JpaRepository<SavedExam, Long> {
    List<SavedExam> findByUserIdOrderBySavedAtDesc(Long userId);
    Optional<SavedExam> findByUserIdAndExamId(Long userId, Long examId);
    boolean existsByUserIdAndExamId(Long userId, Long examId);
}
