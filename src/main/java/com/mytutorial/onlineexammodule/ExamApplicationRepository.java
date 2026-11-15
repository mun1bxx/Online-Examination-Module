package com.mytutorial.onlineexammodule;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ExamApplicationRepository extends JpaRepository<ExamApplication, Long> {
    List<ExamApplication> findByUserId(Long userId);
    boolean existsByUserIdAndExamId(Long userId, Long examId);
}