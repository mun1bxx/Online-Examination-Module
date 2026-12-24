package com.mytutorial.onlineexammodule;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, Long> {
    List<ExamAttempt> findByUserId(Long userId);
    List<ExamAttempt> findByUserIdOrderByAttemptTimeDesc(Long userId);
    List<ExamAttempt> findAllByOrderByAttemptTimeDesc();
    List<ExamAttempt> findByExamId(Long examId);
    long countByUserIdAndExamId(Long userId, Long examId);
    Optional<ExamAttempt> findByVerificationCodeIgnoreCase(String verificationCode);
}
