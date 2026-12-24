package com.mytutorial.onlineexammodule;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ExamRepository extends JpaRepository<Exam, Long> {
    List<Exam> findByActive(boolean active);
    List<Exam> findByExamTypeAndActive(String examType, boolean active);
    List<Exam> findAllByOrderByIdDesc();
    long countByActive(boolean active);
    long countByExamType(String examType);
}
