package com.mytutorial.onlineexammodule;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ExamFeedbackRepository extends JpaRepository<ExamFeedback, Long> {
    List<ExamFeedback> findAllByOrderByCreatedAtDesc();
    List<ExamFeedback> findByExamId(Long examId);
}
